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
import java.util.LinkedHashMap

internal data class SmsItem(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
) {
    val isOutgoing: Boolean
        get() = type == Telephony.Sms.MESSAGE_TYPE_SENT || type == Telephony.Sms.MESSAGE_TYPE_OUTBOX
}

internal data class Conversation(
    val address: String,
    val displayName: String?,
    val lastMessage: String,
    val date: Long,
)

internal object SmsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val ARCHIVED_ADDRESSES_KEY = "archived_conversation_addresses"

    private val projection = arrayOf(
        BaseColumns._ID,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY,
        Telephony.Sms.DATE,
        Telephony.Sms.TYPE,
    )

    fun loadConversations(context: Context, includeArchived: Boolean = false): List<Conversation> {
        val archivedAddresses = archivedAddresses(context)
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
                if (!latestByAddress.containsKey(address)) {
                    latestByAddress[address] = Conversation(
                        address = address,
                        displayName = lookupContactName(context, address),
                        lastMessage = cursor.getString(2).orEmpty(),
                        date = cursor.getLong(3),
                    )
                }
            }
        }
        return latestByAddress.values.filter { conversation ->
            (conversation.address in archivedAddresses) == includeArchived
        }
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

    fun loadThread(context: Context, address: String): List<SmsItem> {
        val items = mutableListOf<SmsItem>()
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            "${Telephony.Sms.ADDRESS} = ?",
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
                )
            }
        }
        return items.asReversed()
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
    fun send(context: Context, address: String, body: String) {
        require(address.isNotBlank()) { "شمارهٔ گیرنده را وارد کنید." }
        require(body.isNotBlank()) { "متن پیام خالی است." }

        val smsManager = smsManager(context)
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
        }
        try {
            context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        } catch (_: SecurityException) {
            // SmsManager may send even if provider writes are unavailable; only the default
            // SMS app is allowed to persist messages in the system SMS database.
        }
    }

    @SuppressLint("MissingPermission")
    private fun smsManager(context: Context): SmsManager =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
}
