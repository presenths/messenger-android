package com.example.messenger.chat

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.Message
import com.example.messenger.data.User
import com.example.messenger.ui.ChatBackground
import com.example.messenger.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseAuth

@Composable
fun ChatRoot(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val vm: ChatViewModel = viewModel()
    val chats by vm.chats.collectAsState()
    val users by vm.users.collectAsState()
    val messages by vm.messages.collectAsState()
    val context = LocalContext.current

    var selectedChat by remember { mutableStateOf<ChatPreview?>(null) }
    var showNewChat by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showGroupInfo by remember { mutableStateOf(false) }

    val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val myUser = users.firstOrNull { it.uid == myUid }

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
            showProfile -> ProfileScreen(
                user = myUser,
                themeMode = themeMode,
                onThemeChange = onThemeChange,
                onSave = { name, bio, avatar, cb -> vm.updateProfile(name, bio, avatar, cb) },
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
            else -> ChatsListScreen(
                chats = chats,
                myName = myUser?.name ?: "",
                myAvatarBase64 = myUser?.avatarBase64 ?: "",
                myUid = myUid,
                onChatClick = { chat -> vm.openChat(chat); selectedChat = chat },
                onNewChat = { showNewChat = true },
                onProfile = { showProfile = true },
                onTogglePin = { vm.togglePinChat(it) },
                onToggleMute = { vm.toggleMuteChat(it) },
                onClearChat = { vm.clearChat(it) },
                onHideChat = { vm.hideChat(it) }
            )
        }
    }
}