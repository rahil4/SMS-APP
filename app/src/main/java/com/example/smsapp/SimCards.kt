package com.example.smsapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

internal data class SimCard(val subscriptionId: Int, val slotNumber: Int, val label: String)

/** Active SIM cards in slot order. Empty when no SIM is active or the phone-state permission is missing. */
@SuppressLint("MissingPermission")
internal fun activeSimCards(context: Context): List<SimCard> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val manager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
    // Android 15 throws here on devices without telephony.
    return runCatching { manager.activeSubscriptionInfoList }.getOrNull().orEmpty()
        .map { info ->
            SimCard(
                subscriptionId = info.subscriptionId,
                slotNumber = info.simSlotIndex + 1,
                label = (info.displayName ?: info.carrierName ?: "").toString().trim(),
            )
        }
        .sortedBy(SimCard::slotNumber)
}
