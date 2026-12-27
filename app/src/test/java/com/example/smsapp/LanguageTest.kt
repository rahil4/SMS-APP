package com.example.smsapp

import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The app's language: Persian by default, English when chosen in the settings. Every word follows the
 * choice at once, the pages flip direction with it, and the choice is remembered across launches.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LanguageTest : AppTest() {

    init {
        seedAll(listOf("0912000001"))
    }

    private fun openSettings() {
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")
    }

    @Test
    fun choosingEnglishTranslatesTheSettingsAndIsRemembered() {
        settle()
        openSettings()
        assertShown("زبان")
        assertShown("فارسی")
        clickOn("زبان")
        settleLong()
        clickOn("English")
        settleLong()
        // The settings speak English now, and the choice is kept.
        assertShown("Settings")
        assertShown("Language")
        assertShown("English")
        assertGone("تنظیمات")
        if (LanguageSettings.code != LanguageSettings.English) {
            failLanguage("the stored language is ${LanguageSettings.code}, not English")
        }
        // Across a fresh activity the words stay English, and the tab bar runs left-to-right.
        // (The settings screen is still open after a fresh activity, so leave it first.)
        recreate()
        settleLong()
        clickIcon("Back")
        settleLong()
        rule.onNodeWithContentDescription("All").assertExists()
        val allLeft = rule.onNodeWithContentDescription("All").fetchSemanticsNode().boundsInRoot.left
        rule.onNodeWithContentDescription("Archive").assertExists()
        val archiveLeft = rule.onNodeWithContentDescription("Archive").fetchSemanticsNode().boundsInRoot.left
        if (allLeft > archiveLeft) {
            failLanguage("in English the main tab should stand left of the archive (All at $allLeft, archive at $archiveLeft)")
        }
        // Back to Persian from the English settings.
        clickIcon("More options")
        clickOn("Settings")
        settleLong()
        clickOn("Language")
        settleLong()
        clickOn("فارسی")
        settleLong()
        assertShown("تنظیمات")
        if (LanguageSettings.code != LanguageSettings.Persian) {
            failLanguage("the stored language is ${LanguageSettings.code}, not Persian")
        }
    }

    private fun failLanguage(message: String) {
        throw AssertionError("$message; on screen: ${screenTexts()}")
    }
}
