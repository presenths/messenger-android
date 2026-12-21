package com.example.messenger.chat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.ChatPreview
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ArchiveScreen(
    chats: List<ChatPreview>,
    onChatClick: (ChatPreview) -> Unit,
    onUnarchive: (ChatPreview) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Архив", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (chats.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📦", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Архив пуст", color = AppColors.TextSecondaryDark)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chats, key = { it.chatId }) { chat ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth().combinedClickable(
                                onClick = { onChatClick(chat) },
                                onLongClick = { onUnarchive(chat) }
                            ),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(chat.displayName, chat.avatarId, chat.avatarBase64, 50.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(chat.displayName, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(chat.lastMessage.ifBlank { "Нет сообщений" }, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondaryDark, maxLines = 1)
                                }
                                IconButton(onClick = { onUnarchive(chat) }) {
                                    Icon(Icons.Default.Unarchive, "Разархивировать", tint = AppColors.Accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}