package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatScreen(
    users: List<User>,
    contacts: List<Contact>,
    onUserClick: (User) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    var showGroupDialog by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }

    // Только пользователи из контактов
    val contactUids = remember(contacts) { contacts.map { it.uid }.toSet() }
    val contactUsers = remember(users, contactUids) {
        users.filter { it.uid in contactUids }
    }

    val filtered = contactUsers.filter {
        it.name.contains(query, true) || it.email.contains(query, true)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                title = { Text(if (selected.isEmpty()) "Новый чат" else "Выбрано: ${selected.size}", color = Color.White, fontWeight = FontWeight.Bold) },
                actions = {
                    if (selected.isNotEmpty()) {
                        TextButton(onClick = { showGroupDialog = true }) {
                            Text("Группа", color = AppColors.Accent, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Поиск по контактам...", color = AppColors.TextSecondaryDark) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                    cursorColor = AppColors.Accent
                )
            )
            if (contactUsers.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("👥", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Нет контактов", color = AppColors.TextSecondaryDark)
                        Spacer(Modifier.height(4.dp))
                        Text("Добавьте контакты во вкладке «Контакты»", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Пользователи не найдены", color = AppColors.TextSecondaryDark)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.uid }) { user ->
                        val checked = user.uid in selected
                        GlassCard(
                            Modifier.fillMaxWidth().clickable {
                                if (selected.isEmpty()) onUserClick(user)
                                else selected = if (checked) selected - user.uid else selected + user.uid
                            }
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c -> selected = if (c) selected + user.uid else selected - user.uid },
                                    colors = CheckboxDefaults.colors(checkedColor = AppColors.Accent)
                                )
                                Spacer(Modifier.width(6.dp))
                                Avatar(user.name.ifBlank { user.email }, user.uid, user.avatarBase64, 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(user.name.ifBlank { user.email }, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = AppColors.TextSecondaryDark)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGroupDialog) {
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Название группы", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = groupName, onValueChange = { groupName = it },
                    placeholder = { Text("Например: Друзья") }, singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                        cursorColor = AppColors.Accent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (groupName.isNotBlank() && selected.isNotEmpty()) {
                        onCreateGroup(groupName.trim(), selected.toList())
                        showGroupDialog = false
                    }
                }) { Text("Создать", color = AppColors.Accent) }
            },
            dismissButton = { TextButton(onClick = { showGroupDialog = false }) { Text("Отмена", color = AppColors.TextSecondaryDark) } }
        )
    }
}