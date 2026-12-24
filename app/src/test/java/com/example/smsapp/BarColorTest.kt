package com.example.smsapp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

/** Light colours of the group bar get dark text, the dark ones stay with white. */
class BarColorTest {
    private val darkText = Color(0xFF14181C)

    @Test
    fun theDarkColoursKeepWhiteText() {
        listOf(
            0xFF1976D2, // آبی
            0xFF1A237E, // سرمه‌ای
            0xFF0D47A1, // لاجوردی
            0xFF01579B, // نفتی
            0xFF00695C, // یشمی
            0xFF1B5E20, // جنگلی
            0xFF33691E, // زیتونی
            0xFF5D4037, // خرمایی
            0xFF880E4F, // زرشکی
            0xFFB71C1C, // عنابی
            0xFF455A64, // دودی
            0xFF263238, // ذغالی
            0xFF1F493A, // سبز کاجی
        ).forEach { argb -> assertEquals("0x" + argb.toString(16), Color.White, barContentColor(Color(argb))) }
    }

    @Test
    fun theLightColoursGetDarkText() {
        listOf(
            0xFFEA8538, // هویجی
            0xFFF7BD2F, // کهربایی
            0xFFF2EAD2, // کرمی
            0xFF8EC29B, // نعنایی
            0xFF4BA8A4, // دریایی
        ).forEach { argb -> assertEquals("0x" + argb.toString(16), darkText, barContentColor(Color(argb))) }
    }
}
