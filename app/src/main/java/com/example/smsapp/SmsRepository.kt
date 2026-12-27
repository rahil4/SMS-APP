package com.example.smsapp

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.BaseColumns
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone as PhoneContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import java.text.Normalizer
import java.util.LinkedHashMap
import java.util.Locale

internal fun normalizeSmsSearchText(value: String): String {
    val normalized = Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
    return buildString(normalized.length) {
        normalized.forEach { character ->
            when (Character.getType(character)) {
                Character.NON_SPACING_MARK.toInt(),
                Character.COMBINING_SPACING_MARK.toInt(),
                Character.ENCLOSING_MARK.toInt(),
                Character.FORMAT.toInt() -> Unit
                else -> when (character) {
                    '\u064A', '\u0649' -> append('\u06CC') // Arabic Yeh / Alef Maksura -> Persian Yeh
                    '\u0643' -> append('\u06A9') // Arabic Kaf -> Persian Kaf
                    '\u0622', '\u0623', '\u0625' -> append('\u0627') // Alef variants
                    '\u0640' -> Unit // Arabic tatweel
                    else -> {
                        val digit = Character.digit(character, 10)
                        if (digit in 0..9) append(('0'.code + digit).toChar())
                        else if (character.isWhitespace()) append(' ')
                        else append(character)
                    }
                }
            }
        }
    }.trim().replace(Regex("\\s+"), " ")
}

internal data class SmsItem(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
    val subscriptionId: Int?,
) {
    // Queued and failed messages were written here too, so everything outside the inbox is ours.
    val isOutgoing: Boolean
        get() = type != Telephony.Sms.MESSAGE_TYPE_INBOX
}

internal data class Conversation(
    val address: String,
    val displayName: String?,
    val lastMessage: String,
    val date: Long,
    val messageId: Long,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val draft: String? = null,
    /** The two sides have both written: the mark of a chat, not a notice. */
    val hasOutgoing: Boolean = false,
    val hasIncoming: Boolean = false,
    /** Some message in it speaks of a bank's business, or of a system's. */
    val hasBankText: Boolean = false,
    val hasSystemText: Boolean = false,
) {
    /** Tells conversations apart. The address can change to another way to write the same number. */
    val key: String = conversationKey(address)

    /** The phone numbers messages from 1. Until the first one is sent, a conversation has only a draft and the number 0. */
    val hasMessages: Boolean
        get() = messageId > 0
}

internal data class ConversationFlags(
    val isPinned: Boolean,
    val isArchived: Boolean,
)

/**
 * One move of a conversation to the trash. It covers the messages that were there at that moment, so what the sender writes
 * later is in the inbox and is not deleted with them. Where a number is written in several ways, each has its own entry.
 */
internal data class TrashEntry(
    val address: String,
    val deletedAt: Long,
    // The phone numbers messages in the order they arrive, whatever their date says. The date is a second check, because
    // the number of a message that was deleted for good can be given out again.
    val lastId: Long = Long.MAX_VALUE,
    val lastDate: Long = deletedAt,
    val fromArchive: Boolean = false,
) {
    fun covers(messageId: Long, date: Long) = messageId <= lastId && date <= lastDate

    /** The same as [covers], in SQL. The address is the argument. */
    val condition: String
        get() = "(${Telephony.Sms.ADDRESS} = ? AND ${BaseColumns._ID} <= $lastId AND ${Telephony.Sms.DATE} <= $lastDate)"

    fun serialize() = "$deletedAt|$lastId|$lastDate|$fromArchive|$address"

    companion object {
        fun parse(value: String): TrashEntry? {
            val parts = value.split('|', limit = 5)
            val deletedAt = parts[0].toLongOrNull() ?: return null
            // Up to version 0.1.51 an entry was only a time and an address.
            if (parts.size < 5) return value.substringAfter('|', "").takeIf(String::isNotEmpty)?.let { TrashEntry(it, deletedAt) }
            return TrashEntry(
                address = parts[4],
                deletedAt = deletedAt,
                lastId = parts[1].toLongOrNull() ?: return null,
                lastDate = parts[2].toLongOrNull() ?: return null,
                fromArchive = parts[3].toBoolean(),
            )
        }
    }
}

/** Stands for the address of messages that have none. */
internal const val UNKNOWN_SENDER = "شمارهٔ ناشناس"

internal object SmsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val ARCHIVED_CONVERSATIONS_KEY = "archived_conversations"
    private const val OLD_ARCHIVED_ADDRESSES_KEY = "archived_conversation_addresses"
    private const val TRASHED_CONVERSATIONS_KEY = "trashed_conversations"
    private const val PINNED_CONVERSATIONS_KEY = "pinned_conversation_addresses"
    private const val TRASH_RETENTION_MILLIS = 30L * 24 * 60 * 60 * 1000

    /** The network gives times in whole seconds, so two messages can have the same. The phone numbers them as they arrive. */
    private const val NEWEST_FIRST = "${Telephony.Sms.DATE} DESC, ${BaseColumns._ID} DESC"

    private val projection = arrayOf(
        BaseColumns._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ,
    )

    /** The conversations in the trash, or all others with the archived ones among them. */
    fun loadConversations(context: Context, inTrash: Boolean): List<Conversation> {
        purgeExpiredConversations(context)
        val isListed = trashFilter(context, inTrash)
        val pinned = storedConversations(context, PINNED_CONVERSATIONS_KEY)
        val archived = if (inTrash) emptySet() else archivedConversations(context)
        val unreadCounts = mutableMapOf<String, Int>()
        val outgoingKeys = mutableSetOf<String>()
        val incomingKeys = mutableSetOf<String>()
        val bankTextKeys = mutableSetOf<String>()
        val systemTextKeys = mutableSetOf<String>()
        val conversations = LinkedHashMap<String, Conversation>()
        // This goes through every message on the phone, so the texts follow later, only for the messages that the list shows.
        val columns = arrayOf(BaseColumns._ID, Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ, Telephony.Sms.BODY)
        readMessages(context, columns, order = NEWEST_FIRST) { cursor ->
            val messageId = cursor.getLong(0)
            val address = cursor.getString(1)?.takeIf(String::isNotBlank) ?: UNKNOWN_SENDER
            val date = cursor.getLong(2)
            if (!isListed(address, messageId, date)) return@readMessages
            val key = conversationKey(address)
            val type = cursor.getInt(3)
            if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) incomingKeys += key else outgoingKeys += key
            val body = cursor.getString(5).orEmpty()
            if (containsBankWords(body)) bankTextKeys += key
            if (containsSystemWords(body)) systemTextKeys += key
            val conversation = conversations.getOrPut(key) {
                Conversation(address, displayName = null, lastMessage = "", date, messageId, isPinned = key in pinned)
            }
            // Answers go to this address, and with its country code a number can be reached from abroad as well.
            if (address.startsWith("+") && !conversation.address.startsWith("+")) {
                conversations[key] = conversation.copy(address = address)
            }
            if (cursor.getInt(3) == Telephony.Sms.MESSAGE_TYPE_INBOX && cursor.getInt(4) == 0) {
                unreadCounts[key] = (unreadCounts[key] ?: 0) + 1
            }
        }
        Drafts.all(context, inTrash).forEach { (key, draft) ->
            if (key !in conversations) {
                conversations[key] =
                    Conversation(draft.address, displayName = null, lastMessage = "", draft.changedAt, messageId = 0, isPinned = key in pinned)
            }
        }
        val texts = messageTexts(context, conversations.values.map { it.messageId })
        val nameOf = contactNames(context)
        return conversations
            .map { (key, conversation) ->
                conversation.copy(
                    displayName = nameOf(conversation.address),
                    lastMessage = texts[conversation.messageId].orEmpty(),
                    unreadCount = unreadCounts[key] ?: 0,
                    isArchived = key in archived,
                    hasOutgoing = key in outgoingKeys,
                    hasIncoming = key in incomingKeys,
                    hasBankText = key in bankTextKeys,
                    hasSystemText = key in systemTextKeys,
                )
            }
            .sortedByDescending { it.isPinned }
    }

    /**
     * The default category of the conversation with [address], for the moment a message arrives:
     * its newest messages are read and handed to [autoTabOf].
     */
    fun autoTabForAddress(context: Context, address: String): InboxTab? {
        var hasOutgoing = false
        var hasIncoming = false
        var hasBankText = false
        var hasSystemText = false
        var lastBody = ""
        val columns = arrayOf(Telephony.Sms.TYPE, Telephony.Sms.BODY)
        val newest = runCatching {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                columns,
                "${Telephony.Sms.ADDRESS} = ?",
                arrayOf(address),
                "${Telephony.Sms.DATE} DESC",
            )
        }.getOrNull() ?: return null
        newest.use { cursor ->
            var read = 0
            while (cursor.moveToNext() && read < 50) {
                read++
                val body = cursor.getString(1).orEmpty()
                if (read == 1) lastBody = body
                if (cursor.getInt(0) == Telephony.Sms.MESSAGE_TYPE_INBOX) hasIncoming = true else hasOutgoing = true
                if (containsBankWords(body)) hasBankText = true
                if (containsSystemWords(body)) hasSystemText = true
            }
        }
        return autoTabOf(
            Conversation(
                address = address,
                displayName = contactNames(context)(address),
                lastMessage = lastBody,
                date = 0,
                messageId = 0,
                hasOutgoing = hasOutgoing,
                hasIncoming = hasIncoming,
                hasBankText = hasBankText,
                hasSystemText = hasSystemText,
            ),
        )
    }

    private fun messageTexts(context: Context, messageIds: List<Long>): Map<Long, String> = buildMap {
        messageIds.chunked(500).forEach { ids ->
            val columns = arrayOf(BaseColumns._ID, Telephony.Sms.BODY)
            readMessages(context, columns, selection = "${BaseColumns._ID} IN (${ids.joinToString(",")})") { cursor ->
                put(cursor.getLong(0), cursor.getString(1).orEmpty())
            }
        }
    }

    private inline fun readMessages(
        context: Context,
        columns: Array<String>,
        selection: String? = null,
        order: String? = null,
        read: (Cursor) -> Unit,
    ) {
        val messages = context.contentResolver.query(Telephony.Sms.CONTENT_URI, columns, selection, null, order)
            ?: throw IllegalStateException("SMS provider returned no cursor")
        messages.use { cursor -> while (cursor.moveToNext()) read(cursor) }
    }

    /** Each result has the address of the message that was found, because [trashFilter] asks for that one. */
    fun searchMessageConversations(context: Context, query: String, inTrash: Boolean): List<Conversation> {
        val needle = normalizeSmsSearchText(query)
        if (needle.isBlank()) return emptyList()

        val isListed = trashFilter(context, inTrash)
        val pinned = storedConversations(context, PINNED_CONVERSATIONS_KEY)
        val archived = if (inTrash) emptySet() else archivedConversations(context)
        val matches = LinkedHashMap<String, Conversation>()

        // SMS providers differ in which SQL expressions they accept in selectionArgs.
        // Read the ordered history and match in Kotlin so a provider-specific LIKE/ESCAPE
        // parsing failure cannot silently turn every search into an empty result.
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            NEWEST_FIRST,
        ) ?: throw IllegalStateException("SMS provider returned no search cursor")
        cursor.use {
            while (it.moveToNext() && matches.size < 100) {
                val body = it.getString(2).orEmpty()
                if (!normalizeSmsSearchText(body).contains(needle)) continue

                val address = it.getString(1)?.takeIf(String::isNotBlank) ?: continue
                val key = conversationKey(address)
                if (key !in matches && isListed(address, it.getLong(0), it.getLong(3))) {
                    matches[key] = Conversation(
                        address = address,
                        displayName = null,
                        lastMessage = body,
                        date = it.getLong(3),
                        messageId = it.getLong(0),
                        isPinned = key in pinned,
                        isArchived = key in archived,
                        hasOutgoing = it.getInt(4) != Telephony.Sms.MESSAGE_TYPE_INBOX,
                        hasIncoming = it.getInt(4) == Telephony.Sms.MESSAGE_TYPE_INBOX,
                        hasBankText = containsBankWords(body),
                        hasSystemText = containsSystemWords(body),
                    )
                }
            }
        }

        val nameOf = contactNames(context)
        return matches.values
            .map { it.copy(displayName = nameOf(it.address)) }
            .sortedByDescending { it.isPinned }
    }

    /**
     * Tells whether a message is in the trash, or outside of it. A conversation can be in both at once: with the messages from
     * before its delete in the trash, and with later ones in the inbox or the archive.
     */
    fun trashFilter(context: Context, inTrash: Boolean): (address: String, messageId: Long, date: Long) -> Boolean {
        val entries = trashEntries(context).groupBy { it.address }
        return { address, messageId, date -> entries[address].orEmpty().any { it.covers(messageId, date) } == inTrash }
    }

    fun purgeExpiredConversations(context: Context) {
        // Any change rewrites the entries of older versions, and this must have seen them before.
        archivedConversations(context)
        val now = System.currentTimeMillis()
        trashEntries(context).filter { now - it.deletedAt >= TRASH_RETENTION_MILLIS }.forEach { entry ->
            runCatching {
                context.contentResolver.delete(Telephony.Sms.CONTENT_URI, entry.condition, arrayOf(entry.address))
            }.onSuccess {
                changeTrash(context) { it - entry }
                // Later deletes of the conversation keep its draft.
                val key = conversationKey(entry.address)
                if (trashEntries(context).none { conversationKey(it.address) == key }) Drafts.remove(context, key, inTrash = true)
                unarchiveIfGone(context, entry.address)
            }
        }
    }

    fun millisUntilNextTrashExpiration(context: Context): Long? {
        val earliest = trashEntries(context).minOfOrNull { it.deletedAt } ?: return null
        return (earliest + TRASH_RETENTION_MILLIS - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    /** Moves the messages and the drafts that the conversations have now to the trash. The result is for [undoMoveToTrash]. */
    fun moveToTrash(context: Context, addresses: Set<String>): Set<TrashEntry> {
        val keys = addresses.mapTo(mutableSetOf(), ::conversationKey)
        val archived = archivedConversations(context)
        val deletedAt = System.currentTimeMillis()
        val entries = mutableMapOf<String, TrashEntry>()
        readMessages(context, arrayOf(BaseColumns._ID, Telephony.Sms.ADDRESS, Telephony.Sms.DATE)) { cursor ->
            val address = cursor.getString(1) ?: return@readMessages
            val key = conversationKey(address)
            if (key !in keys) return@readMessages
            val entry = entries[address] ?: TrashEntry(address, deletedAt, lastId = 0, lastDate = 0, fromArchive = key in archived)
            entries[address] = entry.copy(lastId = maxOf(entry.lastId, cursor.getLong(0)), lastDate = maxOf(entry.lastDate, cursor.getLong(2)))
        }
        // Messages without an address share this row in the list, and no address finds them. The time alone covers those.
        if (UNKNOWN_SENDER in keys) {
            entries[UNKNOWN_SENDER] = TrashEntry(UNKNOWN_SENDER, deletedAt, fromArchive = UNKNOWN_SENDER in archived)
        }
        // A conversation that has only a draft is in the trash for the same time, with an entry that covers no message.
        (keys.intersect(Drafts.all(context, inTrash = false).keys) - entries.keys.map(::conversationKey).toSet()).forEach { key ->
            entries[key] = TrashEntry(key, deletedAt, lastId = 0, lastDate = 0, fromArchive = key in archived)
        }
        val moved = entries.values.toSet()
        changeTrash(context) { it + moved }
        Drafts.transfer(context, keys, toTrash = true)
        // The conversation is over, so what comes later starts in the inbox.
        moved.filter { it.fromArchive }.forEach { setConversationArchived(context, it.address, archived = false) }
        return moved
    }

    fun undoMoveToTrash(context: Context, moved: Set<TrashEntry>) {
        changeTrash(context) { it - moved }
        Drafts.transfer(context, moved.map { it.address }, toTrash = false)
        moved.filter { it.fromArchive }.forEach { setConversationArchived(context, it.address, archived = true) }
    }

    fun restoreFromTrash(context: Context, address: String) {
        removeTrashEntries(context, address)
        Drafts.transfer(context, setOf(address), toTrash = false)
    }

    /** Deletes what the trash holds of the conversation, and counts the messages and the draft. Later messages stay. */
    /**
     * Deletes a conversation for good. From the trash only the messages that were trashed go — what the sender wrote
     * after the move stays in the inbox. From the spam screen ([onlyTrashed] false) the conversation never entered
     * the trash, so every message of it goes, along with its drafts on both sides.
     */
    fun deleteConversationPermanently(context: Context, address: String, onlyTrashed: Boolean = true): Int {
        fun deleteMessages(inTrash: Boolean): Int {
            val messages = messagesOf(context, address, inTrash = inTrash)
            return context.contentResolver.delete(Telephony.Sms.CONTENT_URI, messages.condition, messages.arguments)
        }
        val deletedMessages = if (onlyTrashed) {
            deleteMessages(inTrash = true)
        } else {
            deleteMessages(inTrash = true) + deleteMessages(inTrash = false)
        }
        val deletedDrafts = listOf(true, false).count { inTrash ->
            if (Drafts.get(context, address, inTrash = inTrash) == null) {
                false
            } else {
                Drafts.remove(context, address, inTrash = inTrash)
                true
            }
        }
        removeTrashEntries(context, address)
        unarchiveIfGone(context, address)
        return deletedMessages + deletedDrafts
    }

    private fun removeTrashEntries(context: Context, address: String) {
        val key = conversationKey(address)
        changeTrash(context) { entries -> entries.filterNotTo(mutableSetOf()) { conversationKey(it.address) == key } }
    }

    private fun unarchiveIfGone(context: Context, address: String) {
        if (messageCount(context, address) == 0 && Drafts.get(context, address) == null) {
            setConversationArchived(context, address, archived = false)
        }
    }

    fun setConversationArchived(context: Context, address: String, archived: Boolean) {
        if (address.isBlank()) return
        val conversations = archivedConversations(context)
        val key = conversationKey(address)
        storeConversations(context, ARCHIVED_CONVERSATIONS_KEY, if (archived) conversations + key else conversations - key)
    }

    private fun archivedConversations(context: Context): Set<String> {
        // Without access to the messages this fails, and the next call tries again.
        runCatching { convertOldArchive(context) }
        return storedConversations(context, ARCHIVED_CONVERSATIONS_KEY)
    }

    /**
     * Up to version 0.1.52 every way to write a number was a conversation of its own. If only some of them were archived, new
     * messages could still come to the inbox, and there the whole conversation goes now.
     */
    @Synchronized
    private fun convertOldArchive(context: Context) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val oldAddresses = preferences.getStringSet(OLD_ARCHIVED_ADDRESSES_KEY, null)?.toSet() ?: return
        val storedTrash = storedTrash(context)
        val entries = trashEntries(context)
        // Up to version 0.1.51, which wrote other entries, a conversation deleted from the archive stayed archived. That would keep
        // its new messages out of the inbox.
        val archivedAddresses = oldAddresses - entries.filter { it.serialize() !in storedTrash }.mapTo(mutableSetOf()) { it.address }
        val trashed = entries.groupBy { it.address }
        val inInbox = mutableSetOf<String>()
        readMessages(context, arrayOf(BaseColumns._ID, Telephony.Sms.ADDRESS, Telephony.Sms.DATE)) { cursor ->
            val address = cursor.getString(1) ?: return@readMessages
            val isTrashed = trashed[address].orEmpty().any { it.covers(cursor.getLong(0), cursor.getLong(2)) }
            if (!isTrashed && address !in archivedAddresses) inInbox += conversationKey(address)
        }
        preferences.edit()
            .putStringSet(ARCHIVED_CONVERSATIONS_KEY, archivedAddresses.mapTo(mutableSetOf(), ::conversationKey) - inInbox)
            .remove(OLD_ARCHIVED_ADDRESSES_KEY)
            .apply()
    }

    fun conversationFlags(context: Context, address: String): ConversationFlags {
        val key = conversationKey(address)
        return ConversationFlags(
            isPinned = key in storedConversations(context, PINNED_CONVERSATIONS_KEY),
            isArchived = key in archivedConversations(context),
        )
    }

    fun setConversationPinned(context: Context, address: String, pinned: Boolean) {
        if (address.isBlank()) return
        val conversations = storedConversations(context, PINNED_CONVERSATIONS_KEY)
        val key = conversationKey(address)
        storeConversations(context, PINNED_CONVERSATIONS_KEY, if (pinned) conversations + key else conversations - key)
    }

    /** The keys of the pinned or archived conversations. Up to version 0.1.52 addresses were stored, and those become keys here. */
    private fun storedConversations(context: Context, preference: String): Set<String> = context
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getStringSet(preference, emptySet())
        .orEmpty()
        .mapTo(mutableSetOf(), ::conversationKey)

    private fun storeConversations(context: Context, preference: String, keys: Set<String>) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(preference, keys)
            .apply()
    }

    private fun storedTrash(context: Context): Set<String> = context
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getStringSet(TRASHED_CONVERSATIONS_KEY, emptySet())
        .orEmpty()

    private fun trashEntries(context: Context): Set<TrashEntry> =
        storedTrash(context).mapNotNullTo(mutableSetOf(), TrashEntry::parse)

    /** The screen and the cleanup worker both change the trash, so a change starts from what is stored at that moment. */
    @Synchronized
    private fun changeTrash(context: Context, change: (Set<TrashEntry>) -> Set<TrashEntry>) {
        val entries = change(trashEntries(context)).mapTo(mutableSetOf(), TrashEntry::serialize)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(TRASHED_CONVERSATIONS_KEY, entries)
            .apply()
    }

    private class Messages(val condition: String, val arguments: Array<String>)

    /** The messages of a conversation that are in the trash, or the others. */
    private fun messagesOf(context: Context, address: String, inTrash: Boolean): Messages {
        val key = conversationKey(address)
        val addresses = mutableSetOf(address)
        readMessages(context, arrayOf(Telephony.Sms.ADDRESS)) { cursor ->
            cursor.getString(0)?.let { if (conversationKey(it) == key) addresses += it }
        }
        val entries = trashEntries(context).filter { it.address in addresses }
        val isOfConversation = "${Telephony.Sms.ADDRESS} IN (${addresses.joinToString(",") { "?" }})"
        val isTrashed = entries.joinToString(" OR ") { it.condition }.ifEmpty { "0" }
        return Messages(
            condition = "$isOfConversation AND " + if (inTrash) "($isTrashed)" else "NOT ($isTrashed)",
            arguments = (addresses.toList() + entries.map { it.address }).toTypedArray(),
        )
    }

    /**
     * Gives the name for a number from the contacts. The list asks for hundreds of names, and one query for all contacts is much
     * faster than one for each number.
     */
    private fun contactNames(context: Context): (address: String) -> String? {
        val names = mutableMapOf<String, MutableSet<String>>()
        val endings = mutableSetOf<String>()
        // Without the contacts the list still shows the numbers.
        runCatching {
            context.contentResolver.query(
                PhoneContract.CONTENT_URI,
                arrayOf(PhoneContract.NUMBER, PhoneContract.NORMALIZED_NUMBER, PhoneContract.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val number = cursor.getString(0) ?: continue
                    // Android compares an address with these two.
                    listOfNotNull(PhoneNumberUtils.normalizeNumber(number), cursor.getString(1))
                        .forEach { endings += it.takeLast(COMPARED_DIGITS) }
                    cursor.getString(2)?.takeIf(String::isNotBlank)
                        ?.let { name -> names.getOrPut(conversationKey(number)) { mutableSetOf() } += name }
                }
            }
        }
        return { address ->
            val key = conversationKey(address)
            when {
                names[key]?.size == 1 -> names.getValue(key).single()
                // Contacts that share a number, or one that writes it in a way that only Android sees through. Android decides.
                key in names || key.takeLast(COMPARED_DIGITS) in endings -> runCatching { lookupContactName(context, address) }.getOrNull()
                else -> null
            }
        }
    }

    /** The name in the contacts, the same one as in the list. */
    fun contactName(context: Context, address: String): String? =
        // Android's own search is faster, but it misses some numbers, such as those of companies with fewer digits than it compares.
        lookupContactName(context, address) ?: contactNames(context)(address)

    private fun lookupContactName(context: Context, number: String): String? {
        if (number.isBlank() || number == UNKNOWN_SENDER ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED
        ) return null

        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(number),
        )
        return context.contentResolver.query(
            lookupUri,
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.takeIf(String::isNotBlank) else null
        }
    }

    fun lookupContactUri(context: Context, number: String): Uri? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        return context.contentResolver.query(
            Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
            arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.LOOKUP_KEY),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) ContactsContract.Contacts.getLookupUri(cursor.getLong(0), cursor.getString(1)) else null
        }
    }

    /** The messages of a conversation that are in the trash, or the others. */
    fun loadThread(context: Context, address: String, inTrash: Boolean): List<SmsItem> {
        val messages = messagesOf(context, address, inTrash)
        if (address.isNotBlank()) markRead(context, messages)
        val items = mutableListOf<SmsItem>()
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection + Telephony.Sms.SUBSCRIPTION_ID,
            messages.condition,
            messages.arguments,
            NEWEST_FIRST,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                items += SmsItem(
                    id = cursor.getLong(0),
                    address = cursor.getString(1).orEmpty(),
                    body = cursor.getString(2).orEmpty(),
                    date = cursor.getLong(3),
                    type = cursor.getInt(4),
                    subscriptionId = cursor.getInt(6).takeIf { !cursor.isNull(6) && it >= 0 },
                )
            }
        }
        return items.asReversed()
    }

    /** All messages of the conversation outside the trash, sent and received. */
    fun messageCount(context: Context, address: String): Int = runCatching {
        val messages = messagesOf(context, address, inTrash = false)
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(BaseColumns._ID),
            messages.condition,
            messages.arguments,
            null,
        )?.use { it.count }
    }.getOrNull() ?: 0

    private fun markRead(context: Context, messages: Messages) {
        // The open thread reloads whenever the provider reports a change. Writing only when something
        // is unread keeps a provider that also reports empty updates from reloading it forever.
        val hasUnread = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(BaseColumns._ID),
            "${messages.condition} AND ${Telephony.Sms.READ} = 0",
            messages.arguments,
            null,
        )?.use { it.moveToFirst() } ?: false
        if (!hasUnread) return
        val values = ContentValues().apply {
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
        }
        context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${messages.condition} AND ${Telephony.Sms.READ} = 0",
            messages.arguments,
        )
    }

    fun deleteMessages(context: Context, messageIds: Set<Long>): Int {
        val validIds = messageIds.filter { it > 0 }
        if (validIds.isEmpty()) return 0
        val placeholders = validIds.joinToString(",") { "?" }
        return context.contentResolver.delete(
            Telephony.Sms.CONTENT_URI,
            "${BaseColumns._ID} IN ($placeholders)",
            validIds.map { it.toString() }.toTypedArray(),
        )
    }

    fun messagePartCount(context: Context, body: String): Int {
        if (body.isBlank()) return 0
        return smsManager(context).divideMessage(body).size
    }

    @SuppressLint("MissingPermission")
    fun send(context: Context, address: String, body: String, subscriptionId: Int? = null) {
        require(address.isNotBlank()) { LanguageSettings.localizedString(context, R.string.enter_valid_phone) }
        require(body.isNotBlank()) { LanguageSettings.localizedString(context, R.string.empty_message_text) }

        val smsManager = smsManager(context, subscriptionId)
        val parts = smsManager.divideMessage(body)
        val sentIntents = ArrayList<PendingIntent>(parts.size)
        val deliveryIntents = ArrayList<PendingIntent>(parts.size)
        parts.indices.forEach { index ->
            val suffix = "${System.currentTimeMillis()}_$index"
            val sentIntent = Intent(context, SmsStatusReceiver::class.java)
                .setAction("${context.packageName}.SMS_SENT.$suffix")
            val deliveryIntent = Intent(context, SmsStatusReceiver::class.java)
                .setAction("${context.packageName}.SMS_DELIVERED.$suffix")
            sentIntents += PendingIntent.getBroadcast(
                context, suffix.hashCode(), sentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            deliveryIntents += PendingIntent.getBroadcast(
                context, (suffix + "d").hashCode(), deliveryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        if (parts.size == 1) {
            smsManager.sendTextMessage(address, null, body, sentIntents.first(), deliveryIntents.first())
        } else {
            smsManager.sendMultipartTextMessage(address, null, parts, sentIntents, deliveryIntents)
        }

        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
            put(Telephony.Sms.READ, 1)
            val usedSubscriptionId = subscriptionId ?: SmsManager.getDefaultSmsSubscriptionId()
            if (usedSubscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                put(Telephony.Sms.SUBSCRIPTION_ID, usedSubscriptionId)
            }
        }
        try {
            context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        } catch (_: SecurityException) {
            // SmsManager may send even if provider writes are unavailable; only the default
            // SMS app is allowed to persist messages in the system SMS database.
        }
    }

    /** The manager for one SIM, or the system default when no SIM is given. */
    @SuppressLint("MissingPermission")
    private fun smsManager(context: Context, subscriptionId: Int? = null): SmsManager =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val manager = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            if (subscriptionId == null) manager else manager.createForSubscriptionId(subscriptionId)
        } else {
            @Suppress("DEPRECATION")
            if (subscriptionId == null) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
        }
}
