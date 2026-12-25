package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * One saved text size: what pinching chose on one screen, from half to three times the normal size. The list and the
 * conversation each keep their own store, so a pinch in one never moves the other.
 */
internal class FontZoomStore(private val key: String) {
    val scale = mutableStateOf(1f)

    fun load(context: Context) {
        val preferences = preferences(context)
        // Older versions saved a single number shared by both screens; both stores start from it, so nobody's chosen
        // size resets on update.
        val saved = if (preferences.contains(key)) preferences.getFloat(key, 1f) else preferences.getFloat(LEGACY_KEY, 1f)
        scale.value = saved.coerceIn(FontZoom.Min, FontZoom.Max)
    }

    /** Called while the fingers move; the preferences hear about it only when the pinch ends. */
    fun zoomBy(factor: Float) {
        scale.value = (scale.value * factor).coerceIn(FontZoom.Min, FontZoom.Max)
    }

    fun persist(context: Context) {
        preferences(context).edit().putFloat(key, scale.value).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private companion object {
        const val PREFERENCES_NAME = "font_zoom"
        const val LEGACY_KEY = "scale"
    }
}

/** The two zooms of the app: each screen pinches on its own and remembers its own size. */
internal object FontZoom {
    const val Min = 0.5f
    const val Max = 3f

    /** The messages page: the contact's name and the preview under it. */
    val list = FontZoomStore("list")

    /** The conversation: the message bubbles. */
    val thread = FontZoomStore("thread")

    fun load(context: Context) {
        list.load(context)
        thread.load(context)
    }
}

/**
 * Two fingers pressed apart make this store's texts bigger, pressed together smaller. Only a real pinch is taken — one
 * finger is left to scroll the list as always.
 */
internal fun Modifier.pinchToZoomFont(context: Context, store: FontZoomStore): Modifier = pointerInput(store) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var lastSpread: Float? = null
        var pinched = false
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) {
                if (pinched) store.persist(context)
                break
            }
            if (pressed.size < 2) {
                // One finger is scrolling, not zooming; a later pinch starts its measure anew.
                lastSpread = null
                continue
            }
            val spread = (pressed[0].position - pressed[1].position).getDistance()
            if (spread <= 0f) continue
            lastSpread?.let { previous ->
                if (previous > 0f) {
                    store.zoomBy(spread / previous)
                    pinched = true
                }
            }
            lastSpread = spread
            // Two fingers are at work, so the list keeps still.
            pressed.forEach { it.consume() }
        }
    }
}
