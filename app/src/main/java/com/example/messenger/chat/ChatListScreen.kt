package com.example.messenger.chat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.ChatPreview
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsListScreen(
    chats: List<ChatPreview>,
    myName: String,
    myAvatarBase64: String,
    myUid: String,
    onChatClick: (ChatPreview) -> Unit,
    onNewChat: () -> Unit,
    onProfile: () -> Unit,
    onTogglePin: (ChatPreview) -> Unit,
    onToggleMute: (ChatPreview) -> Unit,
    onClearChat: (ChatPreview) -> Unit,
    onHideChat: (ChatPreview) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(0) }
    var menuChat by remember { mutableStateOf<ChatPreview?>(null) }

    val filtered = chats.filter { chat ->
        val matchesFilter = when (filter) {
            1 -> chat.unread > 0
            2 -> chat.isGroup
            else -> true
        }
        val matchesQuery = query.isBlank() ||
                chat.displayName.contains(query, ignoreCase = true) ||
                chat.lastMessage.contains(query, ignoreCase = true)
        matchesFilter && matchesQuery
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            LargeTopAppBar(
                title = {
                    if (showSearch) {
                        TextField(
                            value = query, onValueChange = { query = it },
                            placeholder = { Text("Поиск чатов...", color = AppColors.TextSecondaryDark) },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = AppColors.Accent
                            )
                        )
                    } else Text("NovaChat", fontWeight = FontWeight.ExtraBold)
                },
                navigationIcon = {
                    IconButton(onClick = onProfile) {
                        Avatar(myName, myUid, myAvatarBase64, 36.dp)
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch; if (!showSearch) query = "" }) {
                        Icon(if (showSearch) Icons.Default.Close else Icons.Default.Search, null)
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewChat, shape = RoundedCornerShape(20.dp),
                containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)
            ) { Icon(Icons.Default.Add, "Новый чат") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == 0, onClick = { filter = 0 }, label = { Text("Все") })
                FilterChip(selected = filter == 1, onClick = { filter = 1 }, label = { Text("Непрочитанные") })
                FilterChip(selected = filter == 2, onClick = { filter = 2 }, label = { Text("Группы") })
            }
            if (filtered.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("💬", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(if (query.isBlank()) "Пока нет чатов" else "Ничего не найдено", color = AppColors.TextSecondaryDark)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.chatId }) { chat ->
                        ChatCard(chat = chat, onClick = { onChatClick(chat) }, onLongClick = { menuChat = chat })
                    }
                }
            }
        }
    }

    if (menuChat != null) {
        val chat = menuChat!!
        AlertDialog(
            onDismissRequest = { menuChat = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(chat.displayName, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    TextButton(onClick = { onTogglePin(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PushPin, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text(if (chat.isPinnedByMe) "Открепить" else "Закрепить", color = Color.White)
                    }
                    TextButton(onClick = { onToggleMute(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.NotificationsOff, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text(if (chat.isMutedByMe) "Включить звук" else "Без звука", color = Color.White)
                    }
                    TextButton(onClick = { onClearChat(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.DeleteSweep, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text("Очистить историю", color = Color.White)
                    }
                    TextButton(onClick = { onHideChat(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Delete, null, tint = AppColors.Danger); Spacer(Modifier.width(8.dp))
                        Text("Удалить чат", color = AppColors.Danger)
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatCard(chat: ChatPreview, onClick: () -> Unit, onLongClick: () -> Unit) {
    val hasUnread = chat.unread > 0
    val online = System.currentTimeMillis() - chat.otherLastSeen < 60_000L

    GlassCard(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(chat.displayName, chat.avatarId, chat.avatarBase64, 52.dp, showOnline = !chat.isGroup, isOnline = online)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.isGroup) {
                        Icon(Icons.Default.Groups, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        chat.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f)
                    )
                    if (chat.isPinnedByMe) Icon(Icons.Default.PushPin, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
                    if (chat.isMutedByMe) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.NotificationsOff, null, tint = AppColors.TextSecondaryDark, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                val subtitle = when {
                    chat.otherTyping -> "печатает..."
                    chat.otherRecording -> "🎤 записывает..."
                    chat.isGroup && chat.lastSenderName.isNotBlank() -> "${chat.lastSenderName}: ${chat.lastMessage}"
                    else -> chat.lastMessage
                }
                Text(
                    subtitle.ifBlank { "Нет сообщений" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasUnread) AppColors.Accent else AppColors.TextSecondaryDark,
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (chat.lastTimestamp > 0) {
                    Text(formatChatTime(chat.lastTimestamp), style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondaryDark)
                }
                if (hasUnread) {
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Accent) {
                        Text(
                            chat.unread.toString(), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold, color = Color(0xFF00251F),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatChatTime(ts: Long): String {
    val date = Date(ts)
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    else SimpleDateFormat("dd.MM", Locale.getDefault()).format(date)
}