package com.example.smsapp

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telephony.SubscriptionManager
import android.widget.Toast
import androidx.core.content.ContextCompat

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
            Toast.makeText(context, "ذخیرهٔ پیام دریافتی ناموفق بود.", Toast.LENGTH_SHORT).show()
        }
        if (!ContactPreferences.isMuted(context, address)) showNotification(context, address, body)
    }

    private fun showNotification(context: Context, address: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "پیامک‌های دریافتی", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val openApp = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ADDRESS, address)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        // A conversation has one notification, with its newest message.
        val notificationId = conversationKey(address).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }.setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(address)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(notificationId, notification)
    }

    private companion object {
        const val CHANNEL_ID = "incoming_sms"
    }
}

internal class SmsStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val delivered = intent.action?.contains("SMS_DELIVERED") == true
        if (delivered) {
            if (resultCode == android.app.Activity.RESULT_OK) {
                Toast.makeText(context, "گزارش تحویل پیام دریافت شد.", Toast.LENGTH_SHORT).show()
            }
            return
        }
        val message = if (resultCode == android.app.Activity.RESULT_OK) {
            "پیامک ارسال شد."
        } else {
            "ارسال پیامک ناموفق بود؛ پوشش شبکه و اعتبار سیم‌کارت را بررسی کنید."
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}
