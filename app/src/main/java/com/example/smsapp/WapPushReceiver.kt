package com.example.smsapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Declared as the MMS/WAP push delivery endpoint required for SMS-role eligibility.
 * MMS parsing and persistence are not implemented in this MVP, so notify rather than
 * silently pretending that an MMS was saved.
 */
internal class WapPushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.provider.Telephony.WAP_PUSH_DELIVER") {
            Toast.makeText(context, LanguageSettings.localizedString(context, R.string.mms_unsupported), Toast.LENGTH_LONG).show()
        }
    }
}
