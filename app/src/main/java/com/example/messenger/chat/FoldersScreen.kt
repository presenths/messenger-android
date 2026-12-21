package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.ChatPreview
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    chats: List<ChatPreview>,
    onBack: () -> Unit
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var folders by remember { mutableStateOf<List<FolderItem>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf<FolderItem?>(null) }

    LaunchedEffect(uid) {
        if (uid.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("folders")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        folders = snapshot.documents.map { doc ->
                            FolderItem(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                chatIds = (doc.get("chatIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                            )
                        }
                    }
                }
        }
    }

    if (selectedFolder != null) {
        FolderChatsScreen(
            folder = selectedFolder!!,
            chats = chats,
            uid = uid,
            onBack = { selectedFolder = null }
        )
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Папки с чатами", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                actions = { IconButton(onClick = { showCreateDialog = true }) { Icon(Icons.Default.Add, "Создать", tint = AppColors.Accent) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (folders.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📁", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Пока нет папок", color = AppColors.TextSecondaryDark)
                    Spacer(Modifier.height(4.dp))
                    Text("Нажмите «+», чтобы создать", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders, key = { it.id }) { folder ->
                        GlassCard(
                            Modifier.fillMaxWidth().clickable { selectedFolder = folder },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, null, tint = AppColors.Accent)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("${folder.chatIds.size} чатов", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    if (uid.isNotBlank()) {
                                        FirebaseFirestore.getInstance()
                                            .collection("users").document(uid)
                                            .collection("folders").document(folder.id).delete()
                                    }
                                }) { Icon(Icons.Default.Delete, "Удалить", tint = AppColors.Danger) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Новая папка", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = folderName, onValueChange = { folderName = it },
                    placeholder = { Text("Название папки", color = AppColors.TextSecondaryDark) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                        cursorColor = AppColors.Accent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (folderName.isNotBlank() && uid.isNotBlank()) {
                        FirebaseFirestore.getInstance()
                            .collection("users").document(uid)
                            .collection("folders")
                            .add(mapOf("name" to folderName.trim(), "chatIds" to emptyList<String>()))
                        folderName = ""
                        showCreateDialog = false
                    }
                }) { Text("Создать", color = AppColors.Accent) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Отмена", color = AppColors.TextSecondaryDark) } }
        )
    }
}

data class FolderItem(
    val id: String = "",
    val name: String = "",
    val chatIds: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderChatsScreen(
    folder: FolderItem,
    chats: List<ChatPreview>,
    uid: String,
    onBack: () -> Unit
) {
    val selected = remember { mutableStateListOf<String>() }
    LaunchedEffect(folder.id) {
        selected.clear()
        selected.addAll(folder.chatIds)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text(folder.name, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = {
                        if (uid.isNotBlank()) {
                            FirebaseFirestore.getInstance()
                                .collection("users").document(uid)
                                .collection("folders").document(folder.id)
                                .update("chatIds", selected.toList())
                        }
                        onBack()
                    }) { Text("Сохранить", color = AppColors.Accent) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chats, key = { it.chatId }) { chat ->
                val checked = chat.chatId in selected
                GlassCard(
                    Modifier.fillMaxWidth().clickable {
                        if (checked) selected.remove(chat.chatId) else selected.add(chat.chatId)
                    },
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { c -> if (c) selected.add(chat.chatId) else selected.remove(chat.chatId) },
                            colors = CheckboxDefaults.colors(checkedColor = AppColors.Accent)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(chat.displayName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}