package com.example.smsapp

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The settings screen opens with a plain back arrow — the word «بازگشت» no longer
 * sits in the top bar — and the arrow leaves the screen the way the text did.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsChromeTest : AppTest() {

    @Test
    fun theSettingsTopBarShowsAnArrowInsteadOfTheBackWord() {
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")

        rule.onNodeWithText("بازگشت").assertDoesNotExist()
        rule.onNodeWithContentDescription("بازگشت").assertExists()

        // The arrow goes back to the inbox, and the settings title is gone with it.
        clickIcon("بازگشت")
        rule.onNodeWithText("تنظیمات").assertDoesNotExist()
        rule.onNodeWithText("پیامک").assertExists()
    }

    @Test
    fun theIconSizeIsChosenInSettingsAndRemembered() {
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")

        // The size row sits with the categories, showing the size the tabs wear now.
        rule.onNodeWithText("اندازهٔ آیکن‌ها").assertExists()
        // The icon, spacing and date sizes all start at their middle step.
        assertEquals(3, rule.onAllNodesWithText("متوسط").fetchSemanticsNodes().size)
        rule.onNodeWithText("اندازهٔ آیکن‌ها").performScrollTo().performClick()
        settle()
        clickOn("بزرگ (34)")
        assertEquals(34, TabIconSize.size.value)
        rule.onNodeWithText("بزرگ").assertExists()

        // Chosen here, remembered at the next launch.
        TabIconSize.size.value = TabIconSize.Default
        TabIconSize.load(rule.activity)
        assertEquals(34, TabIconSize.size.value)
    }

    @Test
    fun hidingGroupMessagesLivesInTheSettingsToo() {
        settleLong()
        createGroup("یک")
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")

        // The same switch the main tab's menu carries, here among the categories.
        rule.onNodeWithContentDescription("عدم نمایش پیام‌های گروه‌ها در اینباکس").performScrollTo().performClick()
        settle()
        assertTrue(ConversationGroupsRepository.load(rule.activity).isMainWithoutGroups)

        // And the main tab answers to its new name.
        clickIcon("بازگشت")
        settleLong()
        awaitIconShown("اصلی")
    }

    @Test
    fun messageSpacingAndDateSizeAreChosenInSettingsAndRemembered() {
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")

        rule.onNodeWithText("فاصلهٔ بین پیام‌ها").performScrollTo().performClick()
        settle()
        clickOn("زیاد (32)")
        assertEquals(32f, MessageListSettings.spacing.value, 0.01f)
        rule.onNodeWithText("زیاد").assertExists()

        rule.onNodeWithText("اندازهٔ تاریخ پیام").performScrollTo().performClick()
        settle()
        clickOn("بزرگ (14)")
        assertEquals(14, MessageListSettings.dateSize.value)
        rule.onNodeWithText("بزرگ").assertExists()

        // Chosen here, remembered at the next launch.
        MessageListSettings.spacing.value = MessageListSettings.DefaultSpacing
        MessageListSettings.dateSize.value = MessageListSettings.DefaultDateSize
        MessageListSettings.load(rule.activity)
        assertEquals(32f, MessageListSettings.spacing.value, 0.01f)
        assertEquals(14, MessageListSettings.dateSize.value)
    }
}
