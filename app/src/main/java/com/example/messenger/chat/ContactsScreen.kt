package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.Contact
import com.example.messenger.data.User
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    users: List<User>,
    contacts: List<Contact>,
    myUid: String,
    onOpenChat: (User) -> Unit,
    onCall: (User) -> Unit,
    onAddContact: (User) -> Unit,
    onRemoveContact: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val safeContacts = contacts.filter { it.uid != myUid }
    val filteredContacts = if (query.isBlank()) safeContacts else safeContacts.filter {
        it.name.contains(query, true) || it.email.contains(query, true)
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Контакты",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.PersonAdd, "Добавить контакт", tint = AppColors.Accent)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("${safeContacts.size} контактов", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Поиск по моим контактам...", color = AppColors.TextSecondaryDark) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = AppColors.Accent) },
            trailingIcon = {
                if (query.isNotBlank()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Default.Close, null, tint = AppColors.TextSecondaryDark)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = AppColors.Accent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = AppColors.Accent
            )
        )

        Spacer(Modifier.height(12.dp))

        if (filteredContacts.isEmpty()) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("👥", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(8.dp))
                Text(if (query.isBlank()) "Пока нет контактов" else "Ничего не найдено", color = AppColors.TextSecondaryDark)
                Spacer(Modifier.height(4.dp))
                Text("Нажмите «+», чтобы найти и добавить", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredContacts, key = { it.uid }) { contact ->
                    if (contact.uid == myUid) return@items
                    val userObj = User(
                        uid = contact.uid,
                        name = contact.name,
                        email = contact.email,
                        avatarBase64 = contact.avatarBase64
                    )
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(contact.name.ifBlank { contact.email }, contact.uid, contact.avatarBase64, 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(contact.name.ifBlank { contact.email }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text(contact.email, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onOpenChat(userObj) }) {
                                Icon(Icons.AutoMirrored.Filled.Chat, "Написать", tint = AppColors.Accent)
                            }
                            IconButton(onClick = { onCall(userObj) }) {
                                Icon(Icons.Default.Call, "Позвонить", tint = AppColors.Accent)
                            }
                            IconButton(onClick = { onRemoveContact(contact.uid) }) {
                                Icon(Icons.Default.PersonRemove, "Удалить", tint = AppColors.Danger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            myUid = myUid,
            onDismiss = { showAddDialog = false },
            onAdd = { user ->
                if (user.uid != myUid) onAddContact(user)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddContactDialog(
    myUid: String,
    onDismiss: () -> Unit,
    onAdd: (User) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<User>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Добавить контакт", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Имя, ник или email", color = AppColors.TextSecondaryDark) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                        cursorColor = AppColors.Accent
                    )
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val q = query.trim().lowercase()
                        if (q.isNotBlank()) {
                            FirebaseFirestore.getInstance().collection("users").get()
                                .addOnSuccessListener { snap ->
                                    results = snap.documents.mapNotNull { doc ->
                                        if (doc.id == myUid) return@mapNotNull null
                                        val name = doc.getString("name") ?: ""
                                        val email = doc.getString("email") ?: ""
                                        if (name.lowercase().contains(q) || email.lowercase().contains(q)) {
                                            User(
                                                uid = doc.id,
                                                name = name,
                                                email = email,
                                                bio = doc.getString("bio") ?: "",
                                                avatarBase64 = doc.getString("avatarBase64") ?: "",
                                                lastSeen = doc.getLong("lastSeen") ?: 0L,
                                                createdAt = doc.getLong("createdAt") ?: 0L
                                            )
                                        } else null
                                    }
                                    searched = true
                                }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Найти", fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(8.dp))
                if (results.isNotEmpty()) {
                    LazyColumn(Modifier.heightIn(max = 220.dp)) {
                        items(results, key = { it.uid }) { user ->
                            if (user.uid == myUid) return@items
                            Row(
                                Modifier.fillMaxWidth().clickable { onAdd(user) }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Avatar(user.name.ifBlank { user.email }, user.uid, user.avatarBase64, 36.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(user.name.ifBlank { user.email }, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(user.email, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Default.PersonAdd, null, tint = AppColors.Accent)
                            }
                        }
                    }
                } else if (searched) {
                    Text("Никого не найдено", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть", color = AppColors.TextSecondaryDark) }
        }
    )
}