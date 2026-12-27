package com.example.smsapp

import android.content.ActivityNotFoundException
import androidx.compose.ui.res.stringResource
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val AccentGreen = Color(0xFF00C853)
private val SecondaryTextColor = Color(0xFF979797)
private val CallButtonSize = 56.dp

private val DetailsTextStyle = TextStyle(
    color = Color.White,
    fontSize = 20.sp,
    fontWeight = FontWeight.Light,
    textDirection = TextDirection.Content,
)

/** Textra's contact panel. It covers the conversation, and its header continues the conversation's top bar. */
@Composable
internal fun ContactDetails(
    address: String,
    contactName: String?,
    color: Color,
    isMuted: Boolean,
    flags: ConversationFlags,
    isInTrash: Boolean,
    onCollapse: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onAssignGroup: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onChangeColor: () -> Unit,
) {
    val context = LocalContext.current
    val number = remember(address) { formatPhoneNumber(context, address) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            Box {
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxWidth().background(color).windowInsetsPadding(headerInsets)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(48.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeaderAction(
                                icon = if (isMuted) AppIcons.NotificationsActive else AppIcons.NotificationsOff,
                                description = if (isMuted) stringResource(R.string.unmute_notifications) else stringResource(R.string.mute_conversation),
                                onClick = onToggleMute,
                            )
                            if (!isInTrash) {
                                HeaderAction(
                                    icon = if (flags.isPinned) AppIcons.PushPinOff else AppIcons.PushPin,
                                    description = if (flags.isPinned) stringResource(R.string.unpin) else stringResource(R.string.pin_conversation),
                                    onClick = onTogglePin,
                                )
                            }
                            HeaderAction(
                                icon = Icons.Filled.Delete,
                                description = if (isInTrash) stringResource(R.string.delete_forever) else stringResource(R.string.move_to_trash),
                                onClick = onDelete,
                            )
                            OverflowMenu(stringResource(R.string.more_options), Color.White) { close ->
                                if (isInTrash) {
                                    MenuItem(stringResource(R.string.restore_conversation)) { close(); onRestore() }
                                } else {
                                    MenuItem(if (flags.isArchived) stringResource(R.string.remove_from_archive) else stringResource(R.string.archive_conversation)) { close(); onToggleArchive() }
                                    MenuItem(stringResource(R.string.conversation_group)) { close(); onAssignGroup() }
                                }
                                MenuItem(stringResource(R.string.refresh)) { close(); onRefresh() }
                            }
                            HeaderAction(AppIcons.ChevronUp, stringResource(R.string.close_details), onCollapse)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 68.dp, bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ContactInitials(avatarInitials(contactName), 52.dp, address)
                            ContactTitle(contactName ?: number, Modifier.padding(start = 12.dp))
                        }
                    }
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        SectionTitle(stringResource(R.string.general))
                        Box(
                            Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onChangeColor).padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(stringResource(R.string.change_conversation_color), style = DetailsTextStyle)
                        }
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(thickness = Dp.Hairline, color = Color(0xFF404040))
                        SectionTitle(stringResource(R.string.conversation_people))
                        PersonRow(address, contactName, number, color, onChangeColor)
                    }
                }
                if (isCallable(address)) {
                    FloatingActionButton(
                        onClick = { context.dial(address) },
                        // Half on the header, half below it.
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(headerInsets)
                            .padding(top = 120.dp - CallButtonSize / 2, end = 16.dp)
                            .size(CallButtonSize),
                        shape = CircleShape,
                        containerColor = AccentGreen,
                        contentColor = Color.White,
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.call))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description, tint = Color.White)
    }
}

@Composable
private fun OverflowMenu(description: String, tint: Color, content: @Composable (close: () -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = description, tint = tint)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            content { expanded = false }
        }
    }
}

@Composable
internal fun MenuItem(label: String, enabled: Boolean = true, color: Color = Color.Unspecified, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label, color = color) }, onClick = onClick, enabled = enabled)
}

@Composable
private fun SectionTitle(title: String) {
    Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
        Text(title, style = DetailsTextStyle.copy(color = AccentGreen, fontSize = 18.sp))
    }
}

@Composable
private fun PersonRow(address: String, contactName: String?, number: String, color: Color, onChangeColor: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (contactName != null) Text(contactName, style = DetailsTextStyle.copy(fontSize = 18.sp))
            Text(
                number,
                style = DetailsTextStyle.copy(
                    color = SecondaryTextColor,
                    fontSize = 16.sp,
                    textDirection = TextDirection.Ltr,
                ),
            )
        }
        val changeColorDesc = stringResource(R.string.change_color)
        IconButton(onClick = onChangeColor, modifier = Modifier.semantics { contentDescription = changeColorDesc }) {
            Box(Modifier.size(32.dp).background(color, CircleShape))
        }
        OverflowMenu(stringResource(R.string.contact_options), Color(0xFFBDBDBD)) { close ->
            val contactsAppUnavailable = stringResource(R.string.contacts_app_unavailable)
            MenuItem(if (contactName != null) stringResource(R.string.show_contact) else stringResource(R.string.add_to_contacts)) {
                close()
                scope.launch {
                    val contact = withContext(Dispatchers.IO) { SmsRepository.lookupContactUri(context, address) }
                    val intent = if (contact != null) {
                        Intent(Intent.ACTION_VIEW, contact)
                    } else {
                        Intent(Intent.ACTION_INSERT_OR_EDIT)
                            .setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                            .putExtra(ContactsContract.Intents.Insert.PHONE, address)
                    }
                    context.startOrToast(intent, contactsAppUnavailable)
                }
            }
            MenuItem(stringResource(R.string.copy_number)) {
                close()
                context.getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.phone_number), address))
                Toast.makeText(context, context.getString(R.string.number_copied), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
internal fun ContactColorDialog(selected: Color, onSelect: (Color) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.conversation_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ContactPreferences.palette.chunked(4).forEach { row ->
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
                                if (option.color == selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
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

/** Groups the digits the way the SIM's country writes them, e.g. 0912 458 7394; names such as "MCI" stay as they are. */
internal fun formatPhoneNumber(context: Context, address: String): String {
    val simCountry = context.getSystemService(TelephonyManager::class.java)?.simCountryIso.orEmpty()
    val country = simCountry.ifBlank { Locale.getDefault().country }.uppercase(Locale.ROOT)
    return PhoneNumberUtils.formatNumber(address, country) ?: address
}

/** Senders such as "MCI" have a name instead of a number. */
internal fun isCallable(address: String): Boolean = address.any(Char::isDigit) && address.none(Char::isLetter)

internal fun Context.dial(address: String) =
    startOrToast(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", address, null)), getString(R.string.phone_app_unavailable))

private fun Context.startOrToast(intent: Intent, failure: String) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, failure, Toast.LENGTH_SHORT).show()
    }
}
