package com.example.smsapp

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.BaseColumns
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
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
)

internal data class ConversationFlags(
    val isPinned: Boolean,
    val isArchived: Boolean,
)

/**
 * One move of a conversation to the trash. It covers the messages that were there at that moment, so what the sender writes
 * later is in the inbox and is not deleted with them.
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

    /** The same as [covers], in SQL. */
    val condition: String
        get() = "(${BaseColumns._ID} <= $lastId AND ${Telephony.Sms.DATE} <= $lastDate)"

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

internal object SmsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val ARCHIVED_ADDRESSES_KEY = "archived_conversation_addresses"
    private const val TRASHED_CONVERSATIONS_KEY = "trashed_conversations"
    private const val PINNED_ADDRESSES_KEY = "pinned_conversation_addresses"
    private const val TRASH_RETENTION_MILLIS = 30L * 24 * 60 * 60 * 1000

    private val projection = arrayOf(
        BaseColumns._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.TYPE,
        Telephony.Sms.READ,
    )

    fun loadConversations(
        context: Context,
        includeArchived: Boolean = false,
        includeDeleted: Boolean = false,
    ): List<Conversation> {
        purgeExpiredConversations(context)
        val isInFolder = folderFilter(context, includeArchived, includeDeleted)
        val pinnedAddresses = pinnedAddresses(context)
        val unreadCounts = mutableMapOf<String, Int>()
        val latestByAddress = LinkedHashMap<String, Conversation>()
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC",
        )?.use { cursor ->
            var rows = 0
            while (cursor.moveToNext() && rows++ < 600) {
                val address = cursor.getString(1)?.takeIf(String::isNotBlank) ?: "شمارهٔ ناشناس"
                if (!isInFolder(address, cursor.getLong(0), cursor.getLong(3))) continue
                if (cursor.getInt(4) == Telephony.Sms.MESSAGE_TYPE_INBOX && cursor.getInt(5) == 0) {
                    unreadCounts[address] = (unreadCounts[address] ?: 0) + 1
                }
                if (!latestByAddress.containsKey(address)) {
                    latestByAddress[address] = Conversation(
                        address = address,
                        displayName = lookupContactName(context, address),
                        lastMessage = cursor.getString(2).orEmpty(),
                        date = cursor.getLong(3),
                        messageId = cursor.getLong(0),
                    )
                }
            }
        }
        return latestByAddress.values
            .map { conversation ->
                conversation.copy(
                    unreadCount = unreadCounts[conversation.address] ?: 0,
                    isPinned = conversation.address in pinnedAddresses,
                )
            }
            .sortedWith(compareByDescending<Conversation> { it.isPinned }.thenByDescending { it.date })
    }

    fun searchMessageConversations(
        context: Context,
        query: String,
        includeArchived: Boolean = false,
        includeDeleted: Boolean = false,
    ): List<Conversation> {
        val needle = normalizeSmsSearchText(query)
        if (needle.isBlank()) return emptyList()

        val isInFolder = folderFilter(context, includeArchived, includeDeleted)
        val pinnedAddresses = pinnedAddresses(context)
        val matchesByAddress = LinkedHashMap<String, Conversation>()

        // SMS providers differ in which SQL expressions they accept in selectionArgs.
        // Read the ordered history and match in Kotlin so a provider-specific LIKE/ESCAPE
        // parsing failure cannot silently turn every search into an empty result.
        val cursor = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC",
        ) ?: throw IllegalStateException("SMS provider returned no search cursor")
        cursor.use {
            while (it.moveToNext() && matchesByAddress.size < 100) {
                val body = it.getString(2).orEmpty()
                if (!normalizeSmsSearchText(body).contains(needle)) continue

                val address = it.getString(1)?.takeIf(String::isNotBlank) ?: continue
                if (address !in matchesByAddress && isInFolder(address, it.getLong(0), it.getLong(3))) {
                    matchesByAddress[address] = Conversation(
                        address = address,
                        displayName = runCatching { lookupContactName(context, address) }.getOrNull(),
                        lastMessage = body,
                        date = it.getLong(3),
                        messageId = it.getLong(0),
                        isPinned = address in pinnedAddresses,
                    )
                }
            }
        }

        return matchesByAddress.values
            .sortedWith(compareByDescending<Conversation> { it.isPinned }.thenByDescending { it.date })
    }

    /**
     * Tells whether a folder shows a message. A conversation can be in two folders at once: with the messages from before its
     * delete in the trash, and with later ones in the inbox or the archive.
     */
    fun folderFilter(context: Context, archived: Boolean, trash: Boolean): (address: String, messageId: Long, date: Long) -> Boolean {
        val archivedAddresses = archivedAddresses(context)
        val entries = trashEntries(context).groupBy { it.address }
        return { address, messageId, date ->
            val isTrashed = entries[address].orEmpty().any { it.covers(messageId, date) }
            if (trash) isTrashed else !isTrashed && (address in archivedAddresses) == archived
        }
    }

    fun purgeExpiredConversations(context: Context) {
        convertOldTrashEntries(context)
        val now = System.currentTimeMillis()
        trashEntries(context).filter { now - it.deletedAt >= TRASH_RETENTION_MILLIS }.forEach { entry ->
            runCatching {
                context.contentResolver.delete(
                    Telephony.Sms.CONTENT_URI,
                    "${Telephony.Sms.ADDRESS} = ? AND ${entry.condition}",
                    arrayOf(entry.address),
                )
            }.onSuccess {
                changeTrash(context) { it - entry }
                unarchiveIfGone(context, entry.address)
            }
        }
    }

    /** Up to version 0.1.51 a conversation deleted from the archive stayed archived, which would keep its new messages out of the inbox. */
    private fun convertOldTrashEntries(context: Context) {
        val stored = storedTrash(context)
        val old = trashEntries(context).filter { it.serialize() !in stored }
        if (old.isEmpty()) return
        old.forEach { setConversationArchived(context, it.address, archived = false) }
        changeTrash(context) { it }
    }

    fun millisUntilNextTrashExpiration(context: Context): Long? {
        val earliest = trashEntries(context).minOfOrNull { it.deletedAt } ?: return null
        return (earliest + TRASH_RETENTION_MILLIS - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    /** Moves the messages that the conversations have now to the trash. The result is for [undoMoveToTrash]. */
    fun moveToTrash(context: Context, addresses: Set<String>): Set<TrashEntry> {
        val archivedAddresses = archivedAddresses(context)
        val moved = addresses.mapTo(mutableSetOf()) { newTrashEntry(context, it, fromArchive = it in archivedAddresses) }
        changeTrash(context) { it + moved }
        // The conversation is over, so what comes later starts in the inbox.
        moved.filter { it.fromArchive }.forEach { setConversationArchived(context, it.address, archived = false) }
        return moved
    }

    private fun newTrashEntry(context: Context, address: String, fromArchive: Boolean): TrashEntry {
        val entry = TrashEntry(address, deletedAt = System.currentTimeMillis(), fromArchive = fromArchive)
        val messages = mutableListOf<Pair<Long, Long>>()
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(BaseColumns._ID, Telephony.Sms.DATE),
            "${Telephony.Sms.ADDRESS} = ?",
            arrayOf(address),
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) messages += cursor.getLong(0) to cursor.getLong(1)
        }
        // Messages without an address share this row in the list, and no address finds them. The time alone covers those.
        if (messages.isEmpty() || address == "شمارهٔ ناشناس") return entry
        return entry.copy(lastId = messages.maxOf { it.first }, lastDate = messages.maxOf { it.second })
    }

    fun undoMoveToTrash(context: Context, moved: Set<TrashEntry>) {
        changeTrash(context) { it - moved }
        moved.filter { it.fromArchive }.forEach { setConversationArchived(context, it.address, archived = true) }
    }

    fun restoreFromTrash(context: Context, address: String) = removeTrashEntries(context, address)

    /** Deletes what the trash holds of the conversation. Later messages stay. */
    fun deleteConversationPermanently(context: Context, address: String): Int {
        val deletedCount = context.contentResolver.delete(
            Telephony.Sms.CONTENT_URI,
            selection(context, address, inTrash = true),
            arrayOf(address),
        )
        removeTrashEntries(context, address)
        unarchiveIfGone(context, address)
        return deletedCount
    }

    private fun removeTrashEntries(context: Context, address: String) {
        changeTrash(context) { entries -> entries.filterNotTo(mutableSetOf()) { it.address == address } }
    }

    private fun unarchiveIfGone(context: Context, address: String) {
        if (messageCount(context, address) == 0) setConversationArchived(context, address, archived = false)
    }

    fun setConversationArchived(context: Context, address: String, archived: Boolean) {
        if (address.isBlank()) return
        val addresses = archivedAddresses(context).toMutableSet()
        if (archived) addresses.add(address) else addresses.remove(address)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(ARCHIVED_ADDRESSES_KEY, addresses)
            .apply()
    }

    private fun archivedAddresses(context: Context): Set<String> = context
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getStringSet(ARCHIVED_ADDRESSES_KEY, emptySet())
        ?.toSet()
        .orEmpty()

    fun conversationFlags(context: Context, address: String) = ConversationFlags(
        isPinned = address in pinnedAddresses(context),
        isArchived = address in archivedAddresses(context),
    )

    fun setConversationPinned(context: Context, address: String, pinned: Boolean) {
        if (address.isBlank()) return
        val addresses = pinnedAddresses(context).toMutableSet()
        if (pinned) addresses.add(address) else addresses.remove(address)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(PINNED_ADDRESSES_KEY, addresses)
            .apply()
    }

    private fun pinnedAddresses(context: Context): Set<String> = context
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getStringSet(PINNED_ADDRESSES_KEY, emptySet())
        ?.toSet()
        .orEmpty()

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

    /** Selects the messages of a conversation that are in the trash, or the others. The address is the only argument. */
    private fun selection(context: Context, address: String, inTrash: Boolean): String {
        val trashed = trashEntries(context).filter { it.address == address }.joinToString(" OR ") { it.condition }.ifEmpty { "0" }
        return "${Telephony.Sms.ADDRESS} = ? AND " + if (inTrash) "($trashed)" else "NOT ($trashed)"
    }

    fun lookupContactName(context: Context, number: String): String? {
        if (number.isBlank() || number == "شمارهٔ ناشناس" ||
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
        val messages = selection(context, address, inTrash)
        markRead(context, address, messages)
        val items = mutableListOf<SmsItem>()
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection + Telephony.Sms.SUBSCRIPTION_ID,
            messages,
            arrayOf(address),
            "${Telephony.Sms.DATE} DESC",
        )?.use { cursor ->
            var rows = 0
            while (cursor.moveToNext() && rows++ < 250) {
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
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(BaseColumns._ID),
            selection(context, address, inTrash = false),
            arrayOf(address),
            null,
        )?.use { it.count }
    }.getOrNull() ?: 0

    private fun markRead(context: Context, address: String, messages: String) {
        if (address.isBlank()) return
        // The open thread reloads whenever the provider reports a change. Writing only when something
        // is unread keeps a provider that also reports empty updates from reloading it forever.
        val hasUnread = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(BaseColumns._ID),
            "$messages AND ${Telephony.Sms.READ} = 0",
            arrayOf(address),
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
            "$messages AND ${Telephony.Sms.READ} = 0",
            arrayOf(address),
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
        require(address.isNotBlank()) { "شمارهٔ گیرنده را وارد کنید." }
        require(body.isNotBlank()) { "متن پیام خالی است." }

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
