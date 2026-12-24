package com.example.smsapp

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.AndroidJUnit4
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The settings screen opens with a plain back arrow — the word «بازگشت» no longer
 * sits in the top bar — and the arrow leaves the screen the way the text did.
 */
@RunWith(AndroidJUnit4::class)
class SettingsChromeTest : AppTest() {

    @Test
    fun theSettingsTopBarShowsAnArrowInsteadOfTheBackWord() {
        rule.onNodeWithContentDescription("گزینه‌های بیشتر").performClick()
        rule.waitForIdle()
        clickOn("تنظیمات")
        rule.waitForIdle()

        rule.onNodeWithText("بازگشت").assertDoesNotExist()
        rule.onNodeWithContentDescription("بازگشت").assertExists()

        // The arrow goes back to the inbox, and the settings title is gone with it.
        rule.onNodeWithContentDescription("بازگشت").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("تنظیمات").assertDoesNotExist()
        rule.onNodeWithContentDescription("گزینه‌های بیشتر").assertExists()
    }
}
