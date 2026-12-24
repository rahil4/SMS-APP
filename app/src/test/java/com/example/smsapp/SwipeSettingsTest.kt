package com.example.smsapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The conversation swipe: a short pull only opens the button, a far pull runs the side's action on release, and the settings
 * choose that action for each side out of حذف، آرشیو، تماس.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SwipeSettingsTest : AppTest() {
    private val people = addresses(1).also { seedAll(it) }

    /** The settings, through the top bar's menu. */
    private fun openSettings() {
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")
    }

    /** Picks [label] in the open swipe dialog, which offers exactly the three operations. */
    private fun chooseSwipeAction(label: String) {
        listOf("حذف", "آرشیو", "تماس").forEach { option ->
            if (rule.onAllNodes(hasAnyAncestor(isDialog()) and hasText(option)).fetchSemanticsNodes().isEmpty()) {
                fail("«$option» missing from the swipe dialog; on screen: ${screenTexts()}")
            }
        }
        chooseGroupInDialog(label)
        settle()
    }

    @Test
    fun shortSwipeOnlyOpensTheButton() {
        val address = people[0]
        settle()
        // A pull of sixty pixels: the bar of the default right side appears, but nothing runs.
        rule.onNodeWithText(address).performTouchInput {
            swipe(
                start = Offset(left + 20f, centerY),
                end = Offset(left + 80f, centerY),
                durationMillis = 400,
            )
        }
        settle()
        assertShown(address)
        rule.onNodeWithContentDescription("حذف گفتگو").assertExists()
    }

    @Test
    fun farSwipeRightRunsTheDefaultDelete() {
        val address = people[0]
        settle()
        rule.onNodeWithText(address).performTouchInput { swipeRight() }
        settle()
        drainToasts()
        awaitGone(address)
        // Not gone for good: the conversation waits in the trash.
        clickIcon("گزینه‌های بیشتر")
        clickOn("سطل بازیافت")
        assertShown(address)
    }

    @Test
    fun settingsChooseTheActionOfEachSide() {
        val address = people[0]
        settle()
        openSettings()
        // The screen is organized into a card per subject.
        assertShown("کشیدن ردیف گفتگو")
        assertShown("به‌روزرسانی")
        assertShown("نسخهٔ برنامه")
        // The defaults: delete on the right, call on the left.
        assertShown("حذف")
        assertShown("تماس")
        // The right side takes the archive from the dialog.
        rule.onNodeWithText("کشیدن به راست", substring = true).performClick()
        settle()
        chooseSwipeAction("آرشیو")
        assertShown("آرشیو")
        // The choice survives a fresh activity.
        recreate()
        assertShown("آرشیو")
        // Back to the list: a far pull to the right archives now instead of deleting.
        goBack()
        rule.onNodeWithText(address).performTouchInput { swipeRight() }
        settle()
        drainToasts()
        awaitGone(address)
        clickIcon("بایگانی")
        settleLong()
        assertShown(address)
    }

    @Test
    fun farSwipeLeftRunsTheConfiguredLeftAction() {
        val address = people[0]
        settle()
        openSettings()
        rule.onNodeWithText("کشیدن به چپ", substring = true).performClick()
        settle()
        chooseSwipeAction("آرشیو")
        goBack()
        rule.onNodeWithText(address).performTouchInput { swipeLeft() }
        settle()
        drainToasts()
        awaitGone(address)
        clickIcon("بایگانی")
        settleLong()
        assertShown(address)
    }
}
