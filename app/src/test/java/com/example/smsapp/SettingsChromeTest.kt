package com.example.smsapp

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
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
        rule.onNodeWithText("پیام‌ها").assertExists()
    }
}
