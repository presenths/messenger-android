package com.example.messenger.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.LocationData
import com.example.messenger.data.Message
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.MediaUtils
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    chat: ChatPreview,
    messages: List<Message>,
    allChats: List<ChatPreview>,
    myUid: String,
    onSend: (String, Message?) -> Unit,
    onSendImage: (Uri, Message?) -> Unit,
    onSendVoice: (String, Long, Message?) -> Unit,
    onSendVideoCircle: (File, Long) -> Unit,
    onSendLocation: (LocationData) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onForward: (Message, ChatPreview) -> Unit,
    onPin: (Message) -> Unit,
    onUnpin: () -> Unit,
    onEdit: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onTyping: (Boolean) -> Unit,
    onRecording: (Boolean) -> Unit,
    onOpenGroupInfo: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var input by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Message?>(null) }
    var editing by remember { mutableStateOf<Message?>(null) }
    var menuFor by remember { mutableStateOf<Message?>(null) }
    var fullImage by remember { mutableStateOf<String?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var forwardFor by remember { mutableStateOf<Message?>(null) }
    var showAttach by remember { mutableStateOf(false) }
    var showVideoCircle by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var recordStartMs by remember { mutableStateOf(0L) }
    var recordSeconds by remember { mutableStateOf(0) }
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { onSendImage(uri, replyTo); replyTo = null }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording(context) { rec, file ->
            recorder = rec; recordFile = file; isRecording = true
            recordStartMs = System.currentTimeMillis(); recordSeconds = 0; onRecording(true)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) while (isRecording) {
            delay(250)
            recordSeconds = ((System.currentTimeMillis() - recordStartMs) / 1000L).toInt()
        }
    }

    fun stopAndSendRecording() {
        val rec = recorder; val file = recordFile; val dur = System.currentTimeMillis() - recordStartMs
        isRecording = false; onRecording(false)
        try { rec?.stop(); rec?.release() } catch (_: Exception) {}
        recorder = null
        if (file != null && file.exists() && dur > 500) {
            MediaUtils.fileToBase64(file)?.let { onSendVoice(it, dur, replyTo) }
            replyTo = null
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && query.isBlank()) scope.launch { listState.animateScrollToItem(messages.lastIndex) }
    }

    val visibleMessages = if (query.isBlank()) messages else messages.filter {
        it.text.contains(query, true) || it.senderName.contains(query, true)
    }

    val chatTitle = chat.displayName
    val bgBrush = Brush.verticalGradient(
        listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), MaterialTheme.colorScheme.background)
    )

    Box(Modifier.fillMaxSize().background(bgBrush)) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                    title = {
                        if (showSearch) {
                            TextField(
                                value = query, onValueChange = { query = it },
                                placeholder = { Text("Поиск по сообщениям...", color = AppColors.TextSecondaryDark) },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = AppColors.Accent
                                )
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(enabled = chat.isGroup) { onOpenGroupInfo() }) {
                                Avatar(chatTitle, chat.avatarId, chat.avatarBase64, 38.dp, showOnline = !chat.isGroup, isOnline = System.currentTimeMillis() - chat.otherLastSeen < 60_000L)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(chatTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
                                    Text(
                                        text = when {
                                            chat.isGroup -> "${chat.participants.size} участников"
                                            chat.otherRecording -> "записывает голосовое..."
                                            chat.otherTyping -> "печатает..."
                                            isOnline(chat.otherLastSeen) -> "в сети"
                                            else -> lastSeenText(chat.otherLastSeen)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!chat.isGroup && (chat.otherTyping || chat.otherRecording || isOnline(chat.otherLastSeen))) AppColors.Accent else AppColors.TextSecondaryDark
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showSearch = !showSearch; if (!showSearch) query = "" }) {
                            Icon(if (showSearch) Icons.Default.Close else Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                        if (!chat.isGroup) {
                            IconButton(onClick = {
                                val myUid = FirebaseAuth.getInstance().currentUser?.uid
                                if (myUid != null) {
                                    FirebaseFirestore.getInstance()
                                        .collection("users").document(myUid)
                                        .collection("calls").add(
                                            mapOf(
                                                "otherUid" to chat.otherUid,
                                                "otherName" to chat.displayName,
                                                "type" to "voice",
                                                "direction" to "out",
                                                "status" to "completed",
                                                "timestamp" to System.currentTimeMillis()
                                            )
                                        )
                                }
                                Toast.makeText(context, "Звонок: ${chat.displayName} (симуляция)", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Call, "Позвонить", tint = AppColors.Accent)
                            }
                        }
                        if (chat.isGroup) IconButton(onClick = onOpenGroupInfo) { Icon(Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onBackground) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = {
                Column {
                    if (replyTo != null || editing != null) {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (editing != null) "Редактирование" else "Ответ", style = MaterialTheme.typography.labelSmall, color = AppColors.Accent)
                                    Text(editing?.text ?: replyTo?.text ?: "", style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondaryDark, maxLines = 1)
                                }
                                IconButton(onClick = { editing = null; replyTo = null; input = "" }) { Icon(Icons.Default.Close, null, tint = AppColors.TextSecondaryDark) }
                            }
                        }
                    }

                    if (isRecording) {
                        Surface(color = MaterialTheme.colorScheme.surface) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(AppColors.Danger))
                                Spacer(Modifier.width(8.dp))
                                Text("Запись... 00:${recordSeconds.toString().padStart(2, '0')}", color = Color.White, modifier = Modifier.weight(1f))
                                IconButton(onClick = { stopAndSendRecording() }) { Icon(Icons.Default.Stop, null, tint = AppColors.Accent) }
                            }
                        }
                    } else {
                        Surface(color = MaterialTheme.colorScheme.surface) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { showAttach = true }) { Icon(Icons.Default.Add, null, tint = AppColors.Accent) }
                                OutlinedTextField(
                                    value = input, onValueChange = { input = it; onTyping(it.isNotBlank()) },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Сообщение...", color = AppColors.TextSecondaryDark) },
                                    maxLines = 4, shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color(0xFF17212B), unfocusedContainerColor = Color(0xFF17212B),
                                        focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF1F2D42),
                                        cursorColor = AppColors.Accent
                                    )
                                )
                                Spacer(Modifier.width(6.dp))
                                if (input.isNotBlank() || editing != null) {
                                    FilledIconButton(
                                        onClick = {
                                            if (editing != null) onEdit(editing!!.id, input) else onSend(input, replyTo)
                                            input = ""; editing = null; replyTo = null; onTyping(false)
                                        },
                                        modifier = Modifier.size(48.dp), shape = RoundedCornerShape(16.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = AppColors.Accent, contentColor = Color.White)
                                    ) { Icon(Icons.AutoMirrored.Filled.Send, null) }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FilledIconButton(
                                            onClick = { showVideoCircle = true },
                                            modifier = Modifier.size(48.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = AppColors.Accent)
                                        ) { Icon(Icons.Default.FiberManualRecord, "Кружок", modifier = Modifier.size(22.dp)) }
                                        Spacer(Modifier.width(6.dp))
                                        FilledIconButton(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                if (granted) startRecording(context) { rec, file ->
                                                    recorder = rec; recordFile = file; isRecording = true
                                                    recordStartMs = System.currentTimeMillis(); recordSeconds = 0; onRecording(true)
                                                } else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            },
                                            modifier = Modifier.size(48.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = AppColors.Accent)
                                        ) { Icon(Icons.Default.Mic, "Голосовое", modifier = Modifier.size(22.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (chat.pinnedText.isNotBlank() && query.isBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clickable {
                            val idx = messages.indexOfFirst { it.id == chat.pinnedMessageId }
                            if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                        }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PushPin, null, tint = AppColors.Accent)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Закреплено", style = MaterialTheme.typography.labelSmall, color = AppColors.Accent)
                                Text(chat.pinnedText, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondaryDark, maxLines = 1)
                            }
                            IconButton(onClick = onUnpin) { Icon(Icons.Default.Close, null, tint = AppColors.TextSecondaryDark) }
                        }
                    }
                }

                if (visibleMessages.isEmpty()) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("✨", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(if (query.isBlank()) "Начните переписку" else "Ничего не найдено", color = AppColors.TextSecondaryDark)
                    }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().mouseScroll(listState, scope),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            var lastDate = ""
                            items(visibleMessages, key = { it.id }) { msg ->
                                val msgDate = formatDate(msg.timestamp)
                                if (msgDate != lastDate) {
                                    lastDate = msgDate
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                            Text(msgDate, style = MaterialTheme.typography.labelSmall, color = AppColors.TextSecondaryDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                                        }
                                    }
                                }

                                val isMine = msg.senderId == myUid
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start) {
                                    Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                                        Surface(
                                            color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(
                                                topStart = 16.dp,
                                                topEnd = 16.dp,
                                                bottomStart = if (isMine) 16.dp else 4.dp,
                                                bottomEnd = if (isMine) 4.dp else 16.dp
                                            ),
                                            shadowElevation = 1.dp,
                                            modifier = Modifier.widthIn(max = 290.dp).combinedClickable(
                                                onClick = { if (!msg.deleted) menuFor = msg },
                                                onLongClick = { menuFor = msg }
                                            )
                                        ) {
                                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                if (chat.isGroup && !isMine && !msg.deleted) {
                                                    Text(msg.senderName.ifBlank { "Участник" }, style = MaterialTheme.typography.labelSmall, color = AppColors.Accent, fontWeight = FontWeight.Bold)
                                                }
                                                if (msg.forwardedFrom.isNotBlank()) {
                                                    Text("↪ Переслано от ${msg.forwardedFrom}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                if (msg.deleted) {
                                                    Text("Сообщение удалено", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                } else {
                                                    if (msg.replyToText.isNotBlank()) {
                                                        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                                                            Column(Modifier.padding(6.dp)) {
                                                                Text("Ответ", style = MaterialTheme.typography.labelSmall, color = AppColors.Accent)
                                                                Text(msg.replyToText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                                            }
                                                        }
                                                    }
                                                    if (msg.imageBase64.isNotBlank()) {
                                                        val bitmap = remember(msg.imageBase64) { MediaUtils.base64ToBitmap(msg.imageBase64) }
                                                        if (bitmap != null) {
                                                            Image(
                                                                bitmap = bitmap.asImageBitmap(), contentDescription = "Фото",
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).clip(RoundedCornerShape(12.dp)).clickable { fullImage = msg.imageBase64 }
                                                            )
                                                            Spacer(Modifier.height(4.dp))
                                                        }
                                                    }
                                                    if (msg.audioBase64.isNotBlank()) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            IconButton(onClick = {
                                                                if (playingMsgId == msg.id) { player?.stop(); player?.release(); player = null; playingMsgId = null }
                                                                else {
                                                                    player?.stop(); player?.release()
                                                                    playingMsgId = msg.id
                                                                    player = MediaUtils.playBase64Audio(context, msg.audioBase64) { playingMsgId = null; player = null }
                                                                }
                                                            }) {
                                                                Icon(if (playingMsgId == msg.id) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp, null, tint = AppColors.Accent)
                                                            }
                                                            Text("Голосовое ${msg.audioDurationMs / 1000} сек", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                                        }
                                                    }
                                                    if (msg.videoUrl.isNotBlank() || msg.videoBase64.isNotBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(150.dp)
                                                                .clip(CircleShape)
                                                                .clickable { fullImage = if (msg.videoUrl.isNotBlank()) msg.videoUrl else msg.videoBase64 }
                                                        ) {
                                                            if (msg.videoUrl.isNotBlank()) {
                                                                AsyncImage(
                                                                    model = msg.videoUrl,
                                                                    contentDescription = "Кружок",
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            } else {
                                                                val videoFile = remember(msg.videoBase64) { MediaUtils.base64ToFile(context, msg.videoBase64, "circle_${msg.id}.mp4") }
                                                                val frame = remember(msg.videoBase64) { videoFile?.let { MediaUtils.extractFirstFrame(context, it) } }
                                                                if (frame != null) {
                                                                    Image(
                                                                        bitmap = frame.asImageBitmap(),
                                                                        contentDescription = "Кружок",
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier.fillMaxSize()
                                                                    )
                                                                }
                                                            }
                                                            Icon(
                                                                Icons.Default.PlayArrow,
                                                                contentDescription = "Воспроизвести",
                                                                tint = Color.White,
                                                                modifier = Modifier
                                                                    .size(44.dp)
                                                                    .align(Alignment.Center)
                                                                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                                                    .padding(8.dp)
                                                            )
                                                        }
                                                        Spacer(Modifier.height(4.dp))
                                                    }
                                                    if (msg.location != null) {
                                                        Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp)) {
                                                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(Icons.Default.LocationOn, null, tint = AppColors.Accent)
                                                                Spacer(Modifier.width(6.dp))
                                                                Column {
                                                                    Text("Геолокация", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                                                    Text("${"%.4f".format(msg.location.lat)}, ${"%.4f".format(msg.location.lng)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                                }
                                                            }
                                                        }
                                                        Spacer(Modifier.height(4.dp))
                                                    }
                                                    if (msg.text.isNotBlank()) {
                                                        Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                                    }
                                                }
                                                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                                                    if (msg.edited && !msg.deleted) Text("изм. ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(formatTime(msg.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    if (isMine && !msg.deleted) {
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (msg.read) "✓✓" else "✓", style = MaterialTheme.typography.labelSmall, color = if (msg.read) AppColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }

                                        if (msg.reactions.isNotEmpty()) {
                                            Spacer(Modifier.height(2.dp))
                                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                msg.reactions.forEach { (emoji, uids) ->
                                                    if (uids.isNotEmpty()) {
                                                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.clickable { onToggleReaction(msg.id, emoji) }) {
                                                            Text("${emoji} ${uids.size}", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FloatingActionButton(
                            onClick = { scope.launch { listState.animateScrollToItem(messages.lastIndex.coerceAtLeast(0)) } },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = AppColors.Accent,
                            shape = RoundedCornerShape(16.dp)
                        ) { Icon(Icons.Default.KeyboardArrowDown, null) }
                    }
                }
            }
        }
    }

    if (showAttach) {
        AlertDialog(
            onDismissRequest = { showAttach = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Отправить", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    TextButton(onClick = { showAttach = false; photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Image, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Фото из галереи", color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton(onClick = { showAttach = false; showVideoCircle = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.FiberManualRecord, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Кружок (видео)", color = MaterialTheme.colorScheme.onSurface)
                    }
                    TextButton(onClick = { showAttach = false; onSendLocation(LocationData(lat = 55.7558, lng = 37.6173, label = "Москва")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.LocationOn, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Геолокация", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showVideoCircle) {
        VideoCircleScreen(
            onRecorded = { file, dur ->
                onSendVideoCircle(file, dur)
                showVideoCircle = false
            },
            onCancel = { showVideoCircle = false }
        )
    }

    if (menuFor != null) {
        val msg = menuFor!!
        val isMine = msg.senderId == myUid
        AlertDialog(
            onDismissRequest = { menuFor = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Сообщение", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    if (!msg.deleted) {
                        Text("Реакции", color = AppColors.TextSecondaryDark)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("👍", "❤️", "😂", "🔥", "😮", "😢").forEach { emoji ->
                                Text(emoji, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.clickable { onToggleReaction(msg.id, emoji); menuFor = null })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { replyTo = msg; editing = null; input = ""; menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Edit, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Ответить", color = MaterialTheme.colorScheme.onSurface)
                        }
                        TextButton(onClick = { forwardFor = msg; menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Share, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Переслать", color = MaterialTheme.colorScheme.onSurface)
                        }
                        TextButton(onClick = { onPin(msg); menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.PushPin, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Закрепить", color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (msg.text.isNotBlank()) {
                            TextButton(onClick = { clipboard.setText(AnnotatedString(msg.text)); menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.ContentCopy, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Копировать текст", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        TextButton(
                            onClick = {
                                val uid = FirebaseAuth.getInstance().currentUser?.uid
                                if (uid != null) {
                                    FirebaseFirestore.getInstance()
                                        .collection("users").document(uid)
                                        .collection("favorites")
                                        .add(
                                            mapOf(
                                                "text" to msg.text.ifBlank { "📷 Фото" },
                                                "senderName" to msg.senderName.ifBlank { msg.senderId },
                                                "timestamp" to System.currentTimeMillis()
                                            )
                                        )
                                }
                                menuFor = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Star, null, tint = AppColors.Accent)
                            Spacer(Modifier.width(8.dp))
                            Text("В избранное", color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (isMine) {
                            TextButton(onClick = { editing = msg; input = msg.text; replyTo = null; menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Edit, null, tint = AppColors.Accent); Spacer(Modifier.width(8.dp)); Text("Редактировать", color = MaterialTheme.colorScheme.onSurface)
                            }
                            TextButton(onClick = { onDelete(msg.id); menuFor = null }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Delete, null, tint = AppColors.Danger); Spacer(Modifier.width(8.dp)); Text("Удалить", color = AppColors.Danger)
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (forwardFor != null) {
        val msg = forwardFor!!
        AlertDialog(
            onDismissRequest = { forwardFor = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Переслать в...", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(allChats, key = { it.chatId }) { target ->
                        if (target.chatId != chat.chatId) {
                            Row(Modifier.fillMaxWidth().clickable { onForward(msg, target); forwardFor = null }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(target.displayName, target.avatarId, target.avatarBase64, 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(target.displayName, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { forwardFor = null }) { Text("Отмена") } }
        )
    }

    if (fullImage != null) {
        Dialog(onDismissRequest = { fullImage = null }) {
            Box(Modifier.fillMaxWidth().background(Color.Black).clickable { fullImage = null }) {
                if (fullImage!!.startsWith("http")) {
                    AsyncImage(
                        model = fullImage,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val bitmap = remember(fullImage) { MediaUtils.base64ToBitmap(fullImage!!) }
                    if (bitmap != null) Image(bitmap.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private fun Modifier.mouseScroll(state: LazyListState, scope: CoroutineScope): Modifier =
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Scroll) {
                    val delta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (delta != 0f) {
                        scope.launch {
                            val step = if (delta > 0) 2 else -2
                            val target = (state.firstVisibleItemIndex + step).coerceAtLeast(0)
                            state.scrollToItem(target)
                        }
                    }
                }
            }
        }
    }

private fun startRecording(context: android.content.Context, onStarted: (android.media.MediaRecorder, File) -> Unit) {
    try {
        val file = File(context.cacheDir, "voice_rec_${System.currentTimeMillis()}.m4a")
        val recorder = MediaUtils.createRecorder(context, file)
        recorder.start()
        onStarted(recorder, file)
    } catch (_: Exception) {}
}

private fun isOnline(lastSeen: Long): Boolean = lastSeen > 0 && System.currentTimeMillis() - lastSeen < 60_000L

private fun lastSeenText(lastSeen: Long): String {
    if (lastSeen == 0L) return "не в сети"
    val diff = System.currentTimeMillis() - lastSeen
    return when {
        diff < 60_000L -> "в сети"
        diff < 3_600_000L -> "был(а) ${diff / 60_000} мин назад"
        diff < 86_400_000L -> "был(а) ${diff / 3_600_000} ч назад"
        else -> "был(а) давно"
    }
}

private fun formatTime(ts: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

private fun formatDate(ts: Long): String {
    val date = Date(ts)
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR) -> "Сегодня"
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR) == 1 -> "Вчера"
        else -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
    }
}