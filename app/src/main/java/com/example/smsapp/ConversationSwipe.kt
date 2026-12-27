package com.example.smsapp

import android.content.Context
import androidx.compose.ui.res.stringResource
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The part of a bar that a released row leaves uncovered. The bar's icon is centred in it. */
private val ButtonWidth = 64.dp

/** What a side of a conversation row does; chosen per side in the settings. */
internal enum class SwipeAction(val label: String) {
    Delete("حذف"),
    Archive("آرشیو"),
    Call("تماس"),
}

/** Which action each side of a row runs, stored on this device only. */
internal object SwipePreferences {
    private const val PREFERENCES_NAME = "swipe_preferences"
    private const val RIGHT_KEY = "drag_right_action"
    private const val LEFT_KEY = "drag_left_action"

    /** Pulling the row to the right uncovers its left side; pulling it to the left uncovers the right side. */
    fun dragRight(context: Context): SwipeAction = read(context, RIGHT_KEY, SwipeAction.Delete)

    fun dragLeft(context: Context): SwipeAction = read(context, LEFT_KEY, SwipeAction.Call)

    fun setDragRight(context: Context, action: SwipeAction) = write(context, RIGHT_KEY, action)

    fun setDragLeft(context: Context, action: SwipeAction) = write(context, LEFT_KEY, action)

    private fun read(context: Context, key: String, fallback: SwipeAction): SwipeAction {
        val stored = preferences(context).getString(key, null) ?: return fallback
        return SwipeAction.values().firstOrNull { it.name == stored } ?: fallback
    }

    private fun write(context: Context, key: String, action: SwipeAction) {
        preferences(context).edit().putString(key, action.name).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}

/**
 * Textra's swipe: the row follows the finger and uncovers [leftBar] or [rightBar]. A released row stays open by the width of the
 * bar's button, which does the work on a tap. Pulled or flicked past [triggerDistance], the release runs [onFarSwipe] instead —
 * the bar darkens while the finger is that far, so the coming action is visible before the release.
 */
@Composable
internal fun SwipeRow(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    enabled: Boolean,
    leftBar: (@Composable (armed: Boolean) -> Unit)?,
    rightBar: (@Composable (armed: Boolean) -> Unit)?,
    onFarSwipe: (pulledRight: Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val buttonWidth = with(LocalDensity.current) { ButtonWidth.toPx() }
    // Two and a half buttons from the middle: far enough to mean the action, close enough to reach with one pull.
    val triggerDistance = buttonWidth * 2.5f
    // Both are positive when the row is pulled to the right.
    var offset by remember { mutableFloatStateOf(0f) }
    var restingOffset by remember { mutableFloatStateOf(0f) }
    val pulledTo by remember { derivedStateOf { sign(offset) } }
    val armed by remember { derivedStateOf { abs(offset) >= triggerDistance } }

    val dragState = rememberDraggableState { delta ->
        // Pushing an open row back only closes it. The other bar takes a swipe of its own.
        val min = if (rightBar == null || restingOffset > 0f) 0f else Float.NEGATIVE_INFINITY
        val max = if (leftBar == null || restingOffset < 0f) 0f else Float.POSITIVE_INFINITY
        offset = (offset + delta).coerceIn(min, max)
    }

    // Counts as a drag, so a finger that catches the moving row takes over from the animation.
    suspend fun settle(target: Float, velocity: Float = 0f) {
        restingOffset = target
        dragState.drag { animate(offset, target, velocity) { value, _ -> offset = value } }
    }

    LaunchedEffect(isOpen) {
        if (!isOpen && restingOffset != 0f) settle(0f)
    }
    if (isOpen) BackHandler { onOpenChange(false) }
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    DisposableEffect(Unit) {
        onDispose { currentOnOpenChange(false) }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .clipToBounds()
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStarted = { onOpenChange(true) },
                onDragStopped = { velocity ->
                    // Where the row would drift in a tenth of a second, so a short flick counts as much as a long pull.
                    val drift = offset + velocity * 0.1f
                    val side = sign(offset)
                    if (side != 0f && abs(drift) >= triggerDistance) {
                        onFarSwipe(side > 0f)
                        onOpenChange(false)
                        settle(0f)
                    } else {
                        val staysOpen = drift * side > buttonWidth / 2
                        onOpenChange(staysOpen)
                        if (staysOpen) settle(buttonWidth * side, velocity) else settle(0f)
                    }
                },
            )
            .drawWithContent {
                drawContent()
                if (offset != 0f) {
                    drawRect(Color(0xFF111111), size = Size(size.width, 1f))
                    drawRect(Color(0xFF181818), topLeft = Offset(0f, size.height - 1f), size = Size(size.width, 1f))
                }
            },
    ) {
        val bar = if (pulledTo > 0f) leftBar else if (pulledTo < 0f) rightBar else null
        if (bar != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(Modifier.matchParentSize()) { bar(armed) }
            }
        }
        Box(
            Modifier
                .absoluteOffset { IntOffset(offset.roundToInt(), 0) }
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            content()
        }
    }
}

/** The left bar. The first tap opens the trash can, the second one deletes; pulled further, it counts the messages. */
@Composable
internal fun DeleteBar(address: String, isOpen: Boolean, armed: Boolean, onDelete: () -> Unit) {
    val context = LocalContext.current
    var isLidOpen by remember(isOpen) { mutableStateOf(false) }
    val lidAngle by animateFloatAsState(if (isLidOpen) 90f else 0f, label = "trash can lid")
    val messageCount by produceState(0, address) {
        value = withContext(Dispatchers.IO) { SmsRepository.messageCount(context, address) }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary)) {
        BarButton(onClick = { if (isLidOpen) onDelete() else isLidOpen = true }) {
            val description = stringResource(if (isLidOpen) R.string.swipe_delete_confirm else R.string.swipe_delete_conversation)
            Canvas(Modifier.size(24.dp).semantics { contentDescription = description }) {
                scale(size.width / 24f, pivot = Offset.Zero) {
                    drawPath(TrashCan, Color.White)
                    // Open, the lid stands upright beside the can.
                    rotate(lidAngle, pivot = Offset(12f, 14f)) { drawPath(TrashCanLid, Color.White) }
                }
            }
        }
        if (messageCount > 0) {
            Column(Modifier.align(Alignment.CenterStart).padding(start = 77.dp)) {
                Text(messageCount.toString(), color = Color.White, fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Light)
                Text(stringResource(R.string.message_word), color = Color(0xFFB2D8FF), fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        // Far enough with the finger: the release deletes without the second tap. It darkens the whole bar.
        if (armed) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f)))
    }
}

/** A bar with a button that acts at once. Far enough with the finger, the release presses it. */
@Composable
internal fun ActionBar(armed: Boolean, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(AccentGreen), contentAlignment = Alignment.CenterEnd) {
        BarButton(onClick, icon)
        // Far enough with the finger, the release presses the button.
        if (armed) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f)))
    }
}

@Composable
private fun BarButton(onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        Modifier.width(ButtonWidth).fillMaxHeight().clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

// Material's "delete" icon in two parts, on its 24-unit grid.
private val TrashCan = addPathNodes("M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12z").toPath()
private val TrashCanLid = addPathNodes("M19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z").toPath()
