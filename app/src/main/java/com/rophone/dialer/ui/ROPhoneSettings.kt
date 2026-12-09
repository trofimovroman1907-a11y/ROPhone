package com.rophone.dialer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rophone.dialer.data.PhoneRepository

@Composable
fun ROPhoneSettings(
    repository: PhoneRepository,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    isCallScreeningApp: Boolean,
    isDefaultDialer: Boolean = false,
    onRequestDialerRole: () -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    blockedNumbers: List<String>,
    showBlockList: Boolean,
    onShowBlockList: (Boolean) -> Unit,
    onBlockListChanged: (String) -> Unit,
    onRequestScreeningRole: () -> Unit,
    onBack: () -> Unit
) {
    var newNumber by remember { mutableStateOf("") }
    var showRoleInfo by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = if (showBlockList) ({ onShowBlockList(false) }) else onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(if (showBlockList) "Заблокированные номера" else "Настройки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (!showBlockList) {
            SettingsCard(title = "Приложение телефона", icon = { Icon(Icons.Default.Security, null) }) {
                Text(
                    if (isDefaultDialer)
                        "ROPhone сейчас используется как основное приложение телефона."
                    else
                        "Чтобы Android открывал собственный экран ROPhone при обычных звонках, назначь приложение телефоном по умолчанию. Это можно сделать и позже.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onRequestDialerRole, enabled = !isDefaultDialer) {
                    Text(if (isDefaultDialer) "Уже назначено" else "Назначить ROPhone")
                }
            }

            SettingsCard(title = "Разрешения", icon = { Icon(Icons.Default.Security, null) }) {
                Text(
                    "Разрешения можно выдать сейчас или позже. Они нужны для чтения и изменения контактов, выбора SIM-карты и совершения звонков.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onRequestPermissions) { Text("Выдать разрешения") }
            }

            SettingsCard(title = "Оформление", icon = { Icon(Icons.Default.Tune, null) }) {
                Text("Тема приложения", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "Системная", "light" to "Светлая", "dark" to "Тёмная").forEach { (mode, label) ->
                        FilterChip(selected = themeMode == mode, onClick = { onThemeModeChange(mode) }, label = { Text(label) })
                    }
                }
            }

            SettingsCard(title = "Блокировка звонков", icon = { Icon(Icons.Default.Block, null) }) {
                Text(
                    if (isCallScreeningApp) "ROPhone может отклонять звонки с номеров из твоего списка блокировки."
                    else "Чтобы блокировать входящие вызовы, Android должен разрешить ROPhone проверять звонки.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { if (isCallScreeningApp) onShowBlockList(true) else onRequestScreeningRole() }) {
                    Text(if (isCallScreeningApp) "Открыть список блокировки" else "Включить блокировку")
                }
                TextButton(onClick = { showRoleInfo = true }) { Text("Как это работает") }
            }

            SettingsCard(title = "О приложении", icon = { Icon(Icons.Default.Security, null) }) {
                Text("ROPhone 1.0.0 alpha", fontWeight = FontWeight.Medium)
                Text("Нативная звонилка для Android. Доступ к контактам, истории и SIM-картам используется только для функций телефона.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newNumber,
                        onValueChange = { newNumber = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Номер телефона") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Button(
                        onClick = {
                            repository.blockNumber(newNumber)
                            newNumber = ""
                            onBlockListChanged("Номер добавлен в список блокировки")
                        },
                        enabled = newNumber.isNotBlank()
                    ) { Text("Добавить номер") }
                }
            }
            if (blockedNumbers.isEmpty()) {
                Text("В списке пока нет номеров", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(blockedNumbers, key = { it }) { number ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(number, modifier = Modifier.weight(1f).padding(start = 10.dp), fontWeight = FontWeight.Medium)
                                IconButton(onClick = {
                                    repository.unblockNumber(number)
                                    onBlockListChanged("Номер удалён из списка блокировки")
                                }) { Icon(Icons.Default.Delete, contentDescription = "Разблокировать") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoleInfo) {
        AlertDialog(
            onDismissRequest = { showRoleInfo = false },
            title = { Text("Блокировка звонков") },
            text = { Text("Android передаёт ROPhone сведения о входящем вызове. Если номер есть в твоём списке, приложение просит систему отклонить вызов. Для работы этой функции нужно отдельно разрешить ROPhone проверять звонки.") },
            confirmButton = { TextButton(onClick = { showRoleInfo = false }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun SettingsCard(title: String, icon: @Composable () -> Unit, content: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                icon()
                Text(title, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}
