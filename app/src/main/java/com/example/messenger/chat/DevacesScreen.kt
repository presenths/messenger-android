package com.example.messenger.chat

import android.os.Build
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
import com.example.messenger.data.DeviceInfo
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<DeviceInfo>>(emptyList()) }

    val deviceId = remember {
        val prefs = context.getSharedPreferences("device", android.content.Context.MODE_PRIVATE)
        var id = prefs.getString("deviceId", null)
        if (id == null) {
            id = UUID.randomUUID().toString()
            prefs.edit().putString("deviceId", id).apply()
        }
        id
    }

    // Сохраняем текущее устройство при входе на экран
    LaunchedEffect(uid, deviceId) {
        if (uid.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("devices").document(deviceId)
                .set(
                    mapOf(
                        "model" to Build.MODEL,
                        "manufacturer" to Build.MANUFACTURER,
                        "androidVersion" to Build.VERSION.RELEASE,
                        "lastSeen" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
        }
    }

    LaunchedEffect(uid) {
        if (uid.isNotBlank()) {
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("devices")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        devices = snapshot.documents.map { doc ->
                            DeviceInfo(
                                id = doc.id,
                                model = doc.getString("model") ?: "",
                                manufacturer = doc.getString("manufacturer") ?: "",
                                androidVersion = doc.getString("androidVersion") ?: "",
                                lastSeen = doc.getLong("lastSeen") ?: 0L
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
                title = { Text("Устройства", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "Активные сессии",
                color = AppColors.TextSecondaryDark,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (devices.isEmpty()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📱", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Нет данных об устройствах", color = AppColors.TextSecondaryDark)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(devices, key = { it.id }) { device ->
                        val isCurrent = device.id == deviceId
                        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (isCurrent) Icons.Default.PhoneAndroid else Icons.Default.Devices,
                                    null,
                                    tint = if (isCurrent) AppColors.Accent else AppColors.TextSecondaryDark
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${device.manufacturer} ${device.model}",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "Android ${device.androidVersion} · ${formatDeviceTime(device.lastSeen)}",
                                        color = AppColors.TextSecondaryDark,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (isCurrent) {
                                        Text("Это устройство", color = AppColors.Accent, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = {
                                        if (uid.isNotBlank()) {
                                            FirebaseFirestore.getInstance()
                                                .collection("users").document(uid)
                                                .collection("devices").document(device.id).delete()
                                        }
                                    }) { Icon(Icons.Default.Logout, "Завершить", tint = AppColors.Danger) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDeviceTime(ts: Long): String {
    if (ts == 0L) return "—"
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000L -> "сейчас"
        diff < 3_600_000L -> "${diff / 60_000} мин назад"
        diff < 86_400_000L -> "${diff / 3_600_000} ч назад"
        else -> SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(ts))
    }
}