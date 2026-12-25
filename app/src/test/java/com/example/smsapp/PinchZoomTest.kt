package com.example.smsapp

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** Pinching grows the texts of one screen at a time — the list and the conversation keep their own sizes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PinchZoomTest : AppTest() {
    private val body = "پیام آزمایشی برای بزرگ‌شدن"
    private val address = addresses(1).first().also { world.seed(it, body) }

    /** Spreads two fingers by [times] — the same move the app reads as a pinch. */
    private fun TouchInjectionScope.pinch(times: Float) {
        val start = 100f
        down(0, center + Offset(start / 2, 0f))
        down(1, center + Offset(-start / 2, 0f))
        val end = start * times
        moveTo(0, center + Offset(end / 2, 0f))
        moveTo(1, center + Offset(-end / 2, 0f))
        up(0)
        up(1)
    }

    private fun bodyHeight(): Float = rule.onNodeWithText(body).fetchSemanticsNode().boundsInRoot.height

    private fun titleHeight(): Float = rule.onNodeWithText(address).fetchSemanticsNode().boundsInRoot.height

    @Test
    fun pinchingTheListGrowsThePreviewAndKeepsIt() {
        settle()
        val before = bodyHeight()
        val titleBefore = titleHeight()
        rule.onNodeWithText(body).performTouchInput { pinch(2f) }
        settle()
        val after = bodyHeight()
        if (after <= before) fail("the preview did not grow: $before -> $after; on screen: ${screenTexts()}")
        val titleAfter = titleHeight()
        if (titleAfter <= titleBefore) {
            fail("the contact name did not grow: $titleBefore -> $titleAfter; on screen: ${screenTexts()}")
        }
        assertEquals(2f, FontZoom.list.scale.value, 0.01f)
        // The conversation's size is its own: this pinch left it alone.
        assertEquals(1f, FontZoom.thread.scale.value, 0.01f)
        // The size is written down when the fingers lift, and a fresh start reads it back.
        recreate()
        settle()
        val kept = bodyHeight()
        if (abs(kept - after) > 1f) fail("the size did not survive a fresh start: $after -> $kept")
        val titleKept = titleHeight()
        if (abs(titleKept - titleAfter) > 1f) {
            fail("the name's size did not survive a fresh start: $titleAfter -> $titleKept")
        }
        assertEquals(2f, FontZoom.list.scale.value, 0.01f)
        assertEquals(1f, FontZoom.thread.scale.value, 0.01f)
    }

    @Test
    fun pinchingTheConversationGrowsTheMessagesAndLeavesTheListAlone() {
        settle()
        val listBefore = bodyHeight()
        clickOn(address)
        settle()
        val before = bodyHeight()
        rule.onNodeWithText(body).performTouchInput { pinch(1.5f) }
        settle()
        val after = bodyHeight()
        if (after <= before) fail("the message did not grow: $before -> $after; on screen: ${screenTexts()}")
        assertEquals(1.5f, FontZoom.thread.scale.value, 0.01f)
        // The list keeps its own size: this pinch never touched it.
        assertEquals(1f, FontZoom.list.scale.value, 0.01f)
        goBack()
        settle()
        val preview = bodyHeight()
        if (abs(preview - listBefore) > 1f) {
            fail("the list changed under the conversation's pinch: $listBefore -> $preview")
        }
    }

    @Test
    fun theSizeNeverLeavesHalfToTriple() {
        settle()
        FontZoom.list.zoomBy(100f)
        assertEquals(FontZoom.Max, FontZoom.list.scale.value, 0.0001f)
        FontZoom.list.zoomBy(0.001f)
        assertEquals(FontZoom.Min, FontZoom.list.scale.value, 0.0001f)
        // What is kept in the preferences is the same clamped number, and the other store never moved.
        FontZoom.list.persist(world.context)
        FontZoom.load(world.context)
        assertEquals(FontZoom.Min, FontZoom.list.scale.value, 0.0001f)
        assertEquals(1f, FontZoom.thread.scale.value, 0.0001f)
    }

    @Test
    fun anOldSharedSizeSeedsBothStores() {
        // Versions up to 0.1.66 saved one number for both screens; after the split both start from it.
        world.context
            .getSharedPreferences("font_zoom", Context.MODE_PRIVATE)
            .edit()
            .putFloat("scale", 2.5f)
            .apply()
        FontZoom.load(world.context)
        assertEquals(2.5f, FontZoom.list.scale.value, 0.0001f)
        assertEquals(2.5f, FontZoom.thread.scale.value, 0.0001f)
    }
}
