package com.rophone.dialer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.Manifest
import android.provider.CallLog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.rophone.dialer.data.CallFilter
import com.rophone.dialer.data.CallLogItem
import com.rophone.dialer.data.ContactItem
import com.rophone.dialer.data.HomeTab
import com.rophone.dialer.data.PhoneRepository
import com.rophone.dialer.data.SimOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun ROPhoneRoot(
    repository: PhoneRepository,
    refreshKey: Int,
    initialDialNumber: String,
    isDefaultDialer: Boolean,
    isCallScreeningApp: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onRequestScreeningRole: () -> Unit
) {
    val context = LocalContext.current
    var setupComplete by remember {
        mutableStateOf(context.getSharedPreferences("rophone_setup", android.content.Context.MODE_PRIVATE)
            .getBoolean("setup_complete", false))
    }
    var setupStage by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }

    val hasContacts = repository.hasPermission(android.Manifest.permission.READ_CONTACTS)
    val hasWriteContacts = repository.hasPermission(android.Manifest.permission.WRITE_CONTACTS)
    val hasPhoneState = repository.hasPermission(android.Manifest.permission.READ_PHONE_STATE)
    val hasCallPermission = repository.hasPermission(android.Manifest.permission.CALL_PHONE)
    val allPermissionsGranted = hasContacts && hasWriteContacts && hasPhoneState && hasCallPermission

    LaunchedEffect(isDefaultDialer, setupComplete, setupStage) {
        if (isDefaultDialer && !setupComplete && setupStage == 1) {
            setupStage = 2
        }
    }
    LaunchedEffect(allPermissionsGranted, setupComplete, setupStage) {
        if (allPermissionsGranted && !setupComplete && setupStage == 2) {
            setupStage = 3
        }
    }

    ROPhoneTheme(repository.themeMode()) {
        if (!setupComplete) {
            ROPhoneSetupWizard(
                stage = setupStage,
                isDefaultDialer = isDefaultDialer,
                hasContacts = hasContacts,
                hasWriteContacts = hasWriteContacts,
                hasPhoneState = hasPhoneState,
                hasCallPermission = hasCallPermission,
                onStageChange = { setupStage = it },
                onRequestPermissions = onRequestPermissions,
                onRequestDialerRole = onRequestDialerRole,
                onSkip = {
                    context.getSharedPreferences("rophone_setup", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("setup_complete", true).apply()
                    setupComplete = true
                },
                onComplete = {
                    context.getSharedPreferences("rophone_setup", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("setup_complete", true).apply()
                    setupComplete = true
                }
            )
        } else {
            PremiumPhoneHomeScreen(
                repository = repository,
                refreshKey = refreshKey,
                initialDialNumber = initialDialNumber,
                isCallScreeningApp = isCallScreeningApp,
                isDefaultDialer = isDefaultDialer,
                onRequestPermissions = onRequestPermissions,
                onRequestDialerRole = onRequestDialerRole,
                themeMode = repository.themeMode(),
                onThemeModeChange = repository::setThemeMode,
                onRequestScreeningRole = onRequestScreeningRole
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneHomeScreen(
    repository: PhoneRepository,
    refreshKey: Int,
    initialDialNumber: String,
    isCallScreeningApp: Boolean,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onRequestScreeningRole: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.RECENTS) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(CallFilter.ALL) }
    var number by rememberSaveable(initialDialNumber) { mutableStateOf(initialDialNumber) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var showSimDialog by remember { mutableStateOf(false) }
    var pendingNumber by remember { mutableStateOf("") }
    var simOptions by remember { mutableStateOf(emptyList<SimOption>()) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showBlockList by rememberSaveable { mutableStateOf(false) }

    var contacts by remember(refreshKey) { mutableStateOf(repository.loadContacts()) }
    var calls by remember(refreshKey) { mutableStateOf(repository.loadCallHistory()) }
    var blocked by remember(refreshKey) { mutableStateOf(repository.blockedNumbers().toList().sorted()) }
    val canReadContacts = repository.hasContactsPermission()
    var contactEditor by remember { mutableStateOf<ContactEditDraft?>(null) }

    fun beginCall(rawNumber: String) {
        val clean = rawNumber.trim()
        if (clean.isBlank()) {
            toastMessage = "Введите номер телефона"
            return
        }
        val options = repository.simOptions()
        val preferred = repository.preferredSim(options)
        when {
            options.size > 1 && preferred == null -> {
                pendingNumber = clean
                simOptions = options
                showSimDialog = true
            }
            else -> {
                val success = repository.placeCall(clean, preferred?.handle ?: options.firstOrNull()?.handle)
                if (!success) toastMessage = "Не удалось начать звонок. Проверьте разрешения и SIM-карту."
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ROPhone", fontWeight = FontWeight.Bold, fontSize = 23.sp)
                        Text("Связь в твоём стиле", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        settingsOpen = !settingsOpen
                        showBlockList = false
                    }) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки")
                    }
                }
            )
        },
        bottomBar = {
            if (!settingsOpen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == HomeTab.RECENTS,
                        onClick = { selectedTab = HomeTab.RECENTS; searchText = "" },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("Недавние") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == HomeTab.CONTACTS,
                        onClick = { selectedTab = HomeTab.CONTACTS; searchText = "" },
                        icon = { Icon(Icons.Default.Contacts, contentDescription = null) },
                        label = { Text("Контакты") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == HomeTab.KEYPAD,
                        onClick = { selectedTab = HomeTab.KEYPAD },
                        icon = { Icon(Icons.Default.Dialpad, contentDescription = null) },
                        label = { Text("Клавиатура") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == HomeTab.FAVORITES,
                        onClick = { selectedTab = HomeTab.FAVORITES; searchText = "" },
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("Избранное") }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (settingsOpen) {
                ROPhoneSettings(
                    repository = repository,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    isCallScreeningApp = isCallScreeningApp,
                    blockedNumbers = blocked,
                    showBlockList = showBlockList,
                    onShowBlockList = { showBlockList = it },
                    onBlockListChanged = { message ->
                        blocked = repository.blockedNumbers().toList().sorted()
                        toastMessage = message
                    },
                    onRequestScreeningRole = onRequestScreeningRole,
                    onBack = { settingsOpen = false }
                )
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "home-tabs"
                ) { tab ->
                    when (tab) {
                        HomeTab.RECENTS -> {
                            Column(Modifier.fillMaxSize()) {
                                SearchField(searchText, { searchText = it }, "Поиск по истории")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                                    CallFilter.values().forEach { chip ->
                                        FilterChip(
                                            selected = filter == chip,
                                            onClick = { filter = chip },
                                            label = { Text(chip.label()) }
                                        )
                                    }
                                }
                                val visibleCalls = calls.filter { call ->
                                    val matchesQuery = searchText.isBlank() ||
                                        call.number.contains(searchText, true) || call.cachedName.orEmpty().contains(searchText, true)
                                    val matchesFilter = when (filter) {
                                        CallFilter.ALL -> true
                                        CallFilter.MISSED -> call.type == CallLog.Calls.MISSED_TYPE
                                        CallFilter.INCOMING -> call.type == CallLog.Calls.INCOMING_TYPE
                                        CallFilter.OUTGOING -> call.type == CallLog.Calls.OUTGOING_TYPE
                                    }
                                    matchesQuery && matchesFilter
                                }
                                if (visibleCalls.isEmpty()) {
                                    EmptyState("Здесь пока нет звонков")
                                } else LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentPadding = PaddingValues(bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(visibleCalls, key = { it.id }) { call ->
                                        CallLogRow(
                                            item = call,
                                            isBlocked = repository.isBlocked(call.number),
                                            onCall = { beginCall(call.number) },
                                            onBlock = {
                                                if (repository.isBlocked(call.number)) repository.unblockNumber(call.number)
                                                else repository.blockNumber(call.number)
                                                blocked = repository.blockedNumbers().toList().sorted()
                                                toastMessage = if (repository.isBlocked(call.number)) "Номер заблокирован" else "Номер разблокирован"
                                            },
                                            onDelete = {
                                                val ok = repository.deleteCallHistoryEntry(call.id)
                                                if (ok) calls = repository.loadCallHistory()
                                                toastMessage = if (ok) "Запись удалена" else "Не удалось удалить запись."
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HomeTab.CONTACTS, HomeTab.FAVORITES -> {
                            val context = LocalContext.current
                            Column(Modifier.fillMaxSize()) {
                                SearchField(searchText, { searchText = it }, "Поиск контактов")
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (tab == HomeTab.FAVORITES) "Избранное" else "Все контакты", fontWeight = FontWeight.SemiBold)
                                    OutlinedButton(onClick = {
                                        contactEditor = ContactEditDraft(null, "", "")
                                    }) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Добавить")
                                    }
                                }
                                val visibleContacts = contacts.filter { contact ->
                                    (tab != HomeTab.FAVORITES || contact.starred) &&
                                        (searchText.isBlank() || contact.name.contains(searchText, true) || contact.number.contains(searchText, true))
                                }
                                if (!canReadContacts) EmptyState("Контакты появятся после выдачи разрешения")
                                else if (visibleContacts.isEmpty()) EmptyState(if (tab == HomeTab.FAVORITES) "Добавь контакты в избранное" else "Контакты не найдены")
                                else LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentPadding = PaddingValues(bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(visibleContacts, key = { "${it.id}-${it.number}" }) { contact ->
                                        ContactRow(
                                            contact = contact,
                                            isBlocked = repository.isBlocked(contact.number),
                                            onCall = { beginCall(contact.number) },
                                            onStar = {
                                                val ok = repository.toggleStar(contact.id, !contact.starred)
                                                contacts = repository.loadContacts()
                                                toastMessage = if (ok) "Избранное обновлено" else "Не удалось изменить избранное. Проверьте разрешения."
                                            },
                                            onBlock = {
                                                if (repository.isBlocked(contact.number)) repository.unblockNumber(contact.number)
                                                else repository.blockNumber(contact.number)
                                                blocked = repository.blockedNumbers().toList().sorted()
                                                toastMessage = if (repository.isBlocked(contact.number)) "Номер заблокирован" else "Номер разблокирован"
                                            },
                                            onEdit = { contactEditor = ContactEditDraft(contact.id, contact.name, contact.number) },
                                            onDelete = {
                                                val ok = repository.deleteContact(contact.id)
                                                if (ok) contacts = repository.loadContacts()
                                                toastMessage = if (ok) "Контакт удалён" else "Не удалось удалить контакт. Проверьте разрешения."
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HomeTab.KEYPAD -> DialPad(
                            number = number,
                            onNumberChange = { number = it },
                            onCall = { beginCall(number) },
                            onClear = { number = number.dropLast(1) }
                        )
                    }
                }
            }
        }
    }

    contactEditor?.let { draft ->
        ContactEditorDialog(
            initial = draft,
            onDismiss = { contactEditor = null },
            onSave = { name, numberValue ->
                val ok = repository.saveContact(draft.id, name, numberValue)
                if (ok) contacts = repository.loadContacts()
                toastMessage = if (ok) "Контакт сохранён" else "Не удалось сохранить контакт. Проверьте разрешения."
                contactEditor = null
            }
        )
    }

    if (showSimDialog) {
        SimPickerDialog(
            options = simOptions,
            onDismiss = { showSimDialog = false },
            onChoose = { option, remember ->
                if (remember) repository.rememberSim(option.handle)
                val success = repository.placeCall(pendingNumber, option.handle)
                showSimDialog = false
                if (!success) toastMessage = "Не удалось начать звонок. Проверьте разрешения и SIM-карту."
            }
        )
    }

    toastMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { toastMessage = null },
            title = { Text("ROPhone") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { toastMessage = null }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String, actionLabel: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxWidth().padding(top = 46.dp, bottom = 30.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DialPad(number: String, onNumberChange: (String) -> Unit, onCall: () -> Unit, onClear: () -> Unit) {
    val keys = listOf(
        "1" to "", "2" to "ABC", "3" to "DEF",
        "4" to "GHI", "5" to "JKL", "6" to "MNO",
        "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
        "*" to "", "0" to "+", "#" to ""
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = number.ifBlank { "Введите номер" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Medium,
                color = if (number.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (number.isNotBlank()) {
                TextButton(onClick = onClear) {
                    Icon(Icons.Default.Backspace, contentDescription = "Удалить цифру")
                    Spacer(Modifier.width(6.dp))
                    Text("Удалить")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEach { (digit, letters) ->
                        Surface(
                            modifier = Modifier.size(84.dp).clip(CircleShape).clickable {
                                onNumberChange(number + digit)
                            },
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            shadowElevation = 2.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(digit, fontSize = 28.sp, fontWeight = FontWeight.Normal)
                                if (letters.isNotEmpty()) Text(letters, fontSize = 9.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.size(70.dp).clip(CircleShape).clickable(onClick = onCall),
            color = Color(0xFF3D805B),
            shape = CircleShape,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Call, contentDescription = "Позвонить", tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun CallLogRow(
    item: CallLogItem,
    isBlocked: Boolean,
    onCall: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val (icon, tint, label) = when (item.type) {
        CallLog.Calls.MISSED_TYPE -> Triple(Icons.Default.CallMissed, Color(0xFFB64B4B), "Пропущенный")
        CallLog.Calls.INCOMING_TYPE -> Triple(Icons.Default.CallReceived, Color(0xFF548C6A), "Входящий")
        CallLog.Calls.OUTGOING_TYPE -> Triple(Icons.Default.CallMade, MaterialTheme.colorScheme.primary, "Исходящий")
        else -> Triple(Icons.Default.Call, MaterialTheme.colorScheme.onSurfaceVariant, "Звонок")
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = tint.copy(alpha = 0.13f), shape = CircleShape, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, tint = tint) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.cachedName?.takeIf { it.isNotBlank() } ?: item.number.ifBlank { "Неизвестный номер" }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${label} · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.dateMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.durationSeconds > 0) Text("${item.durationSeconds / 60} мин ${item.durationSeconds % 60} сек", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCall) { Icon(Icons.Default.Call, contentDescription = "Перезвонить", tint = MaterialTheme.colorScheme.primary) }
            Box {
                IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Действия") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isBlocked) "Разблокировать" else "Заблокировать номер") },
                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                        onClick = { expanded = false; onBlock() }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить запись") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = { expanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: ContactItem,
    isBlocked: Boolean,
    onCall: () -> Unit,
    onStar: () -> Unit,
    onBlock: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            ContactAvatar(contact.name, contact.photoUri)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(contact.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(contact.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onStar) {
                Icon(if (contact.starred) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "Избранное", tint = if (contact.starred) Color(0xFFB18A36) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCall) { Icon(Icons.Default.Call, contentDescription = "Позвонить", tint = MaterialTheme.colorScheme.primary) }
            Box {
                IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Действия") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("Изменить") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { expanded = false; onEdit() })
                    DropdownMenuItem(text = { Text(if (isBlocked) "Разблокировать" else "Заблокировать") }, leadingIcon = { Icon(Icons.Default.Block, null) }, onClick = { expanded = false; onBlock() })
                    DropdownMenuItem(text = { Text("Удалить контакт") }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = { expanded = false; onDelete() })
                }
            }
        }
    }
}

private data class ContactEditDraft(val id: String?, val name: String, val number: String)

@Composable
private fun ContactEditorDialog(
    initial: ContactEditDraft,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var number by remember(initial) { mutableStateOf(initial.number) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == null) "Новый контакт" else "Изменить контакт") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Номер телефона") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && number.isNotBlank(),
                onClick = { onSave(name.trim(), number.trim()) }
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
internal fun ContactAvatar(
    name: String,
    photoUri: String?,
    avatarSize: androidx.compose.ui.unit.Dp = 46.dp
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, photoUri) {
        value = if (photoUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) { null }
        }
    }
    if (bitmap != null) {
        Image(bitmap!!.asImageBitmap(), contentDescription = "Фото $name", modifier = Modifier.size(avatarSize).clip(CircleShape))
    } else {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(avatarSize)) {
            Box(contentAlignment = Alignment.Center) {
                Text(name.firstOrNull()?.uppercase() ?: "?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun SimPickerDialog(options: List<SimOption>, onDismiss: () -> Unit, onChoose: (SimOption, Boolean) -> Unit) {
    var rememberChoice by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите SIM-карту") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { option ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onChoose(option, rememberChoice) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(option.label, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
                    Text("Запомнить выбор", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun CallFilter.label(): String = when (this) {
    CallFilter.ALL -> "Все"
    CallFilter.MISSED -> "Пропущенные"
    CallFilter.INCOMING -> "Входящие"
    CallFilter.OUTGOING -> "Исходящие"
}

