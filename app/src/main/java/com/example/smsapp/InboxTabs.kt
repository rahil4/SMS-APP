package com.example.smsapp

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The colours a group's top bar can take. The first is the usual blue, so choosing it is the way back to it. */
internal val GroupBarPalette = listOf(
    ContactColor("آبی", Color(0xFF1976D2)),
    ContactColor("سرمه‌ای", Color(0xFF1A237E)),
    ContactColor("لاجوردی", Color(0xFF0D47A1)),
    ContactColor("نفتی", Color(0xFF01579B)),
    ContactColor("یشمی", Color(0xFF00695C)),
    ContactColor("جنگلی", Color(0xFF1B5E20)),
    ContactColor("زیتونی", Color(0xFF33691E)),
    ContactColor("خرمایی", Color(0xFF5D4037)),
    ContactColor("زرشکی", Color(0xFF880E4F)),
    ContactColor("عنابی", Color(0xFFB71C1C)),
    ContactColor("دودی", Color(0xFF455A64)),
    ContactColor("ذغالی", Color(0xFF263238)),
    ContactColor("سبز کاجی", Color(0xFF1F493A)),
    ContactColor("هویجی", Color(0xFFEA8538)),
    ContactColor("کهربایی", Color(0xFFF7BD2F)),
    ContactColor("کرمی", Color(0xFFF2EAD2)),
    ContactColor("نعنایی", Color(0xFF8EC29B)),
    ContactColor("دریایی", Color(0xFF4BA8A4)),
)

/** The text and icons on the top bar. A light colour needs a dark one to be read. */
internal fun barContentColor(bar: Color): Color = if (bar.luminance() > 0.3f) Color(0xFF14181C) else Color.White

/**
 * The tabs at the bottom of the blue bar, from the right: the main tab, the default categories, one's own
 * groups, and the archive last of all, in the same scrolling row. The open main tab's menu opens on one more
 * tap; a category's menu opens on a hold of one second on its picture, so no picture wears an arrow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InboxTabs(
    groups: ConversationGroups,
    selected: InboxTab,
    unreadCounts: Map<InboxTab, Int>,
    isEnabled: Boolean,
    barColor: Color,
    onSelect: (InboxTab) -> Unit,
    onCreateGroup: () -> Unit,
    onAddConversations: (groupName: String) -> Unit,
) {
    val context = LocalContext.current
    var renamedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var deletedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var coloringTab by remember { mutableStateOf<InboxTab?>(null) }
    val contentColor = barContentColor(barColor)

    Row(
        Modifier
            .fillMaxWidth()
            .background(barColor)
            .clipToBounds()
            // On a phone that lies on its side, the buttons of Android can be at the end of the bar, as for the title above it.
            .windowInsetsPadding(TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal))
            .height(IntrinsicSize.Min)
            .alpha(if (isEnabled) 1f else 0.5f),
    ) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 4.dp)) {
            LabelTab(
                label = if (groups.isMainWithoutGroups) "اصلی" else "همه",
                icon = {
                    InboxGlyph(
                        tint = tabColor(selected == InboxTab.Main, contentColor),
                        modifier = Modifier.size(26.dp),
                    )
                },
                unreadCount = unreadCounts[InboxTab.Main] ?: 0,
                isSelected = selected == InboxTab.Main,
                isEnabled = isEnabled,
                contentColor = contentColor,
                onSelect = { onSelect(InboxTab.Main) },
            ) { close ->
                if (groups.names.isNotEmpty()) {
                    SwitchItem("گفتگوهای گروه‌ها را نشان نده", groups.isMainWithoutGroups) {
                        ConversationGroupsRepository.setMainWithoutGroups(context, it)
                    }
                }
                SwitchItem("فقط خوانده‌نشده‌ها", groups.isUnreadOnly(InboxTab.Main)) {
                    ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Main), it)
                }
                MenuItem("گروه جدید") { close(); onCreateGroup() }
            }
            InboxTab.defaultCategories.filter { groups.isVisible(it) }.forEach { tab ->
                key(InboxTab.id(tab)) {
                    LabelTab(
                        label = InboxTab.label(tab),
                        icon = { tabGlyph(tab, groups, tabColor(selected == tab, contentColor), Modifier.size(26.dp)) },
                        unreadCount = unreadCounts[tab] ?: 0,
                        isMuted = groups.isMuted(tab),
                        isSelected = selected == tab,
                        isEnabled = isEnabled,
                        menuOnLongPress = true,
                        contentColor = contentColor,
                        onSelect = { onSelect(tab) },
                    ) { close ->
                        SwitchItem("بی‌صدا", groups.isMuted(tab)) { ConversationGroupsRepository.setMuted(context, InboxTab.id(tab), it) }
                        SwitchItem("فقط خوانده‌نشده‌ها", groups.isUnreadOnly(tab)) {
                            ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(tab), it)
                        }
                        MenuItem("رنگ نوار") { close(); coloringTab = tab }
                    }
                }
            }
            groups.names.forEachIndexed { index, name ->
                key(name) {
                  if (groups.isVisible(InboxTab.Group(name))) {
                    LabelTab(
                        label = name,
                        icon = { tabGlyph(InboxTab.Group(name), groups, tabColor(selected == InboxTab.Group(name), contentColor), Modifier.size(26.dp)) },
                        unreadCount = unreadCounts[InboxTab.Group(name)] ?: 0,
                        isMuted = name in groups.mutedNames,
                        isSelected = selected == InboxTab.Group(name),
                        isEnabled = isEnabled,
                        position = index,
                        menuOnLongPress = true,
                        contentColor = contentColor,
                        onSelect = { onSelect(InboxTab.Group(name)) },
                    ) { close ->
                        MenuItem("افزودن گفتگو") { close(); onAddConversations(name) }
                        SwitchItem("بی‌صدا", name in groups.mutedNames) { ConversationGroupsRepository.setMuted(context, name, it) }
                        SwitchItem("فقط خوانده‌نشده‌ها", groups.isUnreadOnly(InboxTab.Group(name))) {
                            ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Group(name)), it)
                        }
                        MenuItem("تغییر نام") { close(); renamedGroup = name }
                        MenuItem("رنگ نوار") { close(); coloringTab = InboxTab.Group(name) }
                        // The menu stays open for these two, because the tab can have more than one place to go.
                        MenuItem("بردن به راست", enabled = index > 0) {
                            ConversationGroupsRepository.moveGroup(context, name, towardsFirst = true)
                        }
                        MenuItem("بردن به چپ", enabled = index < groups.names.lastIndex) {
                            ConversationGroupsRepository.moveGroup(context, name, towardsFirst = false)
                        }
                        MenuItem("حذف گروه", color = MaterialTheme.colorScheme.error) { close(); deletedGroup = name }
                    }
                  }
                }
            }
        // The archive stands with the categories, last in the same row; a picture leaves room for them.
        val isArchiveSelected = selected == InboxTab.Archive
        val archivedCount = unreadCounts[InboxTab.Archive] ?: 0
        var isArchiveMenuOpen by remember { mutableStateOf(false) }
        Box {
            Tab(
                isSelected = isArchiveSelected,
                isEnabled = isEnabled,
                onClick = { if (isArchiveSelected) isArchiveMenuOpen = true else onSelect(InboxTab.Archive) },
                onClickLabel = if (isArchiveSelected) "بازکردن منو" else null,
                contentColor = contentColor,
            ) {
                Box {
                    ArchiveGlyph(
                        tint = tabColor(isArchiveSelected, contentColor),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp).size(26.dp)
                            .semantics { contentDescription = "بایگانی" },
                    )
                    if (archivedCount > 0) UnreadBadge(archivedCount, isMuted = false, Modifier.align(Alignment.TopEnd))
                }
            }
            DropdownMenu(expanded = isArchiveMenuOpen, onDismissRequest = { isArchiveMenuOpen = false }) {
                SwitchItem("فقط خوانده‌نشده‌ها", groups.isUnreadOnly(InboxTab.Archive)) {
                    ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Archive), it)
                }
            }
        }
        }
    }

    renamedGroup?.let { name ->
        GroupNameDialog(
            title = "تغییر نام گروه",
            confirmLabel = "ذخیره",
            initialName = name,
            initialIconId = groups.icons[name] ?: DEFAULT_CATEGORY_ICON_ID,
            onConfirm = { newName, iconId ->
                ConversationGroupsRepository.renameGroup(context, name, newName, iconId).also { isRenamed ->
                    if (isRenamed) {
                        renamedGroup = null
                        onSelect(InboxTab.Group(newName.trim()))
                    }
                }
            },
            onDismiss = { renamedGroup = null },
        )
    }
    deletedGroup?.let { name ->
        AlertDialog(
            onDismissRequest = { deletedGroup = null },
            title = { Text("حذف گروه «$name»؟") },
            text = { Text("فقط خود گروه حذف می‌شود. گفتگوهای آن با همهٔ پیام‌هایشان می‌مانند.") },
            confirmButton = {
                TextButton(onClick = {
                    deletedGroup = null
                    onSelect(InboxTab.Main)
                    ConversationGroupsRepository.deleteGroup(context, name)
                }) { Text("حذف گروه", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletedGroup = null }) { Text("لغو") } },
        )
    }
    coloringTab?.let { tab ->
        val usual = GroupBarPalette.first().color
        GroupColorDialog(
            selected = groups.colors[InboxTab.id(tab)]?.let { Color(it) } ?: usual,
            onSelect = { color ->
                ConversationGroupsRepository.setGroupColor(context, InboxTab.id(tab), color.takeIf { it != usual }?.toArgb())
                coloringTab = null
            },
            onDismiss = { coloringTab = null },
        )
    }
}

private fun tabColor(isSelected: Boolean, content: Color) = content.copy(alpha = if (isSelected) 1f else 0.8f)

/** Asks for the colour of a group's top bar. */
@Composable
internal fun GroupColorDialog(selected: Color, onSelect: (Color) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رنگ نوار گروه") },
        text = {
            // On a short screen the last rows of the palette would sit below the dialog, where no tap can reach them.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GroupBarPalette.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { option ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .selectable(selected = option.color == selected, role = Role.RadioButton) { onSelect(option.color) }
                                    .semantics { contentDescription = option.name },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (option.color == selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = barContentColor(option.color))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } },
    )
}

/** A tab with a name and a [menu]. It comes into view when it is selected, and when it moves to another [position]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LabelTab(
    label: String,
    unreadCount: Int,
    isSelected: Boolean,
    isEnabled: Boolean,
    contentColor: Color,
    onSelect: () -> Unit,
    isMuted: Boolean = false,
    position: Int = 0,
    /** A group's tab: its menu opens on a 1-second hold on its picture instead of a tap, and it wears no arrow. */
    menuOnLongPress: Boolean = false,
    /** When the tab wears a picture instead of its words, the words become its name for screen readers. */
    icon: (@Composable () -> Unit)? = null,
    menu: @Composable (close: () -> Unit) -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val inView = remember { BringIntoViewRequester() }
    LaunchedEffect(isSelected, position) {
        if (isSelected) {
            // Until the next frame, the tab has its old size and place.
            withFrameNanos {}
            inView.bringIntoView()
        }
    }
    Box(Modifier.bringIntoViewRequester(inView)) {
        Tab(
            isSelected = isSelected,
            isEnabled = isEnabled,
            onClick = if (menuOnLongPress) onSelect else ({ if (isSelected) isMenuOpen = true else onSelect() }),
            onClickLabel = if (isSelected && !menuOnLongPress) "بازکردن منو" else null,
            onLongPress = if (menuOnLongPress) ({ if (!isSelected) onSelect(); isMenuOpen = true }) else null,
            onLongClickLabel = if (menuOnLongPress) "بازکردن منو" else null,
            contentColor = contentColor,
        ) {
            if (icon != null) {
                Box(Modifier.semantics { contentDescription = label }) { icon() }
            } else {
                Text(
                    label,
                    modifier = Modifier.widthIn(max = 140.dp),
                    color = tabColor(isSelected, contentColor),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unreadCount > 0) UnreadBadge(unreadCount, isMuted, Modifier.padding(start = 5.dp))
            if (isSelected && !menuOnLongPress) Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(20.dp), tint = contentColor)
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) { menu { isMenuOpen = false } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tab(
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    onClickLabel: String? = null,
    /** A hold of this long instead of a tap. Only a group's tab asks for one; see [LabelTab]. */
    onLongPress: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    contentColor: Color = Color.White,
    content: @Composable () -> Unit,
) {
    val originalViewConfiguration = LocalViewConfiguration.current
    val holdViewConfiguration = remember(originalViewConfiguration) {
        object : ViewConfiguration by originalViewConfiguration {
            override val longPressTimeoutMillis: Long = 1_000L
        }
    }
    if (onLongPress != null) {
        CompositionLocalProvider(LocalViewConfiguration provides holdViewConfiguration) {
            TabSurface(
                isSelected = isSelected,
                contentColor = contentColor,
                press = Modifier.combinedClickable(
                    enabled = isEnabled,
                    onClickLabel = onClickLabel,
                    onLongClickLabel = onLongClickLabel,
                    role = Role.Tab,
                    onClick = onClick,
                    onLongClick = onLongPress,
                ),
                content = content,
            )
        }
    } else {
        TabSurface(
            isSelected = isSelected,
            contentColor = contentColor,
            press = Modifier.clickable(enabled = isEnabled, onClickLabel = onClickLabel, role = Role.Tab, onClick = onClick),
            content = content,
        )
    }
}

@Composable
private fun TabSurface(
    isSelected: Boolean,
    contentColor: Color,
    press: Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxHeight()
            .heightIn(min = 40.dp)
            .then(press)
            .semantics { selected = isSelected }
            .drawBehind {
                if (!isSelected) return@drawBehind
                val inset = 7.dp.toPx()
                val thickness = 3.dp.toPx()
                // Its lower half is outside of the bar and not to be seen, so only the upper corners are round.
                drawRoundRect(
                    color = contentColor,
                    topLeft = Offset(inset, size.height - thickness),
                    size = Size(size.width - 2 * inset, 2 * thickness),
                    cornerRadius = CornerRadius(thickness),
                )
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

/** The messages of a muted group are counted too, but do not call for attention. */
@Composable
private fun UnreadBadge(count: Int, isMuted: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .background(if (isMuted) Color(0xFF90A4AE) else AccentGreen, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 12.sp,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
        )
    }
}

/** The menu stays open, so that one sees the switch move. */
@Composable
private fun SwitchItem(label: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = { onChange(!isOn) },
        modifier = Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(isOn)
        },
        trailingIcon = { Switch(checked = isOn, onCheckedChange = null, modifier = Modifier.scale(0.75f)) },
    )
}

/** [onConfirm] tells whether the name can be used. The picture is picked among the generic ones. */
@Composable
internal fun GroupNameDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialIconId: String = DEFAULT_CATEGORY_ICON_ID,
    onConfirm: (String, String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialName, selection = TextRange(initialName.length)))
    }
    var selectedIcon by rememberSaveable { mutableStateOf(initialIconId) }
    fun confirm() {
        if (!onConfirm(name.text, selectedIcon)) Toast.makeText(context, "نام گروه خالی، تکراری یا رزروشده است.", Toast.LENGTH_SHORT).show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            val focusRequester = remember { FocusRequester() }
            // The content of a dialog is composed on its own, so outside of it the field may not be there yet.
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.focusRequester(focusRequester),
                    label = { Text("نام گروه") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    singleLine = true,
                )
                Text("آیکون", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenericCategoryIcons.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { option ->
                                val isSelected = option.id == selectedIcon
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .then(if (isSelected) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
                                        .selectable(selected = isSelected, role = Role.RadioButton) { selectedIcon = option.id }
                                        .semantics { contentDescription = option.label },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    option.glyph(
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = ::confirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } },
    )
}

/** Asks for the group of some conversations. Their present one is marked if they all have the same. */
@Composable
internal fun AssignGroupDialog(
    groups: ConversationGroups,
    addresses: Set<String>,
    onAssign: (groupName: String?) -> Unit,
    onCreateGroup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val presentGroups = addresses.map { groups.groupOf[conversationKey(it)] }.distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (addresses.size == 1) "گروه گفتگو" else "گروه ${addresses.size} گفتگو") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // Automatic follows the messages; «بدون گروه» is the user's word that it belongs nowhere.
                val choices: List<Pair<String?, String>> = listOf(null to "خودکار", InboxTab.NONE_ID to "بدون گروه") +
                    InboxTab.defaultCategories.map { InboxTab.id(it) to InboxTab.label(it) } +
                    groups.names.map { it to it }
                choices.forEach { (value, label) ->
                    val isPresent = presentGroups == listOf(value)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = isPresent, role = Role.RadioButton) { onAssign(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isPresent, onClick = null)
                        val tab = value?.let { InboxTab.fromId(it) } ?: value?.let { InboxTab.Group(it) }
                        if (tab != null) {
                            tabGlyph(tab, groups, MaterialTheme.colorScheme.onSurface, Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        } else {
                            Text(label, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onCreateGroup),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        "گروه جدید",
                        Modifier.padding(start = 10.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } },
    )
}

/**
 * The page on which a group is filled. It has all conversations that are not in the group yet. One that is in another group or in the
 * archive moves from there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddToGroupScreen(
    groupName: String,
    groups: ConversationGroups,
    conversations: List<Conversation>,
    onAdd: (addresses: Set<String>) -> Unit,
    onClose: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val drafts = Drafts.all(LocalContext.current, inTrash = false)
    var query by rememberSaveable { mutableStateOf("") }
    var selectedKeys by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    val candidates = remember(conversations, drafts, groups, groupName) {
        conversations.withDrafts(drafts).filter { it.isArchived || groups.groupOf[it.key] != groupName }
    }
    val found = remember(candidates, query) {
        val text = normalizeSmsSearchText(query)
        if (text.isEmpty()) candidates else candidates.filter { it.matchesPerson(text) || it.matchesPreview(text) }
    }

    BackHandler(onBack = onClose)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.ime),
        topBar = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TopAppBar(
                    title = {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White, textDirection = TextDirection.Content),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (query.isEmpty()) Text("نام، شماره یا متن", color = Color.White.copy(alpha = 0.65f))
                                    innerTextField()
                                }
                            },
                        )
                    },
                    actions = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن افزودن گفتگو", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary),
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                item(key = "hint") {
                    when {
                        candidates.isEmpty() -> EmptyMessage("گفتگوی دیگری برای افزودن نیست.")
                        found.isEmpty() -> EmptyMessage("گفتگویی با این عبارت پیدا نشد.")
                        else -> Text(
                            "گفتگوهایی را که باید در «$groupName» باشند لمس کنید.",
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                items(found, key = { "conversation-${it.key}" }) { conversation ->
                    val isSelected = conversation.key in selectedKeys
                    ConversationRow(
                        conversation = conversation,
                        isSelected = isSelected,
                        sidePadding = 8.dp,
                        note = groups.placeOf(conversation),
                        modifier = Modifier.toggleable(value = isSelected, role = Role.Checkbox) {
                            selectedKeys = if (it) selectedKeys + conversation.key else selectedKeys - conversation.key
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp).padding(start = 16.dp, end = 72.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    )
                }
            }
            if (selectedKeys.isNotEmpty()) {
                PickedBar(
                    title = "${selectedKeys.size} گفتگو انتخاب شد",
                    names = candidates.filter { it.key in selectedKeys }.map { it.displayName ?: it.address },
                    actionLabel = "افزودن",
                    onAction = { onAdd(selectedKeys) },
                )
            }
        }
    }
}
