package com.example.smsapp

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.BidiFormatter
import android.text.TextDirectionHeuristics
import androidx.core.content.ContextCompat

/** The notifications of received messages. A conversation has one, with its newest message, until it is read in the app. */
internal object MessageNotifications {
    private const val CHANNEL_ID = "incoming_sms"

    /** For a message that is on the screen anyway: it still makes its sound, but its notification goes by itself. */
    private const val READ_MESSAGE_MILLIS = 5_000L

    /** Keeps that notification apart. Up to Android 14, the time limit would also take away the next one of the conversation. */
    private const val READ_MESSAGE_TAG = "read"

    private var openConversation: String? = null

    /** Tells which conversation is on the screen, if any. That one is read, so its notification goes. */
    @Synchronized
    fun setOpenConversation(context: Context, address: String?) {
        openConversation = address?.let(::conversationKey)
        if (address != null) cancel(context, address)
    }

    fun cancel(context: Context, address: String) {
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId(address))
    }

    /** Reads the contacts, so this is not for the main thread. */
    fun show(context: Context, address: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, LanguageSettings.localizedString(context, R.string.channel_incoming), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val openApp = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ADDRESS, address)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId(address), openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(title(context, address))
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
        post(manager, address, notification)
    }

    /** The conversation can be opened while the name is looked up, so only this moment counts. */
    @Synchronized
    private fun post(manager: NotificationManager, address: String, notification: Notification.Builder) {
        if (conversationKey(address) == openConversation) {
            manager.notify(READ_MESSAGE_TAG, notificationId(address), notification.setTimeoutAfter(READ_MESSAGE_MILLIS).build())
        } else {
            manager.notify(notificationId(address), notification.build())
        }
    }

    private fun title(context: Context, address: String): String =
        runCatching { SmsRepository.contactName(context, address) }.getOrNull()
            // On a Persian phone the "+" would otherwise stand behind the number.
            ?: BidiFormatter.getInstance().unicodeWrap(address, TextDirectionHeuristics.LTR)

    private fun notificationId(address: String): Int = conversationKey(address).hashCode()
}
