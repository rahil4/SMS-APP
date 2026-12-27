package com.example.smsapp

import android.content.ClipData
import androidx.compose.ui.res.stringResource
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.telephony.SmsManager
import android.text.SpannableString
import android.text.format.DateFormat
import android.text.style.URLSpan
import android.text.util.Linkify
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The same insets Material's top app bar uses. */
internal val headerInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

private val OutgoingBubbleColor = Color(0xFF333333)
private val DateLineColor = Color(0xFF7B828C)
private val ComposerIconColor = Color(0xFFBDBDBD)
private val ComposerDisabledColor = Color(0xFF424242)
private val PlaceholderColor = Color(0xFF757575)

private const val DATE_LINE_GAP_MILLIS = 5 * 60 * 1000L
private const val LINK_TAG = "link"
private const val NUMBER_TAG = "number"

private val MessageTextStyle = TextStyle(
    color = Color.White,
    fontSize = 20.sp,
    fontWeight = FontWeight.Light,
    textDirection = TextDirection.Content,
)

@Composable
internal fun ThreadTopBar(
    title: String,
    subtitle: String?,
    initials: String,
    color: Color,
    onBack: () -> Unit,
    onShowDetails: (() -> Unit)?,
    address: String? = null,
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalContentColor provides Color.White,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(color)
                .windowInsetsPadding(headerInsets)
                .height(56.dp)
                .then(if (onShowDetails != null) Modifier.clickable(onClick = onShowDetails) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            ContactInitials(initials, 36.dp, address)
            Column(Modifier.weight(1f).padding(start = 12.dp, end = if (onShowDetails != null) 4.dp else 16.dp)) {
                ContactTitle(title)
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Light,
                            textDirection = TextDirection.Ltr,
                        ),
                    )
                }
            }
            if (onShowDetails != null) {
                IconButton(onClick = onShowDetails) {
                    Icon(AppIcons.ChevronDown, contentDescription = stringResource(R.string.contact_details))
                }
            }
        }
    }
}

/** Fills the width, so a Persian name sits on the right and a Latin name or number on the left. */
@Composable
internal fun ContactTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier.fillMaxWidth(),
        style = TextStyle(
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Light,
            textDirection = TextDirection.Content,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun ContactInitials(initials: String, size: Dp, address: String? = null) {
    val context = LocalContext.current
    val photo by produceState<Bitmap?>(initialValue = null, address) {
        if (address != null) {
            value = withContext(Dispatchers.IO) { loadContactPhoto(context, address) }
        }
    }
    Box(
        modifier = Modifier.size(size).border(0.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val picture = photo
        if (picture != null) {
            Image(
                bitmap = picture.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.matchParentSize().clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(initials, style = TextStyle(color = Color.White, fontSize = with(LocalDensity.current) { (size * 0.42f).toSp() }))
        }
    }
}

/** [items] is null until the conversation has loaded. What is typed is the draft of [draftAddress]. */
@Composable
internal fun ThreadScreen(
    address: String?,
    draftAddress: String,
    isInTrash: Boolean,
    contactName: String?,
    contactColor: Color,
    items: List<SmsItem>?,
    loadError: String?,
    simCards: List<SimCard>,
    selectedRecipients: List<RecipientContact>,
    selectedMessageIds: Set<Long>,
    onPickContact: () -> Unit,
    onRemoveRecipient: (String) -> Unit,
    onToggleMessageSelection: (Long) -> Unit,
    onLongPressMessage: (Long) -> Unit,
    onSend: (addresses: List<String>, body: String, subscriptionId: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Every letter is stored right away, so the text is there again in whatever way this screen was left.
    fun draft() = Drafts.get(context, draftAddress, isInTrash)
    val message = draft()?.text.orEmpty()
    var chosenSubscriptionId by rememberSaveable(conversationKey(draftAddress)) { mutableStateOf(draft()?.subscriptionId) }
    val messages = items.orEmpty()
    val sim = remember(simCards, chosenSubscriptionId, messages) { sendingSim(simCards, chosenSubscriptionId, messages) }

    Column(modifier) {
        if (address == null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.recipients),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onPickContact) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_recipient))
                    }
                }
                if (selectedRecipients.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectedRecipients.forEach { selectedRecipient ->
                            SelectedRecipientChip(
                                recipient = selectedRecipient,
                                onRemove = { onRemoveRecipient(selectedRecipient.number) },
                            )
                        }
                    }
                }
            }
        }
        if (selectedMessageIds.isNotEmpty()) {
            Text(
                stringResource(R.string.select_more_hint),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            if (address != null && items != null && items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.start_conversation_with), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            address,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else if (address != null && items == null && loadError != null) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(loadError, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else {
                MessageList(
                    address = address,
                    messages = messages,
                    simCards = simCards,
                    contactColor = contactColor,
                    selectedMessageIds = selectedMessageIds,
                    onToggleMessageSelection = onToggleMessageSelection,
                    onLongPressMessage = onLongPressMessage,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            Composer(
                message = message,
                onMessageChange = { Drafts.set(context, draftAddress, it, chosenSubscriptionId, isInTrash) },
                recipientName = if (address != null) contactName else selectedRecipients.singleOrNull()?.name,
                sim = sim,
                canChangeSim = simCards.size > 1,
                onChangeSim = {
                    val next = simCards[(simCards.indexOf(sim) + 1) % simCards.size]
                    chosenSubscriptionId = next.subscriptionId
                    Drafts.set(context, draftAddress, draft()?.text.orEmpty(), next.subscriptionId, isInTrash)
                    Toast.makeText(context, context.getString(R.string.send_via_sim, describeSim(context, next)), Toast.LENGTH_SHORT).show()
                },
                canSend = message.isNotBlank() && (address != null || selectedRecipients.isNotEmpty()),
                onSend = {
                    val targets = if (address != null) {
                        listOf(address)
                    } else {
                        selectedRecipients.map { it.number.trim() }.filter(String::isNotBlank).distinct()
                    }
                    // Once it is sent the draft is gone, so a second tap that follows at once has nothing to send.
                    val body = draft()?.text.orEmpty().trim()
                    if (body.isNotEmpty()) onSend(targets, body, sim?.subscriptionId)
                },
            )
        }
    }
}

/** The SIM the next message leaves from: the user's pick, else the one last used here, else the phone's default. */
private fun sendingSim(simCards: List<SimCard>, chosenSubscriptionId: Int?, messages: List<SmsItem>): SimCard? {
    fun find(subscriptionId: Int?) = simCards.firstOrNull { it.subscriptionId == subscriptionId }
    return find(chosenSubscriptionId)
        ?: messages.asReversed().firstNotNullOfOrNull { find(it.subscriptionId) }
        ?: find(SmsManager.getDefaultSmsSubscriptionId())
        ?: simCards.firstOrNull()
}

private fun describeSim(context: Context, sim: SimCard): String =
    listOf(LanguageSettings.localizedString(context, R.string.sim_card_label, sim.slotNumber), sim.label).filter(String::isNotBlank).joinToString(" · ")

@Composable
private fun MessageList(
    address: String?,
    messages: List<SmsItem>,
    simCards: List<SimCard>,
    contactColor: Color,
    selectedMessageIds: Set<Long>,
    onToggleMessageSelection: (Long) -> Unit,
    onLongPressMessage: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberSaveable(address, saver = LazyListState.Saver) { LazyListState() }
    val datedIds = remember(messages) { messagesWithDateLine(messages) }
    var tappedIds by remember(address) { mutableStateOf(emptySet<Long>()) }
    val newest = messages.lastOrNull()
    var seenNewestId by rememberSaveable(address) { mutableStateOf<Long?>(null) }
    LaunchedEffect(newest?.id) {
        if (newest == null) return@LaunchedEffect
        // Turning the phone or deleting the last message must not move the reader; a new message has a higher id.
        val isNew = seenNewestId.let { it != null && newest.id > it }
        seenNewestId = newest.id
        // Follow new messages, unless the reader has scrolled up and someone else wrote.
        if (isNew && (newest.isOutgoing || listState.firstVisibleItemIndex <= 1)) listState.animateScrollToItem(0)
    }

    // Reversed, so a conversation opens at its newest message without scrolling through all of it.
    LazyColumn(
        modifier = modifier.pinchToZoomFont(context, FontZoom.thread),
        state = listState,
        reverseLayout = true,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
    ) {
        items(messages.asReversed(), key = { it.id }) { item ->
            Column(Modifier.fillMaxWidth()) {
                if (item.id in datedIds || item.id in tappedIds) {
                    DateLine(item.date, simCards.firstOrNull { it.subscriptionId == item.subscriptionId })
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .align(if (item.isOutgoing) Alignment.End else Alignment.Start),
                    contentAlignment = if (item.isOutgoing) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    MessageBubble(
                        item = item,
                        color = if (item.isOutgoing) OutgoingBubbleColor else contactColor,
                        isSelected = item.id in selectedMessageIds,
                        opensLinks = selectedMessageIds.isEmpty(),
                        onClick = {
                            when {
                                selectedMessageIds.isNotEmpty() -> onToggleMessageSelection(item.id)
                                item.id in tappedIds -> tappedIds -= item.id
                                else -> tappedIds += item.id
                            }
                        },
                        onLongPress = { onLongPressMessage(item.id) },
                    )
                }
            }
        }
    }
}

/** The first message, then every one that used another SIM or came five minutes or more after the last date line. */
private fun messagesWithDateLine(messages: List<SmsItem>): Set<Long> {
    var lastDated: SmsItem? = null
    return messages.filter { item ->
        val previous = lastDated
        val isDated = previous == null ||
            item.subscriptionId != previous.subscriptionId ||
            abs(item.date - previous.date) >= DATE_LINE_GAP_MILLIS
        if (isDated) lastDated = item
        isDated
    }.mapTo(mutableSetOf()) { it.id }
}

@Composable
private fun DateLine(timestamp: Long, sim: SimCard?) {
    val context = LocalContext.current
    val style = TextStyle(
        color = DateLineColor,
        fontSize = 14.sp,
        fontWeight = FontWeight.Light,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Content,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Weighted, so with large text the date wraps instead of pushing the SIM off the screen.
        Text(
            remember(timestamp, DateCalendarStore.calendar.value, LanguageSettings.code) { formatMessageDate(context, timestamp) },
            Modifier.weight(1f, fill = false),
            style = style,
        )
        if (sim != null) {
            Spacer(Modifier.width(9.dp))
            SimBadge(sim.slotNumber, DateLineColor, 14.dp)
            Spacer(Modifier.width(6.dp))
            Text(sim.label, Modifier.widthIn(max = 120.dp), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatMessageDate(context: Context, timestamp: Long): String {
    val date = if (DateCalendarStore.calendar.value == DateCalendar.Jalali) {
        LanguageSettings.localizedString(context, R.string.thread_date_header, formatJalaliWeekday(timestamp), formatJalaliDate(timestamp))
    } else {
        val year = { time: Long -> Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.YEAR) }
        val fields = if (year(timestamp) == year(System.currentTimeMillis())) "EEEEMMMd" else "EEEEMMMdyyyy"
        val locale = if (LanguageSettings.isEnglish) Locale.ENGLISH else Locale.getDefault()
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, fields), locale).format(Date(timestamp))
    }
    return "$date • ${formatTime(timestamp)}"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    item: SmsItem,
    color: Color,
    isSelected: Boolean,
    opensLinks: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val text = remember(item.body) { withLinks(item.body) }
    // The number whose actions are on screen, if a tap just opened them.
    var actionNumber by remember { mutableStateOf<DetectedNumber?>(null) }
    val shape = if (item.isOutgoing) OutgoingBubbleShape else IncomingBubbleShape
    val startPadding = if (item.isOutgoing) 10.dp else 10.dp + BubbleShape.TailWidth
    val endPadding = if (item.isOutgoing) 10.dp + BubbleShape.TailWidth else 10.dp
    val textOrigin = with(LocalDensity.current) { Offset(startPadding.toPx(), 5.dp.toPx()) }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var pressPosition by remember { mutableStateOf(Offset.Zero) }
    val originalViewConfiguration = LocalViewConfiguration.current
    // A message's menu opens on a half-second press, like a conversation row's.
    val halfSecondViewConfiguration = remember(originalViewConfiguration) {
        object : ViewConfiguration by originalViewConfiguration {
            override val longPressTimeoutMillis: Long = 500L
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides halfSecondViewConfiguration) {
    Text(
        text,
        // Links are resolved from the press position rather than being clickable themselves, because a
        // clickable link would swallow the long press that starts selecting messages.
        modifier = Modifier
            .clip(shape)
            .background(color)
            .then(if (isSelected) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .pointerInput(Unit) {
                awaitEachGesture { pressPosition = awaitFirstDown(requireUnconsumed = false).position }
            }
            .combinedClickable(
                onClick = {
                    val position = pressPosition - textOrigin
                    val number = if (opensLinks) textLayout?.numberAt(position) else null
                    val link = if (number == null && opensLinks) textLayout?.linkAt(position) else null
                    when {
                        number?.kind == DetectedNumber.Kind.Phone -> actionNumber = number
                        // A card or an IBAN only ever gets copied: one tap, one obvious result.
                        number != null -> {
                            context.copyNumber(number.pasteText)
                            Toast.makeText(
                                context,
                                when (number.kind) {
                                    DetectedNumber.Kind.Iban -> context.getString(R.string.iban_copied)
                                    else -> context.getString(R.string.card_number_copied)
                                },
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        link == null -> onClick()
                        else -> try {
                            uriHandler.openUri(link)
                        } catch (_: Exception) {
                            Toast.makeText(context, context.getString(R.string.no_app_for_link), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onLongClick = onLongPress,
            )
            .padding(start = startPadding, top = 5.dp, end = endPadding, bottom = 5.dp),
        style = MessageTextStyle.copy(fontSize = MessageTextStyle.fontSize * FontZoom.thread.scale.value),
        onTextLayout = { textLayout = it },
    )
    }

    actionNumber?.let { number ->
        AlertDialog(
            onDismissRequest = { actionNumber = null },
            title = { Text(number.raw) },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                context.dial(number.digits)
                                actionNumber = null
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.call))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                context.copyNumber(number.digits)
                                actionNumber = null
                                Toast.makeText(context, context.getString(R.string.phone_number_copied), Toast.LENGTH_SHORT).show()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Copy, contentDescription = stringResource(R.string.copy))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { actionNumber = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Puts [digits] on the clipboard, ready to paste into a dialler or a bank app. */
private fun Context.copyNumber(digits: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(getString(R.string.number_word), digits))
}

private fun withLinks(body: String): AnnotatedString {
    val spannable = SpannableString(body)
    // No early return: a message without a link may still hold a number worth tapping.
    Linkify.addLinks(spannable, Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES)
    return buildAnnotatedString {
        append(body)
        spannable.getSpans(0, body.length, URLSpan::class.java).forEach { span ->
            val start = spannable.getSpanStart(span)
            val end = spannable.getSpanEnd(span)
            addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
            addStringAnnotation(LINK_TAG, span.url, start, end)
        }
        detectNumbers(body).forEach { hit ->
            val start = hit.range.first
            val end = hit.range.last + 1
            addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
            addStringAnnotation(NUMBER_TAG, hit.number.toAnnotation(), start, end)
        }
    }
}

private fun TextLayoutResult.numberAt(position: Offset): DetectedNumber? {
    val line = getLineForVerticalPosition(position.y)
    if (position.y !in getLineTop(line)..getLineBottom(line)) return null
    // A wrapped number makes its later lines shorter; judge against the whole
    // text box instead of this line, or a tap mid-number falls on "empty" ground.
    if (position.x !in 0f..size.width.toFloat()) return null
    val offset = getOffsetForPosition(position).coerceAtMost(layoutInput.text.length - 1)
    return layoutInput.text.getStringAnnotations(NUMBER_TAG, offset, offset)
        .firstOrNull()?.item?.let(::numberFromAnnotation)
}

private fun TextLayoutResult.linkAt(position: Offset): String? {
    val line = getLineForVerticalPosition(position.y)
    if (position.y !in getLineTop(line)..getLineBottom(line)) return null
    if (position.x !in getLineLeft(line)..getLineRight(line)) return null
    val offset = getOffsetForPosition(position)
    return layoutInput.text.getStringAnnotations(LINK_TAG, offset, offset).firstOrNull()?.item
}

/** Textra's bubble: a barely rounded rectangle with a small pointed tail near its bottom corner. */
private class BubbleShape(private val tailOnRight: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val tail = TailWidth.toPx()
        val left = if (tailOnRight) 0f else tail
        val right = if (tailOnRight) size.width - tail else size.width
        val body = Path().apply {
            addRoundRect(RoundRect(left, 0f, right, size.height, CornerRadius(2.dp.toPx())))
        }
        val edge = if (tailOnRight) right else left
        val pointer = Path().apply {
            moveTo(edge, size.height - 18.dp.toPx())
            lineTo(if (tailOnRight) size.width else 0f, size.height - 9.dp.toPx())
            lineTo(edge, size.height - 6.5.dp.toPx())
            close()
        }
        Outline.Generic(Path.combine(PathOperation.Union, body, pointer))
    }

    companion object {
        val TailWidth = 6.dp
    }
}

private val IncomingBubbleShape = BubbleShape(tailOnRight = false)
private val OutgoingBubbleShape = BubbleShape(tailOnRight = true)

@Composable
private fun Composer(
    message: String,
    onMessageChange: (String) -> Unit,
    recipientName: String?,
    sim: SimCard?,
    canChangeSim: Boolean,
    onChangeSim: () -> Unit,
    canSend: Boolean,
    onSend: () -> Unit,
) {
    val context = LocalContext.current
    val partCount = remember(message) {
        runCatching { SmsRepository.messagePartCount(context, message.trim()) }.getOrDefault(0)
    }
    val firstName = recipientName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() && normalizePhoneNumber(it) == null }
    val textStyle = MessageTextStyle.copy(textDirection = TextDirection.ContentOrRtl)
    // The cursor starts at the end, where a draft goes on. The text also changes without being typed: once it is sent, it is gone.
    var typed by remember { mutableStateOf(TextFieldValue(message, TextRange(message.length))) }
    val field = if (typed.text == message) typed else TextFieldValue(message, TextRange(message.length))
    SideEffect { typed = field }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            BasicTextField(
                value = field,
                onValueChange = { next ->
                    val isNewText = next.text != typed.text
                    typed = next
                    if (isNewText) onMessageChange(next.text)
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = textStyle,
                cursorBrush = SolidColor(Color.White),
                maxLines = 4,
                decorationBox = { innerTextField ->
                    Box(Modifier.heightIn(min = 48.dp).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (message.isEmpty()) {
                            Text(
                                if (firstName == null) stringResource(R.string.write_message_hint) else stringResource(R.string.message_to_name, firstName),
                                modifier = Modifier.fillMaxWidth(),
                                color = PlaceholderColor,
                                style = textStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // As wide as the row, so Persian text starts at the right edge instead of hugging the left.
                        Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { innerTextField() }
                    }
                },
            )
            if (message.isNotBlank()) {
                Text(
                    if (partCount > 1) stringResource(R.string.message_split_notice, partCount) else stringResource(R.string.one_message),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    color = PlaceholderColor,
                    style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                )
            }
        }
        if (sim != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(if (canChangeSim) Modifier.clickable(role = Role.Button, onClick = onChangeSim) else Modifier)
                    .semantics {
                        contentDescription = if (canChangeSim) context.getString(R.string.sim_changed_now, describeSim(context, sim)) else describeSim(context, sim)
                    },
                contentAlignment = Alignment.Center,
            ) {
                SimBadge(sim.slotNumber, ComposerIconColor, 20.dp)
            }
        }
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            IconButton(onClick = onSend, enabled = canSend) {
                Icon(
                    AppIcons.Send,
                    contentDescription = stringResource(R.string.send),
                    tint = if (canSend) Color.White else ComposerDisabledColor,
                )
            }
        }
    }
}

@Composable
private fun SimBadge(slotNumber: Int, color: Color, height: Dp) {
    Box(
        modifier = Modifier.size(height * 0.8f, height).background(color, SimCardShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            slotNumber.toString(),
            style = TextStyle(
                color = Color.Black,
                fontSize = with(LocalDensity.current) { (height * 0.78f).toSp() },
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

/** A SIM card outline: a rounded rectangle with its top-left corner cut off. */
private val SimCardShape = GenericShape { size, _ ->
    val cut = size.width * 0.36f
    val radius = size.width * 0.12f
    moveTo(cut, 0f)
    lineTo(size.width - radius, 0f)
    quadraticTo(size.width, 0f, size.width, radius)
    lineTo(size.width, size.height - radius)
    quadraticTo(size.width, size.height, size.width - radius, size.height)
    lineTo(radius, size.height)
    quadraticTo(0f, size.height, 0f, size.height - radius)
    lineTo(0f, cut)
    close()
}

@Composable
private fun SelectedRecipientChip(recipient: RecipientContact, onRemove: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                recipient.name.ifBlank { recipient.number },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "×",
                modifier = Modifier.clickable(onClick = onRemove).padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 18.sp,
            )
        }
    }
}
