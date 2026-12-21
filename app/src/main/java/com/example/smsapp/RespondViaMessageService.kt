package com.example.smsapp

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.IBinder

internal class RespondViaMessageService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val address = intent?.data?.let(::addressFromUri)
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_ADDRESS, address)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun addressFromUri(uri: Uri): String? = uri.schemeSpecificPart
        ?.substringBefore('?')
        ?.takeIf(String::isNotBlank)
}
