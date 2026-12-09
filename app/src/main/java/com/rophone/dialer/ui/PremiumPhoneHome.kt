package com.rophone.dialer.ui

import android.provider.CallLog
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rophone.dialer.data.CallFilter
import com.rophone.dialer.data.CallLogItem
import com.rophone.dialer.data.ContactItem
import com.rophone.dialer.data.PhoneRepository
import com.rophone.dialer.data.SimOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PremiumTab { HOME, HISTORY, CONTACTS, FAVORITES, KEYPAD, SETTINGS }

private data class ContactDraft(
    val id: String?,
    val name: String,
    val number: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumPhoneHomeScreen(
    repository: PhoneRepository,
    refreshKey: Int,
    initialDialNumber: String,
    isCallScreeningApp: Boolean,
    isDefaultDialer: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestDialerRole: () -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onRequestScreeningRole: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(PremiumTab.HOME) }
    var callFilter by rememberSaveable { mutableStateOf(CallFilter.ALL) }
    var homeSearch by rememberSaveable { mutableStateOf("") }
    var contactSearch by rememberSaveable { mutableStateOf("") }
    var historySearch by rememberSaveable { mutableStateOf("") }
    var historySearchVisible by rememberSaveable { mutableStateOf(false) }
    var number by rememberSaveable(initialDialNumber) { mutableStateOf(initialDialNumber) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showBlockList by rememberSaveable { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    var contacts by remember(refreshKey) { mutableStateOf(repository.loadContacts()) }
    var calls by remember(refreshKey) { mutableStateOf(repository.loadCallHistory().sortedByDescending { it.dateMillis }) }
    var blocked by remember(refreshKey) { mutableStateOf(repository.blockedNumbers().toList().sorted()) }

    var contactDraft by remember { mutableStateOf<ContactDraft?>(null) }
    var pendingNumber by remember { mutableStateOf("") }
    var showDialerRoleDialog by remember { mutableStateOf(false) }
    var showSimDialog by remember { mutableStateOf(false) }
    var simOptions by remember { mutableStateOf(emptyList<SimOption>()) }
    var showAddCallAnywayDialog by remember { mutableStateOf(false) }

    fun refreshContacts() {
        contacts = repository.loadContacts()
    }

    fun refreshCalls() {
        calls = repository.loadCallHistory().sortedByDescending { it.dateMillis }
    }

    fun placeNumberNow(rawNumber: String) {
        val clean = rawNumber.trim()
        if (clean.isBlank()) {
            toastMessage = "Введите номер телефона"
            return
        }
        val options = repository.simOptions()
        val preferred = repository.preferredSim(options)
        if (options.size > 1 && preferred == null) {
            pendingNumber = clean
            simOptions = options
            showSimDialog = true
            return
        }
        val success = repository.placeCall(clean, preferred?.handle ?: options.firstOrNull()?.handle)
        if (!success) toastMessage = "Не удалось начать звонок. Проверь разрешения и SIM-карту."
    }

    fun beginCall(rawNumber: String) {
        val clean = rawNumber.trim()
        if (clean.isBlank()) {
            toastMessage = "Введите номер телефона"
            return
        }
        if (!isDefaultDialer) {
            pendingNumber = clean
            showDialerRoleDialog = true
        } else {
            placeNumberNow(clean)
        }
    }

    LaunchedEffect(isDefaultDialer) {
        if (isDefaultDialer && pendingNumber.isNotBlank() && showDialerRoleDialog) {
            val numberToCall = pendingNumber
            pendingNumber = ""
            showDialerRoleDialog = false
            placeNumberNow(numberToCall)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (tab != PremiumTab.SETTINGS) {
                TopAppBar(
                    title = {
                        Text(
                            when (tab) {
                                PremiumTab.HOME -> "ROPhone"
                                PremiumTab.HISTORY -> "История звонков"
                                PremiumTab.CONTACTS -> "Контакты"
                                PremiumTab.FAVORITES -> "Избранное"
                                PremiumTab.KEYPAD -> "Клавиатура"
                                PremiumTab.SETTINGS -> "Настройки"
                            },
                            fontSize = 23.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        when (tab) {
                            PremiumTab.HOME -> {
                                Box {
                                    IconButton(onClick = { menuExpanded = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Меню")
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Настройки") },
                                            leadingIcon = { Icon(Icons.Default.Settings, null) },
                                            onClick = { menuExpanded = false; tab = PremiumTab.SETTINGS }
                                        )
                                    }
                                }
                            }
                            PremiumTab.HISTORY -> {
                                IconButton(onClick = { historySearchVisible = !historySearchVisible }) {
                                    Icon(Icons.Default.Search, contentDescription = "Поиск")
                                }
                            }
                            PremiumTab.CONTACTS, PremiumTab.FAVORITES -> {
                                IconButton(onClick = { contactDraft = ContactDraft(null, "", "") }) {
                                    Icon(Icons.Default.Add, contentDescription = "Добавить контакт")
                                }
                            }
                            else -> Unit
                        }
                    }
                )
            }
        },
        bottomBar = {
            PremiumBottomDock(
                selected = tab,
                onSelect = {
                    tab = it
                    if (it == PremiumTab.HISTORY) historySearch = ""
                    if (it == PremiumTab.CONTACTS || it == PremiumTab.FAVORITES) contactSearch = ""
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(targetState = tab, modifier = Modifier.fillMaxSize(), label = "premium-tabs") { page ->
                when (page) {
                    PremiumTab.HOME -> HomeDashboard(
                        search = homeSearch,
                        onSearchChange = { homeSearch = it },
                        contacts = contacts,
                        calls = calls,
                        repository = repository,
                        onOpenHistory = { tab = PremiumTab.HISTORY },
                        onOpenContacts = { tab = PremiumTab.CONTACTS },
                        onOpenFavorites = { tab = PremiumTab.FAVORITES },
                        onOpenKeypad = { tab = PremiumTab.KEYPAD },
                        onCall = ::beginCall,
                        onBlock = { phone ->
                            if (repository.isBlocked(phone)) repository.unblockNumber(phone) else repository.blockNumber(phone)
                            blocked = repository.blockedNumbers().toList().sorted()
                        },
                        onDeleteCall = { callId ->
                            if (repository.deleteCallHistoryEntry(callId)) refreshCalls()
                        }
                    )

                    PremiumTab.HISTORY -> HistoryScreen(
                        calls = calls,
                        contacts = contacts,
                        repository = repository,
                        filter = callFilter,
                        query = historySearch,
                        showSearch = historySearchVisible,
                        onQueryChange = { historySearch = it },
                        onFilterChange = { callFilter = it },
                        onCall = ::beginCall,
                        onBlock = { phone ->
                            if (repository.isBlocked(phone)) repository.unblockNumber(phone) else repository.blockNumber(phone)
                            blocked = repository.blockedNumbers().toList().sorted()
                        },
                        onDelete = { callId ->
                            if (repository.deleteCallHistoryEntry(callId)) refreshCalls()
                        }
                    )

                    PremiumTab.CONTACTS, PremiumTab.FAVORITES -> ContactsScreen(
                        contacts = contacts,
                        query = contactSearch,
                        favoritesOnly = page == PremiumTab.FAVORITES,
                        repository = repository,
                        onQueryChange = { contactSearch = it },
                        onAdd = { contactDraft = ContactDraft(null, "", "") },
                        onCall = ::beginCall,
                        onStar = { contact ->
                            repository.toggleStar(contact.id, !contact.starred)
                            refreshContacts()
                        },
                        onEdit = { contact -> contactDraft = ContactDraft(contact.id, contact.name, contact.number) },
                        onBlock = { phone ->
                            if (repository.isBlocked(phone)) repository.unblockNumber(phone) else repository.blockNumber(phone)
                            blocked = repository.blockedNumbers().toList().sorted()
                        },
                        onDelete = { contact ->
                            if (repository.deleteContact(contact.id)) refreshContacts()
                        }
                    )

                    PremiumTab.KEYPAD -> DialPadScreen(
                        number = number,
                        onNumberChange = { number = it },
                        onDelete = { number = number.dropLast(1) },
                        onCall = { beginCall(number) }
                    )

                    PremiumTab.SETTINGS -> ROPhoneSettings(
                        repository = repository,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        isCallScreeningApp = isCallScreeningApp,
                        isDefaultDialer = isDefaultDialer,
                        onRequestDialerRole = onRequestDialerRole,
                        onRequestPermissions = onRequestPermissions,
                        blockedNumbers = blocked,
                        showBlockList = showBlockList,
                        onShowBlockList = { showBlockList = it },
                        onBlockListChanged = { message ->
                            blocked = repository.blockedNumbers().toList().sorted()
                            toastMessage = message
                        },
                        onRequestScreeningRole = onRequestScreeningRole,
                        onBack = { tab = PremiumTab.HOME }
                    )
                }
            }
        }
    }

    contactDraft?.let { draft ->
        ContactEditorDialogPremium(
            initial = draft,
            onDismiss = { contactDraft = null },
            onSave = { name, phone ->
                val saved = repository.saveContact(draft.id, name, phone)
                if (saved) refreshContacts()
                toastMessage = if (saved) "Контакт сохранён" else "Не удалось сохранить контакт. Проверь разрешения."
                contactDraft = null
            }
        )
    }

    if (showSimDialog) {
        AlertDialog(
            onDismissRequest = { showSimDialog = false },
            title = { Text("Выберите SIM-карту") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    simOptions.forEach { option ->
                        Surface(
                            onClick = {
                                repository.rememberSim(option.handle)
                                val success = repository.placeCall(pendingNumber, option.handle)
                                showSimDialog = false
                                if (!success) toastMessage = "Не удалось начать звонок."
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(option.label, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSimDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showDialerRoleDialog) {
        AlertDialog(
            onDismissRequest = { showDialerRoleDialog = false; pendingNumber = "" },
            title = { Text("Назначить ROPhone телефоном?") },
            text = {
                Text("Тогда во время обычных звонков Android будет открывать экран ROPhone. Пока роль не назначена, вызов откроется в системном приложении телефона.")
            },
            confirmButton = {
                TextButton(onClick = onRequestDialerRole) { Text("Назначить ROPhone") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val numberToCall = pendingNumber
                        pendingNumber = ""
                        showDialerRoleDialog = false
                        placeNumberNow(numberToCall)
                    }
                ) { Text("Позвонить сейчас") }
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
private fun HomeDashboard(
    search: String,
    onSearchChange: (String) -> Unit,
    contacts: List<ContactItem>,
    calls: List<CallLogItem>,
    repository: PhoneRepository,
    onOpenHistory: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenKeypad: () -> Unit,
    onCall: (String) -> Unit,
    onBlock: (String) -> Unit,
    onDeleteCall: (String) -> Unit
) {
    val matches = contacts.filter {
        search.isNotBlank() && (it.name.contains(search, true) || it.number.contains(search, true))
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { PremiumSearchField(search, onSearchChange, "Поиск контактов") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HomeShortcut("Избранное", Icons.Default.Star, Modifier.weight(1f), onOpenFavorites)
                HomeShortcut("История", Icons.Default.History, Modifier.weight(1f), onOpenHistory)
                HomeShortcut("Контакты", Icons.Default.Contacts, Modifier.weight(1f), onOpenContacts)
                HomeShortcut("Клавиатура", Icons.Default.Dialpad, Modifier.weight(1f), onOpenKeypad)
            }
        }
        if (search.isNotBlank()) {
            item {
                Text("Результаты поиска", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
            if (matches.isEmpty()) {
                item { EmptyPremiumState("Контакты не найдены") }
            } else {
                items(matches, key = { "search-${it.id}-${it.number}" }) { contact ->
                    PremiumContactRow(
                        contact = contact,
                        isBlocked = repository.isBlocked(contact.number),
                        onCall = { onCall(contact.number) },
                        onStar = {},
                        onEdit = {},
                        onBlock = { onBlock(contact.number) },
                        onDelete = {}
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Недавние", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    TextButton(onClick = onOpenHistory, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text("Показать все")
                    }
                }
            }
            if (calls.isEmpty()) {
                item { EmptyPremiumState("Здесь пока нет звонков") }
            } else {
                items(calls.take(5), key = { "home-${it.id}" }) { call ->
                    val person = contacts.firstOrNull {
                        PhoneRepository.normalizePhoneNumber(it.number) == PhoneRepository.normalizePhoneNumber(call.number)
                    }
                    PremiumCallRow(
                        item = call,
                        displayName = call.cachedName?.takeIf { it.isNotBlank() } ?: person?.name ?: call.number.ifBlank { "Неизвестный номер" },
                        photoUri = person?.photoUri,
                        isBlocked = repository.isBlocked(call.number),
                        onCall = { onCall(call.number) },
                        onBlock = { onBlock(call.number) },
                        onDelete = { onDeleteCall(call.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    calls: List<CallLogItem>,
    contacts: List<ContactItem>,
    repository: PhoneRepository,
    filter: CallFilter,
    query: String,
    showSearch: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (CallFilter) -> Unit,
    onCall: (String) -> Unit,
    onBlock: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val visible = calls.sortedByDescending { it.dateMillis }.filter { call ->
        val matchesSearch = query.isBlank() ||
            call.number.contains(query, true) || call.cachedName.orEmpty().contains(query, true)
        val matchesFilter = when (filter) {
            CallFilter.ALL -> true
            CallFilter.INCOMING -> call.type == CallLog.Calls.INCOMING_TYPE
            CallFilter.OUTGOING -> call.type == CallLog.Calls.OUTGOING_TYPE
            CallFilter.MISSED -> call.type == CallLog.Calls.MISSED_TYPE
        }
        matchesSearch && matchesFilter
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        if (showSearch) {
            PremiumSearchField(query, onQueryChange, "Поиск по истории")
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                CallFilter.ALL to "Все",
                CallFilter.INCOMING to "↙ Входящие",
                CallFilter.OUTGOING to "↗ Исходящие",
                CallFilter.MISSED to "Пропущенные"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = filter == value,
                    onClick = { onFilterChange(value) },
                    label = { Text(label, maxLines = 1) }
                )
            }
        }
        if (visible.isEmpty()) {
            EmptyPremiumState("Здесь пока нет звонков")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(visible, key = { _, call -> call.id }) { index, call ->
                    val previous = visible.getOrNull(index - 1)
                    if (previous == null || dayKey(previous.dateMillis) != dayKey(call.dateMillis)) {
                        Text(
                            dayLabel(call.dateMillis),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 14.dp, bottom = 5.dp)
                        )
                    }
                    val person = contacts.firstOrNull {
                        PhoneRepository.normalizePhoneNumber(it.number) == PhoneRepository.normalizePhoneNumber(call.number)
                    }
                    PremiumCallRow(
                        item = call,
                        displayName = call.cachedName?.takeIf { it.isNotBlank() } ?: person?.name ?: call.number.ifBlank { "Неизвестный номер" },
                        photoUri = person?.photoUri,
                        isBlocked = repository.isBlocked(call.number),
                        onCall = { onCall(call.number) },
                        onBlock = { onBlock(call.number) },
                        onDelete = { onDelete(call.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactsScreen(
    contacts: List<ContactItem>,
    query: String,
    favoritesOnly: Boolean,
    repository: PhoneRepository,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onCall: (String) -> Unit,
    onStar: (ContactItem) -> Unit,
    onEdit: (ContactItem) -> Unit,
    onBlock: (String) -> Unit,
    onDelete: (ContactItem) -> Unit
) {
    val filtered = contacts.filter {
        (!favoritesOnly || it.starred) &&
            (query.isBlank() || it.name.contains(query, true) || it.number.contains(query, true))
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        PremiumSearchField(query, onQueryChange, "Поиск контактов")
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (favoritesOnly) "Избранные контакты" else "Все контакты", fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onAdd) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Добавить")
            }
        }
        if (!repository.hasContactsPermission()) {
            EmptyPremiumState("Разреши доступ к контактам, чтобы увидеть список")
        } else if (filtered.isEmpty()) {
            EmptyPremiumState(if (favoritesOnly) "Добавь контакты в избранное" else "Контакты не найдены")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filtered, key = { "${it.id}-${it.number}" }) { contact ->
                    PremiumContactRow(
                        contact = contact,
                        isBlocked = repository.isBlocked(contact.number),
                        onCall = { onCall(contact.number) },
                        onStar = { onStar(contact) },
                        onEdit = { onEdit(contact) },
                        onBlock = { onBlock(contact.number) },
                        onDelete = { onDelete(contact) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DialPadScreen(
    number: String,
    onNumberChange: (String) -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit
) {
    val keys = listOf(
        "1" to "", "2" to "ABC", "3" to "DEF",
        "4" to "GHI", "5" to "JKL", "6" to "MNO",
        "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
        "*" to "", "0" to "+", "#" to ""
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                number.ifBlank { "Введите номер" },
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (number.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
            if (number.isNotBlank()) {
                TextButton(onClick = onDelete) {
                    Icon(Icons.Default.Backspace, null)
                    Spacer(Modifier.width(5.dp))
                    Text("Удалить")
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (digit, letters) ->
                        Surface(
                            onClick = { onNumberChange(number + digit) },
                            modifier = Modifier.size(82.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(digit, fontSize = 27.sp)
                                if (letters.isNotEmpty()) {
                                    Text(letters, fontSize = 9.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        Surface(
            onClick = onCall,
            modifier = Modifier.size(66.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Call, contentDescription = "Позвонить", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun PremiumBottomDock(
    selected: PremiumTab,
    onSelect: (PremiumTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DockItem("Контакты", Icons.Default.Contacts, selected == PremiumTab.CONTACTS, modifier = Modifier.weight(1f)) { onSelect(PremiumTab.CONTACTS) }
            DockItem("История", Icons.Default.History, selected == PremiumTab.HISTORY, modifier = Modifier.weight(1f)) { onSelect(PremiumTab.HISTORY) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Surface(
                    onClick = { onSelect(PremiumTab.KEYPAD) },
                    modifier = Modifier.size(60.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 7.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Call, contentDescription = "Открыть клавиатуру", tint = Color.White, modifier = Modifier.size(27.dp))
                    }
                }
            }
            DockItem("Клавиатура", Icons.Default.Dialpad, selected == PremiumTab.KEYPAD, modifier = Modifier.weight(1f)) { onSelect(PremiumTab.KEYPAD) }
            DockItem("Настройки", Icons.Default.Settings, selected == PremiumTab.SETTINGS, modifier = Modifier.weight(1f)) { onSelect(PremiumTab.SETTINGS) }
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            label,
            fontSize = 9.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeShortcut(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(25.dp), tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 10.sp, maxLines = 2, lineHeight = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun PremiumSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                        if (value.isEmpty()) {
                            Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PremiumCallRow(
    item: CallLogItem,
    displayName: String,
    photoUri: String?,
    isBlocked: Boolean,
    onCall: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val (directionIcon, tint) = when (item.type) {
        CallLog.Calls.INCOMING_TYPE -> Icons.Default.CallReceived to Color(0xFF69B58E)
        CallLog.Calls.OUTGOING_TYPE -> Icons.Default.CallMade to MaterialTheme.colorScheme.primary
        CallLog.Calls.MISSED_TYPE -> Icons.Default.CallMissed to Color(0xFFFF625B)
        else -> Icons.Default.Call to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(displayName, photoUri, 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(displayName, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(directionIcon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    callSummary(item),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            onClick = onCall,
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Call, contentDescription = "Перезвонить", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
            }
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Действия", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (isBlocked) "Разблокировать" else "Заблокировать") },
                    onClick = { menu = false; onBlock() }
                )
                DropdownMenuItem(
                    text = { Text("Удалить запись") },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
}

@Composable
private fun PremiumContactRow(
    contact: ContactItem,
    isBlocked: Boolean,
    onCall: () -> Unit,
    onStar: () -> Unit,
    onEdit: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(contact.name, contact.photoUri)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(contact.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(contact.number, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onStar) {
                Icon(
                    if (contact.starred) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Избранное",
                    tint = if (contact.starred) Color(0xFFE6A6A0) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, contentDescription = "Позвонить", tint = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Действия") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Изменить") }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text(if (isBlocked) "Разблокировать" else "Заблокировать") }, onClick = { menu = false; onBlock() })
                    DropdownMenuItem(text = { Text("Удалить контакт") }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun ContactEditorDialogPremium(
    initial: ContactDraft,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var phone by remember(initial) { mutableStateOf(initial.number) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == null) "Новый контакт" else "Изменить контакт") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя") }, singleLine = true)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Номер телефона") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && phone.isNotBlank(), onClick = { onSave(name.trim(), phone.trim()) }) {
                Text("Сохранить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun EmptyPremiumState(message: String) {
    Box(Modifier.fillMaxWidth().padding(top = 45.dp, bottom = 28.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun callSummary(item: CallLogItem): String {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.dateMillis))
    return if (item.type == CallLog.Calls.MISSED_TYPE) {
        "$time · Пропущен"
    } else if (item.durationSeconds > 0L) {
        val minutes = item.durationSeconds / 60L
        val seconds = item.durationSeconds % 60L
        "$time · $minutes мин $seconds с"
    } else {
        "$time · Без ответа"
    }
}

private fun dayKey(timestamp: Long): Long {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}

private fun dayLabel(timestamp: Long): String {
    val today = dayKey(System.currentTimeMillis())
    val yesterday = today - 24L * 60L * 60L * 1000L
    return when (dayKey(timestamp)) {
        today -> "Сегодня"
        yesterday -> "Вчера"
        else -> SimpleDateFormat("d MMMM", Locale("ru")).format(Date(timestamp))
    }
}
