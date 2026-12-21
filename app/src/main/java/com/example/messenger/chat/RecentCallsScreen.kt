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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.CallRecord
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentCallsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var calls by remember { mutableStateOf<List<CallRecord>>(emptyList()) }

    LaunchedEffect(uid) {
        if (uid.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("calls")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        calls = snapshot.documents.map { doc ->
                            CallRecord(
                                id = doc.id,
                                otherUid = doc.getString("otherUid") ?: "",
                                otherName = doc.getString("otherName") ?: "",
                                type = doc.getString("type") ?: "voice",
                                direction = doc.getString("direction") ?: "out",
                                status = doc.getString("status") ?: "missed",
                                timestamp = doc.getLong("timestamp") ?: 0L
                            )
                        }
                    }
                }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Недавние звонки", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (calls.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📞", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Пока нет звонков", color = AppColors.TextSecondaryDark)
                    Spacer(Modifier.height(4.dp))
                    Text("Нажмите «Позвонить» в чате или в контактах", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(calls, key = { it.id }) { call ->
                        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(name = call.otherName, id = call.otherUid, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(call.otherName.ifBlank { "Звонок" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (call.direction == "out") Icons.Default.CallMade else Icons.Default.CallReceived,
                                            null,
                                            tint = if (call.status == "missed") AppColors.Danger else AppColors.TextSecondaryDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "${if (call.type == "video") "Видео" else "Голосовой"} · ${call.status}",
                                            color = if (call.status == "missed") AppColors.Danger else AppColors.TextSecondaryDark,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatCallTime(call.timestamp), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                                    Row {
                                        IconButton(onClick = {
                                            // Повторный звонок — создаём новую запись
                                            if (uid.isNotBlank()) {
                                                FirebaseFirestore.getInstance()
                                                    .collection("users").document(uid)
                                                    .collection("calls").add(
                                                        mapOf(
                                                            "otherUid" to call.otherUid,
                                                            "otherName" to call.otherName,
                                                            "type" to call.type,
                                                            "direction" to "out",
                                                            "status" to "completed",
                                                            "timestamp" to System.currentTimeMillis()
                                                        )
                                                    )
                                                android.widget.Toast.makeText(context, "Звонок: ${call.otherName} (симуляция)", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }) { Icon(Icons.Default.Call, "Позвонить", tint = AppColors.Accent) }
                                        IconButton(onClick = {
                                            if (uid.isNotBlank()) {
                                                FirebaseFirestore.getInstance()
                                                    .collection("users").document(uid)
                                                    .collection("calls").document(call.id).delete()
                                            }
                                        }) { Icon(Icons.Default.Delete, "Удалить", tint = AppColors.TextSecondaryDark) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatCallTime(ts: Long): String {
    if (ts == 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = Date(ts) }
    return if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR))
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
    else SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(ts))
}