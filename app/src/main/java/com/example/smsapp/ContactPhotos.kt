package com.example.smsapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap

/** Where the contact behind a phone number keeps its picture; null when it has none or the permission is missing. */
internal fun contactPhotoUri(context: Context, address: String): Uri? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        return null
    }
    val key = address.trim()
    if (key.isEmpty()) return null
    photoCache[key]?.let { return it.uri }
    val found = runCatching {
        context.contentResolver.query(
            Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(key)),
            arrayOf(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.takeIf(String::isNotBlank)?.let(Uri::parse) else null
        }
    }.getOrNull()
    photoCache[key] = CachedPhoto(found)
    return found
}

/** The picture itself, decoded; null when there is none or it cannot be read. */
internal fun loadContactPhoto(context: Context, address: String): Bitmap? =
    contactPhotoUri(context, address)?.let { uri ->
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
        }.getOrNull()
    }

/** A fresh test world should not inherit the pictures (or the blanks) another test remembered. */
internal fun clearContactPhotoCache() {
    photoCache.clear()
}

private class CachedPhoto(val uri: Uri?)

private val photoCache = ConcurrentHashMap<String, CachedPhoto>()
