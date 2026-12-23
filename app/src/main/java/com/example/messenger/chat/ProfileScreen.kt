package com.example.messenger.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.User
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: User?,
    onSave: (String, String, String, (Boolean) -> Unit) -> Unit,
    onUploadAvatar: (ByteArray, (String?) -> Unit) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(user) { mutableStateOf(user?.name ?: "") }
    var bio by remember(user) { mutableStateOf(user?.bio ?: "") }
    var avatarUrl by remember(user) { mutableStateOf(user?.avatarBase64 ?: "") }
    var savedMsg by remember { mutableStateOf<String?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                onUploadAvatar(bytes) { url -> if (url != null) avatarUrl = url }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Профиль", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.onBackground) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                Avatar(name.ifBlank { "?" }, user?.uid ?: name, avatarUrl, 110.dp)
                Surface(
                    shape = RoundedCornerShape(50), color = AppColors.Accent,
                    modifier = Modifier.align(Alignment.BottomEnd).size(34.dp).clickable {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CameraAlt, null, tint = Color(0xFF00251F), modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(name.ifBlank { "Без имени" }, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
            Text(user?.email ?: "", color = AppColors.TextSecondaryDark)
            if (!user?.bio.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(bio, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Modifier.weight(1f), title = "UID", value = (user?.uid ?: "").take(8) + "…", icon = Icons.Default.Badge)
                StatCard(Modifier.weight(1f), title = "В сети", value = lastSeenText(user?.lastSeen ?: 0L), icon = Icons.Default.AccessTime)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(Modifier.weight(1f), title = "Аккаунт с", value = formatDateShort(user?.createdAt ?: 0L), icon = Icons.Default.CalendarMonth)
                StatCard(
                    Modifier.weight(1f), title = "UID", value = "Копировать", icon = Icons.Default.ContentCopy,
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("UID", user?.uid ?: ""))
                        savedMsg = "UID скопирован"
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Редактировать", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name, onValueChange = { name = it; savedMsg = null },
                        label = { Text("Имя") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio, onValueChange = { bio = it; savedMsg = null },
                        label = { Text("О себе") }, maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSave(name, bio, avatarUrl) { ok -> savedMsg = if (ok) "Сохранено" else "Ошибка" } },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Сохранить профиль", fontWeight = FontWeight.Bold) }
                    if (savedMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(savedMsg!!, color = AppColors.Accent, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { showLogoutDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp))
                Text("Выйти из аккаунта", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Выйти из аккаунта?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Вы уверены, что хотите выйти?", color = AppColors.TextSecondaryDark) },
            confirmButton = {
                TextButton(onClick = { showLogoutDialog = false; onSignOut() }) { Text("Выйти", color = AppColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Отмена", color = AppColors.TextSecondaryDark) }
            }
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
    focusedLabelColor = AppColors.Accent, unfocusedLabelColor = AppColors.TextSecondaryDark,
    cursorColor = AppColors.Accent
)

private fun lastSeenText(lastSeen: Long): String {
    if (lastSeen == 0L) return "не в сети"
    val diff = System.currentTimeMillis() - lastSeen
    return when {
        diff < 60_000L -> "в сети"
        diff < 3_600_000L -> "${diff / 60_000} мин"
        diff < 86_400_000L -> "${diff / 3_600_000} ч"
        else -> "${diff / 86_400_000L} дн"
    }
}

private fun formatDateShort(ts: Long): String {
    if (ts == 0L) return "—"
    return SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(ts))
}