package com.example.smsapp

/** A phone or card number found inside a message, ready to be called or copied. */
internal data class DetectedNumber(val kind: Kind, val raw: String) {
    enum class Kind { Phone, Card }

    /** The digits as a dialler or a bank app wants them: Latin, nothing else. */
    val digits: String
        get() = raw.asLatinDigits().filter { it.isDigit() }
}

/** A number and where it sits in the message's text. */
internal data class NumberHit(val range: IntRange, val number: DetectedNumber)

/** Four groups of four digits, optionally joined by a space or a hyphen — how card numbers are typed. */
private val CardRegex = Regex("""(?<!\d)(?:\d{4}[ -]?){3}\d{4}(?!\d)""")

/** A mobile or landline number: ۰۹۱۲…، 0912…، +98912…، or the short 912…. */
private val PhoneRegex = Regex("""(?<!\d)(?:\+98|0098|98|0)?9\d{9}(?!\d)|(?<!\d)0\d{10}(?!\d)""")

/** Latin digits for Persian and Arabic-Indic ones; every other character stays, so indices do not move. */
internal fun String.asLatinDigits(): String = buildString {
    for (character in this@asLatinDigits) {
        append(
            when (character) {
                in '۰'..'۹' -> '0' + (character - '۰')
                in '٠'..'٩' -> '0' + (character - '٠')
                else -> character
            },
        )
    }
}

/** The Luhn check: what tells a sixteen-digit run apart from a card number. */
internal fun passesLuhn(digits: String): Boolean {
    if (digits.isEmpty()) return false
    var total = 0
    for (index in digits.indices.reversed()) {
        var value = digits[index] - '0'
        if ((digits.length - 1 - index) % 2 == 1) {
            value *= 2
            if (value > 9) value -= 9
        }
        total += value
    }
    return total % 10 == 0
}

/** Every phone and card number in [body], in reading order. Persian digits count as Latin ones. */
internal fun detectNumbers(body: String): List<NumberHit> {
    val normalized = body.asLatinDigits()
    val hits = mutableListOf<NumberHit>()
    val cardRanges = mutableListOf<IntRange>()
    CardRegex.findAll(normalized).forEach { match ->
        if (passesLuhn(match.value.filter { it.isDigit() })) {
            cardRanges += match.range
            hits += NumberHit(match.range, DetectedNumber(DetectedNumber.Kind.Card, body.substring(match.range)))
        }
    }
    PhoneRegex.findAll(normalized).forEach { match ->
        if (cardRanges.none { it.intersects(match.range) }) {
            hits += NumberHit(match.range, DetectedNumber(DetectedNumber.Kind.Phone, body.substring(match.range)))
        }
    }
    return hits.sortedBy { it.range.first }
}

/** What a number's annotation in the text carries: its kind and the digits as written. */
internal fun DetectedNumber.toAnnotation(): String = "${kind.name}:$raw"

internal fun numberFromAnnotation(payload: String): DetectedNumber? {
    val kind = DetectedNumber.Kind.values().firstOrNull { it.name == payload.substringBefore(':') } ?: return null
    return DetectedNumber(kind, payload.substringAfter(':'))
}

private fun IntRange.intersects(other: IntRange) = first <= other.last && other.first <= last
