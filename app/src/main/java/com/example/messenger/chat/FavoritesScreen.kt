package com.example.messenger.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

data class FavoriteItem(
    val id: String = "",
    val text: String = "",
    val senderName: String = "",
    val timestamp: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var items by remember { mutableStateOf<List<FavoriteItem>>(emptyList()) }

    LaunchedEffect(uid) {
        if (uid.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("favorites")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        items = snapshot.documents.map { doc ->
                            FavoriteItem(
                                id = doc.id,
                                text = doc.getString("text") ?: "",
                                senderName = doc.getString("senderName") ?: "",
                                timestamp = doc.getLong("timestamp") ?: 0L
                            )
                        }.sortedByDescending { it.timestamp }
                    }
                }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Избранное", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (items.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⭐", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Пока нет избранных сообщений", color = AppColors.TextSecondaryDark)
                    Spacer(Modifier.height(4.dp))
                    Text("Долгое нажатие на сообщение → В избранное", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { fav ->
                        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(fav.senderName.ifBlank { "Сообщение" }, color = AppColors.Accent, style = MaterialTheme.typography.labelSmall)
                                        Spacer(Modifier.width(8.dp))
                                        Text(formatFavTime(fav.timestamp), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(fav.text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = {
                                    if (uid.isNotBlank()) {
                                        FirebaseFirestore.getInstance()
                                            .collection("users").document(uid)
                                            .collection("favorites").document(fav.id).delete()
                                    }
                                }) { Icon(Icons.Default.Delete, "Удалить", tint = AppColors.Danger) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFavTime(ts: Long): String {
    if (ts == 0L) return ""
    return SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(ts))
}