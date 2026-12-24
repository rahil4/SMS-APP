package com.example.smsapp

/** A phone, card or IBAN number found inside a message, ready to be called or copied. */
internal data class DetectedNumber(val kind: Kind, val raw: String) {
    enum class Kind { Phone, Card, Iban }

    /** The digits as a dialler or a bank app wants them: Latin, nothing else. */
    val digits: String
        get() = raw.asLatinDigits().filter { it.isDigit() }

    /** What gets pasted: one unbroken Latin run — an IBAN keeps its IR letters, the rest lose their spaces. */
    val pasteText: String
        get() = when (kind) {
            Kind.Iban -> raw.asLatinDigits().filter { it.isLetterOrDigit() }.uppercase()
            else -> digits
        }
}

/** A number and where it sits in the message's text. */
internal data class NumberHit(val range: IntRange, val number: DetectedNumber)

/** Four groups of four digits, optionally joined by a space or a hyphen — how card numbers are typed. */
private val CardRegex = Regex("""(?<!\d)(?:\d{4}[ -]?){3}\d{4}(?!\d)""")

/** A mobile or landline number: ۰۹۱۲…، 0912…، +98912…، or the short 912…. */
private val PhoneRegex = Regex("""(?<!\d)(?:\+98|0098|98|0)?9\d{9}(?!\d)|(?<!\d)0\d{10}(?!\d)""")

/** An IBAN — the Iranian شبا — is IR, two check digits and twenty-four more, written whole or in groups of four. */
private val IbanRegex = Regex("""(?<![A-Za-z0-9])IR\d{2}(?:[ -]?\d{4}){5}[ -]?\d{2}(?![A-Za-z0-9])""")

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

/** The IBAN check (ISO 13616): move the first four characters to the end, read the result as one big number, and it must leave 1 by 97. */
internal fun passesIbanCheck(iban: String): Boolean {
    if (iban.length < 5) return false
    val rearranged = iban.substring(4) + iban.take(4)
    var remainder = 0
    for (character in rearranged) {
        val value = when (character) {
            in '0'..'9' -> character - '0'
            in 'A'..'Z' -> character - 'A' + 10
            else -> return false
        }
        // A letter stands for two digits (A is 10), a digit for one; they go in one at a time.
        if (value > 9) {
            remainder = (remainder * 10 + value / 10) % 97
            remainder = (remainder * 10 + value % 10) % 97
        } else {
            remainder = (remainder * 10 + value) % 97
        }
    }
    return remainder == 1
}

/** Every phone, card and IBAN number in [body], in reading order. Persian digits count as Latin ones. */
internal fun detectNumbers(body: String): List<NumberHit> {
    val normalized = body.asLatinDigits()
    val hits = mutableListOf<NumberHit>()
    // An IBAN claims its whole run first: its digits hide card- and phone-shaped numbers inside.
    val claimed = mutableListOf<IntRange>()
    IbanRegex.findAll(normalized).forEach { match ->
        if (passesIbanCheck(match.value.filter { it.isLetterOrDigit() })) {
            claimed += match.range
            hits += NumberHit(match.range, DetectedNumber(DetectedNumber.Kind.Iban, body.substring(match.range)))
        }
    }
    CardRegex.findAll(normalized).forEach { match ->
        if (claimed.none { it.intersects(match.range) } && passesLuhn(match.value.filter { it.isDigit() })) {
            claimed += match.range
            hits += NumberHit(match.range, DetectedNumber(DetectedNumber.Kind.Card, body.substring(match.range)))
        }
    }
    PhoneRegex.findAll(normalized).forEach { match ->
        if (claimed.none { it.intersects(match.range) }) {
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
