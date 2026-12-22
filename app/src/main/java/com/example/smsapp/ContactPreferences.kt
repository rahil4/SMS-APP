package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

internal data class ContactColor(val name: String, val color: Color)

/** Colour and notification choices for each contact, stored on this device only. */
internal object ContactPreferences {
    private const val PREFERENCES_NAME = "contact_preferences"
    private const val MUTED_CONTACTS_KEY = "muted_contacts"
    private const val COLOR_KEY_PREFIX = "color_"

    /** White message text is drawn on these, so each shade keeps at least 4.5:1 contrast with white. */
    val palette = listOf(
        ContactColor("آبی", Color(0xFF1976D2)),
        ContactColor("نیلی", Color(0xFF3F51B5)),
        ContactColor("بنفش", Color(0xFF673AB7)),
        ContactColor("ارغوانی", Color(0xFF8E24AA)),
        ContactColor("صورتی", Color(0xFFD81B60)),
        ContactColor("قرمز", Color(0xFFD32F2F)),
        ContactColor("نارنجی", Color(0xFFBF360C)),
        ContactColor("قهوه‌ای", Color(0xFF795548)),
        ContactColor("سبز", Color(0xFF2E7D32)),
        ContactColor("سبزآبی", Color(0xFF00796B)),
        ContactColor("فیروزه‌ای", Color(0xFF00838F)),
        ContactColor("خاکستری", Color(0xFF546E7A)),
    )

    /** The chosen colour, or a stable one derived from the number until the user picks. */
    fun color(context: Context, address: String): Color {
        val key = contactKey(address)
        val chosen = preferences(context).getInt(COLOR_KEY_PREFIX + key, 0)
        return if (chosen != 0) Color(chosen) else palette[Math.floorMod(key.hashCode(), palette.size)].color
    }

    fun setColor(context: Context, address: String, color: Color) {
        preferences(context).edit().putInt(COLOR_KEY_PREFIX + contactKey(address), color.toArgb()).apply()
    }

    fun isMuted(context: Context, address: String): Boolean = contactKey(address) in mutedContacts(context)

    fun setMuted(context: Context, address: String, muted: Boolean) {
        val key = contactKey(address)
        val contacts = if (muted) mutedContacts(context) + key else mutedContacts(context) - key
        preferences(context).edit().putStringSet(MUTED_CONTACTS_KEY, contacts).apply()
    }

    private fun mutedContacts(context: Context): Set<String> =
        preferences(context).getStringSet(MUTED_CONTACTS_KEY, emptySet()).orEmpty().toSet()

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    /** One person can appear as 0912… and +98912…; the last ten digits are the same in both. */
    private fun contactKey(address: String): String =
        normalizePhoneNumber(address)?.filter(Char::isDigit)?.takeLast(10)
            ?: address.trim().lowercase(Locale.ROOT)
}
