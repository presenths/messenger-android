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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.Story
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.MediaUtils
import com.example.messenger.ui.Strings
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.get("app_title"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onProfile) {
                        Icon(Icons.Default.Search, "Поиск", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Поиск", color = AppColors.TextSecondaryDark) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = AppColors.TextSecondaryDark) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, null, tint = AppColors.TextSecondaryDark)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = AppColors.Accent
                    )
                )
                Spacer(Modifier.height(6.dp))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewChat,
                shape = CircleShape,
                containerColor = AppColors.Accent,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, "Новый чат")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            // Истории (компактные)
            if (stories.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                }
            }

            // Архив
            if (archivedCount > 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArchive() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Archive, null, tint = AppColors.Accent)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Архив ($archivedCount)",
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.KeyboardArrowRight, null, tint = AppColors.TextSecondaryDark)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }

            // Фильтры (компактные)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill("Все", filter == 0) { filter = 0 }
                    FilterPill("Непрочитанные", filter == 1) { filter = 1 }
                    FilterPill("Группы", filter == 2) { filter = 2 }
                    FilterPill("Закреплённые", filter == 3) { filter = 3 }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("💬", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(if (query.isBlank()) "Пока нет чатов" else "Ничего не найдено", color = AppColors.TextSecondaryDark)
                    }
                }
            } else {
                items(filtered, key = { it.chatId }) { chat ->
                    ChatRow(
                        chat = chat,
                        onClick = { onChatClick(chat) },
                        onLongClick = { menuChat = chat }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 80.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }

    if (menuChat != null) {
        val chat = menuChat!!
        AlertDialog(
            onDismissRequest = { menuChat = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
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
            shape = RoundedCornerShape(14.dp),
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, "Добавить историю", tint = AppColors.Accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text("Вы", style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondaryDark)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StoryCircle(story: Story, isMine: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (isMine) AppColors.Accent else Color(0xFF8774E1),
                            if (isMine) Color(0xFF3E6E9E) else Color(0xFF5E4BB8)
                        )
                    )
                )
                .padding(2.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(2.dp)
            ) {
                Avatar(story.authorName, story.authorUid, story.authorAvatarBase64, 48.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isMine) "Вы" else story.authorName.substringBefore(" ").take(8),
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.TextSecondaryDark,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) AppColors.Accent else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clip(RoundedCornerShape(50))
    ) {
        Text(
            text = label,
            modifier = Modifier.clickable { onClick() }.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(chat: ChatPreview, onClick: () -> Unit, onLongClick: () -> Unit) {
    val hasUnread = chat.unread > 0
    val online = System.currentTimeMillis() - chat.otherLastSeen < 60_000L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(
            name = chat.displayName,
            id = chat.avatarId,
            avatarBase64 = chat.avatarBase64,
            size = 54.dp,
            showOnline = !chat.isGroup,
            isOnline = online
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (chat.isGroup) {
                    Icon(Icons.Default.Groups, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = chat.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (chat.isPinnedByMe) Icon(Icons.Default.PushPin, null, tint = AppColors.TextSecondaryDark, modifier = Modifier.size(14.dp))
                if (chat.isMutedByMe) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.NotificationsOff, null, tint = AppColors.TextSecondaryDark, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(6.dp))
                if (chat.lastTimestamp > 0) {
                    Text(
                        text = formatChatTime(chat.lastTimestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnread) AppColors.Accent else AppColors.TextSecondaryDark
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val subtitle = when {
                    chat.otherTyping -> "печатает..."
                    chat.otherRecording -> "запись голосового..."
                    chat.isGroup && chat.lastSenderName.isNotBlank() -> "${chat.lastSenderName}: ${chat.lastMessage}"
                    else -> chat.lastMessage
                }
                Text(
                    text = subtitle.ifBlank { "Нет сообщений" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hasUnread) MaterialTheme.colorScheme.onSurface else AppColors.TextSecondaryDark,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (hasUnread) {
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = AppColors.Accent) {
                        Text(
                            text = chat.unread.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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

private fun formatStoryTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000L -> "только что"
        diff < 3_600_000L -> "${diff / 60_000} мин назад"
        diff < 86_400_000L -> "${diff / 3_600_000} ч назад"
        else -> SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(ts))
    }
}