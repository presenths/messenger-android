package com.example.messenger.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.Story
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.MediaUtils
import com.example.messenger.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsListScreen(
    chats: List<ChatPreview>,
    stories: List<Story>,
    myName: String,
    myAvatarBase64: String,
    myUid: String,
    onChatClick: (ChatPreview) -> Unit,
    onNewChat: () -> Unit,
    onProfile: () -> Unit,
    onTogglePin: (ChatPreview) -> Unit,
    onToggleMute: (ChatPreview) -> Unit,
    onClearChat: (ChatPreview) -> Unit,
    onHideChat: (ChatPreview) -> Unit,
    onToggleArchive: (ChatPreview) -> Unit,
    onAddStory: (Uri, String, (Boolean) -> Unit) -> Unit,
    onDeleteStory: (String) -> Unit,
    onOpenArchive: () -> Unit,
    archivedCount: Int
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var menuChat by remember { mutableStateOf<ChatPreview?>(null) }
    var viewingStory by remember { mutableStateOf<Story?>(null) }
    var pendingStoryUri by remember { mutableStateOf<Uri?>(null) }
    var showStoryDialog by remember { mutableStateOf(false) }
    var storyCaption by remember { mutableStateOf("") }

    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val storyPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { pendingStoryUri = uri; storyCaption = ""; showStoryDialog = true }
    }

    val nonArchived = chats.filter { !it.isArchivedByMe }
    val filtered = nonArchived.filter { chat ->
        val matchesFilter = when (filter) {
            1 -> chat.unread > 0
            2 -> chat.isGroup
            3 -> chat.isPinnedByMe
            else -> true
        }
        val matchesQuery = query.isBlank() ||
                chat.displayName.contains(query, ignoreCase = true) ||
                chat.lastMessage.contains(query, ignoreCase = true)
        matchesFilter && matchesQuery
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NovaChat",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        // Лупа — фокусирует поле поиска
                        IconButton(onClick = {
                            searchFocus.requestFocus()
                            keyboard?.show()
                        }) {
                            Icon(Icons.Default.Search, contentDescription = "Поиск", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Поиск чатов и сообщений...", color = AppColors.TextSecondaryDark) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = AppColors.Accent) },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, null, tint = AppColors.TextSecondaryDark)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = AppColors.Accent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = AppColors.Accent
                        )
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNewChat,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = AppColors.Accent,
                    contentColor = Color(0xFF00251F),
                    modifier = Modifier.size(60.dp)
                ) {
                    Icon(Icons.Default.Add, "Новый чат", modifier = Modifier.size(28.dp))
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                Text(
                    text = "Истории",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextSecondaryDark,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AddStoryCircle(onClick = {
                        storyPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                    stories.forEach { story ->
                        StoryCircle(
                            story = story,
                            isMine = story.authorUid == myUid,
                            onClick = { viewingStory = story },
                            onLongClick = { if (story.authorUid == myUid) onDeleteStory(story.id) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (archivedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { onOpenArchive() }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Archive, null, tint = AppColors.Accent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Архив ($archivedCount)",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.KeyboardArrowRight, null, tint = AppColors.TextSecondaryDark)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("Все", filter == 0) { filter = 0 }
                    FilterPill("Непрочитанные", filter == 1) { filter = 1 }
                    FilterPill("Группы", filter == 2) { filter = 2 }
                    FilterPill("Закреплённые", filter == 3) { filter = 3 }
                }

                Spacer(Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💬", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(if (query.isBlank()) "Пока нет чатов" else "Ничего не найдено", color = AppColors.TextSecondaryDark)
                        Spacer(Modifier.height(4.dp))
                        Text("Нажмите «+», чтобы начать общение", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.chatId }) { chat ->
                            ChatCard(
                                chat = chat,
                                onClick = { onChatClick(chat) },
                                onLongClick = { menuChat = chat }
                            )
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    // Меню чата, диалог истории и просмотр — как было
    if (menuChat != null) {
        val chat = menuChat!!
        AlertDialog(
            onDismissRequest = { menuChat = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text(chat.displayName, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    TextButton(onClick = { onTogglePin(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PushPin, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text(if (chat.isPinnedByMe) "Открепить" else "Закрепить", color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton(onClick = { onToggleMute(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.NotificationsOff, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text(if (chat.isMutedByMe) "Включить звук" else "Без звука", color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton(onClick = { onToggleArchive(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(if (chat.isArchivedByMe) Icons.Default.Unarchive else Icons.Default.Archive, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text(if (chat.isArchivedByMe) "Разархивировать" else "Архивировать", color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton(onClick = { onClearChat(chat); menuChat = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.DeleteSweep, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp))
                        Text("Очистить историю", color = MaterialTheme.colorScheme.onSurface)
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

    if (showStoryDialog && pendingStoryUri != null) {
        AlertDialog(
            onDismissRequest = { showStoryDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Новая история", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = storyCaption,
                    onValueChange = { storyCaption = it },
                    placeholder = { Text("Подпись...", color = AppColors.TextSecondaryDark) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                        cursorColor = AppColors.Accent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = pendingStoryUri!!
                    showStoryDialog = false
                    onAddStory(uri, storyCaption) { }
                    storyCaption = ""
                    pendingStoryUri = null
                }) { Text("Опубликовать", color = AppColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showStoryDialog = false; pendingStoryUri = null }) { Text("Отмена", color = AppColors.TextSecondaryDark) }
            }
        )
    }

    if (viewingStory != null) {
        val story = viewingStory!!
        Dialog(onDismissRequest = { viewingStory = null }) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { viewingStory = null }) {
                val bitmap = remember(story.imageBase64) { MediaUtils.base64ToBitmap(story.imageBase64) }
                if (bitmap != null) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = "История", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
                Row(Modifier.align(Alignment.TopCenter).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(story.authorName, story.authorUid, story.authorAvatarBase64, 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(story.authorName, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(formatStoryTime(story.createdAt), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (story.caption.isNotBlank()) {
                    Text(text = story.caption, color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp))
                }
            }
        }
    }
}

@Composable
private fun AddStoryCircle(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(AppColors.Accent).clickable { onClick() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, "Добавить историю", tint = Color(0xFF00251F), modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text("Добавить", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StoryCircle(story: Story, isMine: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        Box(
            modifier = Modifier
                .size(60.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(if (isMine) AppColors.Accent else Color(0xFF8B5CF6), if (isMine) Color(0xFF0077B6) else Color(0xFFEC4899))))
                .padding(3.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(3.dp)) {
                Avatar(story.authorName, story.authorUid, story.authorAvatarBase64, 50.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = if (isMine) "Вы" else story.authorName.substringBefore(" ").take(8), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(50), color = if (selected) AppColors.Accent else MaterialTheme.colorScheme.surface, modifier = Modifier.clip(RoundedCornerShape(50))) {
        Text(text = label, modifier = Modifier.clickable { onClick() }.padding(horizontal = 14.dp, vertical = 6.dp), color = if (selected) Color(0xFF00251F) else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatCard(chat: ChatPreview, onClick: () -> Unit, onLongClick: () -> Unit) {
    val hasUnread = chat.unread > 0
    val online = System.currentTimeMillis() - chat.otherLastSeen < 60_000L

    GlassCard(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick), shape = RoundedCornerShape(22.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(name = chat.displayName, id = chat.avatarId, avatarBase64 = chat.avatarBase64, size = 54.dp, showOnline = !chat.isGroup, isOnline = online)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.isGroup) {
                        Icon(Icons.Default.Groups, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(chat.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f))
                    if (chat.isPinnedByMe) Icon(Icons.Default.PushPin, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
                    if (chat.isMutedByMe) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.NotificationsOff, null, tint = AppColors.TextSecondaryDark, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(3.dp))
                val subtitle = when {
                    chat.otherTyping -> "печатает..."
                    chat.otherRecording -> "🎤 записывает..."
                    chat.isGroup && chat.lastSenderName.isNotBlank() -> "${chat.lastSenderName}: ${chat.lastMessage}"
                    else -> chat.lastMessage
                }
                Text(subtitle.ifBlank { "Нет сообщений" }, style = MaterialTheme.typography.bodyMedium, color = if (hasUnread) AppColors.Accent else AppColors.TextSecondaryDark, fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (chat.lastTimestamp > 0) {
                    Text(formatChatTime(chat.lastTimestamp), style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondaryDark)
                }
                if (hasUnread) {
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Accent) {
                        Text(chat.unread.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00251F), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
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

private fun formatStoryTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000L -> "только что"
        diff < 3_600_000L -> "${diff / 60_000} мин назад"
        diff < 86_400_000L -> "${diff / 3_600_000} ч назад"
        else -> SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(ts))
    }
}