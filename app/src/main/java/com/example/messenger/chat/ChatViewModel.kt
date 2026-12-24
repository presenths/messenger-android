package com.example.messenger.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.Contact
import com.example.messenger.data.FirestoreRepository
import com.example.messenger.data.LocationData
import com.example.messenger.data.Message
import com.example.messenger.data.Story
import com.example.messenger.data.User
import com.example.messenger.ui.MediaUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File

class ChatViewModel(
    private val repo: FirestoreRepository = FirestoreRepository()
) : ViewModel() {

    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatPreview>>(emptyList())
    val chats: StateFlow<List<ChatPreview>> = _chats.asStateFlow()

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _stories = MutableStateFlow<List<Story>>(emptyList())
    val stories: StateFlow<List<Story>> = _stories.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _totalMessages = MutableStateFlow(0)
    val totalMessages: StateFlow<Int> = _totalMessages.asStateFlow()

    private val _totalStories = MutableStateFlow(0)
    val totalStories: StateFlow<Int> = _totalStories.asStateFlow()

    private var chatsRaw: List<ChatPreview> = emptyList()
    private var currentChat: ChatPreview? = null
    private var messagesJob: Job? = null
    private var myName: String = ""
    private var energySaving: Boolean = false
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
                refreshCounts()
            }
        }
        // Истории: показываем только свои и контактов
        viewModelScope.launch {
            combine(
                repo.getStoriesFlow(),
                repo.getContactsFlow(myUid)
            ) { stories, contacts ->
                val allowed = contacts.map { it.uid }.toSet() + myUid
                stories.filter { it.authorUid in allowed }
            }.collect { filtered ->
                _stories.value = filtered
                _totalStories.value = filtered.size
            }
        }
        viewModelScope.launch {
            repo.getContactsFlow(myUid).collect { list ->
                _contacts.value = list.filter { it.uid != myUid }
            }
        }
    }

    fun setEnergySaving(enabled: Boolean) {
        energySaving = enabled
    }

    private fun refreshCounts() {
        val ids = chatsRaw.map { it.chatId }
        repo.countAllMessages(ids) { count -> _totalMessages.value = count }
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
        if (!chat.isGroup && chat.otherUid.isBlank()) return
        if (!chat.isGroup && chat.otherUid == myUid) return
        val chatId = if (chat.isGroup) chat.chatId else repo.chatIdFor(myUid, chat.otherUid)
        if (chatId.isBlank()) return
        val participants = if (chat.isGroup) chat.participants else listOf(myUid, chat.otherUid).distinct()
        currentChat = chat.copy(chatId = chatId, participants = participants)

        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repo.getMessagesFlow(chatId).collect { list ->
                _messages.value = list.filter { it.timestamp >= chat.clearedAt }
            }
        }
        repo.markAsRead(chatId, myUid)
        repo.markMessagesAsRead(chatId, myUid)
    }

    fun ensureChatAndOpen(user: User, onOpened: (ChatPreview) -> Unit) {
        if (user.uid == myUid) return
        repo.ensurePrivateChat(myUid, user.uid) { chatId ->
            if (chatId.isBlank()) return@ensurePrivateChat
            val preview = ChatPreview(
                chatId = chatId,
                otherUid = user.uid,
                otherName = user.name,
                otherEmail = user.email,
                otherAvatarBase64 = user.avatarBase64,
                participants = listOf(myUid, user.uid)
            )
            openChat(preview)
            onOpened(preview)
        }
    }

    fun callUser(user: User) {
        if (user.uid == myUid) return
        repo.addCallRecordForBoth(
            myUid = myUid,
            otherUid = user.uid,
            otherName = myName.ifBlank { "Пользователь" },
            type = "voice",
            status = "completed"
        )
    }

    fun closeChat() {
        messagesJob?.cancel()
        messagesJob = null
        currentChat = null
        _messages.value = emptyList()
    }

    fun createGroup(name: String, memberUids: List<String>, onCreated: (ChatPreview) -> Unit) {
        val cleanMembers = memberUids.filter { it != myUid && it.isNotBlank() }.distinct()
        if (cleanMembers.isEmpty()) return
        repo.createGroup(name, cleanMembers) { chatId ->
            if (chatId.isBlank()) return@createGroup
            val participants = (cleanMembers + myUid).distinct()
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
        val clean = newUids.filter { it != myUid }.distinct()
        repo.addMembersToGroup(chat.chatId, clean)
    }

    fun leaveCurrentGroup(onLeft: () -> Unit) {
        val chat = currentChat ?: return
        if (!chat.isGroup) return
        repo.leaveGroup(chat.chatId, myUid)
        onLeft()
    }

    fun togglePinChat(chat: ChatPreview) = repo.setChatPinnedForMe(chat.chatId, myUid, !chat.isPinnedByMe)
    fun toggleMuteChat(chat: ChatPreview) = repo.setChatMutedForMe(chat.chatId, myUid, !chat.isMutedByMe)
    fun toggleArchiveChat(chat: ChatPreview) = repo.setChatArchivedForMe(chat.chatId, myUid, !chat.isArchivedByMe)
    fun clearChat(chat: ChatPreview) = repo.clearChatForMe(chat.chatId, myUid)
    fun hideChat(chat: ChatPreview) = repo.hideChatForMe(chat.chatId, myUid)

    fun send(text: String, replyTo: Message? = null) {
        val chat = currentChat ?: return
        if (text.isBlank()) return
        if (!chat.isGroup && chat.otherUid == myUid) return
        repo.sendMessage(
            chatId = chat.chatId, text = text.trim(), senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: ""
        ) { }
        repo.setTyping(chat.chatId, myUid, false)
    }

    fun sendImage(context: Context, uri: Uri, replyTo: Message? = null) {
        val chat = currentChat ?: return
        if (!chat.isGroup && chat.otherUid == myUid) return
        val base64 = MediaUtils.uriToBase64Image(context, uri) ?: return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: "",
            imageBase64 = base64
        ) { }
    }

    fun sendVoice(base64Audio: String, durationMs: Long, replyTo: Message? = null) {
        val chat = currentChat ?: return
        if (!chat.isGroup && chat.otherUid == myUid) return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            replyToId = replyTo?.id ?: "", replyToText = replyTo?.text ?: "", replyToSender = replyTo?.senderId ?: "",
            audioBase64 = base64Audio, audioDurationMs = durationMs
        ) { }
        repo.setRecording(chat.chatId, myUid, false)
    }

    fun sendVideoCircle(videoFile: File, durationMs: Long) {
        val chat = currentChat ?: return
        if (!chat.isGroup && chat.otherUid == myUid) return
        repo.uploadVideoCircle(chat.chatId, videoFile) { url ->
            if (url == null) return@uploadVideoCircle
            repo.sendMessage(
                chatId = chat.chatId,
                text = "",
                senderName = myName,
                participants = chat.participants,
                videoUrl = url,
                videoDurationMs = durationMs,
                isCircle = true
            ) { }
        }
    }

    fun sendLocation(location: LocationData) {
        val chat = currentChat ?: return
        if (!chat.isGroup && chat.otherUid == myUid) return
        repo.sendMessage(
            chatId = chat.chatId, text = "", senderName = myName, participants = chat.participants,
            location = location
        ) { }
    }

    fun forwardMessage(msg: Message, target: ChatPreview) {
        if (!target.isGroup && target.otherUid == myUid) return
        val targetChatId = if (target.isGroup) target.chatId else repo.chatIdFor(myUid, target.otherUid)
        val participants = if (target.isGroup) target.participants else listOf(myUid, target.otherUid).distinct()
        repo.sendMessage(
            chatId = targetChatId, text = msg.text, senderName = myName, participants = participants,
            imageBase64 = msg.imageBase64, audioBase64 = msg.audioBase64, audioDurationMs = msg.audioDurationMs,
            videoUrl = msg.videoUrl, videoDurationMs = msg.videoDurationMs, isCircle = msg.isCircle,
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
            msg.videoUrl.isNotBlank() || msg.videoBase64.isNotBlank() -> "⭕ Видеосообщение"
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
        if (energySaving) return
        repo.setTyping(chat.chatId, myUid, typing)
    }

    fun setRecording(recording: Boolean) {
        val chat = currentChat ?: return
        if (energySaving) return
        repo.setRecording(chat.chatId, myUid, recording)
    }

    fun updateProfile(name: String, bio: String, avatarUrl: String, onDone: (Boolean) -> Unit) {
        repo.updateProfile(myUid, name.trim(), bio.trim(), avatarUrl) { ok ->
            if (ok && name.isNotBlank()) myName = name.trim()
            onDone(ok)
        }
    }

    fun uploadAvatar(bytes: ByteArray, onDone: (String?) -> Unit) {
        repo.uploadAvatar(myUid, bytes) { url -> onDone(url) }
    }

    fun addStory(context: Context, uri: Uri, caption: String, onDone: (Boolean) -> Unit) {
        val base64 = MediaUtils.uriToBase64Image(context, uri, maxSize = 720, quality = 45)
        if (base64 == null) { onDone(false); return }
        val myUser = _users.value.firstOrNull { it.uid == myUid }
        repo.addStory(
            authorName = myUser?.name ?: myName,
            authorAvatarBase64 = myUser?.avatarBase64 ?: "",
            imageBase64 = base64,
            caption = caption
        ) { ok -> onDone(ok) }
    }

    fun deleteStory(storyId: String) {
        repo.deleteStory(storyId)
    }

    fun addContact(user: User) {
        if (user.uid == myUid) return
        repo.addContact(myUid, user.uid, user.name, user.email, user.avatarBase64) { }
    }

    fun removeContact(contactUid: String) {
        repo.removeContact(myUid, contactUid)
    }

    fun updatePresence() {
        if (energySaving) return
        repo.updateLastSeen(myUid)
    }
}