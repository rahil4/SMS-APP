package com.example.smsapp

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SubscriptionManager
import android.widget.Toast
import kotlin.concurrent.thread

internal class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val address = messages.first().originatingAddress ?: UNKNOWN_SENDER
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.first().timestampMillis
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, timestamp)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
            val subscriptionId = intent.getIntExtra(
                SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX,
                SubscriptionManager.INVALID_SUBSCRIPTION_ID,
            )
            if (subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                put(Telephony.Sms.SUBSCRIPTION_ID, subscriptionId)
            }
        }

        runCatching {
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
        }.onFailure {
            Toast.makeText(context, LanguageSettings.localizedString(context, R.string.sms_received_save_failed), Toast.LENGTH_SHORT).show()
        }
        if (ContactPreferences.isMuted(context, address) || ConversationGroupsRepository.isMuted(context, address) ||
            ConversationGroupsRepository.isSpam(context, address)
        ) return
        val broadcast = goAsync()
        thread {
            try {
                MessageNotifications.show(context, address, body)
            } finally {
                broadcast.finish()
            }
        }
    }
}

internal class SmsStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val delivered = intent.action?.contains("SMS_DELIVERED") == true
        if (delivered) {
            if (resultCode == android.app.Activity.RESULT_OK) {
                Toast.makeText(context, LanguageSettings.localizedString(context, R.string.delivery_report_received), Toast.LENGTH_SHORT).show()
            }
            return
        }
        val message = LanguageSettings.localizedString(
            context,
            if (resultCode == android.app.Activity.RESULT_OK) R.string.message_sent_ok else R.string.message_sent_failed,
        )
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}
