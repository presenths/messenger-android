package com.example.messenger.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.messenger.data.ChatPreview
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.ChatBackground
import com.example.messenger.ui.Strings
import com.example.messenger.ui.theme.AppColors
import com.example.messenger.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseAuth

@Composable
fun ChatRoot(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    accent: Color,
    onAccentChange: (Color) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    energySaving: Boolean,
    onEnergySavingChange: (Boolean) -> Unit,
    onResetSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val vm: ChatViewModel = viewModel(key = "chat_$myUid")

    val chats by vm.chats.collectAsState()
    val users by vm.users.collectAsState()
    val messages by vm.messages.collectAsState()
    val stories by vm.stories.collectAsState()
    val contacts by vm.contacts.collectAsState()
    val totalMessages by vm.totalMessages.collectAsState()
    val totalStories by vm.totalStories.collectAsState()
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf(0) }
    var showArchive by remember { mutableStateOf(false) }
    var selectedChat by remember { mutableStateOf<ChatPreview?>(null) }
    var showNewChat by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showGroupInfo by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val myUser = users.firstOrNull { it.uid == myUid }

    LaunchedEffect(energySaving) {
        vm.setEnergySaving(energySaving)
    }

    DisposableEffect(Unit) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { vm.updatePresence() }
            override fun onStart(owner: LifecycleOwner) { vm.updatePresence() }
        }
        ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
        onDispose { ProcessLifecycleOwner.get().lifecycle.removeObserver(observer) }
    }

    ChatBackground {
        when {
            showSettings -> SettingsScreen(
                notificationsEnabled = notificationsEnabled,
                onNotificationsChange = onNotificationsChange,
                vibrationEnabled = vibrationEnabled,
                onVibrationChange = onVibrationChange,
                soundEnabled = soundEnabled,
                onSoundChange = onSoundChange,
                onClearCache = { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } },
                onResetSettings = onResetSettings,
                onBack = { showSettings = false }
            )
            showProfile -> ProfileScreen(
                user = myUser,
                onSave = { name, bio, avatar, cb -> vm.updateProfile(name, bio, avatar, cb) },
                onUploadAvatar = { bytes, cb -> vm.uploadAvatar(bytes, cb) },
                onOpenSettings = { showSettings = true },
                onBack = { showProfile = false },
                onSignOut = onSignOut
            )
            selectedChat != null -> {
                val chat = selectedChat!!
                val liveChat = chats.firstOrNull { it.chatId == chat.chatId && chat.chatId.isNotBlank() } ?: chat
                if (showGroupInfo && liveChat.isGroup) {
                    GroupInfoScreen(
                        chat = liveChat,
                        users = users,
                        onAddMembers = { uids -> vm.addMembersToCurrentGroup(uids) },
                        onLeave = { vm.leaveCurrentGroup { showGroupInfo = false; selectedChat = null; vm.closeChat() } },
                        onBack = { showGroupInfo = false }
                    )
                } else {
                    ChatScreen(
                        chat = liveChat,
                        messages = messages,
                        allChats = chats,
                        myUid = myUid,
                        onSend = { text, reply -> vm.send(text, reply) },
                        onSendImage = { uri, reply -> vm.sendImage(context, uri, reply) },
                        onSendVoice = { b64, dur, reply -> vm.sendVoice(b64, dur, reply) },
                        onSendLocation = { loc -> vm.sendLocation(loc) },
                        onToggleReaction = { id, emoji -> vm.toggleReaction(id, emoji) },
                        onSendVideoCircle = { file, dur -> vm.sendVideoCircle(file, dur) },
                        onForward = { msg, target -> vm.forwardMessage(msg, target) },
                        onPin = { msg -> vm.pinMessage(msg) },
                        onUnpin = { vm.unpinMessage() },
                        onEdit = { id, text -> vm.editMessage(id, text) },
                        onDelete = { id -> vm.deleteMessage(id) },
                        onTyping = { vm.setTyping(it) },
                        onRecording = { vm.setRecording(it) },
                        onOpenGroupInfo = { showGroupInfo = true },
                        onBack = { selectedChat = null; showGroupInfo = false; vm.closeChat() }
                    )
                }
            }
            showNewChat -> NewChatScreen(
                users = users.filter { it.uid != myUid },
                contacts = contacts,
                onUserClick = { user ->
                    val preview = ChatPreview(
                        otherUid = user.uid, otherName = user.name,
                        otherEmail = user.email, otherAvatarBase64 = user.avatarBase64
                    )
                    vm.openChat(preview)
                    showNewChat = false
                    selectedChat = preview
                },
                onCreateGroup = { name, uids ->
                    vm.createGroup(name, uids) { preview -> showNewChat = false; selectedChat = preview }
                },
                onBack = { showNewChat = false }
            )
            else -> {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0; showArchive = false },
                                icon = { Icon(Icons.Default.Chat, "Чаты") },
                                label = { Text(Strings.get("chats")) },
                                colors = navColors()
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.Contacts, "Контакты") },
                                label = { Text(Strings.get("contacts")) },
                                colors = navColors()
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.Call, "Звонки") },
                                label = { Text(Strings.get("calls")) },
                                colors = navColors()
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = {
                                    Avatar(
                                        name = myUser?.name ?: "?",
                                        id = myUid,
                                        avatarBase64 = myUser?.avatarBase64 ?: "",
                                        size = 24.dp
                                    )
                                },
                                label = { Text(Strings.get("profile")) },
                                colors = navColors()
                            )
                        }
                    }
                ) { padding ->
                    Box(Modifier.padding(padding).fillMaxSize()) {
                        when (selectedTab) {
                            0 -> {
                                if (showArchive) {
                                    ArchiveScreen(
                                        chats = chats.filter { it.isArchivedByMe },
                                        onChatClick = { chat -> vm.openChat(chat); selectedChat = chat },
                                        onUnarchive = { vm.toggleArchiveChat(it) },
                                        onBack = { showArchive = false }
                                    )
                                } else {
                                    ChatsListScreen(
                                        chats = chats,
                                        stories = stories,
                                        myName = myUser?.name ?: "",
                                        myAvatarBase64 = myUser?.avatarBase64 ?: "",
                                        myUid = myUid,
                                        onChatClick = { chat -> vm.openChat(chat); selectedChat = chat },
                                        onNewChat = { showNewChat = true },
                                        onProfile = { showProfile = true },
                                        onTogglePin = { vm.togglePinChat(it) },
                                        onToggleMute = { vm.toggleMuteChat(it) },
                                        onClearChat = { vm.clearChat(it) },
                                        onHideChat = { vm.hideChat(it) },
                                        onToggleArchive = { vm.toggleArchiveChat(it) },
                                        onAddStory = { uri, caption, cb -> vm.addStory(context, uri, caption, cb) },
                                        onDeleteStory = { id -> vm.deleteStory(id) },
                                        onOpenArchive = { showArchive = true },
                                        archivedCount = chats.count { it.isArchivedByMe }
                                    )
                                }
                            }
                            1 -> ContactsScreen(
                                users = users.filter { it.uid != myUid },
                                contacts = contacts,
                                myUid = myUid,
                                onOpenChat = { user ->
                                    if (user.uid != myUid) {
                                        vm.ensureChatAndOpen(user) { preview ->
                                            selectedChat = preview
                                        }
                                    }
                                },
                                onCall = { user ->
                                    if (user.uid != myUid) vm.callUser(user)
                                },
                                onAddContact = { user -> vm.addContact(user) },
                                onRemoveContact = { uid -> vm.removeContact(uid) }
                            )
                            2 -> CallsScreen()
                            3 -> ProfileTabScreen(
                                user = myUser,
                                chats = chats,
                                messagesCount = totalMessages,
                                storiesCount = totalStories,
                                themeMode = themeMode,
                                onThemeChange = onThemeChange,
                                accent = accent,
                                onAccentChange = onAccentChange,
                                fontSize = fontSize,
                                onFontSizeChange = onFontSizeChange,
                                notificationsEnabled = notificationsEnabled,
                                onNotificationsChange = onNotificationsChange,
                                vibrationEnabled = vibrationEnabled,
                                onVibrationChange = onVibrationChange,
                                soundEnabled = soundEnabled,
                                onSoundChange = onSoundChange,
                                language = language,
                                onLanguageChange = onLanguageChange,
                                energySaving = energySaving,
                                onEnergySavingChange = onEnergySavingChange,
                                onClearCache = { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } },
                                onResetSettings = onResetSettings,
                                onOpenSettings = { showSettings = true },
                                onSignOut = onSignOut,
                                onUploadAvatar = { bytes, cb -> vm.uploadAvatar(bytes, cb) },
                                onUpdateProfile = { name, bio, avatar, cb -> vm.updateProfile(name, bio, avatar, cb) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = AppColors.Accent,
    selectedTextColor = AppColors.Accent,
    indicatorColor = AppColors.Accent.copy(alpha = 0.15f),
    unselectedIconColor = AppColors.TextSecondaryDark,
    unselectedTextColor = AppColors.TextSecondaryDark
)