package com.example.smsapp

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/**
 * How the message list breathes and how big its dates are, both chosen in the settings and
 * remembered: the space above and below each conversation row, and the size of the time or date
 * at its far edge. The defaults are the sizes the list always had, so nothing moves until the
 * reader asks for it.
 */
internal object MessageListSettings {
    /** The steps on offer for the space between rows, in digits of dp: the gap and what the settings call it. */
    val spacingOptions: List<Pair<Float, String>> = listOf(
        12f to "کم",
        22.5f to "متوسط",
        32f to "زیاد",
    )

    /** The steps on offer for the size of a row's date, in digits of sp. */
    val dateSizeOptions: List<Pair<Int, String>> = listOf(
        10 to "کوچک",
        12 to "متوسط",
        14 to "بزرگ",
        16 to "خیلی بزرگ",
    )

    const val DefaultSpacing = 22.5f
    const val DefaultDateSize = 12

    /** The space above and below a conversation row, in dp. */
    val spacing = mutableStateOf(DefaultSpacing)

    /** The size of a row's date, in sp. */
    val dateSize = mutableStateOf(DefaultDateSize)

    fun load(context: Context) {
        val preferences = preferences(context)
        val savedSpacing = preferences.getFloat(SPACING_KEY, DefaultSpacing)
        spacing.value = if (spacingOptions.any { it.first == savedSpacing }) savedSpacing else DefaultSpacing
        val savedDateSize = preferences.getInt(DATE_SIZE_KEY, DefaultDateSize)
        dateSize.value = if (dateSizeOptions.any { it.first == savedDateSize }) savedDateSize else DefaultDateSize
    }

    fun saveSpacing(context: Context, value: Float) {
        spacing.value = value
        preferences(context).edit().putFloat(SPACING_KEY, value).apply()
    }

    fun saveDateSize(context: Context, value: Int) {
        dateSize.value = value
        preferences(context).edit().putInt(DATE_SIZE_KEY, value).apply()
    }

    fun spacingLabelOf(value: Float): String =
        spacingOptions.firstOrNull { it.first == value }?.second ?: spacingOptions.first { it.first == DefaultSpacing }.second

    fun dateSizeLabelOf(value: Int): String =
        dateSizeOptions.firstOrNull { it.first == value }?.second ?: dateSizeOptions.first { it.first == DefaultDateSize }.second

    /** How a spacing step is written, whole numbers without their fraction. */
    fun spacingText(value: Float): String = if (value % 1f == 0f) value.toInt().toString() else value.toString()

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private const val PREFERENCES_NAME = "message_list"
    private const val SPACING_KEY = "spacing_dp"
    private const val DATE_SIZE_KEY = "date_size_sp"
}
