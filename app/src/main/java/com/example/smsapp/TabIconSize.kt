package com.example.smsapp

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp

/**
 * The size of the pictures the tabs wear, chosen in the settings: four steps from small to very
 * large, remembered across launches. The bar, the settings list and the assigning dialog all wear
 * the same size, so changing it here changes every category picture at once.
 */
internal object TabIconSize {
    /** The steps on offer, in digits: the size it wears and what the settings call it. */
    val options: List<Pair<Int, String>> = listOf(
        18 to "کوچک",
        26 to "متوسط",
        34 to "بزرگ",
        42 to "خیلی بزرگ",
    )

    const val Default = 26

    val size = mutableStateOf(Default)

    /** The chosen size as a measurement, for a modifier's size. */
    val dp get() = size.value.dp

    fun load(context: Context) {
        val saved = preferences(context).getInt(KEY, Default)
        size.value = if (options.any { it.first == saved }) saved else Default
    }

    fun save(context: Context, value: Int) {
        size.value = value
        preferences(context).edit().putInt(KEY, value).apply()
    }

    fun labelOf(value: Int): String = options.firstOrNull { it.first == value }?.second ?: options.first { it.first == Default }.second

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private const val PREFERENCES_NAME = "tab_icons"
    private const val KEY = "size_dp"
}
