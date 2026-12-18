package com.example.smsapp

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var refreshToken by mutableIntStateOf(0)
    private var incomingAddress by mutableStateOf<String?>(null)
    private var pendingSms by mutableStateOf<Pair<String, String>?>(null)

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
    }

    private val sendPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val queued = pendingSms
        pendingSms = null
        if (granted && queued != null) sendNow(queued.first, queued.second)
        else if (!granted) toast("برای ارسال پیامک، اجازهٔ ارسال پیامک لازم است.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateDefaultRole()
        incomingAddress = intent.getStringExtra(EXTRA_ADDRESS)
            ?: intent.data?.schemeSpecificPart?.substringBefore('?')
        setContent {
            SmsApp(
                isDefaultSmsApp = isDefaultSmsApp,
                refreshToken = refreshToken,
                initialAddress = incomingAddress,
                onRequestDefault = ::requestDefaultSmsApp,
                onSendMessage = ::sendMessage,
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
    }

    private fun updateDefaultRole() {
        val providerDefault = Telephony.Sms.getDefaultSmsPackage(this) == packageName
        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            false
        }
        isDefaultSmsApp = providerDefault || roleHeld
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
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.SEND_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (required.isNotEmpty()) smsPermissionsLauncher.launch(required.toTypedArray())
    }

    private fun sendMessage(address: String, body: String) {
        // Role can change while this Activity is alive; always query Android again before sending.
        updateDefaultRole()
        if (!isDefaultSmsApp) {
            toast("برای ارسال پیامک، ابتدا این برنامه را برنامهٔ پیامک پیش‌فرض کنید.")
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            pendingSms = address to body
            sendPermissionLauncher.launch(Manifest.permission.SEND_SMS)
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

private val AppColors = lightColorScheme(
    primary = Color(0xFF5554C8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E6FF),
    secondary = Color(0xFF087E78),
    background = Color(0xFFF7F6FB),
    surface = Color.White,
    surfaceVariant = Color(0xFFEDECF4),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmsApp(
    isDefaultSmsApp: Boolean,
    refreshToken: Int,
    initialAddress: String?,
    onRequestDefault: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    onRefresh: () -> Unit,
) {
    MaterialTheme(colorScheme = AppColors) {
        androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val context = LocalContext.current
            var selectedAddress by rememberSaveable(initialAddress) { mutableStateOf(initialAddress) }
            var composingNew by rememberSaveable { mutableStateOf(false) }
            var conversations by remember { mutableStateOf(emptyList<Conversation>()) }
            var thread by remember { mutableStateOf(emptyList<SmsItem>()) }
            var loadError by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(refreshToken, selectedAddress, isDefaultSmsApp) {
                if (!isDefaultSmsApp) {
                    conversations = emptyList()
                    thread = emptyList()
                } else {
                    loadError = null
                    try {
                        val data = withContext(Dispatchers.IO) {
                            if (selectedAddress != null) {
                                null to SmsRepository.loadThread(context, selectedAddress!!)
                            } else {
                                SmsRepository.loadConversations(context) to emptyList()
                            }
                        }
                        if (selectedAddress != null) thread = data.second else conversations = data.first.orEmpty()
                    } catch (_: SecurityException) {
                        loadError = "دسترسی پیامک‌ها داده نشده است. مجوزها را از تنظیمات برنامه بررسی کنید."
                    } catch (_: Exception) {
                        loadError = "خواندن پیام‌ها با خطا روبه‌رو شد. دوباره تلاش کنید."
                    }
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(if (selectedAddress != null || composingNew) "پیامک" else "پیام‌ها", fontWeight = FontWeight.Bold)
                                if (selectedAddress != null) {
                                    Text(selectedAddress!!, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        navigationIcon = {
                            if (selectedAddress != null || composingNew) {
                                TextButton(onClick = {
                                    selectedAddress = null
                                    composingNew = false
                                    onRefresh()
                                }) { Text("بازگشت") }
                            }
                        },
                        actions = {
                            TextButton(onClick = onRefresh) { Text("تازه‌سازی") }
                        },
                    )
                },
                floatingActionButton = {
                    if (selectedAddress == null && !composingNew) {
                        FloatingActionButton(
                            onClick = { composingNew = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                        ) { Text("پیام جدید +", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                    }
                },
            ) { padding ->
                when {
                    selectedAddress != null || composingNew -> {
                        ThreadScreen(
                            address = selectedAddress,
                            items = thread,
                            onSend = { address, body ->
                                onSendMessage(address, body)
                                if (selectedAddress == null) {
                                    selectedAddress = address
                                    composingNew = false
                                }
                                scope.launch {
                                    kotlinx.coroutines.delay(700)
                                    onRefresh()
                                }
                            },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                    else -> {
                        InboxScreen(
                            isDefaultSmsApp = isDefaultSmsApp,
                            conversations = conversations,
                            loadError = loadError,
                            onRequestDefault = onRequestDefault,
                            onOpen = { selectedAddress = it },
                            modifier = Modifier.fillMaxSize().padding(padding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxScreen(
    isDefaultSmsApp: Boolean,
    conversations: List<Conversation>,
    loadError: String?,
    onRequestDefault: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = 18.dp)) {
        if (!isDefaultSmsApp) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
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
        } else {
            Text("گفتگوهای اخیر", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when {
                loadError != null -> EmptyMessage(loadError)
                conversations.isEmpty() -> EmptyMessage("هنوز گفتگویی ندارید. برای شروع، روی «پیام جدید +» بزنید.")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(conversations, key = { it.address }) { conversation ->
                        ConversationCard(conversation = conversation, onClick = { onOpen(conversation.address) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationCard(conversation: Conversation, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(conversation.address.take(1), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(conversation.address, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(conversation.lastMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Text(formatTime(conversation.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ThreadScreen(
    address: String?,
    items: List<SmsItem>,
    onSend: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var recipient by rememberSaveable(address) { mutableStateOf(address.orEmpty()) }
    var message by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(items.size) {
        if (items.isNotEmpty()) listState.animateScrollToItem(items.lastIndex)
    }

    Column(modifier = modifier) {
        if (address == null) {
            OutlinedTextField(
                value = recipient,
                onValueChange = { recipient = it },
                label = { Text("شمارهٔ گیرنده") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
            )
        }
        if (items.isEmpty() && address != null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("شروع گفتگو با ${address}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    MessageBubble(item)
                }
            }
        }
        Surface(shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = { Text("نوشتن پیامک…") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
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
                    modifier = Modifier.padding(bottom = 4.dp),
                ) { Text("ارسال") }
            }
        }
    }
}

@Composable
private fun MessageBubble(item: SmsItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (item.isOutgoing) Arrangement.Start else Arrangement.End,
    ) {
        Column(
            modifier = Modifier
                .background(
                    color = if (item.isOutgoing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(item.body, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(formatTime(item.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
