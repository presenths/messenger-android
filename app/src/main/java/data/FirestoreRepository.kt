package com.example.messenger.data

import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.IOException

class FirestoreRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private val httpClient = OkHttpClient()


    private val imgbbApiKey = "c2585374d85ab53ec480444ed0d5c863"

    private fun uploadToImgbb(bytes: ByteArray, fileName: String, onDone: (String?) -> Unit) {
        if (imgbbApiKey.isBlank()) {
            Log.e("ImgBB", "API key is not set")
            onDone(null)
            return
        }
        if (bytes.isEmpty()) {
            Log.e("ImgBB", "Empty image bytes")
            onDone(null)
            return
        }

        // ImgBB принимает Base64 в поле image, ключ — в URL
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", base64)
            .addFormDataPart("name", fileName)
            .build()

        val request = Request.Builder()
            .url("https://api.imgbb.com/1/upload?key=$imgbbApiKey")
            .post(requestBody)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("ImgBB", "Network error: ${e.message}")
                onDone(null)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val body = it.body?.string() ?: ""
                    Log.d("ImgBB", "Response code=${it.code}, body=$body")
                    if (!it.isSuccessful) {
                        onDone(null)
                        return
                    }
                    try {
                        val json = JSONObject(body)
                        val data = json.optJSONObject("data")
                        val url = data?.optString("url", "") ?: ""
                        onDone(url.ifBlank { null })
                    } catch (e: Exception) {
                        Log.e("ImgBB", "Parse error: ${e.message}")
                        onDone(null)
                    }
                }
            }
        })
    }

    fun uploadAvatar(uid: String, imageBytes: ByteArray, onDone: (String?) -> Unit) {
        uploadToImgbb(imageBytes, "avatar_$uid.jpg", onDone)
    }

    fun uploadVideoCircle(chatId: String, videoFile: File, onDone: (String?) -> Unit) {
        val bytes = try { videoFile.readBytes() } catch (_: Exception) { null }
        if (bytes == null) {
            onDone(null)
            return
        }
        uploadToImgbb(bytes, "circle_${chatId}_${System.currentTimeMillis()}.mp4", onDone)
    }

    fun saveUser(uid: String, name: String, email: String, onDone: (Boolean) -> Unit) {
        val data = mapOf(
            "uid" to uid,
            "name" to name,
            "email" to email,
            "bio" to "",
            "avatarBase64" to "",
            "lastSeen" to System.currentTimeMillis(),
            "createdAt" to System.currentTimeMillis()
        )
        firestore.collection("users").document(uid).set(data, SetOptions.merge())
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun updateProfile(uid: String, name: String, bio: String, avatarUrl: String, onDone: (Boolean) -> Unit) {
        val updates = mutableMapOf<String, Any>("name" to name, "bio" to bio)
        if (avatarUrl.isNotBlank()) updates["avatarBase64"] = avatarUrl
        firestore.collection("users").document(uid).update(updates)
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun updateLastSeen(uid: String) {
        if (uid.isBlank()) return
        firestore.collection("users").document(uid)
            .update("lastSeen", System.currentTimeMillis())
            .addOnFailureListener { }
    }

    fun getUsersFlow(): Flow<List<User>> = callbackFlow {
        val listener = firestore.collection("users")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val users = snapshot.documents.map { doc ->
                        User(
                            uid = doc.id,
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: "",
                            bio = doc.getString("bio") ?: "",
                            avatarBase64 = doc.getString("avatarBase64") ?: "",
                            lastSeen = doc.getLong("lastSeen") ?: 0L,
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }
                    trySend(users)
                }
            }
        awaitClose { listener.remove() }
    }

    fun createGroup(name: String, memberUids: List<String>, onDone: (String) -> Unit) {
        val myUid = auth.currentUser?.uid ?: return
        val cleanMembers = memberUids.filter { it.isNotBlank() && it != myUid }.distinct()
        if (cleanMembers.isEmpty()) { onDone(""); return }
        val participants = (cleanMembers + myUid).distinct()
        val now = System.currentTimeMillis()
        val doc = firestore.collection("chats").document()
        val unread = participants.associateWith { 0L }
        val data = mapOf(
            "type" to "group",
            "name" to name,
            "participants" to participants,
            "admins" to listOf(myUid),
            "lastMessage" to "Группа создана",
            "lastTimestamp" to now,
            "lastSenderId" to myUid,
            "unread" to unread
        )
        doc.set(data)
            .addOnSuccessListener { onDone(doc.id) }
            .addOnFailureListener { onDone("") }
    }

    fun addMembersToGroup(chatId: String, newUids: List<String>) {
        val myUid = auth.currentUser?.uid ?: return
        val clean = newUids.filter { it.isNotBlank() && it != myUid }.distinct()
        if (clean.isEmpty()) return
        val docRef = firestore.collection("chats").document(chatId)
        docRef.get().addOnSuccessListener { snap ->
            if (!snap.exists()) return@addOnSuccessListener
            val unread = (snap.get("unread") as? Map<*, *>) ?: emptyMap<String, Any>()
            val newUnread = mutableMapOf<String, Any>()
            unread.forEach { (k, v) -> if (k is String) newUnread[k] = v ?: 0L }
            clean.forEach { newUnread[it] = 0L }
            docRef.set(
                mapOf(
                    "participants" to FieldValue.arrayUnion(*clean.toTypedArray()),
                    "unread" to newUnread,
                    "hiddenFor" to FieldValue.arrayRemove(*clean.toTypedArray())
                ),
                SetOptions.merge()
            )
        }
    }

    fun leaveGroup(chatId: String, uid: String) {
        firestore.collection("chats").document(chatId)
            .update(
                "participants", FieldValue.arrayRemove(uid),
                "admins", FieldValue.arrayRemove(uid),
                "hiddenFor", FieldValue.arrayUnion(uid)
            )
            .addOnFailureListener { }
    }

    fun setChatPinnedForMe(chatId: String, uid: String, pinned: Boolean) {
        val value = if (pinned) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        firestore.collection("chats").document(chatId).update("pinnedBy", value).addOnFailureListener { }
    }

    fun setChatMutedForMe(chatId: String, uid: String, muted: Boolean) {
        val value = if (muted) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        firestore.collection("chats").document(chatId).update("mutedBy", value).addOnFailureListener { }
    }

    fun setChatArchivedForMe(chatId: String, uid: String, archived: Boolean) {
        val value = if (archived) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
        firestore.collection("chats").document(chatId).update("archivedBy", value).addOnFailureListener { }
    }

    fun clearChatForMe(chatId: String, uid: String, onDone: () -> Unit = {}) {
        firestore.collection("chats").document(chatId)
            .set(mapOf("clearedAt" to mapOf(uid to System.currentTimeMillis())), SetOptions.merge())
            .addOnSuccessListener { onDone() }
    }

    fun hideChatForMe(chatId: String, uid: String) {
        firestore.collection("chats").document(chatId)
            .update("hiddenFor", FieldValue.arrayUnion(uid))
            .addOnFailureListener { }
    }

    fun ensurePrivateChat(myUid: String, otherUid: String, onDone: (String) -> Unit) {
        if (myUid.isBlank() || otherUid.isBlank() || myUid == otherUid) {
            onDone("")
            return
        }
        val chatId = chatIdFor(myUid, otherUid)
        if (chatId.isBlank()) { onDone(""); return }
        val docRef = firestore.collection("chats").document(chatId)
        docRef.get().addOnSuccessListener { snap ->
            val participants = (snap.get("participants") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val updatedParticipants = (participants + listOf(myUid, otherUid)).distinct()
            val unread = (snap.get("unread") as? Map<*, *>) ?: emptyMap<String, Any>()
            val newUnread = mutableMapOf<String, Any>()
            unread.forEach { (k, v) -> if (k is String) newUnread[k] = v ?: 0L }
            newUnread.putIfAbsent(myUid, 0L)
            newUnread.putIfAbsent(otherUid, 0L)

            val data = mutableMapOf<String, Any>(
                "type" to (snap.getString("type") ?: "private"),
                "participants" to updatedParticipants,
                "unread" to newUnread,
                "hiddenFor" to FieldValue.arrayRemove(myUid, otherUid)
            )
            if (!snap.exists()) {
                data["lastMessage"] = ""
                data["lastTimestamp"] = System.currentTimeMillis()
                data["lastSenderId"] = ""
                data["admins"] = listOf(myUid)
            }
            docRef.set(data, SetOptions.merge())
                .addOnSuccessListener { onDone(chatId) }
                .addOnFailureListener { onDone(chatId) }
        }.addOnFailureListener { onDone(chatId) }
    }

    fun sendMessage(
        chatId: String,
        text: String,
        senderName: String,
        participants: List<String>,
        replyToId: String = "",
        replyToText: String = "",
        replyToSender: String = "",
        imageBase64: String = "",
        audioBase64: String = "",
        audioDurationMs: Long = 0L,
        videoUrl: String = "",
        videoDurationMs: Long = 0L,
        isCircle: Boolean = false,
        location: LocationData? = null,
        forwardedFrom: String = "",
        onDone: (Boolean) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        val distinctParticipants = participants.filter { it.isNotBlank() }.distinct()
        if (distinctParticipants.size < 2) {
            onDone(false)
            return
        }
        val now = System.currentTimeMillis()
        val msg = mutableMapOf<String, Any>(
            "senderId" to uid,
            "senderName" to senderName,
            "text" to text,
            "timestamp" to now,
            "read" to false,
            "edited" to false,
            "deleted" to false,
            "reactions" to emptyMap<String, Any>()
        )
        if (imageBase64.isNotBlank()) msg["imageBase64"] = imageBase64
        if (audioBase64.isNotBlank()) {
            msg["audioBase64"] = audioBase64
            msg["audioDurationMs"] = audioDurationMs
        }
        if (videoUrl.isNotBlank()) {
            msg["videoUrl"] = videoUrl
            msg["videoDurationMs"] = videoDurationMs
            msg["isCircle"] = isCircle
        }
        if (location != null) {
            msg["location"] = mapOf("lat" to location.lat, "lng" to location.lng, "label" to location.label)
        }
        if (forwardedFrom.isNotBlank()) msg["forwardedFrom"] = forwardedFrom
        if (replyToText.isNotBlank()) {
            msg["replyToId"] = replyToId
            msg["replyToText"] = replyToText
            msg["replyToSender"] = replyToSender
        }

        val chatDoc = firestore.collection("chats").document(chatId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(chatDoc)
            val currentUnread = (snapshot.get("unread") as? Map<*, *>) ?: emptyMap<String, Any>()
            val unreadMap = mutableMapOf<String, Any>()
            distinctParticipants.forEach { p ->
                if (p == uid) {
                    unreadMap[p] = 0L
                } else {
                    val prev = (currentUnread[p] as? Number)?.toLong() ?: 0L
                    unreadMap[p] = prev + 1L
                }
            }
            val lastMsg = when {
                videoUrl.isNotBlank() -> "⭕ Видеосообщение"
                imageBase64.isNotBlank() && text.isBlank() -> "📷 Фото"
                audioBase64.isNotBlank() -> "🎤 Голосовое сообщение"
                location != null -> "📍 Геолокация"
                forwardedFrom.isNotBlank() -> "↪ Переслано: $text"
                else -> text
            }
            val chatData = mutableMapOf<String, Any>(
                "participants" to distinctParticipants,
                "lastMessage" to lastMsg,
                "lastTimestamp" to now,
                "lastSenderId" to uid,
                "lastSenderName" to senderName,
                "unread" to unreadMap,
                "hiddenFor" to FieldValue.arrayRemove(*distinctParticipants.toTypedArray()),
                "archivedBy" to FieldValue.arrayRemove(uid)
            )
            if (!snapshot.exists()) {
                chatData["type"] = "private"
                chatData["admins"] = listOf(uid)
            }
            transaction.set(chatDoc, chatData, SetOptions.merge())
            transaction.set(chatDoc.collection("messages").document(), msg)
        }.addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun editMessage(chatId: String, msgId: String, newText: String, onDone: (Boolean) -> Unit) {
        firestore.collection("chats").document(chatId)
            .collection("messages").document(msgId)
            .update("text", newText, "edited", true)
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
        firestore.collection("chats").document(chatId)
            .update("lastMessage", newText)
            .addOnFailureListener { }
    }

    fun deleteMessage(chatId: String, msgId: String, onDone: (Boolean) -> Unit) {
        firestore.collection("chats").document(chatId)
            .collection("messages").document(msgId)
            .update(
                "deleted", true,
                "text", "",
                "imageBase64", "",
                "audioBase64", "",
                "videoBase64", "",
                "videoUrl", "",
                "location", null
            )
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun toggleReaction(chatId: String, msgId: String, emoji: String, onDone: () -> Unit = {}) {
        val uid = auth.currentUser?.uid ?: return
        val ref = firestore.collection("chats").document(chatId).collection("messages").document(msgId)
        ref.get().addOnSuccessListener { doc ->
            if (!doc.exists()) return@addOnSuccessListener
            val current = (doc.get("reactions") as? Map<*, *>) ?: emptyMap<String, Any>()
            val newMap = mutableMapOf<String, Any>()
            current.forEach { (k, v) ->
                if (k is String) {
                    val list = (v as? List<*>)?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
                    newMap[k] = list
                }
            }
            val list = (newMap[emoji] as? MutableList<String>) ?: mutableListOf()
            if (list.contains(uid)) list.remove(uid) else list.add(uid)
            if (list.isEmpty()) newMap.remove(emoji) else newMap[emoji] = list
            ref.update("reactions", newMap).addOnSuccessListener { onDone() }
        }
    }

    fun pinMessage(chatId: String, msgId: String, text: String) {
        firestore.collection("chats").document(chatId)
            .set(mapOf("pinnedMessageId" to msgId, "pinnedText" to text), SetOptions.merge())
            .addOnFailureListener { }
    }

    fun unpinMessage(chatId: String) {
        firestore.collection("chats").document(chatId)
            .set(mapOf("pinnedMessageId" to "", "pinnedText" to ""), SetOptions.merge())
            .addOnFailureListener { }
    }

    fun setTyping(chatId: String, uid: String, typing: Boolean) {
        firestore.collection("chats").document(chatId).update("typing.$uid", typing).addOnFailureListener { }
    }

    fun setRecording(chatId: String, uid: String, recording: Boolean) {
        firestore.collection("chats").document(chatId).update("recording.$uid", recording).addOnFailureListener { }
    }

    fun markAsRead(chatId: String, myUid: String) {
        firestore.collection("chats").document(chatId).update("unread.$myUid", 0L).addOnFailureListener { }
    }

    fun markMessagesAsRead(chatId: String, myUid: String) {
        firestore.collection("chats")
            .document(chatId)
            .collection("messages")
            .whereEqualTo("read", false)
            .get()
            .addOnSuccessListener { snapshot ->
                snapshot.documents.forEach { doc ->
                    val senderId = doc.getString("senderId") ?: ""
                    if (senderId != myUid) doc.reference.update("read", true)
                }
            }
    }

    fun getMessagesFlow(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = firestore.collection("chats")
            .document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val messages = snapshot.documents.map { doc ->
                        val rawReactions = doc.get("reactions") as? Map<*, *> ?: emptyMap<String, Any>()
                        val reactions = mutableMapOf<String, List<String>>()
                        rawReactions.forEach { (k, v) ->
                            if (k is String) reactions[k] = (v as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        }
                        val locMap = doc.get("location") as? Map<*, *>
                        val location = if (locMap != null) LocationData(
                            lat = (locMap["lat"] as? Number)?.toDouble() ?: 0.0,
                            lng = (locMap["lng"] as? Number)?.toDouble() ?: 0.0,
                            label = locMap["label"] as? String ?: ""
                        ) else null

                        Message(
                            id = doc.id,
                            senderId = doc.getString("senderId") ?: "",
                            senderName = doc.getString("senderName") ?: "",
                            text = doc.getString("text") ?: "",
                            imageBase64 = doc.getString("imageBase64") ?: "",
                            audioBase64 = doc.getString("audioBase64") ?: "",
                            audioDurationMs = doc.getLong("audioDurationMs") ?: 0L,
                            videoBase64 = doc.getString("videoBase64") ?: "",
                            videoUrl = doc.getString("videoUrl") ?: "",
                            videoDurationMs = doc.getLong("videoDurationMs") ?: 0L,
                            isCircle = doc.getBoolean("isCircle") ?: false,
                            location = location,
                            timestamp = doc.getLong("timestamp") ?: 0L,
                            read = doc.getBoolean("read") ?: false,
                            edited = doc.getBoolean("edited") ?: false,
                            deleted = doc.getBoolean("deleted") ?: false,
                            replyToId = doc.getString("replyToId") ?: "",
                            replyToText = doc.getString("replyToText") ?: "",
                            replyToSender = doc.getString("replyToSender") ?: "",
                            reactions = reactions,
                            forwardedFrom = doc.getString("forwardedFrom") ?: ""
                        )
                    }
                    trySend(messages)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getChatsFlow(): Flow<List<ChatPreview>> = callbackFlow {
        val uid = auth.currentUser?.uid ?: ""
        val listener = firestore.collection("chats")
            .whereArrayContains("participants", uid)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val chats = snapshot.documents.mapNotNull { doc ->
                        val hidden = (doc.get("hiddenFor") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        if (hidden.contains(uid)) return@mapNotNull null

                        val participants = (doc.get("participants") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        if (!participants.contains(uid)) return@mapNotNull null

                        val admins = (doc.get("admins") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val isGroup = (doc.getString("type") ?: "private") == "group"
                        val groupName = doc.getString("name") ?: ""
                        val groupAvatar = doc.getString("groupAvatarBase64") ?: ""
                        val otherUid = if (isGroup) "" else participants.firstOrNull { it != uid } ?: ""

                        if (!isGroup && otherUid.isBlank()) return@mapNotNull null

                        val unreadMap = doc.get("unread") as? Map<*, *> ?: emptyMap<String, Any>()
                        val unreadCount = (unreadMap[uid] as? Number)?.toInt() ?: 0
                        val typingMap = doc.get("typing") as? Map<*, *> ?: emptyMap<String, Any>()
                        val recordingMap = doc.get("recording") as? Map<*, *> ?: emptyMap<String, Any>()
                        val pinnedBy = (doc.get("pinnedBy") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val mutedBy = (doc.get("mutedBy") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val archivedBy = (doc.get("archivedBy") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val clearedMap = doc.get("clearedAt") as? Map<*, *> ?: emptyMap<String, Any>()
                        val clearedAt = (clearedMap[uid] as? Number)?.toLong() ?: 0L

                        ChatPreview(
                            chatId = doc.id,
                            isGroup = isGroup,
                            groupName = groupName,
                            groupAvatarBase64 = groupAvatar,
                            participants = participants,
                            admins = admins,
                            lastMessage = doc.getString("lastMessage") ?: "",
                            lastTimestamp = doc.getLong("lastTimestamp") ?: 0L,
                            lastSenderId = doc.getString("lastSenderId") ?: "",
                            lastSenderName = doc.getString("lastSenderName") ?: "",
                            unread = unreadCount,
                            otherUid = otherUid,
                            otherTyping = (typingMap[otherUid] as? Boolean) ?: false,
                            otherRecording = (recordingMap[otherUid] as? Boolean) ?: false,
                            pinnedMessageId = doc.getString("pinnedMessageId") ?: "",
                            pinnedText = doc.getString("pinnedText") ?: "",
                            isPinnedByMe = pinnedBy.contains(uid),
                            isMutedByMe = mutedBy.contains(uid),
                            isArchivedByMe = archivedBy.contains(uid),
                            clearedAt = clearedAt
                        )
                    }
                    trySend(chats)
                }
            }
        awaitClose { listener.remove() }
    }

    fun addStory(
        authorName: String,
        authorAvatarBase64: String,
        imageBase64: String,
        caption: String,
        onDone: (Boolean) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        val data = mapOf(
            "authorUid" to uid,
            "authorName" to authorName,
            "authorAvatarBase64" to authorAvatarBase64,
            "imageBase64" to imageBase64,
            "caption" to caption,
            "createdAt" to System.currentTimeMillis()
        )
        firestore.collection("stories").add(data)
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun getStoriesFlow(): Flow<List<Story>> = callbackFlow {
        val listener = firestore.collection("stories")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val now = System.currentTimeMillis()
                    val stories = snapshot.documents.mapNotNull { doc ->
                        val createdAt = doc.getLong("createdAt") ?: 0L
                        if (now - createdAt > 24 * 60 * 60 * 1000L) return@mapNotNull null
                        Story(
                            id = doc.id,
                            authorUid = doc.getString("authorUid") ?: "",
                            authorName = doc.getString("authorName") ?: "",
                            authorAvatarBase64 = doc.getString("authorAvatarBase64") ?: "",
                            imageBase64 = doc.getString("imageBase64") ?: "",
                            caption = doc.getString("caption") ?: "",
                            createdAt = createdAt
                        )
                    }
                    trySend(stories)
                }
            }
        awaitClose { listener.remove() }
    }

    fun deleteStory(storyId: String) {
        firestore.collection("stories").document(storyId).delete().addOnFailureListener { }
    }

    fun addContact(uid: String, contactUid: String, name: String, email: String, avatarBase64: String, onDone: (Boolean) -> Unit) {
        if (uid == contactUid) { onDone(false); return }
        firestore.collection("users").document(uid)
            .collection("contacts").document(contactUid)
            .set(
                mapOf(
                    "uid" to contactUid,
                    "name" to name,
                    "email" to email,
                    "avatarBase64" to avatarBase64,
                    "addedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    fun removeContact(uid: String, contactUid: String) {
        firestore.collection("users").document(uid)
            .collection("contacts").document(contactUid)
            .delete()
            .addOnFailureListener { }
    }

    fun getContactsFlow(uid: String): Flow<List<Contact>> = callbackFlow {
        val listener = firestore.collection("users").document(uid)
            .collection("contacts")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val contacts = snapshot.documents.mapNotNull { doc ->
                        if (doc.id == uid) return@mapNotNull null
                        Contact(
                            uid = doc.id,
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: "",
                            avatarBase64 = doc.getString("avatarBase64") ?: "",
                            addedAt = doc.getLong("addedAt") ?: 0L
                        )
                    }
                    trySend(contacts)
                }
            }
        awaitClose { listener.remove() }
    }

    fun addCallRecordForBoth(
        myUid: String,
        otherUid: String,
        otherName: String,
        type: String = "voice",
        status: String = "completed"
    ) {
        if (myUid == otherUid || myUid.isBlank() || otherUid.isBlank()) return
        val now = System.currentTimeMillis()
        firestore.collection("users").document(myUid)
            .collection("calls").add(
                mapOf(
                    "otherUid" to otherUid,
                    "otherName" to otherName,
                    "type" to type,
                    "direction" to "out",
                    "status" to status,
                    "timestamp" to now
                )
            )
        firestore.collection("users").document(otherUid)
            .collection("calls").add(
                mapOf(
                    "otherUid" to myUid,
                    "otherName" to otherName,
                    "type" to type,
                    "direction" to "in",
                    "status" to status,
                    "timestamp" to now
                )
            )
    }

    fun countAllMessages(chatIds: List<String>, onDone: (Int) -> Unit) {
        if (chatIds.isEmpty()) { onDone(0); return }
        var total = 0
        var pending = chatIds.size
        chatIds.forEach { chatId ->
            firestore.collection("chats").document(chatId)
                .collection("messages")
                .get()
                .addOnSuccessListener { snap ->
                    total += snap.size()
                    pending -= 1
                    if (pending == 0) onDone(total)
                }
                .addOnFailureListener {
                    pending -= 1
                    if (pending == 0) onDone(total)
                }
        }
    }

    fun chatIdFor(u1: String, u2: String): String {
        if (u1 == u2 || u1.isBlank() || u2.isBlank()) return ""
        return if (u1 < u2) "${u1}_$u2" else "${u2}_$u1"
    }
}