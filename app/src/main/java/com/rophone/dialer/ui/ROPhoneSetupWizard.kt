package com.rophone.dialer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ROPhoneSetupWizard(
    stage: Int,
    isDefaultDialer: Boolean,
    hasContacts: Boolean,
    hasWriteContacts: Boolean,
    hasPhoneState: Boolean,
    hasCallPermission: Boolean,
    onStageChange: (Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestDialerRole: () -> Unit,
    onSkip: () -> Unit,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ROPHONE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                TextButton(onClick = onSkip) { Text("Пропустить", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(4) { index ->
                    Box(
                        Modifier.weight(1f).height(4.dp)
                            .background(
                                if (index <= stage) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                CircleShape
                            )
                    )
                }
            }
        }

        AnimatedContent(
            targetState = stage,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 12 })
            },
            label = "first-run-setup"
        ) { page ->
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                when (page) {
                    0 -> {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(82.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("R", fontSize = 42.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(28.dp))
                        Text("Добро пожаловать в ROPhone", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Собственный экран звонков, история вызовов, контакты, избранное и выбор SIM-карты — всё в одном приложении.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    1 -> {
                        Text("Сделаем ROPhone основным телефоном", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Это нужно Android, чтобы передавать ROPhone управление обычными входящими и исходящими вызовами. После этого экран Samsung Phone не должен открываться для обычных звонков.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(22.dp))
                        SetupStatusLine("Роль приложения телефона", isDefaultDialer)
                    }
                    2 -> {
                        Text("Разрешения", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Они нужны для контактов, работы с SIM-картами и совершения звонков. История вызовов уже будет храниться внутри ROPhone — доступ к системному журналу не нужен.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(22.dp))
                        SetupStatusLine("Чтение контактов", hasContacts)
                        SetupStatusLine("Изменение контактов", hasWriteContacts)
                        SetupStatusLine("Информация о SIM", hasPhoneState)
                        SetupStatusLine("Совершение звонков", hasCallPermission)
                    }
                    else -> {
                        Text("Всё готово", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (isDefaultDialer)
                                "ROPhone назначен приложением телефона. Теперь можно пользоваться собственным экраном вызова и историей звонков."
                            else
                                "Настройка завершена. ROPhone уже можно использовать; назначить его приложением телефона можно позже в настройках.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (stage) {
                0 -> Button(
                    onClick = { onStageChange(if (isDefaultDialer) 2 else 1) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Начать настройку") }
                1 -> Button(
                    onClick = onRequestDialerRole,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isDefaultDialer) "Продолжить" else "Назначить ROPhone") }
                2 -> {
                    val ready = hasContacts && hasWriteContacts && hasPhoneState && hasCallPermission
                    Button(
                        onClick = onRequestPermissions,
                        enabled = !ready,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (ready) "Разрешения выданы" else "Выдать разрешения") }
                    TextButton(
                        onClick = onRequestPermissions,
                        enabled = !ready,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) { Text("Повторить запрос разрешений") }
                }
                else -> Button(onClick = onComplete, modifier = Modifier.fillMaxWidth()) { Text("Открыть ROPhone") }
            }
            if (stage == 2 && !(hasContacts && hasWriteContacts && hasPhoneState && hasCallPermission)) {
                Text(
                    "Для продолжения нужны все четыре разрешения. Их можно изменить позже в настройках Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SetupStatusLine(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (granted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape,
            modifier = Modifier.size(10.dp)
        ) {}
        Text(label, modifier = Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium)
        Text(
            if (granted) "Готово" else "Нужно",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
