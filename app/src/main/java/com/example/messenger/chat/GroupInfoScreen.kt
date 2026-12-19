package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.User
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoScreen(
    chat: ChatPreview,
    users: List<User>,
    onAddMembers: (List<String>) -> Unit,
    onLeave: () -> Unit,
    onBack: () -> Unit
) {
    val usersMap = users.associateBy { it.uid }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                title = { Text("Группа", color = Color.White, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(chat.displayName, chat.chatId, chat.groupAvatarBase64, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(chat.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("${chat.participants.size} участников", color = AppColors.TextSecondaryDark)
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { showAddDialog = true }, shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Добавить участников", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onLeave, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Icon(Icons.Default.ExitToApp, null, tint = AppColors.Danger); Spacer(Modifier.width(8.dp)); Text("Покинуть группу", color = AppColors.Danger, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(16.dp))
            Text("Участники", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chat.participants, key = { it }) { uid ->
                    val u = usersMap[uid]
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(u?.name ?: "Участник", uid, u?.avatarBase64 ?: "", 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(u?.name ?: uid, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(u?.email ?: "", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val existing = chat.participants.toSet()
        val candidates = users.filter { it.uid !in existing }
        val selected = remember { mutableStateListOf<String>() }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Добавить в группу", color = Color.White) },
            text = {
                if (candidates.isEmpty()) Text("Все пользователи уже в группе", color = AppColors.TextSecondaryDark)
                else LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(candidates, key = { it.uid }) { u ->
                        val checked = u.uid in selected
                        Row(Modifier.fillMaxWidth().clickable {
                            if (checked) selected.remove(u.uid) else selected.add(u.uid)
                        }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = { c -> if (c) selected.add(u.uid) else selected.remove(u.uid) }, colors = CheckboxDefaults.colors(checkedColor = AppColors.Accent))
                            Avatar(u.name.ifBlank { u.email }, u.uid, u.avatarBase64, 34.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(u.name.ifBlank { u.email }, color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { if (selected.isNotEmpty()) { onAddMembers(selected.toList()); showAddDialog = false } }) { Text("Добавить", color = AppColors.Accent) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Отмена", color = AppColors.TextSecondaryDark) } }
        )
    }
}