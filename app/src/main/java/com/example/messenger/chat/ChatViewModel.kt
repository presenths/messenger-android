package com.example.messenger.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.FirestoreRepository
import com.example.messenger.data.LocationData
import com.example.messenger.data.Message
import com.example.messenger.data.User
import com.example.messenger.ui.MediaUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repo: FirestoreRepository = FirestoreRepository()
) : ViewModel() {

    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatPreview>>(emptyList())
    val chats: StateFlow<List<ChatPreview>> = _chats.asStateFlow()

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private var chatsRaw: List<ChatPreview> = emptyList()
    private var currentChat: ChatPreview? = null
    private var myName: String = ""
    val myUid: String = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    init {
        repo.updateLastSeen(myUid)
        viewModelScope.launch {
            repo.getUsersFlow().collect { list ->
                _users.value = list
                myName = list.firstOrNull { it.uid == myUid }?.name ?: ""
                enrichChats()
            }
        }
        viewModelScope.launch {
            repo.getChatsFlow().collect { list ->
                chatsRaw = list
                enrichChats()
            }
        }
    }

    private fun enrichChats() {
        val usersMap = _users.value.associateBy { it.uid }
        val enriched = chatsRaw.map { chat ->
            if (chat.isGroup) chat
            else {
                val user = usersMap[chat.otherUid]
                chat.copy(
                    otherName = user?.name ?: chat.otherName,
                    otherEmail = user?.email ?: "",
                    otherBio = user?.bio ?: "",
                    otherAvatarBase64 = user?.avatarBase64 ?: "",
                    otherLastSeen = user?.lastSeen ?: 0L
                )
            }
        }
        _chats.value = enriched.sortedWith(
            compareByDescending<ChatPreview> { it.isPinnedByMe }.thenByDescending { it.lastTimestamp }
        )
    }

    fun openChat(chat: ChatPreview) {
        val chatId = if (chat.isGroup) chat.chatId else repo.chatIdFor(myUid, chat.otherUid)
        val participants = if (chat.isGroup) chat.participants else listOf(myUid, chat.otherUid)
        currentChat = chat.copy(chatId = chatId, participants = participants)

        viewModelScope.launch {
            repo.getMessagesFlow(chatId).collect { list ->
                _messages.value = list.filter { it.timestamp >= chat.clearedAt }
            }
        }
        repo.markAsRead(chatId, myUid)
        repo.markMessagesAsRead(chatId, myUid)
    }

    fun closeChat() {
        currentChat = null
        _messages.value = emptyList()
    }

    fun createGroup(name: String, memberUids: List<String>, onCreated: (ChatPreview) -> Unit) {
        repo.createGroup(name, memberUids) { chatId ->
            if (chatId.isBlank()) return@createGroup
            val participants = (memberUids + myUid).distinct()
            val preview = ChatPreview(
                chatId = chatId, isGroup = true, groupName = name,
                otherName = name, participants = participants, admins = listOf(myUid)
            )
            openChat(preview)
            onCreated(preview)
        }
    }

    fun addMembersToCurrentGroup(newUids: List<String>) {
        val chat = currentChat ?: return
        if (!chat.isGroup) return
        repo.addMembersToGroup(chat.chatId, newUids)
    }

    fun leaveCurrentGroup(onLeft: () -> Unit) {
        val chat = currentChat ?: return
        if (!chat.isGroup) return
        repo.leaveGroup(chat.chatId, myUid)
        onLeft()
    }

    fun togglePinChat(chat: ChatPreview) = repo.setChatPinnedForMe(chat.chatId, myUid, !chat.isPinnedByMe)
    fun toggleMuteChat(chat: ChatPreview) = repo.setChatMutedForMe(chat.chatId, myUid, !chat.isMutedByMe)
    fun clearChat(chat: ChatPreview) = repo.clearChatForMe(chat.chatId, myUid)
    fun hideChat(chat: ChatPreview) = repo.hideChatForMe(chat.chatId, myUid)

    fun send(text: String, replyTo: Message? = null) {
        val chat = currentChat ?: return
        if (text.isBlank()) return
        repo.sendMessage(
            chatId = chat.chatId, text = text.trim(), senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: ""
        ) { }
        repo.setTyping(chat.chatId, myUid, false)
    }

    fun sendImage(context: Context, uri: Uri, replyTo: Message? = null) {
        val chat = currentChat ?: return
        val base64 = MediaUtils.uriToBase64Image(context, uri) ?: return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: "",
            imageBase64 = base64
        ) { }
    }

    fun sendVoice(base64Audio: String, durationMs: Long, replyTo: Message? = null) {
        val chat = currentChat ?: return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: "",
            audioBase64 = base64Audio, audioDurationMs = durationMs
        ) { }
        repo.setRecording(chat.chatId, myUid, false)
    }

    fun sendLocation(location: LocationData) {
        val chat = currentChat ?: return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            location = location
        ) { }
    }

    fun forwardMessage(msg: Message, target: ChatPreview) {
        val targetChatId = if (target.isGroup) target.chatId else repo.chatIdFor(myUid, target.otherUid)
        val participants = if (target.isGroup) target.participants else listOf(myUid, target.otherUid)
        repo.sendMessage(
            chatId = targetChatId, text = msg.text, senderName = myName, participants = participants,
            imageBase64 = msg.imageBase64, audioBase64 = msg.audioBase64, audioDurationMs = msg.audioDurationMs,
            location = msg.location, forwardedFrom = msg.senderName.ifBlank { "Пользователь" }
        ) { }
    }

    fun toggleReaction(msgId: String, emoji: String) {
        val chat = currentChat ?: return
        repo.toggleReaction(chat.chatId, msgId, emoji)
    }

    fun pinMessage(msg: Message) {
        val chat = currentChat ?: return
        val text = when {
            msg.text.isNotBlank() -> msg.text
            msg.imageBase64.isNotBlank() -> "📷 Фото"
            msg.audioBase64.isNotBlank() -> "🎤 Голосовое"
            msg.location != null -> "📍 Геолокация"
            else -> "Сообщение"
        }
        repo.pinMessage(chat.chatId, msg.id, text)
        currentChat = chat.copy(pinnedMessageId = msg.id, pinnedText = text)
    }

    fun unpinMessage() {
        val chat = currentChat ?: return
        repo.unpinMessage(chat.chatId)
        currentChat = chat.copy(pinnedMessageId = "", pinnedText = "")
    }

    fun editMessage(msgId: String, newText: String) {
        val chat = currentChat ?: return
        if (newText.isBlank()) return
        repo.editMessage(chat.chatId, msgId, newText) { }
    }

    fun deleteMessage(msgId: String) {
        val chat = currentChat ?: return
        repo.deleteMessage(chat.chatId, msgId) { }
    }

    fun setTyping(typing: Boolean) {
        val chat = currentChat ?: return
        repo.setTyping(chat.chatId, myUid, typing)
    }

    fun setRecording(recording: Boolean) {
        val chat = currentChat ?: return
        repo.setRecording(chat.chatId, myUid, recording)
    }

    fun updateProfile(name: String, bio: String, avatarBase64: String, onDone: (Boolean) -> Unit) {
        repo.updateProfile(myUid, name.trim(), bio.trim(), avatarBase64) { ok ->
            if (ok && name.isNotBlank()) myName = name.trim()
            onDone(ok)
        }
    }

    fun updatePresence() = repo.updateLastSeen(myUid)
}