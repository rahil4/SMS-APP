package com.example.smsapp

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** The Jalali conversion behind the dates, with known dates as witnesses. */
class JalaliConversionTest {
    @Test
    fun knownGregorianDatesLandOnTheRightJalaliDay() {
        assertEquals(JalaliDate(1395, 1, 23), gregorianToJalali(2016, 4, 11))
        assertEquals(JalaliDate(1403, 1, 1), gregorianToJalali(2024, 3, 20))
        assertEquals(JalaliDate(1402, 1, 1), gregorianToJalali(2023, 3, 21))
    }

    @Test
    fun jalaliDatesFindTheirWayBack() {
        assertEquals(Triple(2016, 4, 11), jalaliToGregorian(JalaliDate(1395, 1, 23)))
        assertEquals(Triple(2024, 3, 20), jalaliToGregorian(JalaliDate(1403, 1, 1)))
    }

    @Test
    fun aYearOfDatesSurvivesTheRoundTrip() {
        val day = Calendar.getInstance().apply { set(2024, 0, 1) }
        repeat(400) {
            val gy = day.get(Calendar.YEAR)
            val gm = day.get(Calendar.MONTH) + 1
            val gd = day.get(Calendar.DAY_OF_MONTH)
            val back = jalaliToGregorian(gregorianToJalali(gy, gm, gd))
            if (back != Triple(gy, gm, gd)) fail("$gy-$gm-$gd became $back")
            day.add(Calendar.DAY_OF_YEAR, 1)
        }
    }
}

/** The calendar in the settings: Jalali by default, both choices on the dates, and the choice kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DateCalendarTest : AppTest() {
    // Every seeded conversation sits on a fixed day in 2024, so a row shows a date rather than a time.
    private val seededDate = 1_730_000_060_000L
    private val people = addresses(1).also { seedAll(it) }

    @Test
    fun theSettingsOfferTheCalendarWithJalaliAsDefault() {
        settle()
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")
        assertShown("نمایش تاریخ")
        assertShown("تقویم")
        assertShown("شمسی")
        // Exactly the two calendars, offered in one dialog.
        rule.onNodeWithText("تقویم", substring = true).performClick()
        settle()
        listOf("شمسی", "میلادی").forEach { label ->
            if (rule.onAllNodes(hasAnyAncestor(isDialog()) and hasText(label)).fetchSemanticsNodes().isEmpty()) {
                fail("«$label» missing from the calendar dialog; on screen: ${screenTexts()}")
            }
        }
        goBack()
    }

    @Test
    fun datesFollowTheChosenCalendarAndTheChoiceStays() {
        settle()
        // Jalali by default: the seeded day as a Persian date.
        assertShown(formatJalaliDate(seededDate))
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")
        rule.onNodeWithText("تقویم", substring = true).performClick()
        settle()
        chooseGroupInDialog("میلادی")
        assertShown("میلادی")
        // Still the Gregorian choice after a fresh activity …
        recreate()
        assertShown("میلادی")
        goBack()
        // … and the rows follow it.
        assertShown(DateFormat.getDateInstance(DateFormat.SHORT).format(Date(seededDate)))
    }

    @Test
    fun theThreadHeaderFollowsTheCalendarToo() {
        settle()
        clickOn(people[0])
        val expected = "${formatJalaliWeekday(seededDate)}، ${formatJalaliDate(seededDate)}"
        if (rule.onAllNodesWithText(expected, substring = true).fetchSemanticsNodes().isEmpty()) {
            fail("«$expected» not in the thread header; on screen: ${screenTexts()}")
        }
        goBack()
    }
}
