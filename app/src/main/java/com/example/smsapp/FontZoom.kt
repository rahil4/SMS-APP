package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * How big the message texts are: what pinching chose, from half to three times the normal size. One number carries both the
 * list's preview and the messages of a conversation, and it is remembered between visits.
 */
internal object FontZoom {
    const val Min = 0.5f
    const val Max = 3f
    private const val PREFERENCES_NAME = "font_zoom"
    private const val KEY = "scale"

    val scale = mutableStateOf(1f)

    fun load(context: Context) {
        scale.value = preferences(context).getFloat(KEY, 1f).coerceIn(Min, Max)
    }

    /** Called while the fingers move; the preferences hear about it only when the pinch ends. */
    fun zoomBy(factor: Float) {
        scale.value = (scale.value * factor).coerceIn(Min, Max)
    }

    fun persist(context: Context) {
        preferences(context).edit().putFloat(KEY, scale.value).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}

/**
 * Two fingers pressed apart make the texts bigger, pressed together smaller. Only a real pinch is taken — one finger is left
 * to scroll the list as always.
 */
internal fun Modifier.pinchToZoomFont(context: Context): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var lastSpread: Float? = null
        var pinched = false
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) {
                if (pinched) FontZoom.persist(context)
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
                    FontZoom.zoomBy(spread / previous)
                    pinched = true
                }
            }
            lastSpread = spread
            // Two fingers are at work, so the list keeps still.
            pressed.forEach { it.consume() }
        }
    }
}
