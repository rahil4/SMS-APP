package com.example.smsapp

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.GroupMembership as GroupMembershipContract
import android.provider.ContactsContract.CommonDataKinds.Phone as PhoneContract
import android.provider.ContactsContract.Data as ContactsDataContract
import android.provider.ContactsContract.Groups as ContactsGroupsContract
import android.provider.Settings
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var hasContactsPermission by mutableStateOf(false)
    private var refreshToken by mutableIntStateOf(0)
    private var messagesToken by mutableIntStateOf(0)
    private var incomingAddress by mutableStateOf<String?>(null)
    private var pickedContact by mutableStateOf<Pair<String, String?>?>(null)
    private var pendingSms by mutableStateOf<OutgoingSms?>(null)
    private var pendingInstallerFile: File? = null
    private var shownConversation: String? = null

    private val messagesObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            messagesToken++
        }
    }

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
        if (canSend) sendNow(queued)
        else toast("برای ارسال پیامک، اجازهٔ ارسال پیام و وضعیت تلفن لازم است.")
    }

    private val contactsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted
        refreshToken++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Headers draw their own colour behind the status bar, because each conversation has a different one.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        updateDefaultRole()
        incomingAddress = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.schemeSpecificPart?.substringBefore('?')
        setContent {
            SmsApp(
                isDefaultSmsApp = isDefaultSmsApp,
                hasContactsPermission = hasContactsPermission,
                refreshToken = refreshToken,
                messagesToken = messagesToken,
                initialAddress = incomingAddress,
                pickedContact = pickedContact,
                onRequestDefault = ::requestDefaultSmsApp,
                onRequestContactsPermission = ::requestContactsPermission,
                onSetPickedContact = { pickedContact = it },
                onClearPickedContact = { pickedContact = null },
                onSendMessage = ::sendMessage,
                onConversationShown = ::onConversationShown,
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
        // Throws until reading SMS is allowed; this runs again when the permission dialog closes.
        runCatching { contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, messagesObserver) }
        refreshToken++
        MessageNotifications.setOpenConversation(this, shownConversation)
        val pendingFile = pendingInstallerFile
        if (pendingFile != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageManager.canRequestPackageInstalls()) {
            pendingInstallerFile = null
            launchPackageInstaller(pendingFile)
        }
    }

    override fun onPause() {
        // Loading a conversation marks it as read, so new messages must not reload it while it is out of sight.
        contentResolver.unregisterContentObserver(messagesObserver)
        MessageNotifications.setOpenConversation(this, null)
        super.onPause()
    }

    /** A conversation can still be loading when the user leaves it. Only the screen in front may take it as read. */
    private fun onConversationShown(address: String?) {
        shownConversation = address
        if (lifecycle.currentState == Lifecycle.State.RESUMED) MessageNotifications.setOpenConversation(this, address)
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

    private fun sendMessage(addresses: List<String>, body: String, subscriptionId: Int?) {
        val recipients = addresses.map(String::trim).filter(String::isNotBlank).distinctBy(::conversationKey)
        if (recipients.isEmpty()) {
            toast("حداقل یک گیرنده انتخاب کنید.")
            return
        }
        val sms = OutgoingSms(recipients, body, subscriptionId)
        // SmsManager's carrier-aware segmentation may query SIM group information (GID1),
        // which Android protects with READ_PHONE_STATE on some devices.
        updateDefaultRole()
        val requiredPermissions = listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE)
        if (requiredPermissions.any {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
        ) {
            pendingSms = sms
            toast("برای ارسال پیامک، اجازهٔ پیامک و وضعیت تلفن را تأیید کنید.")
            val missingPermissions = requiredPermissions.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            smsPermissionsLauncher.launch(missingPermissions.toTypedArray())
            return
        }
        sendNow(sms)
    }

    private fun sendNow(sms: OutgoingSms) {
        try {
            sms.addresses.forEach { address -> SmsRepository.send(this, address, sms.body, sms.subscriptionId) }
            Drafts.onSent(this, sms.addresses, sms.body)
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

private data class OutgoingSms(val addresses: List<String>, val body: String, val subscriptionId: Int?)

/** How long the top bar offers to take a delete back, as in Textra. */
private const val UNDO_DELETE_MILLIS = 20_000L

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

/** The app's name on the home screen is set in Vazirmatn, the maintained successor of Vazir (SIL OFL 1.1; licence in Vazirmatn-OFL.txt at the repo root). */
private val AppNameFont = FontFamily(Font(R.font.vazirmatn_regular, FontWeight.Normal))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmsApp(
    isDefaultSmsApp: Boolean,
    hasContactsPermission: Boolean,
    refreshToken: Int,
    messagesToken: Int,
    initialAddress: String?,
    pickedContact: Pair<String, String?>?,
    onRequestDefault: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onSetPickedContact: (Pair<String, String?>) -> Unit,
    onClearPickedContact: () -> Unit,
    onSendMessage: (addresses: List<String>, body: String, subscriptionId: Int?) -> Unit,
    onConversationShown: (address: String?) -> Unit,
    onInstallDownloadedUpdate: (File) -> Unit,
    onRefresh: () -> Unit,
) {
    MaterialTheme(colorScheme = AppColors) {
        androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val context = LocalContext.current
            val keyboardController = LocalSoftwareKeyboardController.current
            var selectedAddress by rememberSaveable(initialAddress) { mutableStateOf(initialAddress) }
            // The messages from before a delete are in the trash, later ones are not. The open conversation shows one of the two.
            var isThreadInTrash by rememberSaveable(initialAddress) { mutableStateOf(false) }
            var composingNew by rememberSaveable { mutableStateOf(false) }
            var showRecipientPicker by rememberSaveable { mutableStateOf(false) }
            var recipientPickerTab by rememberSaveable { mutableIntStateOf(1) }
            var showRecipientActionsMenu by rememberSaveable { mutableStateOf(false) }
            var recipientSearch by rememberSaveable { mutableStateOf("") }
            var selectedContactGroupId by rememberSaveable { mutableStateOf<String?>(null) }
            var selectedRecipients by rememberSaveable(stateSaver = RecipientsSaver) { mutableStateOf(emptyList<RecipientContact>()) }
            var showAddRecipientNumberDialog by rememberSaveable { mutableStateOf(false) }
            var addRecipientNumber by rememberSaveable { mutableStateOf("") }
            // To one recipient, the text of a new message is the draft of that conversation already.
            var newMessageAddress by rememberSaveable { mutableStateOf(Drafts.NEW_MESSAGE) }
            var newMessageStartedAt by rememberSaveable { mutableLongStateOf(0L) }
            var conversations by remember { mutableStateOf(emptyList<Conversation>()) }
            var thread by remember(selectedAddress) { mutableStateOf<List<SmsItem>?>(null) }
            var selectedMessageIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
            var showDeleteSelectionDialog by remember { mutableStateOf(false) }
            var threadContactName by remember(selectedAddress) {
                val key = selectedAddress?.let(::conversationKey)
                mutableStateOf(pickedContact?.second ?: conversations.firstOrNull { it.key == key }?.displayName)
            }
            val defaultHeaderColor = MaterialTheme.colorScheme.primary
            val headerAddress = selectedAddress ?: selectedRecipients.singleOrNull()?.number
            var headerColor by remember(headerAddress) {
                mutableStateOf(headerAddress?.let { ContactPreferences.color(context, it) } ?: defaultHeaderColor)
            }
            var isThreadMuted by remember(selectedAddress) {
                mutableStateOf(selectedAddress?.let { ContactPreferences.isMuted(context, it) } ?: false)
            }
            var showContactDetails by rememberSaveable(selectedAddress) { mutableStateOf(false) }
            var showContactColorDialog by rememberSaveable(selectedAddress) { mutableStateOf(false) }
            val simCards by produceState(emptyList<SimCard>(), refreshToken) {
                value = withContext(Dispatchers.IO) { activeSimCards(context) }
            }
            var loadError by remember { mutableStateOf<String?>(null) }
            var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
            var isCheckingUpdate by remember { mutableStateOf(false) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableStateOf<Int?>(0) }
            var updateMessage by remember { mutableStateOf<String?>(null) }
            var isRefreshing by remember { mutableStateOf(false) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            // What the far ends of a conversation swipe do; the settings change it on this device.
            var swipeRightAction by remember { mutableStateOf(SwipePreferences.dragRight(context)) }
            var swipeLeftAction by remember { mutableStateOf(SwipePreferences.dragLeft(context)) }
            // The stored calendar, back at every launch; tests clear the preferences before each one.
            remember { DateCalendarStore.load(context) }
            remember { FontZoom.load(context) }
            remember { TabIconSize.load(context) }
            remember { MessageListSettings.load(context) }
            val dateCalendar = DateCalendarStore.calendar.value
            var selectedTab by rememberSaveable(stateSaver = InboxTab.Saver) { mutableStateOf<InboxTab>(InboxTab.Main) }
            var showTrash by rememberSaveable { mutableStateOf(false) }
            var showSpam by rememberSaveable { mutableStateOf(false) }
            var showConversationDeleteDialog by remember { mutableStateOf(false) }
            var showSelectionColourDialog by remember { mutableStateOf(false) }
            var showPermanentDeleteDialog by remember { mutableStateOf(false) }
            // How often the list was changed here, and how many of those changes are stored. A list that was read in between can
            // still be without them, so it is not shown. The next one follows as soon as everything is stored.
            var listChanges by remember { mutableIntStateOf(0) }
            var storedListChanges by remember { mutableIntStateOf(0) }
            var undoableDelete by remember { mutableStateOf<Set<TrashEntry>>(emptySet()) }
            var deleteToast by remember { mutableStateOf<Toast?>(null) }
            var pendingConversationAddresses by remember { mutableStateOf<Set<String>>(emptySet()) }
            var isSelectingConversations by rememberSaveable { mutableStateOf(false) }
            var selectedConversationKeys by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
            val groups = remember(ConversationGroupsRepository.changes) { ConversationGroupsRepository.load(context) }
            // A tab that went away — renamed, deleted, switched off — leaves the main tab chosen.
            LaunchedEffect(groups, selectedTab) {
                val stale = (selectedTab as? InboxTab.Group)?.let { it.name !in groups.names } ?: false
                if (stale || (selectedTab != InboxTab.Main && selectedTab != InboxTab.Archive && !groups.isVisible(selectedTab))) {
                    selectedTab = InboxTab.Main
                }
            }
            // The conversations that are about to get another group. The new one that is being named is for them, if there are any.
            var pendingGroupAssignments by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
            var isNamingNewGroup by rememberSaveable { mutableStateOf(false) }
            var groupToFill by rememberSaveable { mutableStateOf<String?>(null) }
            var showSearch by rememberSaveable { mutableStateOf(false) }
            var searchScope by rememberSaveable { mutableIntStateOf(0) }
            var showInboxMenu by remember { mutableStateOf(false) }
            var searchQuery by rememberSaveable { mutableStateOf("") }
            var messageSearchConversations by remember { mutableStateOf(emptyList<Conversation>()) }
            var isSearchingMessages by remember { mutableStateOf(false) }
            var messageSearchError by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(showSearch, searchQuery, searchScope, showTrash, isDefaultSmsApp) {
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
                            SmsRepository.searchMessageConversations(context, query, inTrash = showTrash)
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

            LaunchedEffect(undoableDelete) {
                if (undoableDelete.isNotEmpty()) {
                    delay(UNDO_DELETE_MILLIS)
                    undoableDelete = emptySet()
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

            /** Storing a change and reading the list again takes a moment, so the list has the change right away. */
            fun changeList(change: (List<Conversation>) -> List<Conversation>, store: suspend () -> Unit = {}) {
                conversations = change(conversations)
                listChanges++
                // The main thread: after the store on the IO thread, the toasts and the list's own state are touched here.
                scope.launch(Dispatchers.Main) {
                    store()
                    storedListChanges++
                    onRefresh()
                }
            }

            fun removeFromList(addresses: Set<String>, store: suspend () -> Unit = {}) {
                val keys = addresses.map(::conversationKey)
                changeList({ list -> list.filterNot { it.key in keys } }, store)
            }

            /** Whether one of these conversations is open. The list can have it under another way to write its number. */
            fun isOpen(addresses: Set<String>) = selectedAddress?.let(::conversationKey) in addresses.map(::conversationKey)

            fun closeThread() {
                selectedAddress = null
                isThreadInTrash = false
                composingNew = false
                selectedRecipients = emptyList()
                onClearPickedContact()
            }

            fun storeArchived(addresses: Set<String>, archived: Boolean) {
                addresses.forEach { SmsRepository.setConversationArchived(context, it, archived) }
                val keys = addresses.map(::conversationKey)
                changeList({ list -> list.map { if (it.key in keys) it.copy(isArchived = archived) else it } })
            }

            fun setArchived(address: String, archived: Boolean) {
                storeArchived(setOf(address), archived)
                Toast.makeText(
                    context,
                    if (archived) "گفتگو بایگانی شد." else "گفتگو از بایگانی خارج شد.",
                    Toast.LENGTH_SHORT,
                ).show()
            }

            fun moveConversationsToTrash(addresses: Set<String>) {
                removeFromList(addresses) {
                    try {
                        undoableDelete = withContext(Dispatchers.IO) {
                            // First, because a message that comes after the delete is not deleted, and its notification has to stay.
                            addresses.forEach { MessageNotifications.cancel(context, it) }
                            SmsRepository.moveToTrash(context, addresses)
                        }
                        if (isOpen(addresses)) closeThread()
                        TrashCleanupScheduler.schedule(context)
                        deleteToast = Toast.makeText(context, "${addresses.size} گفتگو به سطل بازیافت منتقل شد؛ تا ۳۰ روز قابل بازیابی است.", Toast.LENGTH_LONG)
                            .also(Toast::show)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        Toast.makeText(context, "حذف گفتگو ناموفق بود.", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            fun undoDelete() {
                SmsRepository.undoMoveToTrash(context, undoableDelete)
                undoableDelete = emptySet()
                TrashCleanupScheduler.schedule(context)
                deleteToast?.cancel()
                Toast.makeText(context, "حذف لغو شد.", Toast.LENGTH_SHORT).show()
                requestRefresh()
            }

            /** For conversations that have left the trash in another way. */
            fun forgetDelete(addresses: Set<String>) {
                val keys = addresses.map(::conversationKey)
                undoableDelete = undoableDelete.filterNotTo(mutableSetOf()) { conversationKey(it.address) in keys }
            }

            fun moveConversationToTrash(address: String) = moveConversationsToTrash(setOf(address))

            fun markConversationsSpam(addresses: Set<String>, spam: Boolean) {
                ConversationGroupsRepository.setSpam(context, addresses, spam)
                if (spam) addresses.forEach { MessageNotifications.cancel(context, it) }
                Toast.makeText(
                    context,
                    if (spam) "${addresses.size} گفتگو به اسپم منتقل شد." else "${addresses.size} گفتگو از اسپم خارج شد.",
                    Toast.LENGTH_SHORT,
                ).show()
            }

            fun markConversationSpam(address: String, spam: Boolean) = markConversationsSpam(setOf(address), spam)

            fun restoreConversationsToMain(addresses: Set<String>) {
                addresses.forEach {
                    SmsRepository.restoreFromTrash(context, it)
                    SmsRepository.setConversationArchived(context, it, archived = false)
                }
                if (isOpen(addresses)) isThreadInTrash = false
                TrashCleanupScheduler.schedule(context)
                Toast.makeText(context, "${addresses.size} گفتگو به بخش اصلی بازگردانده شد.", Toast.LENGTH_SHORT).show()
                forgetDelete(addresses)
                removeFromList(addresses)
            }

            fun restoreConversation(address: String) = restoreConversationsToMain(setOf(address))

            fun archiveConversations(addresses: Set<String>, archived: Boolean) {
                storeArchived(addresses, archived)
                Toast.makeText(
                    context,
                    if (archived) "${addresses.size} گفتگو بایگانی شد." else "${addresses.size} گفتگو از بایگانی خارج شد.",
                    Toast.LENGTH_SHORT,
                ).show()
            }

            fun permanentlyDeleteConversations(addresses: Set<String>) {
                if (isOpen(addresses)) closeThread()
                forgetDelete(addresses)
                // From the spam screen the messages were never trashed, so all of them go — and the spam mark with them.
                val onlyTrashed = !showSpam
                if (showSpam) ConversationGroupsRepository.setSpam(context, addresses, spam = false)
                scope.launch {
                    try {
                        val count = withContext(Dispatchers.IO) {
                            addresses.sumOf { SmsRepository.deleteConversationPermanently(context, it, onlyTrashed) }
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
                val key = conversationKey(address)
                selectedConversationKeys = if (key in selectedConversationKeys) selectedConversationKeys - key else selectedConversationKeys + key
                if (selectedConversationKeys.isEmpty()) isSelectingConversations = false
            }

            fun clearConversationSelection() {
                selectedConversationKeys = emptySet()
                isSelectingConversations = false
            }

            fun assignConversationsToGroup(addresses: Set<String>, groupName: String?) {
                // Without a group, only those that had one change.
                val count = if (groupName != null) addresses.size else addresses.count { conversationKey(it) in groups.groupOf }
                ConversationGroupsRepository.assignGroup(context, addresses, groupName)
                // The archive is a tab like the groups are, so conversations leave it for a group.
                if (groupName != null) storeArchived(addresses, archived = false)
                if (count > 0) {
                    Toast.makeText(
                        context,
                        if (groupName != null) "$count گفتگو به گروه «$groupName» اضافه شد." else "$count گفتگو از گروه خارج شد.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                pendingGroupAssignments = emptySet()
                clearConversationSelection()
            }

            /** A new group is for the conversations that wait for one. Without any, the next step is to choose some. */
            fun createGroup(rawName: String, iconId: String): Boolean {
                if (!ConversationGroupsRepository.createGroup(context, rawName, iconId)) return false
                val name = rawName.trim()
                isNamingNewGroup = false
                if (pendingGroupAssignments.isNotEmpty()) {
                    assignConversationsToGroup(pendingGroupAssignments, name)
                } else {
                    selectedTab = InboxTab.Group(name)
                    groupToFill = name
                }
                return true
            }

            fun toggleMessageSelection(messageId: Long) {
                selectedMessageIds = if (messageId in selectedMessageIds) {
                    selectedMessageIds - messageId
                } else {
                    selectedMessageIds + messageId
                }
            }

            fun copySelectedMessages() {
                val text = thread.orEmpty()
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

            fun addRecipientPhoneNumber(rawNumber: String) {
                val number = normalizePhoneNumber(rawNumber)
                if (number == null) {
                    Toast.makeText(context, "شمارهٔ تلفن معتبر وارد کنید.", Toast.LENGTH_SHORT).show()
                    return
                }
                val key = conversationKey(number)
                if (selectedRecipients.none { conversationKey(it.number) == key }) {
                    selectedRecipients = selectedRecipients + recipient(name = number, number = number)
                }
                showAddRecipientNumberDialog = false
            }

            /** What was typed for the recipients before stays in the text field. */
            fun onRecipientsChanged() {
                val address = selectedRecipients.singleOrNull()?.number ?: Drafts.NEW_MESSAGE
                Drafts.move(context, from = newMessageAddress, to = address, since = newMessageStartedAt)
                newMessageAddress = address
            }

            fun closeRecipientPicker() {
                keyboardController?.hide()
                showRecipientPicker = false
                recipientSearch = ""
                selectedContactGroupId = null
                if (composingNew) onRecipientsChanged() else selectedRecipients = emptyList()
            }

            fun handleAppBack() {
                when {
                    showAddRecipientNumberDialog -> showAddRecipientNumberDialog = false
                    showRecipientPicker -> closeRecipientPicker()
                    showDeleteSelectionDialog -> showDeleteSelectionDialog = false
                    showConversationDeleteDialog -> showConversationDeleteDialog = false
                    showPermanentDeleteDialog -> showPermanentDeleteDialog = false
                    showSelectionColourDialog -> showSelectionColourDialog = false
                    selectedMessageIds.isNotEmpty() -> selectedMessageIds = emptySet()
                    isSelectingConversations -> clearConversationSelection()
                    showSearch -> closeSearch()
                    showSettings -> showSettings = false
                    showContactDetails -> showContactDetails = false
                    selectedAddress != null || composingNew -> {
                        closeThread()
                        requestRefresh()
                    }
                    showTrash -> {
                        showTrash = false
                        requestRefresh()
                    }
                    showSpam -> {
                        showSpam = false
                        requestRefresh()
                    }
                    else -> selectedTab = InboxTab.Main
                }
            }

            BackHandler(
                enabled = showAddRecipientNumberDialog || showDeleteSelectionDialog || showConversationDeleteDialog || showPermanentDeleteDialog || showSelectionColourDialog ||
                    selectedMessageIds.isNotEmpty() || isSelectingConversations || showSearch || showRecipientPicker || showSettings || showSpam ||
                    showTrash || selectedAddress != null || composingNew || selectedTab != InboxTab.Main,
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
                        runCatching { SmsRepository.contactName(context, address) }.getOrNull()
                    }
                    else -> null
                }
            }

            LaunchedEffect(refreshToken, messagesToken, selectedAddress, isThreadInTrash, isDefaultSmsApp, showTrash) {
                if (!isDefaultSmsApp) {
                    conversations = emptyList()
                    thread = emptyList()
                    isRefreshing = false
                } else {
                    loadError = null
                    try {
                        val stored = storedListChanges
                        val (list, messages) = withContext(Dispatchers.IO) {
                            if (selectedAddress != null) {
                                null to SmsRepository.loadThread(context, selectedAddress!!, isThreadInTrash)
                            } else {
                                SmsRepository.loadConversations(context, inTrash = showTrash) to emptyList()
                            }
                        }
                        if (list == null) thread = messages else if (stored == listChanges) conversations = list
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: SecurityException) {
                        loadError = "دسترسی پیامک‌ها داده نشده است. مجوزها را از تنظیمات برنامه بررسی کنید."
                    } catch (_: Exception) {
                        loadError = "خواندن پیام‌ها با خطا روبه‌رو شد. دوباره تلاش کنید."
                    } finally {
                        isRefreshing = false
                    }
                }
            }

            val isThreadOpen = !showRecipientPicker && !showSettings && (selectedAddress != null || composingNew)
            val unreadCounts = remember(conversations, groups) {
                buildMap<InboxTab, Int> {
                    conversations.forEach { conversation ->
                        groups.tabsOf(conversation).forEach { tab -> put(tab, (get(tab) ?: 0) + conversation.unreadCount) }
                    }
                }
            }
            // The categories the chosen conversations belong to, for colouring them together.
            val selectionTabs = remember(conversations, groups, selectedConversationKeys) {
                conversations.filter { it.key in selectedConversationKeys }
                    .mapNotNull { conversation ->
                        (groups.tabsOf(conversation) - setOf(InboxTab.Main, InboxTab.Archive, InboxTab.Spam)).singleOrNull()
                    }
                    .distinct()
            }
            // The top bar of the list takes the colour of the tab whose category is chosen. The others keep the usual blue.
            val defaultBarColor = MaterialTheme.colorScheme.primary
            val inboxBarColor = remember(selectedTab, groups, defaultBarColor) {
                groups.colors[InboxTab.id(selectedTab)]?.let { Color(it) } ?: defaultBarColor
            }
            val inboxBarContentColor = barContentColor(inboxBarColor)
            // The icons of the status bar must be seen on the colour behind them.
            val statusColor = when {
                isThreadOpen -> headerColor
                showRecipientPicker -> MaterialTheme.colorScheme.primary
                // With these the search bar of its own stands in place of the top bar.
                showSearch && !isSelectingConversations && selectedAddress == null && !composingNew && !showSettings ->
                    MaterialTheme.colorScheme.primary
                else -> inboxBarColor
            }
            val activity = LocalContext.current as? Activity
            LaunchedEffect(statusColor) {
                val window = activity?.window ?: return@LaunchedEffect
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
                    statusColor.luminance() > 0.3f
            }

            // The messages on the screen are read. Those in the trash are older than any notification, so they do not count.
            val readAddress = selectedAddress.takeIf { thread != null && isThreadOpen && !showContactDetails && !isThreadInTrash }
            LaunchedEffect(readAddress) { onConversationShown(readAddress) }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.ime),
                topBar = {
                    if (showSearch && !isSelectingConversations && selectedAddress == null && !composingNew && !showSettings) {
                        Spacer(Modifier.height(0.dp))
                    } else if (isThreadOpen && selectedMessageIds.isEmpty()) {
                        val openAddress = selectedAddress
                        val recipient = selectedRecipients.singleOrNull()
                        ThreadTopBar(
                            title = when {
                                openAddress != null -> threadContactName ?: remember(openAddress) { formatPhoneNumber(context, openAddress) }
                                recipient != null -> recipient.name
                                selectedRecipients.isNotEmpty() -> "${selectedRecipients.size} گیرنده"
                                else -> "پیام جدید"
                            },
                            subtitle = recipient?.number?.takeIf { openAddress == null && it != recipient.name },
                            initials = avatarInitials(if (openAddress != null) threadContactName else recipient?.name),
                            color = headerColor,
                            onBack = ::handleAppBack,
                            address = openAddress,
                            onShowDetails = if (openAddress == null) {
                                null
                            } else {
                                {
                                    keyboardController?.hide()
                                    showContactDetails = true
                                }
                            },
                        )
                    } else {
                        Column {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        TopAppBar(
                        title = {
                            when {
                                showRecipientPicker -> Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("To", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Normal)
                                    BasicTextField(
                                        value = recipientSearch,
                                        onValueChange = { recipientSearch = it },
                                        modifier = Modifier.weight(1f).padding(start = 14.dp, end = 6.dp),
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                                        cursorBrush = SolidColor(Color.White),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        decorationBox = { innerTextField ->
                                            Box {
                                                if (recipientSearch.isBlank()) {
                                                    Text("نام یا شماره", color = Color.White.copy(alpha = 0.65f))
                                                }
                                                innerTextField()
                                            }
                                        },
                                    )
                                    Box {
                                        IconButton(
                                            onClick = { showRecipientActionsMenu = true },
                                            modifier = Modifier.semantics { contentDescription = "افزودن مخاطب یا شماره" },
                                        ) {
                                            RecipientAddGlyph()
                                        }
                                        DropdownMenu(
                                            expanded = showRecipientActionsMenu,
                                            onDismissRequest = { showRecipientActionsMenu = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("افزودن شمارهٔ جدید") },
                                                onClick = {
                                                    showRecipientActionsMenu = false
                                                    addRecipientNumber = recipientSearch.trim()
                                                    showAddRecipientNumberDialog = true
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("ایجاد مخاطب جدید") },
                                                onClick = {
                                                    showRecipientActionsMenu = false
                                                    val intent = Intent(Intent.ACTION_INSERT).apply {
                                                        type = ContactsContract.Contacts.CONTENT_TYPE
                                                        if (recipientSearch.isNotBlank()) {
                                                            putExtra(ContactsContract.Intents.Insert.PHONE, recipientSearch.trim())
                                                        }
                                                    }
                                                    try {
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {
                                                        Toast.makeText(context, "برنامهٔ مخاطبان در دسترس نیست.", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                                selectedMessageIds.isNotEmpty() -> Text(
                                    "${selectedMessageIds.size} پیام انتخاب شد",
                                    fontWeight = FontWeight.SemiBold,
                                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                                )
                                isSelectingConversations -> Text(
                                    "${selectedConversationKeys.size} گفتگو",
                                    fontWeight = FontWeight.SemiBold,
                                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                                )
                                showSpam && selectedAddress == null -> Text("اسپم", fontWeight = FontWeight.Bold)
                                showTrash && selectedAddress == null -> Text("سطل بازیافت", fontWeight = FontWeight.Bold)
                                showSettings -> Text("تنظیمات")
                                else -> Text(
                                    // The archive's tab shows no name; the inbox carries the app's own name, in Vazir.
                                    if (selectedTab == InboxTab.Archive) "بایگانی" else "پیامک",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = if (selectedTab == InboxTab.Archive) null else AppNameFont,
                                )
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
                            } else if (showSettings || showTrash || showSpam) {
                                IconButton(onClick = ::handleAppBack) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                                }
                            }
                        },
                        actions = {
                            if (showRecipientPicker) {
                                IconButton(onClick = ::closeRecipientPicker) {
                                    Icon(Icons.Filled.Close, contentDescription = "بستن انتخاب گیرندگان")
                                }
                            } else if (isSelectingConversations) {
                                val canAct = selectedConversationKeys.isNotEmpty()
                                if (showSpam) {
                                    TopBarButton("خارج از اسپم", enabled = canAct) {
                                        markConversationsSpam(selectedConversationKeys, spam = false)
                                        clearConversationSelection()
                                    }
                                    IconButton(
                                        enabled = canAct,
                                        onClick = {
                                            pendingConversationAddresses = selectedConversationKeys
                                            showPermanentDeleteDialog = true
                                        },
                                    ) {
                                        TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                                    }
                                } else if (showTrash) {
                                    TopBarButton("بازیابی", enabled = canAct) {
                                        restoreConversationsToMain(selectedConversationKeys)
                                        clearConversationSelection()
                                    }
                                    IconButton(
                                        enabled = canAct,
                                        onClick = {
                                            pendingConversationAddresses = selectedConversationKeys
                                            showPermanentDeleteDialog = true
                                        },
                                    ) {
                                        TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                                    }
                                } else {
                                    // The search finds both, archived conversations and others.
                                    val areArchived = if (showSearch) {
                                        conversations.filter { it.key in selectedConversationKeys }.all { it.isArchived }
                                    } else {
                                        selectedTab == InboxTab.Archive
                                    }
                                    TopBarButton("رنگ نوار", enabled = canAct && selectionTabs.isNotEmpty()) { showSelectionColourDialog = true }
                                    TopBarButton("انتقال به گروه", enabled = canAct) { pendingGroupAssignments = selectedConversationKeys }
                                    TopBarButton(if (areArchived) "بازگردانی" else "بایگانی", enabled = canAct) {
                                        archiveConversations(selectedConversationKeys, archived = !areArchived)
                                        clearConversationSelection()
                                    }
                                    TopBarButton("اسپم", enabled = canAct) {
                                        markConversationsSpam(selectedConversationKeys, spam = true)
                                        clearConversationSelection()
                                    }
                                    IconButton(
                                        enabled = canAct,
                                        onClick = {
                                            pendingConversationAddresses = selectedConversationKeys
                                            showConversationDeleteDialog = true
                                        },
                                    ) {
                                        TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                                    }
                                }
                            } else if (selectedMessageIds.isNotEmpty()) {
                                TopBarButton("کپی", onClick = ::copySelectedMessages)
                                IconButton(onClick = { showDeleteSelectionDialog = true }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف پیام‌های انتخاب‌شده")
                                }
                            } else if (!showSettings) {
                                if (undoableDelete.isNotEmpty()) UndoDeleteButton(::undoDelete)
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
                                            text = { Text(if (showTrash) "بازگشت به صندوق پیام‌ها" else "سطل بازیافت") },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showTrash = !showTrash
                                                if (showTrash) showSpam = false
                                                requestRefresh()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (showSpam) "بازگشت به صندوق پیام‌ها" else "اسپم") },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showSpam = !showSpam
                                                if (showSpam) showTrash = false
                                                requestRefresh()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تنظیمات") },
                                            onClick = {
                                                showInboxMenu = false
                                                closeSearch()
                                                showSettings = true
                                            },
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = when {
                                isThreadOpen -> headerColor
                                showRecipientPicker -> MaterialTheme.colorScheme.primary
                                else -> inboxBarColor
                            },
                            // The thread header and the recipient picker keep their white text; only the list's bar follows its colour.
                            titleContentColor = if (isThreadOpen || showRecipientPicker) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                inboxBarContentColor
                            },
                            navigationIconContentColor = if (isThreadOpen || showRecipientPicker) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                inboxBarContentColor
                            },
                            actionIconContentColor = if (isThreadOpen || showRecipientPicker) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                inboxBarContentColor
                            },
                        ),
                        )
                        }
                        if (!showRecipientPicker && !showSettings && !isThreadOpen && !showTrash && !showSpam && !showSearch) {
                            InboxTabs(
                                groups = groups,
                                selected = selectedTab,
                                unreadCounts = unreadCounts,
                                isEnabled = !isSelectingConversations,
                                barColor = inboxBarColor,
                                onSelect = { selectedTab = it },
                                onCreateGroup = { isNamingNewGroup = true },
                                onAddConversations = { groupToFill = it },
                            )
                        }
                        }
                    }
                },
                floatingActionButtonPosition = FabPosition.Start,
                floatingActionButton = {
                    if (selectedAddress == null && !composingNew && !showRecipientPicker && !showSettings && !showSearch && selectedTab != InboxTab.Archive && !showTrash && !showSpam && !isSelectingConversations) {
                        FloatingActionButton(
                            onClick = {
                                closeSearch()
                                onClearPickedContact()
                                selectedRecipients = emptyList()
                                recipientSearch = ""
                                recipientPickerTab = 1
                                selectedContactGroupId = null
                                Drafts.remove(context, Drafts.NEW_MESSAGE)
                                newMessageAddress = Drafts.NEW_MESSAGE
                                newMessageStartedAt = System.currentTimeMillis()
                                composingNew = false
                                showRecipientPicker = true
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
                            selectedRecipients = selectedRecipients,
                            onToggleRecipient = { contact ->
                                val key = conversationKey(contact.number)
                                selectedRecipients = if (selectedRecipients.any { conversationKey(it.number) == key }) {
                                    selectedRecipients.filterNot { conversationKey(it.number) == key }
                                } else {
                                    selectedRecipients + contact
                                }
                            },
                            onAddPhoneNumber = ::addRecipientPhoneNumber,
                            onContinue = {
                                val firstRecipient = selectedRecipients.firstOrNull()
                                if (firstRecipient != null) {
                                    onSetPickedContact(firstRecipient.number to firstRecipient.name)
                                    composingNew = true
                                    closeRecipientPicker()
                                }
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
                            swipeRightAction = swipeRightAction,
                            swipeLeftAction = swipeLeftAction,
                            onSwipeActionChange = { right, action ->
                                if (right) {
                                    SwipePreferences.setDragRight(context, action)
                                    swipeRightAction = action
                                } else {
                                    SwipePreferences.setDragLeft(context, action)
                                    swipeLeftAction = action
                                }
                            },
                            dateCalendar = dateCalendar,
                            onDateCalendarChange = { DateCalendarStore.set(context, it) },
                            groups = groups,
                            onTabVisibilityChange = { tab, visible ->
                                ConversationGroupsRepository.setTabVisible(context, tab, visible)
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                    isThreadOpen -> {
                        ThreadScreen(
                            address = selectedAddress,
                            draftAddress = selectedAddress ?: newMessageAddress,
                            isInTrash = isThreadInTrash,
                            contactName = threadContactName,
                            contactColor = headerColor,
                            items = thread,
                            loadError = loadError,
                            simCards = simCards,
                            selectedRecipients = selectedRecipients,
                            selectedMessageIds = selectedMessageIds,
                            onPickContact = {
                                recipientPickerTab = 1
                                showRecipientPicker = true
                            },
                            onRemoveRecipient = { number ->
                                val key = conversationKey(number)
                                selectedRecipients = selectedRecipients.filterNot { conversationKey(it.number) == key }
                                onRecipientsChanged()
                                if (selectedRecipients.isEmpty()) onClearPickedContact()
                                else onSetPickedContact(selectedRecipients.first().number to selectedRecipients.first().name)
                            },
                            onToggleMessageSelection = ::toggleMessageSelection,
                            onLongPressMessage = { messageId ->
                                if (messageId !in selectedMessageIds) {
                                    selectedMessageIds = selectedMessageIds + messageId
                                }
                            },
                            onSend = { addresses, body, subscriptionId ->
                                onSendMessage(addresses, body, subscriptionId)
                                // The new message belongs in the inbox, and the conversation it continues returns with it.
                                if (isThreadInTrash) restoreConversationsToMain(addresses.toSet())
                                if (selectedAddress == null && addresses.size == 1) {
                                    selectedAddress = addresses.first()
                                    composingNew = false
                                    selectedRecipients = emptyList()
                                    onClearPickedContact()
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
                        // Results of a finished search, without those that have moved to the trash or out of it since.
                        val searchResults = remember(messageSearchConversations, refreshToken, showTrash) {
                            val isListed = SmsRepository.trashFilter(context, inTrash = showTrash)
                            messageSearchConversations.filter { isListed(it.address, it.messageId, it.date) }
                        }
                        InboxScreen(
                            isDefaultSmsApp = isDefaultSmsApp,
                            hasContactsPermission = hasContactsPermission,
                            conversations = conversations,
                            loadError = loadError,
                            availableUpdate = availableUpdate,
                            isDownloadingUpdate = isDownloadingUpdate,
                            downloadProgress = downloadProgress,
                            isRefreshing = isRefreshing,
                            groups = groups,
                            tab = selectedTab,
                            showTrash = showTrash,
                            showSpam = showSpam,
                            showSearch = showSearch,
                            searchQuery = searchQuery,
                            searchScope = searchScope,
                            onSearchQueryChange = { searchQuery = it },
                            onSearchScopeChange = { searchScope = it },
                            onCloseSearch = ::closeSearch,
                            messageSearchConversations = searchResults,
                            isSearchingMessages = isSearchingMessages,
                            messageSearchError = messageSearchError,
                            onRefresh = ::requestRefresh,
                            onInstallUpdate = { update -> downloadAndInstall(update) },
                            onRequestDefault = onRequestDefault,
                            onRequestContactsPermission = onRequestContactsPermission,
                            onArchiveConversation = ::setArchived,
                            onMoveToTrash = ::moveConversationToTrash,
                            onUndoDelete = if (undoableDelete.isEmpty()) null else ::undoDelete,
                            onTogglePinConversation = { address, pinned ->
                                SmsRepository.setConversationPinned(context, address, pinned)
                                requestRefresh()
                            },
                            onAssignGroup = { address -> pendingGroupAssignments = setOf(address) },
                            onAddToGroup = { groupToFill = it },
                            onRestoreConversation = ::restoreConversation,
                            onSetSpamConversation = ::markConversationSpam,
                            onRequestConversationDelete = { address ->
                                pendingConversationAddresses = setOf(address)
                                showConversationDeleteDialog = true
                            },
                            onRequestPermanentDelete = { address ->
                                pendingConversationAddresses = setOf(address)
                                showPermanentDeleteDialog = true
                            },
                            onBeginSelection = { address ->
                                selectedConversationKeys = setOf(conversationKey(address))
                                isSelectingConversations = true
                            },
                            selectedConversationKeys = selectedConversationKeys,
                            isSelectingConversations = isSelectingConversations,
                            swipeRightAction = swipeRightAction,
                            swipeLeftAction = swipeLeftAction,
                            onOpen = { address ->
                                if (isSelectingConversations) {
                                    toggleConversationSelection(address)
                                } else {
                                    selectedMessageIds = emptySet()
                                    closeSearch()
                                    selectedAddress = address
                                    isThreadInTrash = showTrash
                                }
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                }
            }
            val detailsAddress = selectedAddress.takeIf { isThreadOpen && showContactDetails }
            if (detailsAddress != null) {
                val flags = remember(detailsAddress, refreshToken) { SmsRepository.conversationFlags(context, detailsAddress) }
                ContactDetails(
                    address = detailsAddress,
                    contactName = threadContactName,
                    color = headerColor,
                    isMuted = isThreadMuted,
                    flags = flags,
                    isInTrash = isThreadInTrash,
                    onCollapse = { showContactDetails = false },
                    onToggleMute = {
                        isThreadMuted = !isThreadMuted
                        ContactPreferences.setMuted(context, detailsAddress, isThreadMuted)
                        Toast.makeText(
                            context,
                            if (isThreadMuted) "اعلان‌های این گفتگو خاموش شد." else "اعلان‌های این گفتگو روشن شد.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onTogglePin = {
                        SmsRepository.setConversationPinned(context, detailsAddress, !flags.isPinned)
                        Toast.makeText(
                            context,
                            if (flags.isPinned) "سنجاق گفتگو برداشته شد." else "گفتگو سنجاق شد.",
                            Toast.LENGTH_SHORT,
                        ).show()
                        requestRefresh()
                    },
                    onToggleArchive = { setArchived(detailsAddress, !flags.isArchived) },
                    onAssignGroup = { pendingGroupAssignments = setOf(detailsAddress) },
                    onRefresh = ::requestRefresh,
                    onDelete = {
                        pendingConversationAddresses = setOf(detailsAddress)
                        if (isThreadInTrash) showPermanentDeleteDialog = true else showConversationDeleteDialog = true
                    },
                    onRestore = { restoreConversation(detailsAddress) },
                    onChangeColor = { showContactColorDialog = true },
                )
                if (showContactColorDialog) {
                    ContactColorDialog(
                        selected = headerColor,
                        onSelect = { color ->
                            ContactPreferences.setColor(context, detailsAddress, color)
                            headerColor = color
                            showContactColorDialog = false
                        },
                        onDismiss = { showContactColorDialog = false },
                    )
                }
            }
            groupToFill?.let { name ->
                AddToGroupScreen(
                    groupName = name,
                    groups = groups,
                    conversations = conversations,
                    onAdd = { addresses ->
                        groupToFill = null
                        assignConversationsToGroup(addresses, name)
                    },
                    onClose = { groupToFill = null },
                )
            }
            if (showAddRecipientNumberDialog) {
                AlertDialog(
                    onDismissRequest = { showAddRecipientNumberDialog = false },
                    title = { Text("افزودن شمارهٔ گیرنده") },
                    text = {
                        OutlinedTextField(
                            value = addRecipientNumber,
                            onValueChange = { addRecipientNumber = it },
                            label = { Text("شمارهٔ تلفن") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                            singleLine = true,
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { addRecipientPhoneNumber(addRecipientNumber) }) { Text("افزودن") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddRecipientNumberDialog = false }) { Text("لغو") }
                    },
                )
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
            if (showSelectionColourDialog) {
                val usual = GroupBarPalette.first().color
                GroupColorDialog(
                    selected = selectionTabs.firstOrNull()?.let { groups.colors[InboxTab.id(it)] }?.let { Color(it) } ?: usual,
                    onSelect = { color ->
                        selectionTabs.forEach { tab ->
                            ConversationGroupsRepository.setGroupColor(
                                context,
                                InboxTab.id(tab),
                                color.takeIf { it != usual }?.toArgb(),
                            )
                        }
                        showSelectionColourDialog = false
                    },
                    onDismiss = { showSelectionColourDialog = false },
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
            if (isNamingNewGroup) {
                GroupNameDialog(
                    title = "گروه جدید",
                    confirmLabel = "ایجاد",
                    onConfirm = ::createGroup,
                    onDismiss = {
                        isNamingNewGroup = false
                        pendingGroupAssignments = emptySet()
                    },
                )
            } else if (pendingGroupAssignments.isNotEmpty()) {
                AssignGroupDialog(
                    groups = groups,
                    addresses = pendingGroupAssignments,
                    onAssign = { assignConversationsToGroup(pendingGroupAssignments, it) },
                    onCreateGroup = { isNamingNewGroup = true },
                    onDismiss = { pendingGroupAssignments = emptySet() },
                )
            }
            if (showPermanentDeleteDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showPermanentDeleteDialog = false
                        pendingConversationAddresses = emptySet()
                    },
                    title = { Text("حذف دائمی ${pendingConversationAddresses.size} گفتگو؟") },
                    text = { Text(if (showSpam) "پیامک‌های اسپم برای همیشه از دستگاه حذف می‌شوند و قابل بازیابی نیستند." else "فقط پیامک‌هایی که در سطل بازیافت هستند برای همیشه از دستگاه حذف می‌شوند و قابل بازیابی نیستند.") },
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
    onUndoDelete: (() -> Unit)?,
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
                if (onUndoDelete != null) UndoDeleteButton(onUndoDelete)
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

/** A text button takes the app's blue by default, which cannot be seen on the bar. */
@Composable
private fun TopBarButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, enabled = enabled, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) { Text(text) }
}

@Composable
private fun UndoDeleteButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(AppIcons.Undo, contentDescription = "لغو حذف گفتگو", tint = LocalContentColor.current)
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
    groups: ConversationGroups,
    tab: InboxTab,
    showTrash: Boolean,
    showSpam: Boolean,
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
    onUndoDelete: (() -> Unit)?,
    onTogglePinConversation: (String, Boolean) -> Unit,
    onAssignGroup: (String) -> Unit,
    onAddToGroup: (groupName: String) -> Unit,
    onRestoreConversation: (String) -> Unit,
    onSetSpamConversation: (String, Boolean) -> Unit,
    onRequestConversationDelete: (String) -> Unit,
    onRequestPermanentDelete: (String) -> Unit,
    onBeginSelection: (String) -> Unit,
    selectedConversationKeys: Set<String>,
    isSelectingConversations: Boolean,
    swipeRightAction: SwipeAction,
    swipeLeftAction: SwipeAction,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val drafts = Drafts.all(context, inTrash = showTrash)
    // There can be thousands of conversations, so they are searched only when something has changed.
    val filteredConversations = remember(
        conversations, drafts, groups, tab, showTrash, showSpam, messageSearchConversations, showSearch, searchQuery, searchScope,
    ) {
        val listedConversations = conversations.withDrafts(drafts)
        val query = normalizeSmsSearchText(searchQuery)
        // The search goes through all tabs, so the choice of a tab leaves it out.
        if (query.isEmpty()) {
            val unreadOnly = !showTrash && !showSpam && groups.isUnreadOnly(tab)
            return@remember listedConversations.filter { conversation ->
                showTrash || (showSpam && groups.isSpam(conversation)) ||
                    (!showSpam && tab in groups.tabsOf(conversation) && (!unreadOnly || conversation.unreadCount > 0))
            }
        }
        val messageSearchKeys = messageSearchConversations.mapTo(mutableSetOf()) { it.key }
        val searchCandidates = (if (showSearch && searchScope != 1) {
            (listedConversations + messageSearchConversations).distinctBy { it.key }
        } else {
            listedConversations
        }).filter { if (showSpam) groups.isSpam(it) else !groups.isSpam(it) }
        searchCandidates.filter { conversation ->
            fun matchesMessage() = conversation.key in messageSearchKeys || conversation.matchesPreview(query)
            when (searchScope) {
                1 -> conversation.matchesPerson(query)
                2 -> matchesMessage()
                else -> conversation.matchesPerson(query) || matchesMessage()
            }
        }
    }
    val sidePadding = if (showSearch) 14.dp else 8.dp
    // Only one row is pulled aside at a time. Pulling another one, scrolling and changing the list close it.
    var swipedKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tab, showTrash, showSpam, isSelectingConversations) { swipedKey = null }

    Column(modifier = modifier) {
        if (showSearch && !isSelectingConversations) {
            SearchTopBar(
                query = searchQuery,
                searchScope = searchScope,
                onQueryChange = onSearchQueryChange,
                onSearchScopeChange = onSearchScopeChange,
                onUndoDelete = onUndoDelete,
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
        // Where the list of the tab was scrolled to stays there, also after the app is closed. A search begins at the top.
        val listKey = if (showTrash) " trash" else InboxTab.id(tab)
        val listState = key(tab, showTrash, showSearch) {
            val saved = remember { if (showSearch) 0 to 0 else TabListPositions.load(context, listKey) }
            rememberLazyListState(saved.first, saved.second)
        }
        LaunchedEffect(listState) {
            snapshotFlow { listState.isScrollInProgress }.collect { isScrolling -> if (isScrolling) swipedKey = null }
        }
        // At the end of a scroll the place is written down, but not while a search is open.
        LaunchedEffect(listState, showSearch) {
            var wasScrolling = false
            snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
                if (wasScrolling && !scrolling && !showSearch) {
                    TabListPositions.save(context, listKey, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                }
                wasScrolling = scrolling
            }
        }
        // What was kept for the tab can be past the end of the list now, because conversations were deleted or hidden.
        LaunchedEffect(filteredConversations) {
            if (filteredConversations.isEmpty()) {
                if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
            } else if (listState.firstVisibleItemIndex > filteredConversations.lastIndex) {
                listState.scrollToItem(filteredConversations.lastIndex)
            }
        }
        // The list keeps its first row in place, and what comes in above that row would be out of sight.
        DisposableEffect(filteredConversations, availableUpdate) {
            if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) listState.requestScrollToItem(0)
            onDispose {}
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .pinchToZoomFont(context, FontZoom.list),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            if (!showSearch && availableUpdate != null) {
                item(key = "available-update") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding).padding(bottom = 10.dp),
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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding).padding(top = 8.dp, bottom = 10.dp),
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding).padding(bottom = 10.dp),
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
            }
            when {
                loadError != null -> item(key = "conversation-error") { EmptyMessage(loadError) }
                filteredConversations.isEmpty() && searchQuery.isNotBlank() && isSearchingMessages -> item(key = "search-in-progress") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = sidePadding, vertical = 28.dp),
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
                    val unreadOnly = !showTrash && groups.isUnreadOnly(tab)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyMessage(
                            when {
                                showSpam -> "پیام اسپمی ندارید."
                                showTrash -> "سطل بازیافت خالی است."
                                unreadOnly -> "پیام خوانده‌نشده‌ای نیست."
                                tab == InboxTab.Archive -> "گفتگوی بایگانی‌شده‌ای ندارید."
                                tab is InboxTab.Group -> "هنوز گفتگویی در این گروه نیست."
                                tab == InboxTab.Main -> "گفتگویی بدون گروه ندارید."
                                else -> "هنوز گفتگویی ندارید. برای شروع، روی دکمهٔ پیام جدید بزنید."
                            },
                        )
                        if (!showTrash && tab is InboxTab.Group && !unreadOnly) {
                            TextButton(onClick = { onAddToGroup(tab.name) }) { Text("افزودن گفتگو") }
                        }
                    }
                }
                else -> itemsIndexed(
                    items = filteredConversations,
                    key = { _, conversation -> "conversation-${conversation.key}" },
                ) { index, conversation ->
                    Column(modifier = Modifier) {
                        val address = conversation.address
                        val isSwiped = swipedKey == conversation.key
                        // The side's bar: the configured action, or nothing when it cannot run here.
                        fun barFor(action: SwipeAction): (@Composable (armed: Boolean) -> Unit)? = when (action) {
                            SwipeAction.Delete -> {
                                { armed ->
                                    DeleteBar(address, isSwiped, armed) {
                                        swipedKey = null
                                        onMoveToTrash(address)
                                    }
                                }
                            }
                            SwipeAction.Archive ->
                                if (conversation.isArchived) {
                                    { armed ->
                                        ActionBar(armed, {
                                            swipedKey = null
                                            onArchiveConversation(address, false)
                                        }) {
                                            Icon(
                                                AppIcons.Undo,
                                                contentDescription = "بازگردانی به صندوق پیام‌ها",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                } else {
                                    { armed ->
                                        ActionBar(armed, {
                                            swipedKey = null
                                            onArchiveConversation(address, true)
                                        }) {
                                            ArchiveGlyph(
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .semantics { contentDescription = "بایگانی گفتگو" },
                                            )
                                        }
                                    }
                                }
                            SwipeAction.Call ->
                                if (isCallable(address)) {
                                    { armed ->
                                        ActionBar(armed, {
                                            swipedKey = null
                                            context.dial(address)
                                        }) {
                                            Icon(Icons.Filled.Call, contentDescription = "تماس", tint = Color.White)
                                        }
                                    }
                                } else {
                                    null
                                }
                        }
                        SwipeRow(
                            isOpen = isSwiped,
                            onOpenChange = { isOpen ->
                                if (isOpen) swipedKey = conversation.key else if (swipedKey == conversation.key) swipedKey = null
                            },
                            enabled = !isSelectingConversations,
                            leftBar = if (showTrash) null else barFor(swipeRightAction),
                            rightBar = when {
                                showTrash -> {
                                    { armed ->
                                        ActionBar(armed, {
                                            swipedKey = null
                                            onRestoreConversation(address)
                                        }) {
                                            Icon(
                                                AppIcons.Undo,
                                                contentDescription = "بازگردانی به صندوق پیام‌ها",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                                else -> barFor(swipeLeftAction)
                            },
                            onFarSwipe = { pulledRight ->
                                swipedKey = null
                                when {
                                    // In the trash the only side that moves restores; the other is clamped away.
                                    showTrash -> onRestoreConversation(address)
                                    showSpam -> onSetSpamConversation(address, false)
                                    pulledRight -> when (swipeRightAction) {
                                        SwipeAction.Delete -> onMoveToTrash(address)
                                        SwipeAction.Archive -> onArchiveConversation(address, !conversation.isArchived)
                                        SwipeAction.Call -> if (isCallable(address)) context.dial(address)
                                    }
                                    else -> when (swipeLeftAction) {
                                        SwipeAction.Delete -> onMoveToTrash(address)
                                        SwipeAction.Archive -> onArchiveConversation(address, !conversation.isArchived)
                                        SwipeAction.Call -> if (isCallable(address)) context.dial(address)
                                    }
                                }
                            },
                        ) {
                            ConversationCard(
                                conversation = conversation,
                                isTrash = showTrash,
                                isSpam = showSpam,
                                isSelected = conversation.key in selectedConversationKeys,
                                isSelecting = isSelectingConversations,
                                sidePadding = sidePadding,
                                note = if (showSearch && !showTrash) groups.placeOf(conversation) else null,
                                onBeginSelection = { onBeginSelection(address) },
                                onArchive = { onArchiveConversation(address, !conversation.isArchived) },
                                onAssignGroup = { onAssignGroup(address) },
                                onTogglePin = { onTogglePinConversation(address, !conversation.isPinned) },
                                onRestore = { onRestoreConversation(address) },
                                onSpam = { onSetSpamConversation(address, !showSpam) },
                                onRequestDelete = { onRequestConversationDelete(address) },
                                onRequestPermanentDelete = { onRequestPermanentDelete(address) },
                                onClick = { if (isSwiped) swipedKey = null else onOpen(address) },
                            )
                        }
                        if (index < filteredConversations.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = sidePadding).padding(start = 16.dp, end = 72.dp),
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

@Composable
private fun SettingsScreen(
    currentVersion: String,
    availableUpdate: AppUpdate?,
    isCheckingUpdate: Boolean,
    isDownloadingUpdate: Boolean,
    downloadProgress: Int?,
    updateMessage: String?,
    onCheckUpdates: () -> Unit,
    swipeRightAction: SwipeAction,
    swipeLeftAction: SwipeAction,
    onSwipeActionChange: (right: Boolean, action: SwipeAction) -> Unit,
    dateCalendar: DateCalendar,
    onDateCalendarChange: (DateCalendar) -> Unit,
    groups: ConversationGroups,
    onTabVisibilityChange: (InboxTab, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Which side is being re-chosen: the right one, the left one, or neither while no dialog is open.
    var choosingSide by remember { mutableStateOf<Boolean?>(null) }
    var choosingCalendar by remember { mutableStateOf(false) }
    var choosingIconSize by remember { mutableStateOf(false) }
    var choosingSpacing by remember { mutableStateOf(false) }
    var choosingDateSize by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<String?>(null) }
    val status = when {
        isCheckingUpdate -> "در حال بررسی نسخه‌های جدید…"
        availableUpdate != null -> "نسخهٔ ${availableUpdate.versionName} برای نصب موجود است."
        !updateMessage.isNullOrBlank() -> updateMessage
        else -> "وضعیت هنوز بررسی نشده است."
    }

    // A plain preference list: a small grey heading per subject, full-width
    // rows under it, a hairline between rows — no cards, no paragraphs.
    Column(modifier.padding(horizontal = 20.dp, vertical = 4.dp).verticalScroll(rememberScrollState())) {
        SectionHeader("کشیدن ردیف گفتگو")
        SettingRow("کشیدن به راست", swipeRightAction.label) { choosingSide = true }
        SettingDivider()
        SettingRow("کشیدن به چپ", swipeLeftAction.label) { choosingSide = false }

        SectionHeader("نمایش تاریخ")
        SettingRow("تقویم", dateCalendar.label) { choosingCalendar = true }

        SectionHeader("دسته‌ها")
        InboxTab.defaultCategories.forEach { tab ->
            CategorySettingRow(tab, groups, visible = groups.isVisible(tab)) { onTabVisibilityChange(tab, it) }
        }
        groups.names.forEach { name ->
            val tab = InboxTab.Group(name)
            CategorySettingRow(tab, groups, visible = groups.isVisible(tab), onClick = { renamingGroup = name }) {
                onTabVisibilityChange(tab, it)
            }
        }
        SettingRow("اندازهٔ آیکن‌ها", TabIconSize.labelOf(TabIconSize.size.value)) { choosingIconSize = true }

        SectionHeader("فهرست پیام‌ها")
        SettingRow("فاصلهٔ بین پیام‌ها", MessageListSettings.spacingLabelOf(MessageListSettings.spacing.value)) { choosingSpacing = true }
        SettingDivider()
        SettingRow("اندازهٔ تاریخ پیام", MessageListSettings.dateSizeLabelOf(MessageListSettings.dateSize.value)) { choosingDateSize = true }

        SectionHeader("به‌روزرسانی")
        SettingRow("نسخهٔ برنامه", currentVersion)
        SettingDivider()
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text("وضعیت به‌روزرسانی", style = MaterialTheme.typography.bodyLarge)
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (isDownloadingUpdate) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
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
        }
        SettingDivider()
        SettingRow(
            "بررسی دوباره",
            if (isCheckingUpdate) "در حال بررسی…" else "",
        ) {
            if (!isCheckingUpdate) onCheckUpdates()
        }
    }

    choosingSide?.let { right ->
        val current = if (right) swipeRightAction else swipeLeftAction
        AlertDialog(
            onDismissRequest = { choosingSide = null },
            title = { Text(if (right) "کشیدن به راست" else "کشیدن به چپ") },
            text = {
                Column {
                    SwipeAction.values().forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) {
                                    onSwipeActionChange(right, action)
                                    choosingSide = null
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = current == action, onClick = null)
                            Text(action.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { choosingSide = null }) { Text("لغو") }
            },
        )
    }

    if (choosingCalendar) {
        AlertDialog(
            onDismissRequest = { choosingCalendar = false },
            title = { Text("تقویم") },
            text = {
                Column {
                    DateCalendar.values().forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) {
                                    onDateCalendarChange(option)
                                    choosingCalendar = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = dateCalendar == option, onClick = null)
                            Text(option.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { choosingCalendar = false }) { Text("لغو") }
            },
        )
    }

    if (choosingIconSize) {
        AlertDialog(
            onDismissRequest = { choosingIconSize = false },
            title = { Text("اندازهٔ آیکن‌ها") },
            text = {
                Column {
                    TabIconSize.options.forEach { (optionDp, optionLabel) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) {
                                    TabIconSize.save(context, optionDp)
                                    choosingIconSize = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = TabIconSize.size.value == optionDp, onClick = null)
                            Text("$optionLabel ($optionDp)", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { choosingIconSize = false }) { Text("لغو") }
            },
        )
    }

    if (choosingSpacing) {
        AlertDialog(
            onDismissRequest = { choosingSpacing = false },
            title = { Text("فاصلهٔ بین پیام‌ها") },
            text = {
                Column {
                    MessageListSettings.spacingOptions.forEach { (optionSpacing, optionLabel) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) {
                                    MessageListSettings.saveSpacing(context, optionSpacing)
                                    choosingSpacing = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = MessageListSettings.spacing.value == optionSpacing, onClick = null)
                            Text("$optionLabel (${MessageListSettings.spacingText(optionSpacing)})", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { choosingSpacing = false }) { Text("لغو") }
            },
        )
    }

    if (choosingDateSize) {
        AlertDialog(
            onDismissRequest = { choosingDateSize = false },
            title = { Text("اندازهٔ تاریخ پیام") },
            text = {
                Column {
                    MessageListSettings.dateSizeOptions.forEach { (optionDateSize, optionLabel) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.RadioButton) {
                                    MessageListSettings.saveDateSize(context, optionDateSize)
                                    choosingDateSize = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = MessageListSettings.dateSize.value == optionDateSize, onClick = null)
                            Text("$optionLabel ($optionDateSize)", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { choosingDateSize = false }) { Text("لغو") }
            },
        )
    }

    renamingGroup?.let { name ->
        GroupNameDialog(
            title = "تغییر نام گروه",
            confirmLabel = "ذخیره",
            initialName = name,
            initialIconId = groups.icons[name] ?: DEFAULT_CATEGORY_ICON_ID,
            onConfirm = { newName, iconId ->
                ConversationGroupsRepository.renameGroup(context, name, newName, iconId).also { isRenamed ->
                    if (isRenamed) renamingGroup = null
                }
            },
            onDismiss = { renamingGroup = null },
        )
    }
}

/** One category in the settings list: its picture, its name, and whether its tab is shown. One's own groups open their naming dialog. */
@Composable
private fun CategorySettingRow(
    tab: InboxTab,
    groups: ConversationGroups,
    visible: Boolean,
    onClick: (() -> Unit)? = null,
    onVisibilityChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabGlyph(tab, groups, MaterialTheme.colorScheme.onSurface, Modifier.size(TabIconSize.dp))
        Text(
            InboxTab.label(tab),
            Modifier.padding(start = 12.dp).weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(
            checked = visible,
            onCheckedChange = onVisibilityChange,
            modifier = Modifier.semantics { contentDescription = "${InboxTab.label(tab)} را نشان بده" },
        )
    }
}

/** One row of the settings list: the label on the start side, its current value on the end side. */
@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (value.isNotEmpty()) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** The small grey heading above each group of rows. */
@Composable
private fun SectionHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.sp,
        modifier = Modifier.padding(top = 22.dp, bottom = 4.dp),
    )
}

/** The hairline between two rows. */
@Composable
private fun SettingDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))
}

@Composable
private fun ContactAvatar(
    displayName: String?,
    address: String,
    modifier: Modifier = Modifier.size(56.dp),
    selected: Boolean = false,
) {
    val context = LocalContext.current
    val color = remember(address) { ContactPreferences.color(context, address) }
    val photo by produceState<Bitmap?>(initialValue = null, address) {
        value = withContext(Dispatchers.IO) { loadContactPhoto(context, address) }
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val picture = photo
        if (picture != null && !selected) {
            // The picture fills the circle; the coloured initials stay behind it for when there is none.
            Image(
                bitmap = picture.asImageBitmap(),
                contentDescription = displayName ?: address,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = if (selected) "✓" else avatarInitials(displayName),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
        }
    }
}

internal fun avatarInitials(displayName: String?): String {
    val name = displayName?.trim().orEmpty()
    if (name.isNotEmpty()) {
        val words = name.split(Regex("\\s+")).filter(String::isNotBlank)
        // The zero-width non-joiner keeps Persian initials apart instead of joining them into a word.
        return words.take(2).joinToString("\u200C") { it.take(1) }.uppercase()
    }
    return "#"
}

private fun isRtlText(value: String): Boolean {
    var index = 0
    while (index < value.length) {
        val codePoint = Character.codePointAt(value, index)
        when (Character.getDirectionality(codePoint)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
        }
        index += Character.charCount(codePoint)
    }
    return false
}

private fun conversationMessagePreview(message: String): String =
    message.replace(Regex("\\s+"), " ").trim()

/** The [query] is normalized. A number is found with and without its country code. */
internal fun Conversation.matchesPerson(query: String): Boolean =
    key.contains(conversationKey(query)) ||
        normalizeSmsSearchText(address).contains(query) ||
        normalizeSmsSearchText(displayName.orEmpty()).contains(query)

/** Looks only at what the list shows of the messages. The [query] is normalized. */
internal fun Conversation.matchesPreview(query: String): Boolean =
    listOfNotNull(draft, lastMessage).any { normalizeSmsSearchText(it).contains(query) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationCard(
    conversation: Conversation,
    isTrash: Boolean,
    isSpam: Boolean,
    isSelected: Boolean,
    isSelecting: Boolean,
    sidePadding: Dp,
    note: String?,
    onBeginSelection: () -> Unit,
    onArchive: () -> Unit,
    onAssignGroup: () -> Unit,
    onTogglePin: () -> Unit,
    onRestore: () -> Unit,
    onSpam: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestPermanentDelete: () -> Unit,
    onClick: () -> Unit,
) {
    var menuExpanded by remember(conversation.key) { mutableStateOf(false) }
    val originalViewConfiguration = LocalViewConfiguration.current
    // The row's menu opens on a half-second press, so it never fires by accident while scrolling.
    val halfSecondViewConfiguration = remember(originalViewConfiguration) {
        object : ViewConfiguration by originalViewConfiguration {
            override val longPressTimeoutMillis: Long = 500L
        }
    }

    Box(Modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalViewConfiguration provides halfSecondViewConfiguration) {
            ConversationRow(
                conversation = conversation,
                isSelected = isSelected,
                sidePadding = sidePadding,
                note = note,
                modifier = Modifier.combinedClickable(
                    onClick = onClick,
                    onLongClick = { if (!isSelecting) menuExpanded = true },
                ),
            )
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (isSpam) {
                DropdownMenuItem(
                    text = { Text("خارج‌کردن از اسپم") },
                    leadingIcon = { SpamGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onSpam() },
                )
                DropdownMenuItem(
                    text = { Text("حذف دائمی", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { TrashGlyph(tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onRequestPermanentDelete() },
                )
            } else if (isTrash) {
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
                    text = { Text(if (conversation.isArchived) "خارج‌کردن از بایگانی" else "بایگانی گفتگو") },
                    leadingIcon = { ArchiveGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onArchive() },
                )
                DropdownMenuItem(
                    text = { Text("گروه گفتگو") },
                    leadingIcon = {
                        Icon(AppIcons.Label, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    },
                    onClick = { menuExpanded = false; onAssignGroup() },
                )
                DropdownMenuItem(
                    text = { Text("اسپم") },
                    leadingIcon = { SpamGlyph(tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                    onClick = { menuExpanded = false; onSpam() },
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

/** What a list shows of a conversation. The [note] is under the time. */
@Composable
internal fun ConversationRow(
    conversation: Conversation,
    isSelected: Boolean,
    sidePadding: Dp,
    note: String?,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary) else Modifier)
                .then(modifier)
                // The space the settings give a row; at the middle step, with the divider, 94dp
                // from one row to the next, as in Textra.
                .padding(horizontal = 12.dp + sidePadding, vertical = MessageListSettings.spacing.value.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                ContactAvatar(
                    displayName = conversation.displayName,
                    address = conversation.address,
                    modifier = Modifier.size(48.dp),
                    selected = isSelected,
                )
                if (conversation.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .background(Color(0xFF00C853), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White,
                            fontSize = if (conversation.unreadCount > 99) 8.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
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
                    // The contact's name grows with the pinch, the way the preview below it does.
                    val titleStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * FontZoom.list.scale.value,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * FontZoom.list.scale.value,
                    )
                    // The title always sits beside the avatar on the left, whatever script it is
                    // written in — Persian, Latin or digits: this row runs left to right, so its
                    // start is the left edge, and the date keeps the right one.
                    Text(
                        conversationTitle,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = titleStyle.copy(textDirection = TextDirection.Ltr),
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatConversationTime(conversation.date),
                        // A size up from the old label, without letter-spacing, which Persian script does not want.
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = MessageListSettings.dateSize.value.sp,
                            lineHeight = (MessageListSettings.dateSize.value * 4 / 3f).sp,
                            letterSpacing = 0.sp,
                            // The Jalali date reads right to left; only the Gregorian one needs the Latin direction.
                            textDirection = if (DateCalendarStore.calendar.value == DateCalendar.Jalali) {
                                TextDirection.Rtl
                            } else {
                                TextDirection.Ltr
                            },
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                val messagePreview = conversationMessagePreview(conversation.draft ?: conversation.lastMessage)
                val messagePreviewIsRtl = isRtlText(messagePreview)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        buildAnnotatedString {
                            if (conversation.draft != null) {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.secondary)) { append("پیش‌نویس:") }
                                // The label must not change the direction of a number that the text begins with.
                                append(if (messagePreviewIsRtl) "\u200F " else "\u200E ")
                            }
                            append(messagePreview)
                        },
                        modifier = Modifier.weight(1f, fill = false),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            // The line height rides along, or the taller letters would still sit in the old line box.
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize * FontZoom.list.scale.value,
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * FontZoom.list.scale.value,
                            textDirection = if (messagePreviewIsRtl) TextDirection.Rtl else TextDirection.Ltr,
                        ),
                        textAlign = TextAlign.Start,
                    )
                    if (note != null) {
                        Text(
                            note,
                            modifier = Modifier.padding(start = 8.dp).widthIn(max = 120.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

/** The archive box: a lid over a body with a handle slot knocked out of its middle. */
@Composable
internal fun ArchiveGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // The lid, wider than the body below it.
        drawRoundRect(
            tint,
            Offset(w * 0.08f, h * 0.18f),
            Size(w * 0.84f, h * 0.17f),
            androidx.compose.ui.geometry.CornerRadius(w * 0.045f, w * 0.045f),
        )
        // The body, its handle a slot cut through the middle.
        val body = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    androidx.compose.ui.geometry.Rect(Offset(w * 0.14f, h * 0.42f), Size(w * 0.72f, h * 0.42f)),
                    androidx.compose.ui.geometry.CornerRadius(w * 0.06f, w * 0.06f),
                ),
            )
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    androidx.compose.ui.geometry.Rect(Offset(w * 0.37f, h * 0.56f), Size(w * 0.26f, h * 0.10f)),
                    androidx.compose.ui.geometry.CornerRadius(w * 0.05f, w * 0.05f),
                ),
            )
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
        }
        drawPath(body, tint)
    }
}

/** The tray messages land in, with an arrow dropping into it: the main tab's face now that its words are gone. */
@Composable
internal fun InboxGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // The arrow dropping into the tray.
        drawPath(
            Path().apply {
                moveTo(w * 0.45f, h * 0.10f)
                lineTo(w * 0.55f, h * 0.10f)
                lineTo(w * 0.55f, h * 0.38f)
                lineTo(w * 0.68f, h * 0.38f)
                lineTo(w * 0.50f, h * 0.58f)
                lineTo(w * 0.32f, h * 0.38f)
                lineTo(w * 0.45f, h * 0.38f)
                close()
            },
            tint,
        )
        // The tray's top, spreading wider towards its foot.
        drawPath(
            Path().apply {
                moveTo(w * 0.17f, h * 0.40f)
                lineTo(w * 0.83f, h * 0.40f)
                lineTo(w * 0.95f, h * 0.62f)
                lineTo(w * 0.05f, h * 0.62f)
                close()
            },
            tint,
        )
        // The tray's foot, dipped in the middle where the arrow lands.
        drawPath(
            Path().apply {
                moveTo(w * 0.05f, h * 0.68f)
                lineTo(w * 0.37f, h * 0.68f)
                arcTo(
                    androidx.compose.ui.geometry.Rect(Offset(w * 0.37f, h * 0.59f), Size(w * 0.26f, h * 0.18f)),
                    180f,
                    -180f,
                    false,
                )
                lineTo(w * 0.95f, h * 0.68f)
                lineTo(w * 0.95f, h * 0.88f)
                lineTo(w * 0.05f, h * 0.88f)
                close()
            },
            tint,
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

internal data class RecipientContact(
    val rowId: String,
    val contactId: String,
    val name: String,
    val number: String,
    val phoneType: String,
    val photoUri: Uri?,
    val isFavorite: Boolean,
)

/** A recipient that was not chosen from the contacts just now. */
private fun recipient(name: String, number: String) = RecipientContact(
    rowId = "manual:$number",
    contactId = "",
    name = name,
    number = number,
    phoneType = "شماره",
    photoUri = null,
    isFavorite = false,
)

/** Keeps the recipients of a new message when Android starts the screen again, for example because the phone was turned. */
private val RecipientsSaver = listSaver<List<RecipientContact>, String>(
    save = { recipients -> recipients.flatMap { listOf(it.name, it.number) } },
    restore = { saved -> saved.chunked(2).map { (name, number) -> recipient(name, number) } },
)

private data class RecipientContactGroup(
    val id: String,
    val title: String,
    val contactIds: Set<String>,
)

internal fun normalizePhoneNumber(raw: String): String? {
    val normalized = StringBuilder()
    for (character in raw.trim()) {
        val digit = Character.digit(character, 10)
        when {
            digit in 0..9 -> normalized.append(('0'.code + digit).toChar())
            character == '+' && normalized.isEmpty() -> normalized.append('+')
            // Numbers copied from other apps can have special dashes in them and invisible direction marks around them.
            character.isWhitespace() || character in "()./" ||
                character.category == CharCategory.DASH_PUNCTUATION || character.category == CharCategory.FORMAT -> Unit
            else -> return null
        }
    }
    return normalized.toString().takeIf { it.count(Char::isDigit) in 4..20 }
}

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
    selectedRecipients: List<RecipientContact>,
    onToggleRecipient: (RecipientContact) -> Unit,
    onAddPhoneNumber: (String) -> Unit,
    onContinue: () -> Unit,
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

    val selectedRecipientKeys = remember(selectedRecipients) {
        selectedRecipients.mapTo(mutableSetOf()) { conversationKey(it.number) }
    }
    val visibleContacts = remember(contacts, selectedTab, query) {
        contacts.filter { contact ->
            (selectedTab != 2 || contact.isFavorite) &&
                (query.isBlank() || contact.name.contains(query.trim(), ignoreCase = true) ||
                    contact.number.contains(query.trim(), ignoreCase = true) ||
                    contact.phoneType.contains(query.trim(), ignoreCase = true))
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.background(Color.Black)) {
            Column(Modifier.fillMaxSize()) {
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
                    visibleContacts.isEmpty() -> RecipientPickerEmpty(
                        if (selectedTab == 2) "مخاطب موردعلاقه‌ای پیدا نشد." else "مخاطبی با شمارهٔ تلفن پیدا نشد.",
                        Modifier.weight(1f).fillMaxWidth(),
                    )
                    else -> LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        items(visibleContacts, key = { it.rowId }) { contact ->
                            RecipientContactRow(
                                contact = contact,
                                selected = conversationKey(contact.number) in selectedRecipientKeys,
                                onClick = { onToggleRecipient(contact) },
                            )
                        }
                    }
                }
                if (selectedRecipients.isNotEmpty()) {
                    PickedBar(
                        title = "${selectedRecipients.size} گیرنده انتخاب شد",
                        names = selectedRecipients.map { it.name.ifBlank { it.number } },
                        actionLabel = "ادامه",
                        onAction = onContinue,
                    )
                }
            }
            FloatingActionButton(
                onClick = { onTabSelected(if (selectedTab == 2) 1 else 2) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = 20.dp,
                    bottom = if (selectedRecipients.isNotEmpty()) 92.dp else 20.dp,
                ),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
            ) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = if (selectedTab == 2) "نمایش همهٔ مخاطبان" else "نمایش مخاطبان محبوب",
                )
            }
        }
    }
}

/** The bar below a list in which several people or conversations can be chosen. */
@Composable
internal fun PickedBar(title: String, names: List<String>, actionLabel: String, onAction: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                // The number at its beginning gives no direction, so the words after it do.
                Text(title, color = Color.White, style = LocalTextStyle.current.copy(textDirection = TextDirection.Content))
                Text(
                    names.joinToString("، "),
                    color = Color(0xFF9E9E9E),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun RecipientAddGlyph() {
    Canvas(Modifier.size(28.dp)) {
        val scale = size.width / 28f
        drawCircle(Color.White, radius = 5f * scale, center = Offset(18f * scale, 7f * scale))
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(9f * scale, 14f * scale),
            size = Size(18f * scale, 12f * scale),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f * scale, 6f * scale),
        )
        drawLine(Color.White, Offset(4f * scale, 7f * scale), Offset(11f * scale, 7f * scale), 2.5f * scale)
        drawLine(Color.White, Offset(7.5f * scale, 3.5f * scale), Offset(7.5f * scale, 10.5f * scale), 2.5f * scale)
    }
}

@Composable
private fun RecipientPickerEmpty(message: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(message, color = Color(0xFF9E9E9E), textAlign = TextAlign.Center)
    }
}

@Composable
private fun RecipientContactRow(contact: RecipientContact, selected: Boolean, onClick: () -> Unit) {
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
            Modifier
                .size(24.dp)
                .then(if (selected) Modifier.background(Color(0xFF00C853), CircleShape) else Modifier.border(2.dp, Color(0xFF00C853), CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (selected) "✓" else "+", color = if (selected) Color.White else Color(0xFF00C853), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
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
internal fun EmptyMessage(message: String) {
    Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 28.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatConversationTime(timestamp: Long): String {
    val messageDate = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = java.util.Calendar.getInstance()
    val isToday = messageDate.get(java.util.Calendar.ERA) == today.get(java.util.Calendar.ERA) &&
        messageDate.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) &&
        messageDate.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)
    return when {
        isToday -> formatTime(timestamp)
        DateCalendarStore.calendar.value == DateCalendar.Jalali -> formatJalaliDate(timestamp)
        else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(timestamp))
    }
}

internal fun formatTime(timestamp: Long): String =
    if (DateCalendarStore.calendar.value == DateCalendar.Jalali) formatJalaliTime(timestamp)
    else DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestamp))
