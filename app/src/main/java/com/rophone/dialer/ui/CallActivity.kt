package com.rophone.dialer.ui

import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rophone.dialer.data.PhoneRepository
import com.rophone.dialer.data.SimOption
import com.rophone.dialer.telecom.PhoneCallStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val EndCallRed = Color(0xFFD93630)

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val repository = PhoneRepository(this)
        setContent {
            ROPhoneTheme(repository.themeMode()) {
                CallScreen(
                    repository = repository,
                    onFinish = { finish() }
                )
            }
        }
    }
}

@Composable
private fun CallScreen(
    repository: PhoneRepository,
    onFinish: () -> Unit
) {
    val call by PhoneCallStore.currentCall.collectAsState()
    val callRevision by PhoneCallStore.callRevision.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var keypadOpen by remember { mutableStateOf(false) }
    var addCallOpen by remember { mutableStateOf(false) }
    var simPickerOpen by remember { mutableStateOf(false) }
    var addCallNumber by remember { mutableStateOf("") }
    var simOptions by remember { mutableStateOf(emptyList<SimOption>()) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var fallbackConnectedAt by remember(call) { mutableLongStateOf(0L) }

    val callState = remember(call, callRevision) { call?.state }
    LaunchedEffect(callState, call) {
        if (callState == Call.STATE_ACTIVE && fallbackConnectedAt == 0L) {
            fallbackConnectedAt = System.currentTimeMillis()
        }
        if (callState == Call.STATE_DISCONNECTED || call == null) {
            delay(1_100)
            onFinish()
            return@LaunchedEffect
        }
        while (callState == Call.STATE_ACTIVE || callState == Call.STATE_HOLDING) {
            tick = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val number = call?.details?.handle?.schemeSpecificPart.orEmpty()
    val contact = remember(number) {
        repository.loadContacts().firstOrNull {
            PhoneRepository.normalizePhoneNumber(it.number) == PhoneRepository.normalizePhoneNumber(number)
        }
    }
    val displayName = contact?.name?.takeIf { it.isNotBlank() } ?: number.ifBlank { "Звонок" }
    val incoming = callState == Call.STATE_RINGING
    val ended = call == null || callState == Call.STATE_DISCONNECTED
    val connectedAt = call?.details?.connectTimeMillis?.takeIf { it > 0L } ?: fallbackConnectedAt
    val duration = if (connectedAt > 0L) formatCallDuration(tick - connectedAt) else "00:00"

    val stateText = when (callState) {
        Call.STATE_RINGING -> "Входящий вызов"
        Call.STATE_DIALING -> "Вызов…"
        Call.STATE_CONNECTING -> "Соединение…"
        Call.STATE_ACTIVE -> "Текущий вызов"
        Call.STATE_HOLDING -> "На удержании"
        Call.STATE_DISCONNECTING -> "Завершение…"
        Call.STATE_DISCONNECTED -> "Вызов завершён"
        else -> if (ended) "Вызов завершён" else "Телефонный вызов"
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "ROPhone",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                ContactAvatar(displayName, contact?.photoUri, 112.dp)
                Spacer(Modifier.height(18.dp))
                Text(
                    displayName,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (number.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(number, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (callState == Call.STATE_ACTIVE || callState == Call.STATE_HOLDING) duration else stateText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (callState == Call.STATE_ACTIVE) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (callState == Call.STATE_ACTIVE) {
                    Text(stateText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when {
                ended -> Text("Вызов завершён", color = MaterialTheme.colorScheme.onSurfaceVariant)
                incoming -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CallActionButton(
                            label = "Отклонить",
                            icon = Icons.Default.CallEnd,
                            background = EndCallRed,
                            modifier = Modifier.weight(1f)
                        ) { call?.reject(false, null) }
                        CallActionButton(
                            label = "Ответить",
                            icon = Icons.Default.Call,
                            background = Color(0xFF2D8758),
                            modifier = Modifier.weight(1f)
                        ) { call?.answer(VideoProfile.STATE_AUDIO_ONLY) }
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CallControlTile(
                                label = if (callState == Call.STATE_HOLDING) "Продолжить" else "Удержание",
                                icon = if (callState == Call.STATE_HOLDING) Icons.Default.PlayArrow else Icons.Default.Pause,
                                selected = callState == Call.STATE_HOLDING,
                                modifier = Modifier.weight(1f),
                                enabled = call?.details?.let {
                                    (it.callCapabilities and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0
                                } == true
                            ) {
                                val activeCall = call
                                if (activeCall != null) {
                                    if (activeCall.state == Call.STATE_HOLDING) activeCall.unhold() else activeCall.hold()
                                }
                            }
                            CallControlTile(
                                label = "Клавиатура",
                                icon = Icons.Default.Dialpad,
                                modifier = Modifier.weight(1f)
                            ) { keypadOpen = true }
                            CallControlTile(
                                label = "Громкая связь",
                                icon = Icons.Default.VolumeUp,
                                selected = speaker,
                                modifier = Modifier.weight(1f)
                            ) {
                                speaker = !speaker
                                PhoneCallStore.setSpeaker(speaker)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CallControlTile(
                                label = if (muted) "Вкл. микрофон" else "Откл. звук",
                                icon = if (muted) Icons.Default.Mic else Icons.Default.MicOff,
                                selected = muted,
                                modifier = Modifier.weight(1f)
                            ) {
                                muted = !muted
                                PhoneCallStore.setMuted(muted)
                            }
                            CallControlTile(
                                label = "Добавить вызов",
                                icon = Icons.Default.Add,
                                modifier = Modifier.weight(1f)
                            ) { addCallOpen = true }
                            CallControlTile(
                                label = "SIM-карта",
                                icon = Icons.Default.SimCard,
                                modifier = Modifier.weight(1f)
                            ) {
                                simOptions = repository.simOptions()
                                if (simOptions.isEmpty()) infoMessage = "Не удалось получить список SIM-карт."
                                else simPickerOpen = true
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            onClick = { call?.disconnect() },
                            modifier = Modifier.fillMaxWidth().height(70.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = EndCallRed,
                            shadowElevation = 5.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CallEnd,
                                    contentDescription = "Завершить вызов",
                                    tint = Color.White,
                                    modifier = Modifier.size(31.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (keypadOpen) {
        DtmfDialog(
            onDismiss = { keypadOpen = false },
            onTone = { digit ->
                scope.launch {
                    val activeCall = call ?: return@launch
                    activeCall.playDtmfTone(digit)
                    delay(140)
                    activeCall.stopDtmfTone()
                }
            }
        )
    }

    if (addCallOpen) {
        AlertDialog(
            onDismissRequest = { addCallOpen = false },
            title = { Text("Добавить вызов") },
            text = {
                OutlinedTextField(
                    value = addCallNumber,
                    onValueChange = { addCallNumber = it },
                    label = { Text("Номер телефона") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            },
            confirmButton = {
                TextButton(
                    enabled = addCallNumber.isNotBlank(),
                    onClick = {
                        val success = repository.placeCall(addCallNumber.trim(), repository.preferredSim(repository.simOptions())?.handle)
                        addCallOpen = false
                        addCallNumber = ""
                        if (!success) infoMessage = "Не удалось начать второй вызов."
                    }
                ) { Text("Позвонить") }
            },
            dismissButton = { TextButton(onClick = { addCallOpen = false }) { Text("Отмена") } }
        )
    }

    if (simPickerOpen) {
        AlertDialog(
            onDismissRequest = { simPickerOpen = false },
            title = { Text("SIM-карта для следующего вызова") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    simOptions.forEachIndexed { index, option ->
                        Surface(
                            onClick = {
                                repository.rememberSim(option.handle)
                                simPickerOpen = false
                                infoMessage = "Выбор сохранён для следующего вызова."
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                option.label.ifBlank { "SIM ${index + 1}" },
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { simPickerOpen = false }) { Text("Закрыть") } }
        )
    }

    infoMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { infoMessage = null },
            title = { Text("ROPhone") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { infoMessage = null }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun CallControlTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(94.dp),
        shape = RoundedCornerShape(22.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.26f else 0.12f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(7.dp))
            Text(
                label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CallActionButton(
    label: String,
    icon: ImageVector,
    background: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(24.dp),
        color = background
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
            Spacer(Modifier.size(8.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DtmfDialog(
    onDismiss: () -> Unit,
    onTone: (Char) -> Unit
) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Клавиатура вызова") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            Surface(
                                onClick = { onTone(key.single()) },
                                modifier = Modifier.weight(1f).height(54.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}
