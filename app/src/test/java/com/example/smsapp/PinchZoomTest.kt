package com.example.smsapp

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

/** Pinching grows the texts of the list and of the messages, and the size stays for the next time. */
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
        down(1, center - Offset(start / 2, 0f))
        val end = start * times
        moveTo(0, center + Offset(end / 2, 0f))
        moveTo(1, center - Offset(end / 2, 0f))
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
        assertEquals(2f, FontZoom.scale.value, 0.01f)
        // The size is written down when the fingers lift, and a fresh start reads it back.
        recreate()
        settle()
        val kept = bodyHeight()
        if (abs(kept - after) > 1f) fail("the size did not survive a fresh start: $after -> $kept")
        val titleKept = titleHeight()
        if (abs(titleKept - titleAfter) > 1f) {
            fail("the name's size did not survive a fresh start: $titleAfter -> $titleKept")
        }
        assertEquals(2f, FontZoom.scale.value, 0.01f)
    }

    @Test
    fun pinchingTheConversationGrowsTheMessagesAndTheListFollows() {
        settle()
        clickOn(address)
        settle()
        val before = bodyHeight()
        rule.onNodeWithText(body).performTouchInput { pinch(1.5f) }
        settle()
        val after = bodyHeight()
        if (after <= before) fail("the message did not grow: $before -> $after; on screen: ${screenTexts()}")
        assertEquals(1.5f, FontZoom.scale.value, 0.01f)
        // The list and the conversation share one size.
        goBack()
        settle()
        val preview = bodyHeight()
        if (preview <= before) fail("the list preview did not follow the pinch: $before -> $preview")
    }

    @Test
    fun theSizeNeverLeavesHalfToTriple() {
        settle()
        FontZoom.zoomBy(100f)
        assertEquals(FontZoom.Max, FontZoom.scale.value, 0.0001f)
        FontZoom.zoomBy(0.001f)
        assertEquals(FontZoom.Min, FontZoom.scale.value, 0.0001f)
        // What is kept in the preferences is the same clamped number.
        FontZoom.persist(world.context)
        FontZoom.load(world.context)
        assertEquals(FontZoom.Min, FontZoom.scale.value, 0.0001f)
    }
}
