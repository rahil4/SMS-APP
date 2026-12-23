package com.example.smsapp

import java.util.concurrent.ConcurrentHashMap

/** Country codes have one digit (1 and 7), two digits (these) or three digits (all others). None of them begins like another one. */
private val twoDigitCountryCodes = listOf(20, 27, 30..34, 36, 39..41, 43..49, 51..58, 60..66, 81, 82, 84, 86, 90..95, 98)
    .flatMapTo(mutableSetOf()) { if (it is IntRange) it.map(Int::toString) else listOf(it.toString()) }

/** Numbers of companies in Iran, such as 3000505 and 700717, with the country code. The "+" can be missing in these as well. */
private val iranianCompany = Regex("""(?:\+|00)?98([1-9]000\d*|700\d{3})""")

/** Android takes two numbers for the same one only if at least this many digits at their ends are equal. */
internal const val COMPARED_DIGITS = 7

/** The list needs the key of every message on the phone, and most of them come from the same numbers. */
private val knownKeys = ConcurrentHashMap<String, String>()

/**
 * Names the conversation of an address: the same text for every way to write a number, with or without its country code.
 * Android has no such name. A sent message is stored under the number from the contacts, for example 0912 345 6789, and the
 * answer under the number from the network, +989123456789. Both give 09123456789 here.
 *
 * Short numbers and senders with a name, such as "MCI", are their own key, and so is every key.
 */
internal fun conversationKey(address: String): String = knownKeys.getOrPut(address) { findKey(address) }

private fun findKey(address: String): String {
    val number = normalizePhoneNumber(address) ?: return address.trim()
    iranianCompany.matchEntire(number)?.let { return findKey(it.groupValues[1]) }
    val digits = number.removePrefix("+")
    val national = when {
        digits.startsWith("00") -> withoutCountryCode(digits.trimStart('0'))
        digits.startsWith("0") -> digits
        number.startsWith("+") -> withoutCountryCode(digits)
        // Some networks leave out the "+". Numbers of companies, such as 30001234567, and of some countries are as long without
        // a code, and taking one off could make two of them the same. In those, a zero or fewer than ten digits follow the "code".
        else -> withoutCountryCode(digits).takeIf { it.length >= 10 && !it.startsWith("0") } ?: digits
    }.trimStart('0')
    return if (national.length >= COMPARED_DIGITS) "0$national" else number
}

private fun withoutCountryCode(digits: String): String = digits.drop(
    when {
        digits.startsWith("1") || digits.startsWith("7") -> 1
        digits.take(2) in twoDigitCountryCodes -> 2
        else -> 3
    },
)
