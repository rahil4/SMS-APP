package com.example.smsapp

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var hasContactsPermission by mutableStateOf(false)
    private var refreshToken by mutableIntStateOf(0)
    private var incomingAddress by mutableStateOf<String?>(null)
    private var pickedContact by mutableStateOf<Pair<String, String?>?>(null)
    private var pendingSms by mutableStateOf<Pair<String, String>?>(null)
    private var pendingInstallerFile: File? = null

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        updateDefaultRole()
        if (isDefaultSmsApp) {
            requestSmsPermissions()
        } else {
            toast("برنامه به‌عنوان پیامک پیش‌فرض انتخاب نشد. اگر در فهرست نیست، اندروید آن را واجد شرایط تشخیص نداده است.")
        }
        refreshToken++
    }

    private val smsPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshToken++
        val queued = pendingSms ?: return@registerForActivityResult
        pendingSms = null
        val canSend = listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE)
            .all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
        if (canSend) sendNow(queued.first, queued.second)
        else toast("برای ارسال چندبخشی پیامک، اجازهٔ ارسال پیام و وضعیت تلفن لازم است.")
    }

    private val contactsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted
        refreshToken++
    }

    private val contactPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        contentResolver.query(
            uri,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val number = cursor.getString(0)?.trim().orEmpty()
                val name = cursor.getString(1)?.trim()?.takeIf(String::isNotBlank)
                if (number.isNotBlank()) pickedContact = number to name
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateDefaultRole()
        incomingAddress = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.schemeSpecificPart?.substringBefore('?')
        setContent {
            SmsApp(
                isDefaultSmsApp = isDefaultSmsApp,
                hasContactsPermission = hasContactsPermission,
                refreshToken = refreshToken,
                initialAddress = incomingAddress,
                pickedContact = pickedContact,
                onRequestDefault = ::requestDefaultSmsApp,
                onRequestContactsPermission = ::requestContactsPermission,
                onPickContact = ::pickContact,
                onClearPickedContact = { pickedContact = null },
                onSendMessage = ::sendMessage,
                onInstallDownloadedUpdate = ::installDownloadedUpdate,
                onRefresh = { refreshToken++ },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingAddress = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.schemeSpecificPart?.substringBefore('?')
        refreshToken++
    }

    override fun onResume() {
        super.onResume()
        updateDefaultRole()
        refreshToken++
        val pendingFile = pendingInstallerFile
        if (pendingFile != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageManager.canRequestPackageInstalls()) {
            pendingInstallerFile = null
            launchPackageInstaller(pendingFile)
        }
    }

    private fun updateDefaultRole() {
        val providerDefault = Telephony.Sms.getDefaultSmsPackage(this) == packageName
        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            false
        }
        isDefaultSmsApp = providerDefault || roleHeld
        hasContactsPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    }

    internal fun installDownloadedUpdate(file: File) {
        if (!file.exists()) {
            toast("فایل به‌روزرسانی پیدا نشد؛ دوباره آن را دریافت کنید.")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            pendingInstallerFile = file
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")),
                )
                toast("اجازهٔ نصب از این برنامه را فعال کنید؛ سپس نصب ادامه پیدا می‌کند.")
            } catch (_: Exception) {
                toast("تنظیم اجازهٔ نصب از این برنامه باز نشد.")
            }
            return
        }
        launchPackageInstaller(file)
    }

    private fun launchPackageInstaller(file: File) {
        try {
            val apkUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val installIntent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(apkUri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(installIntent)
        } catch (_: Exception) {
            toast("بازکردن نصب‌کنندهٔ Android ممکن نشد. فایل APK را دوباره دریافت کنید.")
        }
    }

    private fun requestDefaultSmsApp() {
        if (isDefaultSmsApp) {
            requestSmsPermissions()
            return
        }
        try {
            val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager == null || !roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    toast("نقش برنامهٔ پیامک در این دستگاه در دسترس نیست.")
                    return
                }
                roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
            } else {
                Intent("android.provider.Telephony.ACTION_CHANGE_DEFAULT")
                    .putExtra("package", packageName)
            }
            roleLauncher.launch(request)
        } catch (_: Exception) {
            toast("بازکردن درخواست برنامهٔ پیش‌فرض پیامک ممکن نشد.")
        }
    }

    private fun requestSmsPermissions() {
        val required = buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (required.isNotEmpty()) smsPermissionsLauncher.launch(required.toTypedArray())
    }

    private fun requestContactsPermission() {
        if (hasContactsPermission) return
        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
    }

    private fun pickContact() {
        try {
            contactPickerLauncher.launch(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
            )
        } catch (_: Exception) {
            toast("فهرست مخاطبین در این دستگاه در دسترس نیست.")
        }
    }

    private fun sendMessage(address: String, body: String) {
        // SmsManager's carrier-aware segmentation may query SIM group information (GID1),
        // which Android protects with READ_PHONE_STATE on some devices.
        updateDefaultRole()
        val requiredPermissions = listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE)
        if (requiredPermissions.any {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
        ) {
            pendingSms = address to body
            toast("برای ارسال پیامک‌های چندبخشی، اجازهٔ پیامک و وضعیت تلفن را تأیید کنید.")
            val missingPermissions = requiredPermissions.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            smsPermissionsLauncher.launch(missingPermissions.toTypedArray())
            return
        }
        sendNow(address, body)
    }

    private fun sendNow(address: String, body: String) {
        try {
            SmsRepository.send(this, address, body)
            refreshToken++
        } catch (error: Exception) {
            toast(error.message ?: "ارسال پیامک ممکن نشد.")
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_ADDRESS = "com.example.smsapp.EXTRA_ADDRESS"
    }
}

private val AppColors = darkColorScheme(
    primary = Color(0xFF8B82FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF322F70),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF19112E),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF27272A),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3F3F46),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmsApp(
    isDefaultSmsApp: Boolean,
    hasContactsPermission: Boolean,
    refreshToken: Int,
    initialAddress: String?,
    pickedContact: Pair<String, String?>?,
    onRequestDefault: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onPickContact: () -> Unit,
    onClearPickedContact: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    onInstallDownloadedUpdate: (File) -> Unit,
    onRefresh: () -> Unit,
) {
    MaterialTheme(colorScheme = AppColors) {
        androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val context = LocalContext.current
            val keyboardController = LocalSoftwareKeyboardController.current
            var selectedAddress by rememberSaveable(initialAddress) { mutableStateOf(initialAddress) }
            var composingNew by rememberSaveable { mutableStateOf(false) }
            var conversations by remember { mutableStateOf(emptyList<Conversation>()) }
            var thread by remember { mutableStateOf(emptyList<SmsItem>()) }
            var selectedMessageIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
            var showDeleteSelectionDialog by remember { mutableStateOf(false) }
            var threadContactName by remember(selectedAddress) { mutableStateOf<String?>(pickedContact?.second) }
            var loadError by remember { mutableStateOf<String?>(null) }
            var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
            var isCheckingUpdate by remember { mutableStateOf(false) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableStateOf<Int?>(0) }
            var updateMessage by remember { mutableStateOf<String?>(null) }
            var isRefreshing by remember { mutableStateOf(false) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            var showArchived by rememberSaveable { mutableStateOf(false) }
            var showTrash by rememberSaveable { mutableStateOf(false) }
            var showConversationDeleteDialog by remember { mutableStateOf(false) }
            var showPermanentDeleteDialog by remember { mutableStateOf(false) }
            var pendingConversationAddresses by remember { mutableStateOf<Set<String>>(emptySet()) }
            var isSelectingConversations by rememberSaveable { mutableStateOf(false) }
            var selectedConversationAddresses by remember { mutableStateOf<Set<String>>(emptySet()) }
            var conversationGroups by remember { mutableStateOf(ConversationGroupsRepository.loadGroups(context)) }
            var conversationGroupAssignments by remember { mutableStateOf(ConversationGroupsRepository.loadAssignments(context)) }
            var selectedConversationGroup by rememberSaveable { mutableStateOf<String?>(null) }
            var selectedInboxCategory by rememberSaveable { mutableStateOf("all") }
            var showCreateGroupDialog by remember { mutableStateOf(false) }
            var showAssignGroupDialog by remember { mutableStateOf(false) }
            var newConversationGroupName by remember { mutableStateOf("") }
            var pendingGroupAssignments by remember { mutableStateOf<Set<String>>(emptySet()) }
            var assignNewGroupAfterCreation by remember { mutableStateOf(false) }
            var showSearch by rememberSaveable { mutableStateOf(false) }
            var searchQuery by rememberSaveable { mutableStateOf("") }
            val scope = rememberCoroutineScope()

            fun closeSearch() {
                keyboardController?.hide()
                showSearch = false
                searchQuery = ""
            }

            fun toggleSearch() {
                if (showSearch) closeSearch() else showSearch = true
            }

            fun requestRefresh() {
                isRefreshing = true
                onRefresh()
            }

            fun setArchived(address: String, archived: Boolean) {
                SmsRepository.setConversationArchived(context, address, archived)
                Toast.makeText(
                    context,
                    if (archived) "گفتگو بایگانی شد." else "گفتگو از بایگانی خارج شد.",
                    Toast.LENGTH_SHORT,
                ).show()
                requestRefresh()
            }

            fun moveConversationsToTrash(addresses: Set<String>) {
                addresses.forEach { SmsRepository.setConversationDeleted(context, it, deleted = true) }
                TrashCleanupScheduler.schedule(context)
                Toast.makeText(context, "${addresses.size} گفتگو به سطل بازیافت منتقل شد؛ تا ۳۰ روز قابل بازیابی است.", Toast.LENGTH_LONG).show()
                requestRefresh()
            }

            fun moveConversationToTrash(address: String) = moveConversationsToTrash(setOf(address))

            fun restoreConversationsToMain(addresses: Set<String>) {
                addresses.forEach {
                    SmsRepository.setConversationDeleted(context, it, deleted = false)
                    SmsRepository.setConversationArchived(context, it, archived = false)
                }
                TrashCleanupScheduler.schedule(context)
                Toast.makeText(context, "${addresses.size} گفتگو به بخش اصلی بازگردانده شد.", Toast.LENGTH_SHORT).show()
                requestRefresh()
            }

            fun restoreConversation(address: String) = restoreConversationsToMain(setOf(address))

            fun archiveConversations(addresses: Set<String>, archived: Boolean) {
                addresses.forEach { SmsRepository.setConversationArchived(context, it, archived) }
                Toast.makeText(
                    context,
                    if (archived) "${addresses.size} گفتگو بایگانی شد." else "${addresses.size} گفتگو از بایگانی خارج شد.",
                    Toast.LENGTH_SHORT,
                ).show()
                requestRefresh()
            }

            fun permanentlyDeleteConversations(addresses: Set<String>) {
                scope.launch {
                    try {
                        val count = withContext(Dispatchers.IO) {
                            addresses.sumOf { SmsRepository.deleteConversationPermanently(context, it) }
                        }
                        TrashCleanupScheduler.schedule(context)
                        Toast.makeText(
                            context,
                            if (count > 0) "${addresses.size} گفتگو برای همیشه حذف شد." else "گفتگویی برای حذف پیدا نشد.",
                            Toast.LENGTH_SHORT,
                        ).show()
                        requestRefresh()
                    } catch (_: SecurityException) {
                        Toast.makeText(context, "برای حذف پیامک‌ها، برنامه باید پیامک پیش‌فرض باشد.", Toast.LENGTH_LONG).show()
                    } catch (_: Exception) {
                        Toast.makeText(context, "حذف گفتگو ناموفق بود.", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            fun permanentlyDeleteConversation(address: String) = permanentlyDeleteConversations(setOf(address))

            fun toggleConversationSelection(address: String) {
                selectedConversationAddresses = if (address in selectedConversationAddresses) {
                    selectedConversationAddresses - address
                } else {
                    selectedConversationAddresses + address
                }
                if (selectedConversationAddresses.isEmpty()) isSelectingConversations = false
            }

            fun clearConversationSelection() {
                selectedConversationAddresses = emptySet()
                isSelectingConversations = false
            }

            fun requestGroupAssignment(addresses: Set<String>) {
                if (addresses.isEmpty()) return
                pendingGroupAssignments = addresses
                showAssignGroupDialog = true
            }

            fun assignConversationsToGroup(addresses: Set<String>, groupName: String?) {
                ConversationGroupsRepository.assignGroup(context, addresses, groupName)
                conversationGroupAssignments = ConversationGroupsRepository.loadAssignments(context)
                Toast.makeText(
                    context,
                    if (groupName == null) "گروه ${addresses.size} گفتگو پاک شد."
                    else "${addresses.size} گفتگو به گروه «$groupName» اضافه شد.",
                    Toast.LENGTH_SHORT,
                ).show()
                pendingGroupAssignments = emptySet()
                showAssignGroupDialog = false
                clearConversationSelection()
            }

            fun createConversationGroup() {
                val name = newConversationGroupName.trim()
                if (!ConversationGroupsRepository.createGroup(context, name)) {
                    Toast.makeText(context, "نام گروه خالی، تکراری یا رزروشده است.", Toast.LENGTH_SHORT).show()
                    return
                }
                conversationGroups = ConversationGroupsRepository.loadGroups(context)
                newConversationGroupName = ""
                showCreateGroupDialog = false
                if (assignNewGroupAfterCreation) {
                    assignNewGroupAfterCreation = false
                    assignConversationsToGroup(pendingGroupAssignments, name)
                } else {
                    selectedConversationGroup = name
                    Toast.makeText(context, "گروه «$name» ساخته شد.", Toast.LENGTH_SHORT).show()
                }
            }

            fun toggleMessageSelection(messageId: Long) {
                selectedMessageIds = if (messageId in selectedMessageIds) {
                    selectedMessageIds - messageId
                } else {
                    selectedMessageIds + messageId
                }
            }

            fun copySelectedMessages() {
                val text = thread
                    .filter { it.id in selectedMessageIds }
                    .joinToString("\n") { it.body }
                if (text.isBlank()) return
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                if (clipboard == null) {
                    Toast.makeText(context, "دسترسی به کلیپ‌بورد ممکن نشد.", Toast.LENGTH_SHORT).show()
                    return
                }
                clipboard.setPrimaryClip(ClipData.newPlainText("پیامک‌ها", text))
                Toast.makeText(context, "${selectedMessageIds.size} پیام کپی شد.", Toast.LENGTH_SHORT).show()
                selectedMessageIds = emptySet()
            }

            fun deleteSelectedMessages() {
                val ids = selectedMessageIds.toSet()
                if (ids.isEmpty()) return
                scope.launch {
                    try {
                        val deletedCount = withContext(Dispatchers.IO) {
                            SmsRepository.deleteMessages(context, ids)
                        }
                        if (deletedCount > 0) {
                            selectedMessageIds = emptySet()
                            Toast.makeText(context, "$deletedCount پیام حذف شد.", Toast.LENGTH_SHORT).show()
                            requestRefresh()
                        } else {
                            Toast.makeText(context, "پیام‌های انتخاب‌شده حذف نشدند.", Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: SecurityException) {
                        Toast.makeText(context, "برای حذف پیامک، برنامه باید پیامک پیش‌فرض باشد.", Toast.LENGTH_LONG).show()
                    } catch (_: Exception) {
                        Toast.makeText(context, "حذف پیامک‌ها ناموفق بود.", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            fun handleAppBack() {
                when {
                    showDeleteSelectionDialog -> showDeleteSelectionDialog = false
                    showConversationDeleteDialog -> showConversationDeleteDialog = false
                    showPermanentDeleteDialog -> showPermanentDeleteDialog = false
                    showCreateGroupDialog -> {
                        showCreateGroupDialog = false
                        assignNewGroupAfterCreation = false
                        pendingGroupAssignments = emptySet()
                    }
                    showAssignGroupDialog -> {
                        showAssignGroupDialog = false
                        pendingGroupAssignments = emptySet()
                    }
                    selectedMessageIds.isNotEmpty() -> selectedMessageIds = emptySet()
                    isSelectingConversations -> clearConversationSelection()
                    showSearch -> closeSearch()
                    showSettings -> showSettings = false
                    selectedAddress != null || composingNew -> {
                        selectedAddress = null
                        composingNew = false
                        onClearPickedContact()
                        requestRefresh()
                    }
                    showArchived -> {
                        showArchived = false
                        requestRefresh()
                    }
                    showTrash -> {
                        showTrash = false
                        requestRefresh()
                    }
                }
            }

            BackHandler(
                enabled = showDeleteSelectionDialog || showConversationDeleteDialog || showPermanentDeleteDialog ||
                    showCreateGroupDialog || showAssignGroupDialog || selectedMessageIds.isNotEmpty() ||
                    isSelectingConversations || showSearch || showSettings || showArchived || showTrash ||
                    selectedAddress != null || composingNew,
            ) {
                handleAppBack()
            }

            suspend fun checkForUpdates() {
                isCheckingUpdate = true
                updateMessage = null
                try {
                    availableUpdate = withContext(Dispatchers.IO) {
                        UpdateManager.findUpdate(BuildConfig.VERSION_NAME)
                    }
                    updateMessage = if (availableUpdate == null) "برنامه به‌روز است." else null
                } catch (_: Exception) {
                    updateMessage = "بررسی نسخهٔ جدید ممکن نشد؛ اتصال اینترنت را بررسی کنید."
                } finally {
                    isCheckingUpdate = false
                }
            }

            fun downloadAndInstall(update: AppUpdate) {
                scope.launch {
                    isDownloadingUpdate = true
                    downloadProgress = 0
                    updateMessage = "در حال دریافت نسخهٔ ${update.versionName}…"
                    try {
                        val apk = withContext(Dispatchers.IO) {
                            UpdateManager.download(context, update) { downloadedBytes, totalBytes ->
                                withContext(Dispatchers.Main.immediate) {
                                    downloadProgress = if (totalBytes > 0L) {
                                        ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else {
                                        null
                                    }
                                }
                            }.also { file ->
                                UpdateManager.validateUpdate(context, file, update)
                            }
                        }
                        updateMessage = "فایل آماده است؛ تأیید نصب را در پنجرهٔ Android انجام دهید."
                        onInstallDownloadedUpdate(apk)
                    } catch (error: Exception) {
                        updateMessage = error.message ?: "دریافت یا بررسی به‌روزرسانی ناموفق بود."
                    } finally {
                        isDownloadingUpdate = false
                    }
                }
            }

            LaunchedEffect(Unit) {
                TrashCleanupScheduler.schedule(context)
                checkForUpdates()
            }

            LaunchedEffect(selectedAddress, refreshToken, hasContactsPermission, pickedContact) {
                val address = selectedAddress
                val chosenName = pickedContact?.takeIf { it.first == address }?.second?.takeIf(String::isNotBlank)
                threadContactName = when {
                    chosenName != null -> chosenName
                    address == null -> pickedContact?.second
                    hasContactsPermission -> withContext(Dispatchers.IO) {
                        runCatching { SmsRepository.lookupContactName(context, address) }.getOrNull()
                    }
                    else -> null
                }
            }

            LaunchedEffect(refreshToken, selectedAddress, isDefaultSmsApp, showArchived, showTrash) {
                if (!isDefaultSmsApp) {
                    conversations = emptyList()
                    thread = emptyList()
                    isRefreshing = false
                } else {
                    loadError = null
                    try {
                        val data = withContext(Dispatchers.IO) {
                            if (selectedAddress != null) {
                                null to SmsRepository.loadThread(context, selectedAddress!!)
                            } else {
                                SmsRepository.loadConversations(
                                    context,
                                    includeArchived = showArchived,
                                    includeDeleted = showTrash,
                                ) to emptyList()
                            }
                        }
                        if (selectedAddress != null) thread = data.second else conversations = data.first.orEmpty()
                    } catch (_: SecurityException) {
                        loadError = "دسترسی پیامک‌ها داده نشده است. مجوزها را از تنظیمات برنامه بررسی کنید."
                    } catch (_: Exception) {
                        loadError = "خواندن پیام‌ها با خطا روبه‌رو شد. دوباره تلاش کنید."
                    } finally {
                        isRefreshing = false
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopAppBar(
                        title = {
                            when {
                                selectedMessageIds.isNotEmpty() -> Text("${selectedMessageIds.size} پیام انتخاب شد", fontWeight = FontWeight.SemiBold)
                                isSelectingConversations -> Text("${selectedConversationAddresses.size} گفتگو انتخاب شد", fontWeight = FontWeight.SemiBold)
                                showArchived && selectedAddress == null -> Text("بایگانی", fontWeight = FontWeight.Bold)
                                showTrash && selectedAddress == null -> Text("سطل بازیافت", fontWeight = FontWeight.Bold)
                                showSettings -> Text("تنظیمات", fontWeight = FontWeight.Bold)
                                selectedAddress == null && !composingNew -> Text("پیام‌ها", fontWeight = FontWeight.Bold)
                                selectedAddress != null || composingNew -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("✦", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text(
                                            if (selectedAddress != null) threadContactName ?: selectedAddress!!
                                            else pickedContact?.second ?: "پیام جدید",
                                            fontWeight = FontWeight.Bold,
                                            style = if (selectedAddress != null && threadContactName == null) {
                                                MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr)
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                        )
                                        val subtitle = when {
                                            selectedAddress != null -> selectedAddress
                                            composingNew -> pickedContact?.first
                                            else -> null
                                        }
                                        if (!subtitle.isNullOrBlank()) {
                                            Text(
                                                subtitle,
                                                style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                else -> Spacer(Modifier.width(1.dp))
                            }
                        },
                        navigationIcon = {
                            if (isSelectingConversations) {
                                IconButton(onClick = ::clearConversationSelection) {
                                    Icon(Icons.Filled.Close, contentDescription = "لغو انتخاب گفتگوها")
                                }
                            } else if (selectedMessageIds.isNotEmpty()) {
                                IconButton(onClick = { selectedMessageIds = emptySet() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "لغو انتخاب پیام‌ها")
                                }
                            } else if (showSettings || showArchived || showTrash || selectedAddress != null || composingNew) {
                                TextButton(onClick = ::handleAppBack) { Text("بازگشت") }
                            }
                        },
                        actions = {
                            if (isSelectingConversations) {
                                val canAct = selectedConversationAddresses.isNotEmpty()
                                TextButton(
                                    enabled = canAct,
                                    onClick = { requestGroupAssignment(selectedConversationAddresses) },
                                ) { Text("گروه") }
                                if (showTrash) {
                                    TextButton(
                                        enabled = canAct,
                                        onClick = {
                                            restoreConversationsToMain(selectedConversationAddresses)
                                            clearConversationSelection()
                                        },
                                    ) { Text("بازیابی") }
                                    IconButton(
                                        enabled = canAct,
                                        onClick = {
                                            pendingConversationAddresses = selectedConversationAddresses
                                            showPermanentDeleteDialog = true
                                        },
                                    ) {
                                        TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                                    }
                                } else {
                                    TextButton(
                                        enabled = canAct,
                                        onClick = {
                                            archiveConversations(selectedConversationAddresses, archived = !showArchived)
                                            clearConversationSelection()
                                        },
                                    ) { Text(if (showArchived) "بازگردانی" else "بایگانی") }
                                    IconButton(
                                        enabled = canAct,
                                        onClick = {
                                            pendingConversationAddresses = selectedConversationAddresses
                                            showConversationDeleteDialog = true
                                        },
                                    ) {
                                        TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                                    }
                                }
                            } else if (selectedMessageIds.isNotEmpty()) {
                                TextButton(onClick = ::copySelectedMessages) {
                                    Text("کپی")
                                }
                                IconButton(onClick = { showDeleteSelectionDialog = true }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف پیام‌های انتخاب‌شده")
                                }
                            } else if (!showSettings && selectedAddress == null && !composingNew) {
                                IconButton(onClick = ::toggleSearch) {
                                    Icon(Icons.Filled.Search, contentDescription = "جست‌وجو")
                                }
                                IconButton(onClick = {
                                    closeSearch()
                                    showArchived = !showArchived
                                    showTrash = false
                                    selectedConversationGroup = null
                                    requestRefresh()
                                }) {
                                    ArchiveGlyph(tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                                }
                                IconButton(onClick = {
                                    closeSearch()
                                    showTrash = !showTrash
                                    showArchived = false
                                    selectedConversationGroup = null
                                    requestRefresh()
                                }) {
                                    TrashGlyph(tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                                }
                                IconButton(onClick = {
                                    closeSearch()
                                    showSettings = true
                                }) {
                                    Icon(Icons.Filled.Settings, contentDescription = "تنظیمات")
                                }
                            } else if (!showSettings) {
                                TextButton(onClick = ::requestRefresh) { Text("تازه‌سازی") }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                },
                bottomBar = {
                    if (selectedAddress == null && !composingNew && !isSelectingConversations) {
                        NavigationBar(
                            containerColor = Color(0xFF151519),
                            tonalElevation = 0.dp,
                        ) {
                            NavigationBarItem(
                                selected = !showSettings && !showArchived && !showTrash && selectedInboxCategory == "all",
                                onClick = {
                                    showSettings = false
                                    showArchived = false
                                    showTrash = false
                                    selectedInboxCategory = "all"
                                    selectedConversationGroup = null
                                    closeSearch()
                                    requestRefresh()
                                },
                                icon = {
                                    CategoryGlyph("messages", if (!showSettings && !showArchived && !showTrash && selectedInboxCategory == "all") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                label = { Text("پیام‌ها") },
                            )
                            NavigationBarItem(
                                selected = !showSettings && !showArchived && !showTrash && selectedInboxCategory == "contacts",
                                onClick = {
                                    showSettings = false
                                    showArchived = false
                                    showTrash = false
                                    selectedInboxCategory = "contacts"
                                    selectedConversationGroup = null
                                    closeSearch()
                                    requestRefresh()
                                },
                                icon = {
                                    CategoryGlyph("contacts", if (!showSettings && !showArchived && !showTrash && selectedInboxCategory == "contacts") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                label = { Text("مخاطبین") },
                            )
                            NavigationBarItem(
                                selected = !showSettings && showArchived,
                                onClick = {
                                    showSettings = false
                                    showArchived = !showArchived
                                    showTrash = false
                                    selectedInboxCategory = "all"
                                    selectedConversationGroup = null
                                    closeSearch()
                                    requestRefresh()
                                },
                                icon = {
                                    CategoryGlyph("history", if (!showSettings && showArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                label = { Text("تاریخچه") },
                            )
                            NavigationBarItem(
                                selected = showSettings,
                                onClick = {
                                    closeSearch()
                                    showArchived = false
                                    showTrash = false
                                    showSettings = !showSettings
                                },
                                icon = {
                                    CategoryGlyph("more", if (showSettings) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                label = { Text("بیشتر") },
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (selectedAddress == null && !composingNew && !showSettings && !showArchived && !showTrash && !isSelectingConversations) {
                        FloatingActionButton(
                            onClick = {
                                closeSearch()
                                onClearPickedContact()
                                composingNew = true
                            },
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            containerColor = Color(0xFF5B52EB),
                            contentColor = Color.White,
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "پیام جدید")
                        }
                    }
                },
            ) { padding ->
                when {
                    showSettings -> {
                        SettingsScreen(
                            currentVersion = BuildConfig.VERSION_NAME,
                            availableUpdate = availableUpdate,
                            isCheckingUpdate = isCheckingUpdate,
                            isDownloadingUpdate = isDownloadingUpdate,
                            downloadProgress = downloadProgress,
                            updateMessage = updateMessage,
                            onCheckUpdates = { scope.launch { checkForUpdates() } },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                    selectedAddress != null || composingNew -> {
                        ThreadScreen(
                            address = selectedAddress,
                            items = thread,
                            pickedContact = pickedContact,
                            selectedMessageIds = selectedMessageIds,
                            onPickContact = onPickContact,
                            onToggleMessageSelection = ::toggleMessageSelection,
                            onLongPressMessage = { messageId ->
                                if (messageId !in selectedMessageIds) {
                                    selectedMessageIds = selectedMessageIds + messageId
                                }
                            },
                            onSend = { address, body ->
                                onSendMessage(address, body)
                                if (selectedAddress == null) {
                                    selectedAddress = address
                                    composingNew = false
                                }
                                scope.launch {
                                    kotlinx.coroutines.delay(700)
                                    requestRefresh()
                                }
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                    else -> {
                        InboxScreen(
                            isDefaultSmsApp = isDefaultSmsApp,
                            hasContactsPermission = hasContactsPermission,
                            conversations = conversations,
                            loadError = loadError,
                            availableUpdate = availableUpdate,
                            isDownloadingUpdate = isDownloadingUpdate,
                            downloadProgress = downloadProgress,
                            isRefreshing = isRefreshing,
                            showArchived = showArchived,
                            showTrash = showTrash,
                            conversationGroups = conversationGroups,
                            conversationGroupAssignments = conversationGroupAssignments,
                            selectedConversationGroup = selectedConversationGroup,
                            onSelectConversationGroup = { selectedConversationGroup = it },
                            selectedInboxCategory = selectedInboxCategory,
                            onSelectInboxCategory = { selectedInboxCategory = it },
                            onCreateConversationGroup = {
                                assignNewGroupAfterCreation = false
                                newConversationGroupName = ""
                                showCreateGroupDialog = true
                            },
                            onRenameConversationGroup = { oldName, newName ->
                                if (!ConversationGroupsRepository.renameGroup(context, oldName, newName)) {
                                    Toast.makeText(context, "نام گروه خالی، تکراری یا رزروشده است.", Toast.LENGTH_SHORT).show()
                                    false
                                } else {
                                    conversationGroups = ConversationGroupsRepository.loadGroups(context)
                                    conversationGroupAssignments = ConversationGroupsRepository.loadAssignments(context)
                                    selectedConversationGroup = newName.trim()
                                    Toast.makeText(context, "نام گروه به «${newName.trim()}» تغییر کرد.", Toast.LENGTH_SHORT).show()
                                    true
                                }
                            },
                            onDeleteConversationGroup = { groupName ->
                                if (!ConversationGroupsRepository.deleteGroup(context, groupName)) {
                                    Toast.makeText(context, "حذف گروه انجام نشد.", Toast.LENGTH_SHORT).show()
                                    false
                                } else {
                                    conversationGroups = ConversationGroupsRepository.loadGroups(context)
                                    conversationGroupAssignments = ConversationGroupsRepository.loadAssignments(context)
                                    selectedConversationGroup = null
                                    Toast.makeText(context, "گروه «$groupName» حذف شد؛ گفتگوها باقی ماندند.", Toast.LENGTH_SHORT).show()
                                    true
                                }
                            },
                            showSearch = showSearch,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onCloseSearch = ::closeSearch,
                            onRefresh = ::requestRefresh,
                            onInstallUpdate = { update -> downloadAndInstall(update) },
                            onRequestDefault = onRequestDefault,
                            onRequestContactsPermission = onRequestContactsPermission,
                            onArchiveConversation = ::setArchived,
                            onMoveToTrash = ::moveConversationToTrash,
                            onRestoreConversation = ::restoreConversation,
                            onRequestConversationDelete = { address ->
                                pendingConversationAddresses = setOf(address)
                                showConversationDeleteDialog = true
                            },
                            onRequestPermanentDelete = { address ->
                                pendingConversationAddresses = setOf(address)
                                showPermanentDeleteDialog = true
                            },
                            onBeginSelection = { address ->
                                selectedConversationAddresses = setOf(address)
                                isSelectingConversations = true
                            },
                            selectedConversationAddresses = selectedConversationAddresses,
                            isSelectingConversations = isSelectingConversations,
                            onOpen = { address ->
                                if (isSelectingConversations) {
                                    toggleConversationSelection(address)
                                } else {
                                    selectedMessageIds = emptySet()
                                    closeSearch()
                                    selectedAddress = address
                                }
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                }
            }
            if (showDeleteSelectionDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteSelectionDialog = false },
                    title = { Text("حذف پیام‌های انتخاب‌شده؟") },
                    text = { Text("${selectedMessageIds.size} پیامک برای همیشه از صندوق دستگاه حذف می‌شود.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteSelectionDialog = false
                            deleteSelectedMessages()
                        }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteSelectionDialog = false }) { Text("لغو") }
                    },
                )
            }
            if (showConversationDeleteDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showConversationDeleteDialog = false
                        pendingConversationAddresses = emptySet()
                    },
                    title = { Text("انتقال ${pendingConversationAddresses.size} گفتگو به سطل بازیافت؟") },
                    text = { Text("گفتگوها تا ۳۰ روز در سطل بازیافت می‌مانند و می‌توانید آن‌ها را بازیابی کنید.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showConversationDeleteDialog = false
                            moveConversationsToTrash(pendingConversationAddresses)
                            pendingConversationAddresses = emptySet()
                            clearConversationSelection()
                        }) { Text("انتقال به سطل بازیافت", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showConversationDeleteDialog = false
                            pendingConversationAddresses = emptySet()
                        }) { Text("لغو") }
                    },
                )
            }
            if (showCreateGroupDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showCreateGroupDialog = false
                        assignNewGroupAfterCreation = false
                        pendingGroupAssignments = emptySet()
                    },
                    title = { Text("گروه جدید") },
                    text = {
                        OutlinedTextField(
                            value = newConversationGroupName,
                            onValueChange = { newConversationGroupName = it },
                            label = { Text("نام گروه") },
                            singleLine = true,
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = ::createConversationGroup) { Text("ایجاد") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showCreateGroupDialog = false
                            assignNewGroupAfterCreation = false
                            pendingGroupAssignments = emptySet()
                        }) { Text("لغو") }
                    },
                )
            }
            if (showAssignGroupDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showAssignGroupDialog = false
                        pendingGroupAssignments = emptySet()
                    },
                    title = { Text("تخصیص ${pendingGroupAssignments.size} گفتگو به گروه") },
                    text = {
                        Column {
                            TextButton(
                                onClick = { assignConversationsToGroup(pendingGroupAssignments, null) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("بدون گروه / حذف تخصیص") }
                            conversationGroups.forEach { groupName ->
                                TextButton(
                                    onClick = { assignConversationsToGroup(pendingGroupAssignments, groupName) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(groupName) }
                            }
                            TextButton(
                                onClick = {
                                    assignNewGroupAfterCreation = true
                                    newConversationGroupName = ""
                                    showAssignGroupDialog = false
                                    showCreateGroupDialog = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("+ ساخت گروه جدید") }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = {
                            showAssignGroupDialog = false
                            pendingGroupAssignments = emptySet()
                        }) { Text("لغو") }
                    },
                )
            }
            if (showPermanentDeleteDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showPermanentDeleteDialog = false
                        pendingConversationAddresses = emptySet()
                    },
                    title = { Text("حذف دائمی ${pendingConversationAddresses.size} گفتگو؟") },
                    text = { Text("این گفتگو و پیامک‌های آن برای همیشه از دستگاه حذف می‌شوند و قابل بازیابی نیستند.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showPermanentDeleteDialog = false
                            permanentlyDeleteConversations(pendingConversationAddresses)
                            pendingConversationAddresses = emptySet()
                            clearConversationSelection()
                        }) { Text("حذف دائمی", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showPermanentDeleteDialog = false
                            pendingConversationAddresses = emptySet()
                        }) { Text("لغو") }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxScreen(
    isDefaultSmsApp: Boolean,
    hasContactsPermission: Boolean,
    conversations: List<Conversation>,
    loadError: String?,
    availableUpdate: AppUpdate?,
    isDownloadingUpdate: Boolean,
    downloadProgress: Int?,
    isRefreshing: Boolean,
    showArchived: Boolean,
    showTrash: Boolean,
    conversationGroups: List<String>,
    conversationGroupAssignments: Map<String, String>,
    selectedConversationGroup: String?,
    onSelectConversationGroup: (String?) -> Unit,
    selectedInboxCategory: String,
    onSelectInboxCategory: (String) -> Unit,
    onCreateConversationGroup: () -> Unit,
    onRenameConversationGroup: (String, String) -> Boolean,
    onDeleteConversationGroup: (String) -> Boolean,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onRefresh: () -> Unit,
    onInstallUpdate: (AppUpdate) -> Unit,
    onRequestDefault: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onArchiveConversation: (String, Boolean) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreConversation: (String) -> Unit,
    onRequestConversationDelete: (String) -> Unit,
    onRequestPermanentDelete: (String) -> Unit,
    onBeginSelection: (String) -> Unit,
    selectedConversationAddresses: Set<String>,
    isSelectingConversations: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    var showGroupActionsMenu by remember { mutableStateOf(false) }
    var editingGroupName by remember { mutableStateOf<String?>(null) }
    var renameGroupValue by remember { mutableStateOf("") }
    var deletingGroupName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(showSearch) {
        if (showSearch) searchFocusRequester.requestFocus()
    }
    val filteredConversations = remember(
        conversations,
        searchQuery,
        conversationGroupAssignments,
        selectedConversationGroup,
        selectedInboxCategory,
        showArchived,
        showTrash,
    ) {
        val query = searchQuery.trim()
        conversations.filter { conversation ->
            val matchesCategory = showArchived || showTrash || when (selectedInboxCategory) {
                "contacts" -> !conversation.displayName.isNullOrBlank()
                "groups" -> if (selectedConversationGroup == null) {
                    conversationGroupAssignments.containsKey(conversation.address)
                } else {
                    conversationGroupAssignments[conversation.address] == selectedConversationGroup
                }
                else -> true
            }
            matchesCategory && (
                conversation.address.contains(query, ignoreCase = true) ||
                    conversation.displayName.orEmpty().contains(query, ignoreCase = true) ||
                    conversation.lastMessage.contains(query, ignoreCase = true)
                )
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color(0xFF101014))))
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            if (availableUpdate != null) {
                item(key = "available-update") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("نسخهٔ ${availableUpdate.versionName} در دسترس است", fontWeight = FontWeight.Bold)
                            Text("برای نصب، پس از دریافت فایل باید درخواست نصب Android را تأیید کنید.", style = MaterialTheme.typography.bodySmall)
                            if (isDownloadingUpdate) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        downloadProgress?.let { "در حال دریافت: $it٪" } ?: "در حال دریافت فایل…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (downloadProgress == null) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    } else {
                                        LinearProgressIndicator(
                                            progress = downloadProgress.coerceIn(0, 100) / 100f,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { onInstallUpdate(availableUpdate) },
                                enabled = !isDownloadingUpdate,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(if (isDownloadingUpdate) "در حال دریافت…" else "دانلود و نصب") }
                        }
                    }
                }
            }

            item(key = "conversation-search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("جست‌وجو در پیام‌ها…") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onSearch = { keyboardController?.hide() },
                        ),
                        trailingIcon = {
                            IconButton(onClick = {
                                keyboardController?.hide()
                                onCloseSearch()
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "بستن جست‌وجو")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester).padding(bottom = 10.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF202027),
                            unfocusedContainerColor = Color(0xFF202027),
                            focusedBorderColor = Color(0xFF34343B),
                            unfocusedBorderColor = Color(0xFF34343B),
                            cursorColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
            }

            if (!isDefaultSmsApp) {
                item(key = "default-sms-prompt") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("پیامک‌ها، ساده و یک‌جا", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "برای مشاهده و مدیریت پیام‌ها، این برنامه باید برنامهٔ پیامک پیش‌فرض دستگاه باشد. هر زمان خواستید می‌توانید این انتخاب را در تنظیمات عوض کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(onClick = onRequestDefault, modifier = Modifier.fillMaxWidth()) {
                                Text("انتخاب به‌عنوان برنامهٔ پیش‌فرض")
                            }
                        }
                    }
                }
            } else {
                if (!hasContactsPermission) {
                    item(key = "contacts-permission-prompt") {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("برای نمایش نام مخاطبان، دسترسی مخاطبین را فعال کنید.", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = onRequestContactsPermission) { Text("اجازه") }
                            }
                        }
                    }
                }
                if (!showArchived && !showTrash) {
                    item(key = "inbox-category-tabs") {
                        InboxCategoryTabs(
                            selectedCategory = selectedInboxCategory,
                            onSelectCategory = onSelectInboxCategory,
                        )
                    }
                }
                if (!showArchived && !showTrash && selectedInboxCategory == "groups") {
                    item(key = "conversation-group-tabs") {
                        val panelShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(panelShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, Color(0xFF34343B), panelShape)
                                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ConversationGroupTab(
                                    label = "همه",
                                    selected = selectedConversationGroup == null,
                                    onClick = { onSelectConversationGroup(null) },
                                )
                                conversationGroups.forEach { groupName ->
                                    ConversationGroupTab(
                                        label = groupName,
                                        selected = selectedConversationGroup == groupName,
                                        onClick = { onSelectConversationGroup(groupName) },
                                    )
                                }
                            }
                            if (selectedConversationGroup != null) {
                                Box {
                                    IconButton(
                                        onClick = { showGroupActionsMenu = true },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.MoreVert,
                                            contentDescription = "مدیریت گروه ${selectedConversationGroup}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showGroupActionsMenu,
                                        onDismissRequest = { showGroupActionsMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("ویرایش نام گروه") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                showGroupActionsMenu = false
                                                renameGroupValue = selectedConversationGroup.orEmpty()
                                                editingGroupName = selectedConversationGroup
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("حذف گروه", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            },
                                            onClick = {
                                                showGroupActionsMenu = false
                                                deletingGroupName = selectedConversationGroup
                                            },
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onCreateConversationGroup,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, Color(0xFF3F3F46), CircleShape),
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "ایجاد گروه",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                when {
                    loadError != null -> item(key = "conversation-error") { EmptyMessage(loadError) }
                    filteredConversations.isEmpty() && searchQuery.isNotBlank() -> item(key = "no-search-results") {
                        EmptyMessage("گفتگویی با این عبارت پیدا نشد.")
                    }
                    filteredConversations.isEmpty() -> item(key = "no-conversations") {
                        EmptyMessage(
                            when {
                                showTrash -> "سطل بازیافت خالی است."
                                showArchived -> "گفتگوی بایگانی‌شده‌ای ندارید."
                                selectedInboxCategory == "contacts" -> "گفتگویی از مخاطبان ذخیره‌شده پیدا نشد."
                                selectedInboxCategory == "groups" -> "در این گروه گفتگویی وجود ندارد."
                                else -> "هنوز گفتگویی ندارید. برای شروع، روی دکمهٔ پیام جدید بزنید."
                            },
                        )
                    }
                    else -> itemsIndexed(
                        items = filteredConversations,
                        key = { _, conversation -> "conversation-${conversation.address}" },
                    ) { index, conversation ->
                        Column(
                            modifier = if (!showArchived && !showTrash && selectedInboxCategory == "groups") {
                                Modifier.drawWithContent {
                                    drawContent()
                                    val outline = Color(0xFF34343B)
                                    val strokeWidth = 1.dp.toPx()
                                    val left = strokeWidth / 2f
                                    val right = size.width - strokeWidth / 2f
                                    val bottomRadius = if (index == filteredConversations.lastIndex) 20.dp.toPx() else 0f
                                    val sideBottom = size.height - bottomRadius
                                    drawLine(outline, Offset(left, 0f), Offset(left, sideBottom), strokeWidth)
                                    drawLine(outline, Offset(right, 0f), Offset(right, sideBottom), strokeWidth)
                                    if (index == filteredConversations.lastIndex) {
                                        val radius = bottomRadius
                                        drawArc(
                                            color = outline,
                                            startAngle = 90f,
                                            sweepAngle = 90f,
                                            useCenter = false,
                                            topLeft = Offset(left, size.height - radius * 2f),
                                            size = Size(radius * 2f, radius * 2f),
                                            style = Stroke(width = strokeWidth),
                                        )
                                        drawArc(
                                            color = outline,
                                            startAngle = 0f,
                                            sweepAngle = 90f,
                                            useCenter = false,
                                            topLeft = Offset(right - radius * 2f, size.height - radius * 2f),
                                            size = Size(radius * 2f, radius * 2f),
                                            style = Stroke(width = strokeWidth),
                                        )
                                        drawLine(
                                            outline,
                                            Offset(left + radius, size.height - strokeWidth / 2f),
                                            Offset(right - radius, size.height - strokeWidth / 2f),
                                            strokeWidth,
                                        )
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ) {
                            ConversationCard(
                                conversation = conversation,
                                isFirst = index == 0 && (showArchived || showTrash || selectedInboxCategory != "groups"),
                                isLast = index == filteredConversations.lastIndex,
                                isArchived = showArchived,
                                isTrash = showTrash,
                                isSelected = conversation.address in selectedConversationAddresses,
                                isSelecting = isSelectingConversations,
                                onBeginSelection = { onBeginSelection(conversation.address) },
                                onArchive = { onArchiveConversation(conversation.address, !showArchived) },
                                onMoveToTrash = { onMoveToTrash(conversation.address) },
                                onRestore = { onRestoreConversation(conversation.address) },
                                onRestoreToMain = {
                                    if (showTrash) onRestoreConversation(conversation.address)
                                    else onArchiveConversation(conversation.address, false)
                                },
                                onRequestDelete = { onRequestConversationDelete(conversation.address) },
                                onRequestPermanentDelete = { onRequestPermanentDelete(conversation.address) },
                                onClick = { onOpen(conversation.address) },
                            )
                            if (index < filteredConversations.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    editingGroupName?.let { oldName ->
        AlertDialog(
            onDismissRequest = { editingGroupName = null },
            title = { Text("ویرایش نام گروه") },
            text = {
                OutlinedTextField(
                    value = renameGroupValue,
                    onValueChange = { renameGroupValue = it },
                    label = { Text("نام گروه") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onRenameConversationGroup(oldName, renameGroupValue)) editingGroupName = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { editingGroupName = null }) { Text("لغو") }
            },
        )
    }
    deletingGroupName?.let { groupName ->
        AlertDialog(
            onDismissRequest = { deletingGroupName = null },
            title = { Text("حذف گروه «$groupName»؟") },
            text = {
                Text("گروه حذف می‌شود و گفتگوهای آن در بخش «همه» باقی می‌مانند. پیامک‌ها حذف نخواهند شد.")
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onDeleteConversationGroup(groupName)) deletingGroupName = null
                }) { Text("حذف گروه", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingGroupName = null }) { Text("لغو") }
            },
        )
    }
}

@Composable
private fun CategoryGlyph(
    kind: String,
    tint: Color,
    modifier: Modifier = Modifier.size(24.dp),
) {
    Canvas(modifier) {
        val unit = size.minDimension
        val stroke = unit * 0.085f
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        when (kind) {
            "contacts", "groups" -> {
                val isGroup = kind == "groups"
                val headRadius = if (isGroup) unit * 0.105f else unit * 0.14f
                val headY = if (isGroup) size.height * 0.30f else size.height * 0.30f
                val headCenters = if (isGroup) {
                    listOf(Offset(size.width * 0.28f, headY + unit * 0.03f), Offset(centerX, headY - unit * 0.02f), Offset(size.width * 0.72f, headY + unit * 0.03f))
                } else {
                    listOf(Offset(centerX, headY))
                }
                headCenters.forEach { drawCircle(tint, headRadius, it) }
                if (isGroup) {
                    drawArc(tint, 185f, 170f, false, Offset(size.width * 0.08f, size.height * 0.47f), Size(size.width * 0.48f, size.height * 0.42f), style = Stroke(stroke))
                    drawArc(tint, 175f, 170f, false, Offset(size.width * 0.44f, size.height * 0.47f), Size(size.width * 0.48f, size.height * 0.42f), style = Stroke(stroke))
                } else {
                    drawArc(tint, 180f, 180f, false, Offset(size.width * 0.18f, size.height * 0.43f), Size(size.width * 0.64f, size.height * 0.48f), style = Stroke(stroke))
                }
            }
            "history" -> {
                drawCircle(tint, radius = unit * 0.39f, center = Offset(centerX, centerY), style = Stroke(stroke))
                drawLine(tint, Offset(centerX, centerY), Offset(centerX, size.height * 0.27f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(centerX, centerY), Offset(size.width * 0.70f, size.height * 0.58f), stroke, StrokeCap.Round)
            }
            "more" -> {
                val radius = unit * 0.075f
                for (row in 0..2) for (column in 0..2) {
                    drawCircle(
                        tint,
                        radius,
                        Offset(size.width * (0.24f + column * 0.26f), size.height * (0.24f + row * 0.26f)),
                    )
                }
            }
            else -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(size.width * 0.12f, size.height * 0.15f),
                    size = Size(size.width * 0.76f, size.height * 0.62f),
                    style = Stroke(stroke),
                )
                drawLine(tint, Offset(size.width * 0.28f, size.height * 0.88f), Offset(size.width * 0.43f, size.height * 0.75f), stroke, StrokeCap.Round)
                drawCircle(tint, stroke * 0.65f, Offset(size.width * 0.38f, size.height * 0.46f))
                drawCircle(tint, stroke * 0.65f, Offset(centerX, size.height * 0.46f))
                drawCircle(tint, stroke * 0.65f, Offset(size.width * 0.62f, size.height * 0.46f))
            }
        }
    }
}

@Composable
private fun InboxCategoryTabs(
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InboxCategoryTabItem(
            label = "همه",
            icon = "home",
            selected = selectedCategory == "all",
            onClick = { onSelectCategory("all") },
            modifier = Modifier.weight(1f),
        )
        InboxCategoryTabItem(
            label = "مخاطبین",
            icon = "contacts",
            selected = selectedCategory == "contacts",
            onClick = { onSelectCategory("contacts") },
            modifier = Modifier.weight(1f),
        )
        InboxCategoryTabItem(
            label = "گروه‌ها",
            icon = "groups",
            selected = selectedCategory == "groups",
            onClick = { onSelectCategory("groups") },
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider(color = Color(0xFF303038))
}

@Composable
private fun InboxCategoryTabItem(
    label: String,
    icon: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            if (icon == "home") {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = iconTint,
                )
            } else {
                CategoryGlyph(icon, iconTint)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 15.sp,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
        )
    }
}

@Composable
private fun ConversationGroupTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tabShape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .clip(tabShape)
            .background(if (selected) Color(0xFF322F70) else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) Color(0xFFE8E6FF) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun SettingsScreen(
    currentVersion: String,
    availableUpdate: AppUpdate?,
    isCheckingUpdate: Boolean,
    isDownloadingUpdate: Boolean,
    downloadProgress: Int?,
    updateMessage: String?,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = when {
        isCheckingUpdate -> "در حال بررسی نسخه‌های جدید…"
        availableUpdate != null -> "نسخهٔ ${availableUpdate.versionName} برای نصب موجود است."
        !updateMessage.isNullOrBlank() -> updateMessage
        else -> "وضعیت هنوز بررسی نشده است."
    }

    Column(
        modifier = modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("نسخهٔ برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    currentVersion,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                    textAlign = TextAlign.End,
                )
                Text("وضعیت به‌روزرسانی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(status, style = MaterialTheme.typography.bodyMedium)
                if (isDownloadingUpdate) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            downloadProgress?.let { "در حال دریافت: $it٪" } ?: "در حال دریافت فایل…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (downloadProgress == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(
                                progress = downloadProgress.coerceIn(0, 100) / 100f,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                TextButton(onClick = onCheckUpdates, enabled = !isCheckingUpdate) {
                    Text(if (isCheckingUpdate) "در حال بررسی…" else "بررسی دوباره")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationCard(
    conversation: Conversation,
    isFirst: Boolean,
    isLast: Boolean,
    isArchived: Boolean,
    isTrash: Boolean,
    isSelected: Boolean,
    isSelecting: Boolean,
    onBeginSelection: () -> Unit,
    onArchive: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onRestoreToMain: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestPermanentDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 20.dp else 0.dp,
        topEnd = if (isFirst) 20.dp else 0.dp,
        bottomEnd = if (isLast) 20.dp else 0.dp,
        bottomStart = if (isLast) 20.dp else 0.dp,
    )
    val avatarBrush = remember(conversation.address) {
        val palette = when ((conversation.address.hashCode() and Int.MAX_VALUE) % 4) {
            0 -> listOf(Color(0xFF6849E8), Color(0xFF8B5CF6))
            1 -> listOf(Color(0xFF1479DB), Color(0xFF2797F5))
            2 -> listOf(Color(0xFF079A70), Color(0xFF13B981))
            else -> listOf(Color(0xFF5B52EB), Color(0xFF7C69F5))
        }
        Brush.linearGradient(palette)
    }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeOffset = remember(conversation.address) { Animatable(0f) }
    var menuExpanded by remember(conversation.address) { mutableStateOf(false) }
    val originalViewConfiguration = LocalViewConfiguration.current
    val threeSecondViewConfiguration = remember(originalViewConfiguration) {
        object : ViewConfiguration by originalViewConfiguration {
            override val longPressTimeoutMillis: Long = 3_000L
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().clip(shape)) {
        val rowWidthPx = with(density) { maxWidth.toPx() }
        val revealWidth = rowWidthPx * 0.30f
        val drag = swipeOffset.value
        val revealedProgress = (kotlin.math.abs(drag) / revealWidth).coerceIn(0f, 1f)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .absoluteOffset {
                        val horizontalShift = if (drag < 0f) {
                            rowWidthPx / 2f + drag / 2f
                        } else {
                            -rowWidthPx / 2f + drag / 2f
                        }
                        IntOffset(horizontalShift.roundToInt(), 0)
                    }
                    .graphicsLayer { alpha = revealedProgress },
                contentAlignment = Alignment.Center,
            ) {
                if (drag < 0f && (isArchived || isTrash)) {
                    Text("↩", fontSize = 27.sp, color = Color(0xFFFFD54F))
                } else if (drag < 0f) {
                    ArchiveGlyph(tint = Color(0xFFFFD54F), modifier = Modifier.size(25.dp))
                } else {
                    TrashGlyph(tint = Color(0xFFFF6B6B), modifier = Modifier.size(25.dp))
                }
            }
        }
        CompositionLocalProvider(LocalViewConfiguration provides threeSecondViewConfiguration) {
            Row(
                modifier = Modifier
                    .absoluteOffset { IntOffset(swipeOffset.value.roundToInt(), 0) }
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surface, shape)
                    .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                    .then(
                        if (isSelecting) Modifier else Modifier.pointerInput(conversation.address, isArchived, isTrash, revealWidth) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, dragAmount ->
                                    val nextOffset = swipeOffset.value + dragAmount
                                    val maxOffset = if (isTrash) 0f else revealWidth
                                    change.consume()
                                    scope.launch {
                                        swipeOffset.snapTo(nextOffset.coerceIn(-revealWidth, maxOffset))
                                    }
                                },
                                onDragEnd = {
                                    scope.launch {
                                        when {
                                            swipeOffset.value <= -revealWidth -> {
                                                swipeOffset.animateTo(-revealWidth, tween(160))
                                                if (isArchived || isTrash) onRestoreToMain() else onArchive()
                                            }
                                            swipeOffset.value >= revealWidth && !isTrash -> {
                                                swipeOffset.animateTo(revealWidth, tween(160))
                                                onMoveToTrash()
                                            }
                                            else -> swipeOffset.animateTo(0f, tween(200))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { swipeOffset.animateTo(0f, tween(200)) }
                                },
                            )
                        },
                    )
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { if (!isSelecting) menuExpanded = true },
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(56.dp).background(avatarBrush, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (isSelected) "✓" else (conversation.displayName ?: conversation.address).take(1),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val conversationTitle = conversation.displayName ?: conversation.address
                    Text(
                        conversationTitle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = if (conversation.displayName == null) {
                            MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr)
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        textAlign = if (conversation.displayName == null) TextAlign.End else TextAlign.Start,
                    )
                    if (conversation.displayName != null) {
                        Text(
                            conversation.address,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(conversation.lastMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Text(formatTime(conversation.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (isTrash) {
                DropdownMenuItem(
                    text = { Text("بازیابی گفتگو") },
                    leadingIcon = { ArchiveGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onRestore() },
                )
                DropdownMenuItem(
                    text = { Text("حذف دائمی", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onRequestPermanentDelete() },
                )
            } else {
                DropdownMenuItem(
                    text = { Text(if (isArchived) "خارج‌کردن از بایگانی" else "بایگانی گفتگو") },
                    leadingIcon = { ArchiveGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onArchive() },
                )
                DropdownMenuItem(
                    text = { Text("انتقال به سطل بازیافت", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onRequestDelete() },
                )
            }
            DropdownMenuItem(
                text = { Text("انتخاب گفتگو برای عملیات گروهی") },
                leadingIcon = { Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp) },
                onClick = { menuExpanded = false; onBeginSelection() },
            )
        }
    }
}

@Composable
private fun ArchiveGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        drawRect(
            color = tint,
            topLeft = Offset(size.width * 0.12f, size.height * 0.32f),
            size = Size(size.width * 0.76f, size.height * 0.54f),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = tint,
            topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
            size = Size(size.width * 0.88f, size.height * 0.24f),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.38f, size.height * 0.53f),
            end = Offset(size.width * 0.62f, size.height * 0.53f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun TrashGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        drawLine(tint, Offset(size.width * 0.18f, size.height * 0.25f), Offset(size.width * 0.82f, size.height * 0.25f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.38f, size.height * 0.14f), Offset(size.width * 0.62f, size.height * 0.14f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.25f, size.height * 0.33f), Offset(size.width * 0.31f, size.height * 0.87f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.75f, size.height * 0.33f), Offset(size.width * 0.69f, size.height * 0.87f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.31f, size.height * 0.87f), Offset(size.width * 0.69f, size.height * 0.87f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.44f, size.height * 0.43f), Offset(size.width * 0.46f, size.height * 0.74f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.56f, size.height * 0.43f), Offset(size.width * 0.54f, size.height * 0.74f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun ThreadScreen(
    address: String?,
    items: List<SmsItem>,
    pickedContact: Pair<String, String?>?,
    selectedMessageIds: Set<Long>,
    onPickContact: () -> Unit,
    onToggleMessageSelection: (Long) -> Unit,
    onLongPressMessage: (Long) -> Unit,
    onSend: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var recipient by rememberSaveable(address) { mutableStateOf(address.orEmpty()) }
    var message by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(pickedContact, address) {
        if (address == null && pickedContact != null) recipient = pickedContact.first
    }
    val listState = rememberLazyListState()
    val messagePartCount = remember(message) {
        runCatching { SmsRepository.messagePartCount(context, message.trim()) }.getOrDefault(0)
    }
    LaunchedEffect(items.size) {
        if (items.isNotEmpty()) listState.animateScrollToItem(items.lastIndex)
    }

    Column(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, Color(0xFF101014))),
        ),
    ) {
        if (address == null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("شمارهٔ گیرنده") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                        textDirection = TextDirection.Ltr,
                        textAlign = TextAlign.End,
                    ),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = onPickContact) { Text("مخاطبین") }
            }
        }
        if (selectedMessageIds.isNotEmpty()) {
            Text(
                "برای انتخاب چند پیام، پیام‌های دیگر را لمس کنید؛ برای کپی یا حذف از نوار بالا استفاده کنید.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (items.isEmpty() && address != null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("شروع گفتگو با", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        address,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    MessageBubble(
                        item = item,
                        isSelected = item.id in selectedMessageIds,
                        onClick = {
                            if (selectedMessageIds.isNotEmpty()) onToggleMessageSelection(item.id)
                        },
                        onLongPress = { onLongPressMessage(item.id) },
                    )
                }
            }
        }
        Surface(shadowElevation = 10.dp, color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = { Text("نوشتن پیامک…") },
                    supportingText = if (message.isNotBlank()) {
                        {
                            Text(
                                if (messagePartCount > 1) {
                                    "این متن به $messagePartCount پیامک تقسیم و ارسال می‌شود."
                                } else {
                                    "۱ پیامک"
                                },
                            )
                        }
                    } else null,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    maxLines = 4,
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val target = (address ?: recipient).trim()
                        if (target.isBlank()) {
                            Toast.makeText(context, "شمارهٔ گیرنده را وارد کنید.", Toast.LENGTH_SHORT).show()
                        } else if (message.isNotBlank()) {
                            onSend(target, message.trim())
                            message = ""
                        }
                    },
                    enabled = message.isNotBlank(),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5B52EB),
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier.padding(bottom = 4.dp),
                ) { Text("ارسال") }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    item: SmsItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val bubbleShape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (item.isOutgoing) Arrangement.Start else Arrangement.End,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .background(
                    brush = if (item.isOutgoing) {
                        Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFF202024), Color(0xFF18181B)))
                    },
                    shape = bubbleShape,
                )
                .then(
                    if (isSelected) Modifier.border(2.dp, Color(0xFFA5B4FC), bubbleShape)
                    else if (!item.isOutgoing) Modifier.border(1.dp, Color.White.copy(alpha = 0.07f), bubbleShape)
                    else Modifier,
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongPress)
                .padding(horizontal = 15.dp, vertical = 11.dp),
        ) {
            Text(
                item.body,
                color = if (item.isOutgoing) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                formatTime(item.date),
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = if (item.isOutgoing) Color.White.copy(alpha = 0.68f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyMessage(message: String) {
    Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatTime(timestamp: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))
