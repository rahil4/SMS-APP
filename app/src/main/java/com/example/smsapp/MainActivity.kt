package com.example.smsapp

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.GroupMembership as GroupMembershipContract
import android.provider.ContactsContract.CommonDataKinds.Phone as PhoneContract
import android.provider.ContactsContract.Data as ContactsDataContract
import android.provider.ContactsContract.Groups as ContactsGroupsContract
import android.provider.Settings
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
                onSetPickedContact = { pickedContact = it },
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
    primary = Color(0xFF1976D2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF124F8A),
    onPrimaryContainer = Color(0xFFE7F2FF),
    secondary = Color(0xFF42A5F5),
    onSecondary = Color(0xFF061A2B),
    background = Color.Black,
    onBackground = Color(0xFFF5F5F5),
    surface = Color.Black,
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF171717),
    onSurfaceVariant = Color(0xFF9E9E9E),
    outline = Color(0xFF2B2B2B),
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
    onSetPickedContact: (Pair<String, String?>) -> Unit,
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
            var showRecipientPicker by rememberSaveable { mutableStateOf(false) }
            var recipientPickerTab by rememberSaveable { mutableIntStateOf(1) }
            var recipientSearch by rememberSaveable { mutableStateOf("") }
            var selectedContactGroupId by rememberSaveable { mutableStateOf<String?>(null) }
            var newMessageDraftId by rememberSaveable { mutableIntStateOf(0) }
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
            var showCreateGroupDialog by remember { mutableStateOf(false) }
            var showAssignGroupDialog by remember { mutableStateOf(false) }
            var newConversationGroupName by remember { mutableStateOf("") }
            var pendingGroupAssignments by remember { mutableStateOf<Set<String>>(emptySet()) }
            var assignNewGroupAfterCreation by remember { mutableStateOf(false) }
            var showSearch by rememberSaveable { mutableStateOf(false) }
            var searchScope by rememberSaveable { mutableIntStateOf(0) }
            var showInboxMenu by remember { mutableStateOf(false) }
            var searchQuery by rememberSaveable { mutableStateOf("") }
            var messageSearchConversations by remember { mutableStateOf(emptyList<Conversation>()) }
            var isSearchingMessages by remember { mutableStateOf(false) }
            var messageSearchError by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(showSearch, searchQuery, searchScope, showArchived, showTrash, isDefaultSmsApp) {
                val query = searchQuery
                if (!showSearch || query.isBlank()) {
                    messageSearchConversations = emptyList()
                    isSearchingMessages = false
                    messageSearchError = false
                } else if (!isDefaultSmsApp) {
                    messageSearchConversations = emptyList()
                    isSearchingMessages = false
                    messageSearchError = true
                } else if (searchScope == 1) {
                    messageSearchConversations = emptyList()
                    isSearchingMessages = false
                    messageSearchError = false
                } else {
                    messageSearchConversations = emptyList()
                    messageSearchError = false
                    isSearchingMessages = true
                    try {
                        delay(250)
                        messageSearchConversations = withContext(Dispatchers.IO) {
                            SmsRepository.searchMessageConversations(
                                context = context,
                                query = query,
                                includeArchived = showArchived,
                                includeDeleted = showTrash,
                            )
                        }
                        isSearchingMessages = false
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        messageSearchError = true
                        isSearchingMessages = false
                    }
                }
            }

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
                    showRecipientPicker -> {
                        keyboardController?.hide()
                        showRecipientPicker = false
                        recipientSearch = ""
                        selectedContactGroupId = null
                    }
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
                    isSelectingConversations || showSearch || showRecipientPicker || showSettings || showArchived || showTrash ||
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
                    if (showSearch && selectedAddress == null && !composingNew && !showSettings && !showArchived && !showTrash) {
                        Spacer(Modifier.height(0.dp))
                    } else {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        TopAppBar(
                        title = {
                            when {
                                showRecipientPicker -> Text("انتخاب گیرندگان", fontSize = 25.sp, fontWeight = FontWeight.Normal)
                                selectedMessageIds.isNotEmpty() -> Text("${selectedMessageIds.size} پیام انتخاب شد", fontWeight = FontWeight.SemiBold)
                                isSelectingConversations -> Text("${selectedConversationAddresses.size} گفتگو انتخاب شد", fontWeight = FontWeight.SemiBold)
                                showArchived && selectedAddress == null -> Text("بایگانی", fontWeight = FontWeight.Bold)
                                showTrash && selectedAddress == null -> Text("سطل بازیافت", fontWeight = FontWeight.Bold)
                                showSettings -> Text("تنظیمات", fontWeight = FontWeight.Bold)
                                selectedAddress == null && !composingNew -> Text(
                                    "پیام‌ها",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Normal,
                                )
                                selectedAddress != null || composingNew -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val avatarAddress = selectedAddress ?: pickedContact?.first.orEmpty()
                                    val avatarName = if (selectedAddress != null) {
                                        threadContactName
                                    } else {
                                        pickedContact?.second ?: "پیام جدید"
                                    }
                                    ContactAvatar(avatarName, avatarAddress, Modifier.size(40.dp))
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
                            if (showRecipientPicker) {
                                Spacer(Modifier.width(1.dp))
                            } else if (isSelectingConversations) {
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
                            if (showRecipientPicker) {
                                IconButton(onClick = {
                                    keyboardController?.hide()
                                    showRecipientPicker = false
                                    recipientSearch = ""
                                    selectedContactGroupId = null
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "بستن انتخاب مخاطب")
                                }
                            } else if (isSelectingConversations) {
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
                                Box {
                                    IconButton(onClick = { showInboxMenu = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "گزینه‌های بیشتر")
                                    }
                                    DropdownMenu(
                                        expanded = showInboxMenu,
                                        onDismissRequest = { showInboxMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(if (showArchived) "صندوق پیام‌ها" else "بایگانی") },
                                            leadingIcon = { ArchiveGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showArchived = !showArchived
                                                showTrash = false
                                                selectedConversationGroup = null
                                                requestRefresh()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (showTrash) "بازگشت به صندوق پیام‌ها" else "سطل بازیافت") },
                                            leadingIcon = { TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showTrash = !showTrash
                                                showArchived = false
                                                selectedConversationGroup = null
                                                requestRefresh()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تنظیمات") },
                                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showSettings = true
                                            },
                                        )
                                    }
                                }
                            } else if (!showSettings) {
                                TextButton(onClick = ::requestRefresh) { Text("تازه‌سازی") }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        )
                        }
                    }
                },
                floatingActionButtonPosition = FabPosition.Start,
                floatingActionButton = {
                    if (selectedAddress == null && !composingNew && !showSettings && !showSearch && !showArchived && !showTrash && !isSelectingConversations) {
                        FloatingActionButton(
                            onClick = {
                                closeSearch()
                                onClearPickedContact()
                                newMessageDraftId++
                                composingNew = true
                            },
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "پیام جدید")
                        }
                    }
                },
            ) { padding ->
                when {
                    showRecipientPicker -> {
                        RecipientPickerScreen(
                            hasContactsPermission = hasContactsPermission,
                            refreshToken = refreshToken,
                            selectedTab = recipientPickerTab,
                            onTabSelected = { recipientPickerTab = it },
                            query = recipientSearch,
                            onQueryChange = { recipientSearch = it },
                            selectedGroupId = selectedContactGroupId,
                            onGroupSelected = { selectedContactGroupId = it },
                            onRequestContactsPermission = onRequestContactsPermission,
                            onSelectContact = { contact ->
                                keyboardController?.hide()
                                onSetPickedContact(contact.number to contact.name)
                                showRecipientPicker = false
                                recipientSearch = ""
                                selectedContactGroupId = null
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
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
                            draftId = newMessageDraftId,
                            items = thread,
                            pickedContact = pickedContact,
                            selectedMessageIds = selectedMessageIds,
                            onPickContact = { showRecipientPicker = true },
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
                            searchScope = searchScope,
                            onSearchQueryChange = { searchQuery = it },
                            onSearchScopeChange = { searchScope = it },
                            onCloseSearch = ::closeSearch,
                            messageSearchConversations = messageSearchConversations,
                            isSearchingMessages = isSearchingMessages,
                            messageSearchError = messageSearchError,
                            onRefresh = ::requestRefresh,
                            onInstallUpdate = { update -> downloadAndInstall(update) },
                            onRequestDefault = onRequestDefault,
                            onRequestContactsPermission = onRequestContactsPermission,
                            onArchiveConversation = ::setArchived,
                            onMoveToTrash = ::moveConversationToTrash,
                            onTogglePinConversation = { address, pinned ->
                                SmsRepository.setConversationPinned(context, address, pinned)
                                requestRefresh()
                            },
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

@Composable
private fun SearchTopBar(
    query: String,
    searchScope: Int,
    onQueryChange: (String) -> Unit,
    onSearchScopeChange: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var scopeMenuExpanded by remember { mutableStateOf(false) }
    val scopeLabels = listOf("All", "Chats", "Messages")

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Search",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close search", tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(72.dp).padding(start = 30.dp, end = 18.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        textDirection = TextDirection.Content,
                    ),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { keyboardController?.hide() },
                    ),
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    "For chats & messages",
                                    color = Color.White.copy(alpha = 0.56f),
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Box {
                    TextButton(onClick = { scopeMenuExpanded = true }) {
                        Text(scopeLabels[searchScope.coerceIn(0, scopeLabels.lastIndex)], color = Color.White, fontSize = 19.sp)
                        Text(" ▾", color = Color.White, fontSize = 20.sp)
                    }
                    DropdownMenu(
                        expanded = scopeMenuExpanded,
                        onDismissRequest = { scopeMenuExpanded = false },
                    ) {
                        scopeLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    onSearchScopeChange(index)
                                    scopeMenuExpanded = false
                                },
                            )
                        }
                    }
                }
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
    onCreateConversationGroup: () -> Unit,
    onRenameConversationGroup: (String, String) -> Boolean,
    onDeleteConversationGroup: (String) -> Boolean,
    showSearch: Boolean,
    searchQuery: String,
    searchScope: Int,
    onSearchQueryChange: (String) -> Unit,
    onSearchScopeChange: (Int) -> Unit,
    onCloseSearch: () -> Unit,
    messageSearchConversations: List<Conversation>,
    isSearchingMessages: Boolean,
    messageSearchError: Boolean,
    onRefresh: () -> Unit,
    onInstallUpdate: (AppUpdate) -> Unit,
    onRequestDefault: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onArchiveConversation: (String, Boolean) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onTogglePinConversation: (String, Boolean) -> Unit,
    onRestoreConversation: (String) -> Unit,
    onRequestConversationDelete: (String) -> Unit,
    onRequestPermanentDelete: (String) -> Unit,
    onBeginSelection: (String) -> Unit,
    selectedConversationAddresses: Set<String>,
    isSelectingConversations: Boolean,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGroupActionsMenu by remember { mutableStateOf(false) }
    var editingGroupName by remember { mutableStateOf<String?>(null) }
    var renameGroupValue by remember { mutableStateOf("") }
    var deletingGroupName by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val messageSearchAddresses = messageSearchConversations.mapTo(mutableSetOf()) { it.address }
    val searchCandidates = if (showSearch && searchQuery.isNotBlank() && searchScope != 1) {
        (conversations + messageSearchConversations).distinctBy { it.address }
    } else {
        conversations
    }
    val query = searchQuery.trim()
    val normalizedQuery = normalizeSmsSearchText(query)
    val filteredConversations = searchCandidates.filter { conversation ->
        val matchesGroup = showSearch || showArchived || showTrash || selectedConversationGroup == null ||
            conversationGroupAssignments[conversation.address] == selectedConversationGroup
        val matchesChat = normalizeSmsSearchText(conversation.address).contains(normalizedQuery) ||
            normalizeSmsSearchText(conversation.displayName.orEmpty()).contains(normalizedQuery)
        val matchesMessage = conversation.address in messageSearchAddresses ||
            normalizeSmsSearchText(conversation.lastMessage).contains(normalizedQuery)
        val matchesQuery = when (searchScope) {
            1 -> matchesChat
            2 -> matchesMessage
            else -> matchesChat || matchesMessage
        }
        matchesGroup && matchesQuery
    }

    Column(modifier = modifier) {
        if (showSearch && !showArchived && !showTrash) {
            SearchTopBar(
                query = searchQuery,
                searchScope = searchScope,
                onQueryChange = onSearchQueryChange,
                onSearchScopeChange = onSearchScopeChange,
                onClose = onCloseSearch,
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showSearch && searchQuery.isBlank()) {
                Box(
                    Modifier.fillMaxSize().background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("عبارت موردنظر را برای جست‌وجو وارد کنید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            if (!showSearch && availableUpdate != null) {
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

            if (!showSearch && !isDefaultSmsApp) {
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
            } else if (!showSearch) {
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
                if (!showSearch && !showArchived && !showTrash) {
                    item(key = "conversation-group-tabs") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black)
                                .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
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
                                    .background(MaterialTheme.colorScheme.primary),
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "ایجاد گروه",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
                when {
                    loadError != null -> item(key = "conversation-error") { EmptyMessage(loadError) }
                    filteredConversations.isEmpty() && searchQuery.isNotBlank() && isSearchingMessages -> item(key = "search-in-progress") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("در حال جست‌وجو در متن پیام‌ها…", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    filteredConversations.isEmpty() && searchQuery.isNotBlank() && messageSearchError ->
                        item(key = "search-error") {
                            EmptyMessage("دسترسی به پیامک‌ها برای جست‌وجو ممکن نشد؛ برنامهٔ پیش‌فرض و مجوز خواندن پیامک‌ها را بررسی کنید.")
                        }
                    filteredConversations.isEmpty() && searchQuery.isNotBlank() -> item(key = "no-search-results") {
                        EmptyMessage("گفتگویی با این عبارت پیدا نشد.")
                    }
                    filteredConversations.isEmpty() -> item(key = "no-conversations") {
                        EmptyMessage(
                            when {
                                showTrash -> "سطل بازیافت خالی است."
                                showArchived -> "گفتگوی بایگانی‌شده‌ای ندارید."
                                selectedConversationGroup != null -> "در این گروه گفتگویی وجود ندارد."
                                else -> "هنوز گفتگویی ندارید. برای شروع، روی دکمهٔ پیام جدید بزنید."
                            },
                        )
                    }
                    else -> itemsIndexed(
                        items = filteredConversations,
                        key = { _, conversation -> "conversation-${conversation.address}" },
                    ) { index, conversation ->
                        Column(modifier = Modifier) {
                            ConversationCard(
                                conversation = conversation,
                                isArchived = showArchived,
                                isTrash = showTrash,
                                isSelected = conversation.address in selectedConversationAddresses,
                                isSelecting = isSelectingConversations,
                                onBeginSelection = { onBeginSelection(conversation.address) },
                                onArchive = { onArchiveConversation(conversation.address, !showArchived) },
                                onMoveToTrash = { onMoveToTrash(conversation.address) },
                                onTogglePin = { onTogglePinConversation(conversation.address, !conversation.isPinned) },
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
                                    modifier = Modifier.padding(start = 16.dp, end = 72.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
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
private fun ConversationGroupTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tabShape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .clip(tabShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ContactAvatar(
    displayName: String?,
    address: String,
    modifier: Modifier = Modifier.size(56.dp),
    selected: Boolean = false,
) {
    val palette = remember { avatarPalette() }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.linearGradient(palette))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (selected) "✓" else avatarInitials(displayName, address),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
        )
    }
}

private fun avatarPalette(): List<Color> = listOf(
    Color(0xFF1976D2),
    Color(0xFF1976D2),
)

private fun avatarInitials(displayName: String?, address: String): String {
    val name = displayName?.trim().orEmpty()
    if (name.isNotEmpty()) {
        val words = name.split(Regex("\\s+")).filter(String::isNotBlank)
        return words.take(2).joinToString("") { it.take(1) }.uppercase()
    }
    return address.filter(Char::isDigit).takeLast(2).ifBlank { address.take(1) }
}

private fun isRtlText(value: String): Boolean {
    val firstCharacter = value.firstOrNull() ?: return false
    val direction = Character.getDirectionality(firstCharacter)
    return direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
        direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationCard(
    conversation: Conversation,
    isArchived: Boolean,
    isTrash: Boolean,
    isSelected: Boolean,
    isSelecting: Boolean,
    onBeginSelection: () -> Unit,
    onArchive: () -> Unit,
    onMoveToTrash: () -> Unit,
    onTogglePin: () -> Unit,
    onRestore: () -> Unit,
    onRestoreToMain: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestPermanentDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(0.dp)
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
        CompositionLocalProvider(
            LocalViewConfiguration provides threeSecondViewConfiguration,
            LocalLayoutDirection provides LayoutDirection.Ltr,
        ) {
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
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    ContactAvatar(
                        displayName = conversation.displayName,
                        address = conversation.address,
                        modifier = Modifier.size(56.dp),
                        selected = isSelected,
                    )
                    if (conversation.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .sizeIn(minWidth = 19.dp, minHeight = 19.dp)
                                .background(Color(0xFF00C853), CircleShape)
                                .border(2.dp, Color.Black, CircleShape)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                conversation.unreadCount.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val conversationTitle = conversation.displayName ?: conversation.address
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (conversation.isPinned) {
                            PinGlyph(tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            conversationTitle,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = if (conversation.displayName == null) {
                                MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr)
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            textAlign = if (isRtlText(conversationTitle)) TextAlign.End else TextAlign.Start,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        conversation.lastMessage,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = if (isRtlText(conversation.lastMessage)) TextAlign.End else TextAlign.Start,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    formatConversationTime(conversation.date),
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                    text = { Text(if (conversation.isPinned) "برداشتن سنجاق" else "سنجاق‌کردن گفتگو") },
                    leadingIcon = { PinGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onTogglePin() },
                )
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
private fun PinGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val centerX = size.width / 2f
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.17f,
            center = Offset(centerX, size.height * 0.24f),
            style = Stroke(stroke),
        )
        drawLine(tint, Offset(centerX, size.height * 0.41f), Offset(centerX, size.height * 0.72f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.27f, size.height * 0.45f), Offset(size.width * 0.73f, size.height * 0.45f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(centerX, size.height * 0.72f), Offset(centerX, size.height * 0.93f), stroke, StrokeCap.Round)
    }
}

private data class RecipientContact(
    val rowId: String,
    val contactId: String,
    val name: String,
    val number: String,
    val phoneType: String,
    val photoUri: Uri?,
    val isFavorite: Boolean,
)

private data class RecipientContactGroup(
    val id: String,
    val title: String,
    val contactIds: Set<String>,
)

private fun loadRecipientContacts(context: android.content.Context): List<RecipientContact> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val projection = arrayOf(
        PhoneContract._ID,
        PhoneContract.CONTACT_ID,
        PhoneContract.DISPLAY_NAME,
        PhoneContract.NUMBER,
        PhoneContract.TYPE,
        PhoneContract.LABEL,
    )
    return runCatching {
        val favoriteIds = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID),
            "${ContactsContract.Contacts.STARRED}=1",
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            buildSet { while (cursor.moveToNext()) cursor.getString(idColumn)?.let(::add) }
        }.orEmpty()
        val photoByContactId = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.PHOTO_THUMBNAIL_URI),
            null,
            null,
            null,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            val photoColumn = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
            buildMap {
                while (cursor.moveToNext()) {
                    val photoUri = cursor.getString(photoColumn)?.takeIf(String::isNotBlank)?.let(Uri::parse)
                    if (photoUri != null) put(cursor.getString(idColumn), photoUri)
                }
            }
        }.orEmpty()
        context.contentResolver.query(
            PhoneContract.CONTENT_URI,
            projection,
            null,
            null,
            "${PhoneContract.DISPLAY_NAME} COLLATE LOCALIZED ASC, ${PhoneContract.IS_PRIMARY} DESC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(PhoneContract._ID)
            val contactIdColumn = cursor.getColumnIndexOrThrow(PhoneContract.CONTACT_ID)
            val nameColumn = cursor.getColumnIndexOrThrow(PhoneContract.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndexOrThrow(PhoneContract.NUMBER)
            val typeColumn = cursor.getColumnIndexOrThrow(PhoneContract.TYPE)
            val labelColumn = cursor.getColumnIndexOrThrow(PhoneContract.LABEL)
            buildList {
                while (cursor.moveToNext()) {
                    val number = cursor.getString(numberColumn)?.trim().orEmpty()
                    if (number.isBlank()) continue
                    val name = cursor.getString(nameColumn)?.trim().orEmpty().ifBlank { number }
                    val phoneType = PhoneContract.getTypeLabel(
                        context.resources,
                        cursor.getInt(typeColumn),
                        cursor.getString(labelColumn),
                    ).toString()
                    val contactId = cursor.getString(contactIdColumn).orEmpty()
                    add(
                        RecipientContact(
                            rowId = cursor.getString(idColumn) ?: number,
                            contactId = contactId,
                            name = name,
                            number = number,
                            phoneType = phoneType,
                            photoUri = photoByContactId[contactId],
                            isFavorite = contactId in favoriteIds,
                        ),
                    )
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

private fun loadRecipientGroups(context: android.content.Context): List<RecipientContactGroup> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    return runCatching {
        context.contentResolver.query(
            ContactsGroupsContract.CONTENT_URI,
            arrayOf(ContactsGroupsContract._ID, ContactsGroupsContract.TITLE),
            "${ContactsGroupsContract.DELETED}=0 AND ${ContactsGroupsContract.TITLE} IS NOT NULL",
            null,
            "${ContactsGroupsContract.TITLE} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(ContactsGroupsContract._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(ContactsGroupsContract.TITLE)
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idColumn) ?: continue
                    val title = cursor.getString(titleColumn)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val contactIds = context.contentResolver.query(
                        ContactsDataContract.CONTENT_URI,
                        arrayOf(ContactsDataContract.CONTACT_ID),
                        "${ContactsDataContract.MIMETYPE}=? AND ${GroupMembershipContract.GROUP_ROW_ID}=?",
                        arrayOf(GroupMembershipContract.CONTENT_ITEM_TYPE, id),
                        null,
                    )?.use { members ->
                        val contactIdColumn = members.getColumnIndexOrThrow(ContactsDataContract.CONTACT_ID)
                        buildSet {
                            while (members.moveToNext()) members.getString(contactIdColumn)?.let(::add)
                        }
                    }.orEmpty()
                    add(RecipientContactGroup(id, title, contactIds))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipientPickerScreen(
    hasContactsPermission: Boolean,
    refreshToken: Int,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedGroupId: String?,
    onGroupSelected: (String?) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onSelectContact: (RecipientContact) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var contacts by remember { mutableStateOf(emptyList<RecipientContact>()) }
    var groups by remember { mutableStateOf(emptyList<RecipientContactGroup>()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(hasContactsPermission, refreshToken) {
        if (hasContactsPermission) {
            isLoading = true
            val result = withContext(Dispatchers.IO) {
                loadRecipientContacts(context) to loadRecipientGroups(context)
            }
            contacts = result.first
            groups = result.second
            isLoading = false
        } else {
            contacts = emptyList()
            groups = emptyList()
        }
    }

    val visibleContacts = remember(contacts, groups, selectedTab, selectedGroupId, query) {
        val groupIds = groups.firstOrNull { it.id == selectedGroupId }?.contactIds
        contacts.filter { contact ->
            val inTab = when (selectedTab) {
                2 -> contact.isFavorite
                0 -> selectedGroupId != null && contact.contactId in groupIds.orEmpty()
                else -> true
            }
            val matchesQuery = query.isBlank() ||
                contact.name.contains(query.trim(), ignoreCase = true) ||
                contact.number.contains(query.trim(), ignoreCase = true) ||
                contact.phoneType.contains(query.trim(), ignoreCase = true)
            inTab && matchesQuery
        }
    }
    val visibleGroups = remember(groups, query) {
        groups.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier.background(Color.Black)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(58.dp).background(MaterialTheme.colorScheme.primary),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("گروه‌ها", "مخاطبان", "علاقه‌مندی‌ها").forEachIndexed { index, label ->
                Box(
                    modifier = Modifier.weight(1f).height(58.dp).clickable {
                        onTabSelected(index)
                        onGroupSelected(null)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selectedTab == index) Color.White else Color.White.copy(alpha = 0.58f),
                        fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                    )
                    if (selectedTab == index) {
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.White),
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("جست‌وجوی مخاطب یا شماره") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White) },
            singleLine = true,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF5B5B5B),
                unfocusedContainerColor = Color(0xFF5B5B5B),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = Color.White,
                focusedPlaceholderColor = Color.White.copy(alpha = 0.65f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.65f),
            ),
        )
        when {
            !hasContactsPermission -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("برای دیدن فهرست مخاطبان، اجازهٔ دسترسی لازم است.", color = Color.White)
                    Button(onClick = onRequestContactsPermission) { Text("اجازهٔ دسترسی") }
                }
            }
            isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            selectedTab == 0 && selectedGroupId == null -> {
                if (visibleGroups.isEmpty()) {
                    RecipientPickerEmpty("گروهی در مخاطبان این دستگاه پیدا نشد.", Modifier.weight(1f).fillMaxWidth())
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(visibleGroups, key = { it.id }) { group ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onGroupSelected(group.id) }
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) { Text(group.title.take(1), color = Color.White, fontSize = 22.sp) }
                                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                                    Text(group.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                    Text("${group.contactIds.size} مخاطب", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val list = visibleContacts
                if (list.isEmpty()) {
                    val message = when {
                        selectedTab == 0 -> "این گروه شمارهٔ تلفنی ندارد."
                        selectedTab == 2 -> "مخاطب موردعلاقه‌ای پیدا نشد."
                        else -> "مخاطبی با شمارهٔ تلفن پیدا نشد."
                    }
                    RecipientPickerEmpty(message, Modifier.weight(1f).fillMaxWidth())
                } else {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        if (selectedTab == 0 && selectedGroupId != null) {
                            item(key = "recipient-groups-back") {
                                TextButton(onClick = { onGroupSelected(null) }) {
                                    Text("بازگشت به گروه‌ها")
                                }
                            }
                        }
                        items(list, key = { it.rowId }) { contact ->
                            RecipientContactRow(contact = contact, onClick = { onSelectContact(contact) })
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RecipientPickerEmpty(message: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(message, color = Color(0xFF9E9E9E), textAlign = TextAlign.Center)
    }
}

@Composable
private fun RecipientContactRow(contact: RecipientContact, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecipientContactPhoto(contact, Modifier.size(56.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(contact.name, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${contact.phoneType}  ${contact.number}",
                color = Color(0xFF9E9E9E),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier.size(22.dp).border(2.dp, Color(0xFF00C853), CircleShape),
        )
    }
}

@Composable
private fun RecipientContactPhoto(contact: RecipientContact, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, contact.photoUri) {
        value = contact.photoUri?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
                }.getOrNull()
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contact.name,
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        ContactAvatar(contact.name, contact.number, modifier)
    }
}

@Composable
private fun ThreadScreen(
    address: String?,
    draftId: Int,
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
    var recipient by rememberSaveable(address, draftId) { mutableStateOf(address.orEmpty()) }
    var message by rememberSaveable(address, draftId) { mutableStateOf("") }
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
                        containerColor = MaterialTheme.colorScheme.primary,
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
                        Brush.linearGradient(listOf(Color(0xFF1565C0), Color(0xFF1E88E5)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFF202024), Color(0xFF18181B)))
                    },
                    shape = bubbleShape,
                )
                .then(
                    if (isSelected) Modifier.border(2.dp, Color(0xFF90CAF9), bubbleShape)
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

private fun formatConversationTime(timestamp: Long): String {
    val messageDate = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = java.util.Calendar.getInstance()
    val isToday = messageDate.get(java.util.Calendar.ERA) == today.get(java.util.Calendar.ERA) &&
        messageDate.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) &&
        messageDate.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)
    return if (isToday) formatTime(timestamp)
    else DateFormat.getDateInstance(DateFormat.SHORT).format(Date(timestamp))
}

private fun formatTime(timestamp: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))
