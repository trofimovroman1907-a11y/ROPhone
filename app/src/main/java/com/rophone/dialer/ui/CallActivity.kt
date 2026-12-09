package com.rophone.dialer.ui

import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.VideoProfile
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rophone.dialer.data.PhoneRepository
import com.rophone.dialer.telecom.PhoneCallStore
import kotlinx.coroutines.delay

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            ROPhoneTheme("system") {
                CallScreen(onFinish = { finish() })
            }
        }
    }
}

@Composable
private fun CallScreen(onFinish: () -> Unit) {
    val call by PhoneCallStore.currentCall.collectAsState()
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(call) {
        if (call == null || call?.state == Call.STATE_DISCONNECTED) {
            delay(850)
            onFinish()
        }
    }

    val number = call?.details?.handle?.schemeSpecificPart.orEmpty()
    val contactName = remember(number) {
        if (number.isBlank()) null
        else PhoneRepository(context).loadContacts().firstOrNull {
            PhoneRepository.normalizePhoneNumber(it.number) == PhoneRepository.normalizePhoneNumber(number)
        }?.name
    }
    val displayName = contactName?.takeIf { it.isNotBlank() } ?: number.ifBlank { "Звонок" }
    val ringing = call?.state == Call.STATE_RINGING
    val ended = call == null || call?.state == Call.STATE_DISCONNECTED
    val stateText = when (call?.state) {
        Call.STATE_RINGING -> "Входящий вызов"
        Call.STATE_DIALING -> "Вызов…"
        Call.STATE_CONNECTING -> "Соединение…"
        Call.STATE_ACTIVE -> "Текущий вызов"
        Call.STATE_HOLDING -> "На удержании"
        Call.STATE_DISCONNECTING -> "Завершение…"
        Call.STATE_DISCONNECTED -> "Вызов завершён"
        else -> "Телефонный вызов"
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ROPhone", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(46.dp))
                Box(
                    modifier = Modifier.size(124.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(displayName.firstOrNull()?.uppercase() ?: "R", fontSize = 46.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.height(22.dp))
                Text(displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(stateText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(36.dp))
                SoundWave(modifier = Modifier.size(width = 190.dp, height = 50.dp), active = !ended)
            }

            if (ended) {
                Text("Вызов завершён", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (ringing) {
                Row(horizontalArrangement = Arrangement.spacedBy(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundCallButton(
                        icon = Icons.Default.CallEnd,
                        label = "Отклонить",
                        color = Color(0xFFB84C4C),
                        onClick = { call?.reject(false, null) }
                    )
                    RoundCallButton(
                        icon = Icons.Default.Call,
                        label = "Ответить",
                        color = Color(0xFF43835B),
                        onClick = { call?.answer(VideoProfile.STATE_AUDIO_ONLY) }
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                        SmallCallControl(
                            icon = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                            label = if (muted) "Включить микрофон" else "Выключить микрофон",
                            selected = muted,
                            onClick = { muted = !muted; PhoneCallStore.setMuted(muted) }
                        )
                        SmallCallControl(
                            icon = Icons.Default.VolumeUp,
                            label = if (speaker) "Выключить громкую связь" else "Громкая связь",
                            selected = speaker,
                            onClick = { speaker = !speaker; PhoneCallStore.setSpeaker(speaker) }
                        )
                        val held = call?.state == Call.STATE_HOLDING
                        SmallCallControl(
                            icon = if (held) Icons.Default.PlayArrow else Icons.Default.Pause,
                            label = if (held) "Продолжить" else "Удержать",
                            selected = held,
                            onClick = {
                                val activeCall = call ?: return@SmallCallControl
                                if (activeCall.state == Call.STATE_HOLDING) activeCall.unhold() else activeCall.hold()
                            }
                        )
                    }
                    RoundCallButton(
                        icon = Icons.Default.CallEnd,
                        label = "Завершить",
                        color = Color(0xFFB84C4C),
                        onClick = { call?.disconnect() }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundCallButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = color,
            shadowElevation = 5.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SmallCallControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(58.dp),
            shape = CircleShape,
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(25.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SoundWave(modifier: Modifier = Modifier, active: Boolean) {
    val transition = rememberInfiniteTransition(label = "call-wave")
    val heights = List(13) { index ->
        val phase by transition.animateFloat(
            initialValue = 0.18f,
            targetValue = if (active) 0.45f + ((index * 7) % 8) / 12f else 0.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520 + index * 35, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave-$index"
        )
        phase
    }
    Canvas(modifier = modifier) {
        val gap = size.width / (heights.size * 2f)
        val stroke = gap * 0.78f
        heights.forEachIndexed { index, height ->
            val centerX = gap + index * gap * 2
            val lineHeight = size.height * height
            drawLine(
                color = Color(0xFF858C91),
                start = androidx.compose.ui.geometry.Offset(centerX, (size.height - lineHeight) / 2f),
                end = androidx.compose.ui.geometry.Offset(centerX, (size.height + lineHeight) / 2f),
                strokeWidth = stroke,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}
