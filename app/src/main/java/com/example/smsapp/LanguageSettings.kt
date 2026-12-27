package com.example.smsapp

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * The language of the app's words and the direction of its pages, chosen in the settings: Persian
 * (the default, right-to-left) or English (left-to-right). The choice is remembered on this device;
 * changing it here re-reads every string resource and flips the layout direction at once.
 */
internal object LanguageSettings {
    const val Persian = "fa"
    const val English = "en"

    /** The choices on offer, in the settings dialog. */
    val options = listOf(Persian, English)

    /** Snapshot state, so one change reaches every word and direction on screen at once. */
    var code by mutableStateOf(Persian)
        private set

    val isEnglish: Boolean
        get() = code == English

    /** Back to the stored choice; runs at every app start, before a screen reads it. */
    fun load(context: Context) {
        val stored = preferences(context).getString(KEY, null)
        code = stored?.takeIf { it in options } ?: Persian
    }

    fun set(context: Context, value: String) {
        if (value !in options) return
        // Written through at once: the next start reads this back before its first frame, and a queued write could still be in flight.
        preferences(context).edit().putString(KEY, value).commit()
        code = value
    }

    /** A context whose strings and configuration follow the stored language, for code off composition. */
    fun localizedContext(context: Context): Context {
        val stored = preferences(context).getString(KEY, null)
        val language = stored?.takeIf { it in options } ?: code
        return localizedContext(context, language)
    }

    fun localizedContext(context: Context, language: String): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language))
        return context.createConfigurationContext(config)
    }

    /** A string in the stored language, for receivers and other code that never composes. */
    fun localizedString(context: Context, @StringRes resource: Int, vararg args: Any): String =
        localizedContext(context).getString(resource, *args)

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private const val PREFERENCES_NAME = "language_prefs"
    private const val KEY = "code"
}

/** The activity behind a context chain (configuration wrappers included), if there is one. */
internal fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
