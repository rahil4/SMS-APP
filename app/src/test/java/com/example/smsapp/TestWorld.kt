package com.example.smsapp

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowContentResolver
import org.robolectric.shadows.ShadowTelephony
import java.io.File

/**
 * The SMS rows the fake provider answers with, and the state every test starts from: clean preferences, granted permissions, the app
 * as the default SMS app, and no conversations.
 */
class TestWorld {
    val context: Context = ApplicationProvider.getApplicationContext()
    val rows = mutableListOf<MutableMap<String, Any?>>()
    private var nextId = 1L
    private var nextDate = 1_730_000_000_000L

    init {
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        prefsDir.listFiles()?.forEach { file ->
            val name = file.name.removeSuffix(".xml")
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        rows.clear()
        // The language is held in a process-wide store as well as in these preferences: a test that
        // switches it must not leave every later test reading English words.
        LanguageSettings.set(context, LanguageSettings.Persian)
        clearContactPhotoCache()
        ShadowContentResolver.registerProviderInternal("sms", FakeSmsProvider(rows))
        shadowOf(context as Application).grantPermissions(
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        ShadowTelephony.ShadowSms.setDefaultSmsPackage(context.packageName)
        // The app schedules the trash cleanup as soon as it starts, and the usual initializer does not run here.
        try {
            WorkManager.initialize(context, Configuration.Builder().build())
        } catch (_: IllegalStateException) {
            // Already initialized.
        }
    }

    fun newRule(): AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity> =
        createAndroidComposeRule<MainActivity>()

    /** Puts one message on the phone. Unread counts only for messages that came in. */
    fun seed(address: String, body: String = "پیام آزمایشی", unread: Boolean = false, incoming: Boolean = true): Long {
        val id = nextId++
        nextDate += 60_000L
        rows += mutableMapOf(
            "_id" to id,
            "address" to address,
            "body" to body,
            "date" to nextDate,
            "type" to if (incoming) 1 else 2,
            "read" to if (unread) 0 else 1,
            "seen" to if (unread) 0 else 1,
            "thread_id" to id,
        )
        return id
    }
}

/** A provider for `content://sms` that keeps [rows] and understands the selections the app builds. */
private class FakeSmsProvider(private val rows: MutableList<MutableMap<String, Any?>>) : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val columns = projection ?: arrayOf("_id")
        val filter = selection?.let { Sql.compile(it) }
        val args = selectionArgs?.toList() ?: emptyList()
        val matching = rows.filter { filter == null || Sql.eval(filter, it, args) }
        val ordered = sortRows(matching, sortOrder)
        val cursor = MatrixCursor(columns)
        ordered.forEach { row -> cursor.addRow(Array<Any?>(columns.size) { i -> row[columns[i]] }) }
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val row = mutableMapOf<String, Any?>()
        values?.keySet()?.forEach { key -> row[key] = values.get(key) }
        if ("_id" !in row) row["_id"] = nextRowId()
        rows += row
        return uri.buildUpon().appendPath(row["_id"].toString()).build()
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
        val filter = selection?.let { Sql.compile(it) } ?: return 0
        val args = selectionArgs?.toList() ?: emptyList()
        var count = 0
        rows.forEach { row ->
            if (Sql.eval(filter, row, args)) {
                values?.keySet()?.forEach { key -> row[key] = values.get(key) }
                count++
            }
        }
        return count
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val filter = selection?.let { Sql.compile(it) } ?: return 0
        val args = selectionArgs?.toList() ?: emptyList()
        val before = rows.size
        rows.removeAll { Sql.eval(filter, it, args) }
        return before - rows.size
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/sms"

    private fun nextRowId(): Long = (rows.mapNotNull { it["_id"] as? Long }.maxOrNull() ?: 0L) + 1

    private fun sortRows(list: List<MutableMap<String, Any?>>, sortOrder: String?): List<MutableMap<String, Any?>> {
        if (sortOrder.isNullOrBlank()) return list
        val keys = sortOrder.split(",").map { part ->
            val bits = part.trim().split(Regex("\\s+"))
            bits[0] to (bits.getOrNull(1)?.equals("DESC", ignoreCase = true) == true)
        }
        // Chain the steps backwards, so the first sort key in [sortOrder] stays the strongest.
        var comparator: Comparator<MutableMap<String, Any?>> = Comparator { _, _ -> 0 }
        keys.reversed().forEach { (column, descending) ->
            val current = comparator
            comparator = Comparator { a, b ->
                val byKey = if (descending) -compareCells(a[column], b[column]) else compareCells(a[column], b[column])
                if (byKey != 0) byKey else current.compare(a, b)
            }
        }
        return list.sortedWith(comparator)
    }

    private fun compareCells(left: Any?, right: Any?): Int {
        val leftNumber = left.asLong()
        val rightNumber = right.asLong()
        return if (leftNumber != null && rightNumber != null) leftNumber.compareTo(rightNumber)
        else (left?.toString() ?: "").compareTo(right?.toString() ?: "")
    }

    private fun Any?.asLong(): Long? = when (this) {
        is Long -> this
        is Int -> this.toLong()
        is String -> this.toLongOrNull()
        else -> null
    }
}

/** The little SQL engine for the selections the app builds: comparisons, `IN`, `AND`, `OR`, `NOT`, parentheses and `?` arguments. */
private object Sql {
    sealed interface Expr {
        data class Cmp(val column: String, val op: String, val right: Operand) : Expr
        data class In(val column: String, val items: List<Operand>) : Expr
        data class And(val parts: List<Expr>) : Expr
        data class Or(val parts: List<Expr>) : Expr
        data class Not(val part: Expr) : Expr
        data class Lit(val value: Operand) : Expr
    }

    sealed interface Operand {
        data class Column(val name: String) : Operand
        data class Argument(val index: Int) : Operand
        data class Number(val value: Long) : Operand
        data class Text(val value: String) : Operand
    }

    private sealed interface Token {
        data class Word(val text: String) : Token
        data class Num(val value: Long) : Token
        data class Str(val value: String) : Token
        data class Sym(val text: String) : Token
    }

    fun compile(selection: String): Expr = Parser(tokenize(selection), selection).parse()

    fun eval(expr: Expr, row: Map<String, Any?>, arguments: List<String>): Boolean = when (expr) {
        is Expr.Cmp -> compare(resolve(expr.column, row, arguments), resolve(expr.right, row, arguments), expr.op)
        is Expr.In -> {
            val left = resolve(expr.column, row, arguments)
            expr.items.any { same(left, resolve(it, row, arguments)) }
        }
        is Expr.And -> expr.parts.all { eval(it, row, arguments) }
        is Expr.Or -> expr.parts.any { eval(it, row, arguments) }
        is Expr.Not -> !eval(expr.part, row, arguments)
        is Expr.Lit -> truthy(resolve(expr.value, row, arguments))
    }

    private fun resolve(column: String, row: Map<String, Any?>, arguments: List<String>): Any? = row[column]

    private fun resolve(operand: Operand, row: Map<String, Any?>, arguments: List<String>): Any? = when (operand) {
        is Operand.Column -> row[operand.name]
        is Operand.Argument -> arguments.getOrNull(operand.index)
        is Operand.Number -> operand.value
        is Operand.Text -> operand.value
    }

    private fun truthy(value: Any?): Boolean = when (value) {
        is Boolean -> value
        is Number -> value.toLong() != 0L
        null -> false
        else -> true
    }

    private fun same(left: Any?, right: Any?): Boolean {
        val leftNumber = left.asLong()
        val rightNumber = right.asLong()
        return if (leftNumber != null && rightNumber != null) leftNumber == rightNumber
        else left?.toString() == right?.toString()
    }

    private fun compare(left: Any?, right: Any?, op: String): Boolean {
        val leftNumber = left.asLong()
        val rightNumber = right.asLong()
        val order = if (leftNumber != null && rightNumber != null) leftNumber.compareTo(rightNumber)
        else (left?.toString() ?: "").compareTo(right?.toString() ?: "")
        return when (op) {
            "=" -> order == 0
            "!=" -> order != 0
            "<" -> order < 0
            "<=" -> order <= 0
            ">" -> order > 0
            ">=" -> order >= 0
            else -> error("unknown operator $op")
        }
    }

    private fun Any?.asLong(): Long? = when (this) {
        is Long -> this
        is Int -> this.toLong()
        is String -> this.toLongOrNull()
        else -> null
    }

    private class Parser(private val tokens: List<Token>, private val selection: String) {
        private var position = 0
        private var argumentsUsed = 0

        fun parse(): Expr {
            val result = parseOr()
            check(position == tokens.size) { "trailing tokens in $selection" }
            return result
        }

        private fun peek(): Token? = tokens.getOrNull(position)

        private fun next(): Token = tokens.getOrNull(position++) ?: error("unexpected end of $selection")

        private fun parseOperand(): Operand = when (val token = next()) {
            is Token.Word -> Operand.Column(token.text)
            is Token.Num -> Operand.Number(token.value)
            is Token.Str -> Operand.Text(token.value)
            is Token.Sym -> if (token.text == "?") Operand.Argument(argumentsUsed++) else error("unexpected ${token.text} in $selection")
        }

        private fun parseOr(): Expr {
            val parts = mutableListOf(parseAnd())
            while (peek()?.let { it is Token.Word && it.text.equals("OR", ignoreCase = true) } == true) {
                next()
                parts += parseAnd()
            }
            return if (parts.size == 1) parts[0] else Expr.Or(parts)
        }

        private fun parseAnd(): Expr {
            val parts = mutableListOf(parseNot())
            while (peek()?.let { it is Token.Word && it.text.equals("AND", ignoreCase = true) } == true) {
                next()
                parts += parseNot()
            }
            return if (parts.size == 1) parts[0] else Expr.And(parts)
        }

        private fun parseNot(): Expr {
            if (peek()?.let { it is Token.Word && it.text.equals("NOT", ignoreCase = true) } == true) {
                next()
                return Expr.Not(parseNot())
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Expr {
            val token = next()
            if (token is Token.Sym && token.text == "(") {
                val inner = parseOr()
                val close = next()
                check(close is Token.Sym && close.text == ")") { "expected ) in $selection" }
                return inner
            }
            if (token is Token.Word && token.text.equals("NOT", ignoreCase = true)) {
                return Expr.Not(parseNot())
            }
            if (token is Token.Num || token is Token.Str || (token is Token.Sym && token.text == "?")) {
                position--
                return Expr.Lit(parseOperand())
            }
            if (token is Token.Word) {
                val operator = next()
                val opText = when (operator) {
                    is Token.Sym -> operator.text
                    is Token.Word -> operator.text
                    else -> error("expected operator after ${token.text} in $selection")
                }
                if (opText.equals("IN", ignoreCase = true)) {
                    val open = next()
                    check(open is Token.Sym && open.text == "(") { "expected ( in $selection" }
                    val items = mutableListOf<Operand>()
                    while (true) {
                        items += parseOperand()
                        val separator = next()
                        if (separator is Token.Sym && separator.text == ",") continue
                        check(separator is Token.Sym && separator.text == ")") { "expected ) in $selection" }
                        break
                    }
                    return Expr.In(token.text, items)
                }
                return Expr.Cmp(token.text, opText, parseOperand())
            }
            error("unexpected $token in $selection")
        }
    }

    private fun tokenize(text: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                char.isWhitespace() -> index++
                char == '?' -> {
                    tokens += Token.Sym("?")
                    index++
                }
                char in "(),<>=!" -> {
                    val two = text.substring(index, minOf(index + 2, text.length))
                    if (two == "<=" || two == ">=" || two == "!=") {
                        tokens += Token.Sym(two)
                        index += 2
                    } else {
                        tokens += Token.Sym(char.toString())
                        index++
                    }
                }
                char.isDigit() || char == '-' -> {
                    val start = index
                    if (char == '-') index++
                    while (index < text.length && text[index].isDigit()) index++
                    tokens += Token.Num(text.substring(start, index).toLong())
                }
                char == '\'' || char == '"' -> {
                    val end = text.indexOf(char, index + 1)
                    require(end > 0) { "unterminated string" }
                    tokens += Token.Str(text.substring(index + 1, end))
                    index = end + 1
                }
                char.isLetter() || char == '_' -> {
                    val start = index
                    while (index < text.length && (text[index].isLetterOrDigit() || text[index] == '_')) index++
                    tokens += Token.Word(text.substring(start, index))
                }
                else -> error("unexpected character $char")
            }
        }
        return tokens
    }
}
