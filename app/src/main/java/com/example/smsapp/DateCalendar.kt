package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The calendar that dates are shown in; chosen in the settings, Jalali by default. */
internal enum class DateCalendar(val label: String) {
    Jalali("شمسی"),
    Gregorian("میلادی"),
}

/** The chosen calendar, stored on this device only. */
internal object DateCalendarStore {
    private const val PREFERENCES_NAME = "display_preferences"
    private const val KEY = "date_calendar"

    /** Snapshot state, so one change reaches every date on screen at once. */
    var calendar = mutableStateOf(DateCalendar.Jalali)
        private set

    /** Back to the stored choice; runs at every app start, before a screen reads it. */
    fun load(context: Context) {
        val stored = preferences(context).getString(KEY, null)
        calendar.value = DateCalendar.values().firstOrNull { it.name == stored } ?: DateCalendar.Jalali
    }

    fun set(context: Context, value: DateCalendar) {
        preferences(context).edit().putString(KEY, value.name).apply()
        calendar.value = value
    }

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}

/** A date in the Jalali calendar:1405،10،1 for the first of Dey 1405. */
internal data class JalaliDate(val year: Int, val month: Int, val day: Int)

private val JalaliMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)

private val JalaliMonthsEn = listOf(
    "Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
    "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand",
)

private val PersianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

/** Latin digits as Persian ones; every other character stays as it is. */
internal fun String.asPersianDigits(): String = buildString {
    for (character in this@asPersianDigits) {
        append(if (character in '0'..'9') PersianDigits[character - '0'] else character)
    }
}

/** The date of [timestamp] in the Jalali calendar, as «۳ دی ۱۴۰۵». */
internal fun formatJalaliDate(timestamp: Long): String {
    val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
    val date = gregorianToJalali(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH),
    )
    val text = "${date.day} ${(if (LanguageSettings.isEnglish) JalaliMonthsEn else JalaliMonths)[date.month - 1]} ${date.year}"
    return if (LanguageSettings.isEnglish) text else text.asPersianDigits()
}

/** The hour and minute of [timestamp], as «۱۴:۳۰». */
internal fun formatJalaliTime(timestamp: Long): String {
    val text = SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
    return if (LanguageSettings.isEnglish) text else text.asPersianDigits()
}

/** The weekday of [timestamp] in Persian, شنبه through جمعه. */
internal fun formatJalaliWeekday(timestamp: Long): String {
    val weekday = Calendar.getInstance().apply { timeInMillis = timestamp }.get(Calendar.DAY_OF_WEEK)
    if (LanguageSettings.isEnglish) {
        return when (weekday) {
            Calendar.SATURDAY -> "Saturday"
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            else -> "Friday"
        }
    }
    return when (weekday) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنجشنبه"
        else -> "جمعه"
    }
}

// The conversions follow the Borkowski algorithm as in jalaali-js (MIT): a Gregorian date becomes a Julian day number,
// the number finds the Jalali year's Farvardin 1, and the distance from it lands on the day.

private val Breaks = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
    1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
)

internal fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate =
    julianToJalali(gregorianToJulian(gy, gm, gd))

internal fun jalaliToGregorian(date: JalaliDate): Triple<Int, Int, Int> {
    val (_, gy, march) = jalCal(date.year)
    val jdn = gregorianToJulian(gy, 3, march) +
        (date.month - 1) * 31 - div(date.month, 7) * (date.month - 7) + date.day - 1
    return julianToGregorian(jdn)
}

/** Farvardin 1 of a Jalali year: how far into the leap cycle it sits, its Gregorian year, and the March day it starts on. */
private fun jalCal(jy: Int): Triple<Int, Int, Int> {
    val gy = jy + 621
    var leapJ = -14
    var jp = Breaks[0]
    var jump = 0
    for (index in 1 until Breaks.size) {
        val nextBreak = Breaks[index]
        jump = nextBreak - jp
        if (jy < nextBreak) break
        leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
        jp = nextBreak
    }
    val n = jy - jp
    leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
    if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1
    val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
    val march = 20 + leapJ - leapG
    var adjusted = n
    if (jump - n < 6) adjusted = n - jump + div(jump + 4, 33) * 33
    var leap = mod(mod(adjusted + 1, 33) - 1, 4)
    if (leap == -1) leap = 4
    return Triple(leap, gy, march)
}

private fun gregorianToJulian(gy: Int, gm: Int, gd: Int): Int {
    var days = div((gy + div(gm - 8, 6) + 100100) * 1461, 4) + div(153 * mod(gm + 9, 12) + 2, 5) + gd - 34840408
    days = days - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752
    return days
}

private fun julianToGregorian(jdn: Int): Triple<Int, Int, Int> {
    var j = 4 * jdn + 139361631
    j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
    val i = div(mod(j, 1461), 4) * 5 + 308
    val gd = div(mod(i, 153), 5) + 1
    val gm = mod(div(i, 153), 12) + 1
    val gy = div(j, 1461) - 100100 + div(8 - gm, 6)
    return Triple(gy, gm, gd)
}

private fun julianToJalali(jdn: Int): JalaliDate {
    val gy = julianToGregorian(jdn).first
    var jy = minOf(gy - 621, Breaks[Breaks.size - 1] - 1)
    val (leap, jalaliGy, march) = jalCal(jy)
    var days = jdn - gregorianToJulian(jalaliGy, 3, march)
    if (days >= 0) {
        if (days <= 185) return JalaliDate(jy, 1 + div(days, 31), mod(days, 31) + 1)
        days -= 186
    } else {
        jy -= 1
        days += 179
        if (leap == 1) days += 1
    }
    return JalaliDate(jy, 7 + div(days, 30), mod(days, 30) + 1)
}

/** Truncating division, and a remainder that is never negative — the shapes the algorithm wants. */
private fun div(a: Int, b: Int): Int = a / b

private fun mod(a: Int, b: Int): Int = a - (a / b) * b
