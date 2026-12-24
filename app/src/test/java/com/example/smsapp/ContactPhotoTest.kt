package com.example.smsapp

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.ui.test.onAllNodesWithContentDescription
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowContentResolver
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import android.graphics.Bitmap

/** A contact that has a picture shows it in the circle where the list would otherwise show its first letters. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContactPhotoTest : AppTest() {
    private val address = addresses(1).first()
    private val photoUri = Uri.parse("content://test.photo/contact/1")

    // Before the activity starts, so the very first list load already sees the picture.
    init {
        val png = ByteArrayOutputStream().also { stream ->
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, stream)
        }.toByteArray()
        ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, FakeContactsProvider(address, photoUri))
        shadowOf(world.context.contentResolver).registerInputStream(photoUri, ByteArrayInputStream(png))
        world.seed(address, "سلام")
    }

    @Test
    fun aContactWithAPictureShowsItInsteadOfInitials() {
        settle()
        val deadline = System.currentTimeMillis() + 6_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodesWithContentDescription(address).fetchSemanticsNodes().isEmpty()
        ) {
            Thread.sleep(100)
            rule.waitForIdle()
        }
        if (rule.onAllNodesWithContentDescription(address).fetchSemanticsNodes().isEmpty()) {
            fail("the picture of $address never came on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
        }
    }
}

/** The contacts provider, answering only the number the test cares about: it has a picture and no name. */
private class FakeContactsProvider(private val wantedNumber: String, private val photoUri: Uri) : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val columns = projection ?: arrayOf(ContactsContract.Contacts._ID)
        val cursor = MatrixCursor(columns)
        val filter = uri.lastPathSegment
        if (filter != null && Uri.decode(filter) == wantedNumber) {
            cursor.addRow(
                columns.map { column ->
                    if (column == ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI) photoUri.toString() else null
                },
            )
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/contact"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
