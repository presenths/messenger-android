package com.example.messenger.chat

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
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.Strings
import com.example.messenger.ui.theme.AppColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataMemoryScreen(
    chatsCount: Int,
    messagesCount: Int,
    storiesCount: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var cacheSize by remember { mutableStateOf(0L) }
    var showClearDialog by remember { mutableStateOf(false) }

    fun calculateCache() { cacheSize = dirSize(context.cacheDir) }

    LaunchedEffect(Unit) { calculateCache() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text(Strings.get("data"), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(Strings.get("storage"), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(10.dp))
                    StorageRow(Strings.get("chats_count"), chatsCount.toString(), "💬")
                    StorageRow(Strings.get("messages_count"), messagesCount.toString(), "✉️")
                    StorageRow(Strings.get("stories_count"), storiesCount.toString(), "📸")
                    StorageRow(Strings.get("cache"), formatBytes(cacheSize), "🗂")
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(Strings.get("management"), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showClearDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.CleaningServices, null); Spacer(Modifier.width(8.dp))
                        Text(Strings.get("clear_cache"), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(Strings.get("about"), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(10.dp))
                    InfoRow(Strings.get("version"), "2.0")
                    InfoRow(Strings.get("platform"), "Android")
                    InfoRow(Strings.get("developer"), "Учебный проект")
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(Strings.get("clear_cache"), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(formatBytes(cacheSize), color = AppColors.TextSecondaryDark) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                    calculateCache()
                }) { Text(Strings.get("clear_cache"), color = AppColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text(Strings.get("cancel"), color = AppColors.TextSecondaryDark) } }
        )
    }
}

@Composable
private fun StorageRow(title: String, value: String, emoji: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(10.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, color = AppColors.Accent, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = AppColors.TextSecondaryDark)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}

private fun dirSize(dir: File): Long {
    var size = 0L
    if (dir.exists()) dir.walkTopDown().forEach { if (it.isFile) size += it.length() }
    return size
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> String.format("%.2f МБ", bytes / 1024.0 / 1024.0)
}