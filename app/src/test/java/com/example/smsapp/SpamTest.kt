package com.example.smsapp

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Spam: a conversation the user marks as spam leaves every tab of the bar — the inbox and its categories — and is
 * seen only on the spam screen, opened from the top bar's three-dot menu, like the trash. From there it can be
 * taken back out, or deleted for good.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpamTest : AppTest() {
    private val people = addresses(2).also { seedAll(it) }

    /** Marks [address] as spam from its row menu in the inbox. */
    private fun markSpam(address: String) {
        longPress(address)
        clickMenuItem("اسپم")
        settleLong()
        drainToasts()
    }

    /** Opens the spam screen from the three-dot menu. */
    private fun openSpamScreen() {
        clickIcon("گزینه‌های بیشتر")
        clickMenuItem("اسپم")
        settleLong()
    }

    @Test
    fun markingSpamHidesItEverywhereAndTheSpamScreenShowsIt() {
        val (spammed, kept) = people
        settle()
        markSpam(spammed)
        // Gone from the inbox; the other conversation stays.
        assertGone(spammed)
        assertShown(kept)
        // The spam screen, from the three-dot menu like the trash, shows only it.
        openSpamScreen()
        assertShown("اسپم")
        assertShown(spammed)
        assertGone(kept)
        // Back: the screen closes and the inbox is as it was.
        goBack()
        settle()
        assertShown(kept)
        assertGone(spammed)
    }

    @Test
    fun takingItOutOfSpamBringsItBack() {
        val spammed = people[0]
        settle()
        markSpam(spammed)
        openSpamScreen()
        assertShown(spammed)
        longPress(spammed)
        clickMenuItem("خارج‌کردن از اسپم")
        settleLong()
        drainToasts()
        // Out of the spam screen...
        assertGone(spammed)
        // ...and back in the inbox.
        goBack()
        settle()
        assertShown(spammed)
    }

    @Test
    fun selectionTakesSeveralOutOfSpamAtOnce() {
        val (first, second) = people
        settle()
        markSpam(first)
        markSpam(second)
        openSpamScreen()
        assertShown(first)
        assertShown(second)
        // Select both through the row menu, then take them out together.
        longPress(first)
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        rule.onNodeWithText(second).performClick()
        settle()
        clickOn("خارج از اسپم")
        settleLong()
        drainToasts()
        assertGone(first)
        assertGone(second)
        goBack()
        settle()
        assertShown(first)
        assertShown(second)
    }

    /** Clicks a menu or dialog item, retrying while the popup or dialog is still settling into place. */
    private fun clickEventually(text: String) {
        repeat(12) {
            try {
                clickMenuItem(text)
                return
            } catch (_: AssertionError) {
                settle()
            }
        }
        clickMenuItem(text)
    }

    @Test
    fun aSpammedConversationCanBeDeletedForGood() {
        val spammed = people[0]
        settle()
        markSpam(spammed)
        openSpamScreen()
        longPress(spammed)
        clickEventually("حذف دائمی")
        settleLong()
        // The dialog says what is about to happen.
        assertShown("حذف دائمی ۱ گفتگو؟")
        clickEventually("حذف دائمی")
        settleLong()
        drainToasts()
        awaitGone(spammed, timeoutMs = 20_000)
        // For good: not in the spam screen, and not in the trash either.
        assertShown("پیام اسپمی ندارید.")
        // Leave the spam screen: a back press or an arrow click can be lost while the deletion's
        // refresh is still settling, so keep pressing until the empty-spam text is actually gone.
        val leaveDeadline = System.currentTimeMillis() + 20_000
        while (shown("پیام اسپمی ندارید.")) {
            if (System.currentTimeMillis() > leaveDeadline) {
                fail("still on the spam screen; on screen: ${screenTexts()}")
            }
            if (shownIcon("بازگشت")) clickIcon("بازگشت") else goBack()
            settleLong()
        }
        // The icon is clicked once: on a loaded runner the fetches below can miss the open menu for a
        // while, and clicking the icon again would toggle it shut instead of opening it.
        clickIcon("گزینه‌های بیشتر")
        awaitShown("سطل بازیافت", timeoutMs = 10_000)
        clickEventually("سطل بازیافت")
        settleLong()
        assertGone(spammed)
    }
}
