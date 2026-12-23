package com.quadro.vpn

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quadro.vpn.core.parser.LinkParser
import com.quadro.vpn.core.vpn.QuadroVpnService
import com.quadro.vpn.data.model.AppSettings
import com.quadro.vpn.data.model.AppThemeMode
import com.quadro.vpn.data.model.ServerNode
import com.quadro.vpn.data.storage.QuadroStorage
import com.quadro.vpn.ui.theme.QuadroGold
import com.quadro.vpn.ui.theme.QuadroGoldLight
import com.quadro.vpn.ui.theme.QuadroGreen
import com.quadro.vpn.ui.theme.QuadroTheme
import android.widget.Toast
import com.quadro.vpn.core.network.SubscriptionFetcher
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val storage = remember { QuadroStorage(context) }

            var settings by remember { mutableStateOf(storage.loadSettings()) }
            var selectedTab by remember { mutableIntStateOf(0) }
            val servers = remember {
                mutableStateListOf<ServerNode>().apply {
                    addAll(storage.loadServers())
                }
            }
            var selectedServerId by remember { mutableStateOf(storage.loadSelectedServerId()) }

            QuadroTheme(mode = settings.themeMode, amoled = settings.amoledBlack) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        QuadroBottomBar(
                            selectedTab = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                servers = servers,
                                selectedServerId = selectedServerId,
                                onSelectServer = {
                                    selectedServerId = it
                                    storage.saveSelectedServerId(it)
                                },
                                onGoServers = { selectedTab = 1 }
                            )                             1 -> ServersScreen(
                                servers = servers,
                                selectedServerId = selectedServerId,
                                onAddServers = { newNodes ->
                                    servers.addAll(newNodes)
                                    storage.saveServers(servers)
                                    if (selectedServerId == null && newNodes.isNotEmpty()) {
                                        selectedServerId = newNodes.first().id
                                        storage.saveSelectedServerId(selectedServerId)
                                    }
                                },
                                onDeleteServer = { id ->
                                    servers.removeAll { it.id == id }
                                    storage.saveServers(servers)
                                    if (selectedServerId == id) {
                                        selectedServerId = servers.firstOrNull()?.id
                                        storage.saveSelectedServerId(selectedServerId)
                                    }
                                },
                                onSelectServer = {
                                    selectedServerId = it
                                    storage.saveSelectedServerId(it)
                                    selectedTab = 0
                                }
                            )

                            2 -> SettingsScreen(
                                settings = settings,
                                onUpdate = {
                                    settings = it
                                    storage.saveSettings(it)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuadroShieldLogo(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.2f)
                cubicTo(w * 0.92f, h * 0.62f, w * 0.72f, h * 0.85f, w * 0.5f, h * 0.96f)
                cubicTo(w * 0.28f, h * 0.85f, w * 0.08f, h * 0.62f, w * 0.08f, h * 0.2f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(listOf(Color(0xFF1A1D24), Color(0xFF07080A)))
            )
            drawPath(
                path = shield,
                brush = Brush.linearGradient(listOf(QuadroGoldLight, QuadroGold, Color(0xFFB57C14))),
                style = Stroke(width = w * 0.06f)
            )
        }
        Text(
            text = "Q",
            color = QuadroGoldLight,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp
        )
    }
}

@Composable
fun HomeScreen(
    servers: List<ServerNode>,
    selectedServerId: String?,
    onSelectServer: (String) -> Unit,
    onGoServers: () -> Unit
) {
    val context = LocalContext.current
    val isRunning by QuadroVpnService.isRunning.collectAsState()
    val activeServer = servers.find { it.id == selectedServerId } ?: servers.firstOrNull()

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && activeServer != null) {
            val startIntent = Intent(context, QuadroVpnService::class.java).apply {
                action = QuadroVpnService.ACTION_START
                putExtra(QuadroVpnService.EXTRA_SERVER_NAME, activeServer.name)
            }
            context.startService(startIntent)
        }
    }

    fun toggleVpn() {
        if (isRunning) {
            val stopIntent = Intent(context, QuadroVpnService::class.java).apply {
                action = QuadroVpnService.ACTION_STOP
            }
            context.startService(stopIntent)
            return
        }
        if (activeServer == null) {
            onGoServers()
            return
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            val startIntent = Intent(context, QuadroVpnService::class.java).apply {
                action = QuadroVpnService.ACTION_START
                putExtra(QuadroVpnService.EXTRA_SERVER_NAME, activeServer.name)
            }
            context.startService(startIntent)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuadroShieldLogo(modifier = Modifier.size(38.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "QUADRO",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "v1.0.0",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        val ringColor = if (isRunning) QuadroGreen else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(4.dp, ringColor, CircleShape)
                .clickable { toggleVpn() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PowerSettingsNew,
                contentDescription = "Подключить",
                tint = ringColor,
                modifier = Modifier.size(72.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = if (isRunning) "Подключено" else "Нажмите для подключения",
            color = if (isRunning) QuadroGreen else MaterialTheme.colorScheme.onBackground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(36.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ТЕКУЩИЙ СЕРВЕР",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (activeServer != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${activeServer.flag} ${activeServer.name}",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${activeServer.protocol} · ${activeServer.transport} · ${activeServer.security}",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = onGoServers) {
                            Text("Сменить")
                        }
                    }
                } else {
                    Text(
                        text = "Серверы ещё не добавлены",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onGoServers,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Добавить сервер")
                    }
                }
            }
        }
    }
}

@Composable
fun ServersScreen(
    servers: List<ServerNode>,
    selectedServerId: String?,
    onAddServers: (List<ServerNode>) -> Unit,
    onDeleteServer: (String) -> Unit,
    onSelectServer: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var inputUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    fun handleImport(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            isLoading = true
                                    val deviceId = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            ) ?: "quadro-android-device"

            scope.launch {
                val result = SubscriptionFetcher.fetchFromUrl(trimmed, deviceId = deviceId)
                
                
                isLoading = false
                result.onSuccess { nodes ->
                    if (nodes.isNotEmpty()) {
                        onAddServers(nodes)
                        Toast.makeText(context, "Добавлено серверов: ${nodes.size}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Подписка пуста", Toast.LENGTH_LONG).show()
                    }
                }.onFailure { err ->
                    Toast.makeText(context, "Ошибка: ${err.message ?: "не удалось загрузить"}", Toast.LENGTH_LONG).show()
                }
            }

        } else {
            val single = LinkParser.parseSingle(trimmed)
            if (single != null) {
                onAddServers(listOf(single))
                Toast.makeText(context, "Сервер добавлен", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Неверный формат ссылки или ключа", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val filtered = servers.filter {
        search.isBlank() || it.name.contains(search, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Сервера",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isLoading) "Загрузка подписки..." else "${servers.size} серверов",
                    fontSize = 12.sp,
                    color = if (isLoading) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить", tint = Color.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Поиск серверов...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Нет серверов",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Вставьте ссылку на подписку (https://...) или ключ сервера",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить")
                    }
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboard.getText()?.text ?: ""
                            handleImport(clipText)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Вставить")
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered) { node ->
                    val isSelected = node.id == selectedServerId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectServer(node.id) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${node.flag} ${node.name}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${node.protocol} · ${node.transport} · ${node.security}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteServer(node.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Удалить",
                                        tint = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Добавить подписку или ключ") },
            text = {
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    placeholder = { Text("https://... или vless://...") },
                    singleLine = false,
                    maxLines = 4
                )
            },
            confirmButton = {
                Button(onClick = {
                    handleImport(inputUrl)
                    inputUrl = ""
                    showAddDialog = false
                }) {
                    Text("Добавить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Настройки",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Text("ОФОРМЛЕНИЕ", fontSize = 11.sp, color = Color.Gray, letterSpacing = 1.sp)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Тема оформления", fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdate(settings.copy(themeMode = mode)) },
                                label = { Text(mode.title.split(" ").first(), fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsToggleRow(
                        title = "AMOLED чёрный",
                        checked = settings.amoledBlack,
                        onCheckedChange = { onUpdate(settings.copy(amoledBlack = it)) }
                    )
                }
            }
        }

        item {
            Text("СОЕДИНЕНИЕ", fontSize = 11.sp, color = Color.Gray, letterSpacing = 1.sp)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SettingsToggleRow(
                        title = "Kill Switch",
                        checked = settings.killSwitch,
                        onCheckedChange = { onUpdate(settings.copy(killSwitch = it)) }
                    )
                    SettingsToggleRow(
                        title = "Разрешить LAN",
                        checked = settings.allowLan,
                        onCheckedChange = { onUpdate(settings.copy(allowLan = it)) }
                    )
                    SettingsToggleRow(
                        title = "Доступ через хотспот",
                        checked = settings.hotspotEnabled,
                        onCheckedChange = { onUpdate(settings.copy(hotspotEnabled = it)) }
                    )
                }
            }
        }

        item {
            Text("ТУННЕЛЬ", fontSize = 11.sp, color = Color.Gray, letterSpacing = 1.sp)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SettingsToggleRow(
                        title = "Мультиплексирование (Mux)",
                        checked = settings.muxEnabled,
                        onCheckedChange = { onUpdate(settings.copy(muxEnabled = it)) }
                    )
                    SettingsToggleRow(
                        title = "Блокировать UDP",
                        checked = settings.blockUdp,
                        onCheckedChange = { onUpdate(settings.copy(blockUdp = it)) }
                    )
                    SettingsToggleRow(
                        title = "routeOnly (сниффинг)",
                        checked = settings.routeOnly,
                        onCheckedChange = { onUpdate(settings.copy(routeOnly = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun QuadroBottomBar(selectedTab: Int, onSelect: (Int) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onSelect(0) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("Главная") }
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onSelect(1) },
            icon = { Icon(Icons.Default.Dns, contentDescription = null) },
            label = { Text("Сервера") }
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onSelect(2) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Настройки") }
        )
    }
}
