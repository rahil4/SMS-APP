package com.example.smsapp

import android.widget.Toast
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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

/** A tab's name in the chosen language; one's own groups wear the name the user gave them. */
@Composable
internal fun localizedTabLabel(tab: InboxTab): String = when (tab) {
    is InboxTab.Group -> tab.name
    InboxTab.Main -> stringResource(R.string.tab_all)
    InboxTab.Chat -> stringResource(R.string.tab_chat)
    InboxTab.Bank -> stringResource(R.string.tab_bank)
    InboxTab.Systems -> stringResource(R.string.tab_systems)
    InboxTab.Archive -> stringResource(R.string.archive)
    InboxTab.Spam -> stringResource(R.string.spam)
}

/** A colour's name in the chosen language; the palettes themselves store one name per colour. */
@Composable
internal fun localizedColorName(name: String): String = when (name) {
    "آبی" -> stringResource(R.string.color_blue)
    "سرمه‌ای" -> stringResource(R.string.color_navy)
    "لاجوردی" -> stringResource(R.string.color_lapis)
    "نفتی" -> stringResource(R.string.color_petrol)
    "یشمی" -> stringResource(R.string.color_jade)
    "جنگلی" -> stringResource(R.string.color_forest)
    "زیتونی" -> stringResource(R.string.color_olive)
    "خرمایی" -> stringResource(R.string.color_chestnut)
    "زرشکی" -> stringResource(R.string.color_crimson)
    "عنابی" -> stringResource(R.string.color_maroon)
    "دودی" -> stringResource(R.string.color_smoky)
    "ذغالی" -> stringResource(R.string.color_charcoal)
    "سبز کاجی" -> stringResource(R.string.color_pine)
    "هویجی" -> stringResource(R.string.color_carrot)
    "کهربایی" -> stringResource(R.string.color_amber)
    "کرمی" -> stringResource(R.string.color_cream)
    "نعنایی" -> stringResource(R.string.color_mint)
    "دریایی" -> stringResource(R.string.color_sea)
    "نیلی" -> stringResource(R.string.color_indigo)
    "بنفش" -> stringResource(R.string.color_violet)
    "ارغوانی" -> stringResource(R.string.color_purple)
    "صورتی" -> stringResource(R.string.color_pink)
    "قرمز" -> stringResource(R.string.color_red)
    "نارنجی" -> stringResource(R.string.color_orange)
    "قهوه‌ای" -> stringResource(R.string.color_brown)
    "سبز" -> stringResource(R.string.color_green)
    "سبزآبی" -> stringResource(R.string.color_teal)
    "فیروزه‌ای" -> stringResource(R.string.color_turquoise)
    "خاکستری" -> stringResource(R.string.color_gray)
    else -> name
}

/** A preset picture's name in the chosen language, by the id the user picked. */
@Composable
internal fun localizedPresetName(id: String, fallback: String): String = when (id) {
    "star" -> stringResource(R.string.preset_star)
    "heart" -> stringResource(R.string.preset_heart)
    "home" -> stringResource(R.string.preset_home)
    "briefcase" -> stringResource(R.string.preset_bag)
    "people" -> stringResource(R.string.preset_people)
    "tag" -> stringResource(R.string.preset_tag)
    "folder" -> stringResource(R.string.preset_folder)
    "bag" -> stringResource(R.string.preset_shopping)
    "bell" -> stringResource(R.string.preset_bell)
    "globe" -> stringResource(R.string.preset_globe)
    "phone" -> stringResource(R.string.preset_phone)
    "mail" -> stringResource(R.string.preset_mail)
    "music" -> stringResource(R.string.preset_music)
    "car" -> stringResource(R.string.preset_car)
    "gift" -> stringResource(R.string.preset_gift)
    "camera" -> stringResource(R.string.preset_camera)
    else -> fallback
}

/**
 * The tabs at the bottom of the blue bar, from the right: the main tab, the default categories, one's own
 * groups, and the archive last of all. While they all fit they share the bar's width evenly; more than fit
 * scroll sideways in the same row. A tap chooses a tab; a tap on the tab that
 * is already chosen opens its menu at once, so no picture wears an arrow.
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
    val tabIconSize = TabIconSize.dp
    // The bar's own width, measured as it lies out: whether the tabs fit in it decides below. Read
    // from the placed position, not from a layout pass: this bar sits under an intrinsic-height row,
    // whose measuring passes must not feed back into composition.
    var barWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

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
        Box(Modifier.fillMaxWidth().onGloballyPositioned { barWidthPx = it.size.width }) {
            // The tabs standing in the bar, in order, and what each takes: the icon, the tab's own
            // padding, and room for an unread badge when there is one.
            val visibleDefaults = InboxTab.defaultCategories.filter { groups.isVisible(it) }
            val visibleGroups = groups.names.filter { groups.isVisible(InboxTab.Group(it)) }
            fun tabWidth(unread: Int) = 20.dp + tabIconSize + if (unread > 0) 28.dp else 0.dp
            val tabsWidth = tabWidth(unreadCounts[InboxTab.Main] ?: 0) +
                visibleDefaults.fold(0.dp) { total, tab -> total + tabWidth(unreadCounts[tab] ?: 0) } +
                visibleGroups.fold(0.dp) { total, name -> total + tabWidth(unreadCounts[InboxTab.Group(name)] ?: 0) } +
                tabWidth(unreadCounts[InboxTab.Archive] ?: 0) + 8.dp
            // While every tab fits, they share the bar's width evenly and its far end is not left
            // empty; more tabs than fit scroll sideways, as they always have.
            val fits = barWidthPx > 0 && tabsWidth <= with(density) { barWidthPx.toDp() } - 4.dp
            val scrollState = rememberScrollState()
            Row(
                if (fits) Modifier.fillMaxWidth().padding(start = 4.dp)
                else Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(start = 4.dp),
            ) {
                LabelTab(
                    modifier = if (fits) Modifier.weight(1f) else Modifier,
                    label = stringResource(R.string.tab_all),
                    icon = {
                        InboxGlyph(
                            tint = tabColor(selected == InboxTab.Main, contentColor),
                            modifier = Modifier.size(tabIconSize),
                        )
                    },
                    unreadCount = unreadCounts[InboxTab.Main] ?: 0,
                    isSelected = selected == InboxTab.Main,
                    isEnabled = isEnabled,
                    contentColor = contentColor,
                    onSelect = { onSelect(InboxTab.Main) },
                ) { close ->
                    SwitchItem(stringResource(R.string.unread_only), groups.isUnreadOnly(InboxTab.Main)) {
                        ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Main), it)
                    }
                    MenuItem(stringResource(R.string.new_group)) { close(); onCreateGroup() }
                }
                visibleDefaults.forEach { tab ->
                    key(InboxTab.id(tab)) {
                        LabelTab(
                            modifier = if (fits) Modifier.weight(1f) else Modifier,
                            label = localizedTabLabel(tab),
                            icon = { tabGlyph(tab, groups, tabColor(selected == tab, contentColor), Modifier.size(tabIconSize)) },
                            unreadCount = unreadCounts[tab] ?: 0,
                            isMuted = groups.isMuted(tab),
                            isSelected = selected == tab,
                            isEnabled = isEnabled,
                            contentColor = contentColor,
                            onSelect = { onSelect(tab) },
                        ) { close ->
                            SwitchItem(stringResource(R.string.mute), groups.isMuted(tab)) { ConversationGroupsRepository.setMuted(context, InboxTab.id(tab), it) }
                            SwitchItem(stringResource(R.string.unread_only), groups.isUnreadOnly(tab)) {
                                ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(tab), it)
                            }
                            MenuItem(stringResource(R.string.bar_color)) { close(); coloringTab = tab }
                        }
                    }
                }
                groups.names.forEachIndexed { index, name ->
                    key(name) {
                      if (groups.isVisible(InboxTab.Group(name))) {
                        LabelTab(
                            modifier = if (fits) Modifier.weight(1f) else Modifier,
                            label = name,
                            icon = { tabGlyph(InboxTab.Group(name), groups, tabColor(selected == InboxTab.Group(name), contentColor), Modifier.size(tabIconSize)) },
                            unreadCount = unreadCounts[InboxTab.Group(name)] ?: 0,
                            isMuted = name in groups.mutedNames,
                            isSelected = selected == InboxTab.Group(name),
                            isEnabled = isEnabled,
                            position = index,
                            contentColor = contentColor,
                            onSelect = { onSelect(InboxTab.Group(name)) },
                        ) { close ->
                            MenuItem(stringResource(R.string.add_conversations)) { close(); onAddConversations(name) }
                            SwitchItem(stringResource(R.string.mute), name in groups.mutedNames) { ConversationGroupsRepository.setMuted(context, name, it) }
                            SwitchItem(stringResource(R.string.unread_only), groups.isUnreadOnly(InboxTab.Group(name))) {
                                ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Group(name)), it)
                            }
                            MenuItem(stringResource(R.string.rename)) { close(); renamedGroup = name }
                            MenuItem(stringResource(R.string.bar_color)) { close(); coloringTab = InboxTab.Group(name) }
                            // The menu stays open for these two, because the tab can have more than one place to go.
                            MenuItem(stringResource(R.string.move_right), enabled = index > 0) {
                                ConversationGroupsRepository.moveGroup(context, name, towardsFirst = true)
                            }
                            MenuItem(stringResource(R.string.move_left), enabled = index < groups.names.lastIndex) {
                                ConversationGroupsRepository.moveGroup(context, name, towardsFirst = false)
                            }
                            MenuItem(stringResource(R.string.delete_group), color = MaterialTheme.colorScheme.error) { close(); deletedGroup = name }
                        }
                      }
                    }
                }
            // The archive stands with the categories, last in the same row; a picture leaves room for them.
            val isArchiveSelected = selected == InboxTab.Archive
            val archivedCount = unreadCounts[InboxTab.Archive] ?: 0
            val archiveDesc = stringResource(R.string.archive)
            var isArchiveMenuOpen by remember { mutableStateOf(false) }
            Box(Modifier.then(if (fits) Modifier.weight(1f) else Modifier), contentAlignment = Alignment.Center) {
                Tab(
                    isSelected = isArchiveSelected,
                    isEnabled = isEnabled,
                    onClick = { if (isArchiveSelected) isArchiveMenuOpen = true else onSelect(InboxTab.Archive) },
                    onClickLabel = if (isArchiveSelected) stringResource(R.string.open_menu) else null,
                    contentColor = contentColor,
                ) {
                    Box {
                        ArchiveGlyph(
                            tint = tabColor(isArchiveSelected, contentColor),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp).size(tabIconSize)
                                .semantics { contentDescription = archiveDesc },
                        )
                        if (archivedCount > 0) UnreadBadge(archivedCount, isMuted = false, Modifier.align(Alignment.TopEnd))
                    }
                }
                DropdownMenu(expanded = isArchiveMenuOpen, onDismissRequest = { isArchiveMenuOpen = false }) {
                    SwitchItem(stringResource(R.string.unread_only), groups.isUnreadOnly(InboxTab.Archive)) {
                        ConversationGroupsRepository.setUnreadOnly(context, InboxTab.id(InboxTab.Archive), it)
                    }
                }
            }
            }
        }
    }

    renamedGroup?.let { name ->
        GroupNameDialog(
            title = stringResource(R.string.rename_group),
            confirmLabel = stringResource(R.string.save),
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
            title = { Text(stringResource(R.string.delete_group_question, name)) },
            text = { Text(stringResource(R.string.delete_group_body)) },
            confirmButton = {
                TextButton(onClick = {
                    deletedGroup = null
                    onSelect(InboxTab.Main)
                    ConversationGroupsRepository.deleteGroup(context, name)
                }) { Text(stringResource(R.string.delete_group), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletedGroup = null }) { Text(stringResource(R.string.cancel)) } },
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
        title = { Text(stringResource(R.string.group_bar_color)) },
        text = {
            // On a short screen the last rows of the palette would sit below the dialog, where no tap can reach them.
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GroupBarPalette.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { option ->
                            val colorName = localizedColorName(option.name)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .selectable(selected = option.color == selected, role = Role.RadioButton) { onSelect(option.color) }
                                    .semantics { contentDescription = colorName },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** A tab with a name and a [menu]. It comes into view when it is selected, and when it moves to another [position]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LabelTab(
    modifier: Modifier = Modifier,
    label: String,
    unreadCount: Int,
    isSelected: Boolean,
    isEnabled: Boolean,
    contentColor: Color,
    onSelect: () -> Unit,
    isMuted: Boolean = false,
    position: Int = 0,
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
    Box(modifier.then(Modifier.bringIntoViewRequester(inView)), contentAlignment = Alignment.Center) {
        Tab(
            isSelected = isSelected,
            isEnabled = isEnabled,
            // As with the main tab: a tap chooses the tab, a tap on the chosen tab opens its menu at once.
            onClick = { if (isSelected) isMenuOpen = true else onSelect() },
            onClickLabel = if (isSelected) stringResource(R.string.open_menu) else null,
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
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) { menu { isMenuOpen = false } }
    }
}

@Composable
private fun Tab(
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    onClickLabel: String? = null,
    contentColor: Color = Color.White,
    content: @Composable () -> Unit,
) {
    TabSurface(
        isSelected = isSelected,
        contentColor = contentColor,
        press = Modifier.clickable(enabled = isEnabled, onClickLabel = onClickLabel, role = Role.Tab, onClick = onClick),
        content = content,
    )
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
        if (!onConfirm(name.text, selectedIcon)) Toast.makeText(context, context.getString(R.string.group_name_invalid), Toast.LENGTH_SHORT).show()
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
                    label = { Text(stringResource(R.string.group_name)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { confirm() }),
                    singleLine = true,
                )
                Text(stringResource(R.string.icon_word), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenericCategoryIcons.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { option ->
                                val presetName = localizedPresetName(option.id, option.label)
                                val isSelected = option.id == selectedIcon
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .then(if (isSelected) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
                                        .selectable(selected = isSelected, role = Role.RadioButton) { selectedIcon = option.id }
                                        .semantics { contentDescription = presetName },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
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
        title = { Text(if (addresses.size == 1) stringResource(R.string.conversation_group) else stringResource(R.string.assign_dialog_title_many, addresses.size)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // «بدون گروه» is the user's word that it belongs nowhere, which is also where a
                // conversation nobody has placed sits: the main tab.
                val choices: List<Pair<String?, String>> = listOf(InboxTab.NONE_ID to stringResource(R.string.no_group)) +
                    InboxTab.defaultCategories.map { InboxTab.id(it) to localizedTabLabel(it) } +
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
                        stringResource(R.string.new_group),
                        Modifier.padding(start = 10.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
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
                                    if (query.isEmpty()) Text(stringResource(R.string.name_number_or_text), color = Color.White.copy(alpha = 0.65f))
                                    innerTextField()
                                }
                            },
                        )
                    },
                    actions = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_add_conversations), tint = Color.White)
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
                        candidates.isEmpty() -> EmptyMessage(stringResource(R.string.nothing_else_to_add))
                        found.isEmpty() -> EmptyMessage(stringResource(R.string.nothing_found_for_query))
                        else -> Text(
                            stringResource(R.string.tap_hint_for_group, groupName),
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
                    title = stringResource(R.string.conversations_selected_plain, selectedKeys.size),
                    names = candidates.filter { it.key in selectedKeys }.map { it.displayName ?: it.address },
                    actionLabel = stringResource(R.string.add),
                    onAction = { onAdd(selectedKeys) },
                )
            }
        }
    }
}
