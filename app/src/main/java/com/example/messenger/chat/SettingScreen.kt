package com.example.messenger.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Настройки", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Уведомления", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(Icons.Default.Notifications, "Уведомления", "Показывать новые сообщения", notificationsEnabled, onNotificationsChange)
                    DividerLine()
                    SwitchRow(Icons.Default.Vibration, "Вибрация", "Вибрировать при новом сообщении", vibrationEnabled, onVibrationChange)
                    DividerLine()
                    SwitchRow(Icons.Default.VolumeUp, "Звук", "Звук при новом сообщении", soundEnabled, onSoundChange)
                }
            }

            Spacer(Modifier.height(12.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Обслуживание", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    ActionRow(Icons.Default.CleaningServices, "Очистить кэш", onClick = onClearCache)
                    DividerLine()
                    ActionRow(Icons.Default.RestartAlt, "Сбросить настройки", onClick = { showResetDialog = true })
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "NovaChat v2.0 · Учебный проект",
                color = AppColors.TextSecondaryDark,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Сбросить настройки?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Все настройки вернутся к значениям по умолчанию.", color = AppColors.TextSecondaryDark) },
            confirmButton = { TextButton(onClick = { showResetDialog = false; onResetSettings() }) { Text("Сбросить", color = AppColors.Danger) } },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Отмена", color = AppColors.TextSecondaryDark) } }
        )
    }
}

@Composable
private fun DividerLine() {
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = AppColors.Accent)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00251F), checkedTrackColor = AppColors.Accent)
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AppColors.Accent)
        Spacer(Modifier.width(8.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        IconButton(onClick = onClick) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = AppColors.TextSecondaryDark)
        }
    }
}