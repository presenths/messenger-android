package com.example.messenger.data

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val bio: String = "",
    val avatarBase64: String = "",
    val lastSeen: Long = 0L
)

data class LocationData(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val label: String = ""
)

data class Message(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String = "",
    val audioBase64: String = "",
    val audioDurationMs: Long = 0L,
    val location: LocationData? = null,
    val timestamp: Long = 0L,
    val read: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val replyToId: String = "",
    val replyToText: String = "",
    val replyToSender: String = "",
    val reactions: Map<String, List<String>> = emptyMap(),
    val forwardedFrom: String = ""
)

data class ChatPreview(
    val chatId: String = "",
    val isGroup: Boolean = false,
    val groupName: String = "",
    val groupAvatarBase64: String = "",
    val participants: List<String> = emptyList(),
    val admins: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastTimestamp: Long = 0L,
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    val unread: Int = 0,
    val otherUid: String = "",
    val otherName: String = "",
    val otherEmail: String = "",
    val otherBio: String = "",
    val otherAvatarBase64: String = "",
    val otherLastSeen: Long = 0L,
    val otherTyping: Boolean = false,
    val otherRecording: Boolean = false,
    val pinnedMessageId: String = "",
    val pinnedText: String = "",
    val isPinnedByMe: Boolean = false,
    val isMutedByMe: Boolean = false,
    val clearedAt: Long = 0L
) {
    val displayName: String get() = if (isGroup) groupName.ifBlank { "Группа" } else otherName.ifBlank { otherEmail }
    val avatarId: String get() = if (isGroup) chatId else otherUid
    val avatarBase64: String get() = if (isGroup) groupAvatarBase64 else otherAvatarBase64
}