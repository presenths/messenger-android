package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.ChatPreview
import com.example.messenger.data.User
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.Strings
import com.example.messenger.ui.theme.AppColors
import com.example.messenger.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProfileTabScreen(
    user: User?,
    chats: List<ChatPreview>,
    messagesCount: Int,
    storiesCount: Int,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    accent: Color,
    onAccentChange: (Color) -> Unit,
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChange: (Boolean) -> Unit,
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    energySaving: Boolean,
    onEnergySavingChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var subScreen by remember { mutableStateOf<String?>(null) }

    when (subScreen) {
        "my_profile" -> MyProfileDetails(user = user, onBack = { subScreen = null })
        "favorites" -> FavoritesScreen(onBack = { subScreen = null })
        "recent" -> RecentCallsScreen(onBack = { subScreen = null })
        "devices" -> DevicesScreen(onBack = { subScreen = null })
        "folders" -> FoldersScreen(chats = chats, onBack = { subScreen = null })
        "data" -> DataMemoryScreen(
            chatsCount = chats.size,
            messagesCount = messagesCount,
            storiesCount = storiesCount,
            onBack = { subScreen = null }
        )
        "appearance" -> AppearanceScreen(
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            accent = accent,
            onAccentChange = onAccentChange,
            fontSize = fontSize,
            onFontSizeChange = onFontSizeChange,
            onBack = { subScreen = null }
        )
        "energy" -> EnergyScreen(
            energySaving = energySaving,
            onEnergySavingChange = onEnergySavingChange,
            onBack = { subScreen = null }
        )
        "language" -> LanguageScreen(
            language = language,
            onLanguageChange = onLanguageChange,
            onBack = { subScreen = null }
        )
        else -> ProfileMenu(
            user = user,
            onItemClick = { subScreen = it },
            onOpenSettings = onOpenSettings,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun ProfileMenu(
    user: User?,
    onItemClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onItemClick("my_profile") },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(user?.name ?: "?", user?.uid ?: "", user?.avatarBase64 ?: "", 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(user?.name ?: "Без имени", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                Text(user?.email ?: "", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = AppColors.TextSecondaryDark)
        }

        Spacer(Modifier.height(20.dp))

        MenuItem(Icons.Default.Person, Strings.get("my_profile")) { onItemClick("my_profile") }
        MenuItem(Icons.Default.Star, Strings.get("favorites")) { onItemClick("favorites") }
        MenuItem(Icons.Default.Call, Strings.get("recent_calls")) { onItemClick("recent") }
        MenuItem(Icons.Default.Devices, Strings.get("devices")) { onItemClick("devices") }
        MenuItem(Icons.Default.Folder, Strings.get("folders")) { onItemClick("folders") }
        MenuItem(Icons.Default.Storage, Strings.get("data")) { onItemClick("data") }
        MenuItem(Icons.Default.Palette, Strings.get("appearance")) { onItemClick("appearance") }
        MenuItem(Icons.Default.BatterySaver, Strings.get("energy")) { onItemClick("energy") }
        MenuItem(Icons.Default.Language, Strings.get("language")) { onItemClick("language") }
        MenuItem(Icons.Default.Settings, Strings.get("settings")) { onOpenSettings() }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp))
            Text(Strings.get("sign_out"), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, title: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = AppColors.Accent)
            Spacer(Modifier.width(12.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = AppColors.TextSecondaryDark)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyProfileDetails(user: User?, onBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text(Strings.get("my_profile_title"), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(user?.name ?: "?", user?.uid ?: "", user?.avatarBase64 ?: "", 110.dp)
            Spacer(Modifier.height(12.dp))
            Text(user?.name ?: "Без имени", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
            Text(user?.email ?: "", color = AppColors.TextSecondaryDark)
            Spacer(Modifier.height(16.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    InfoRow(Strings.get("uid"), user?.uid ?: "—")
                    InfoRow(Strings.get("email"), user?.email ?: "—")
                    InfoRow(Strings.get("name"), user?.name ?: "—")
                    InfoRow(Strings.get("bio"), user?.bio?.ifBlank { "—" } ?: "—")
                    InfoRow(Strings.get("last_seen"), formatLastSeen(user?.lastSeen ?: 0L))
                    InfoRow(Strings.get("created_at"), formatDate(user?.createdAt ?: 0L))
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StubScreen(title: String, subtitle: String, onBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text(title, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, color = AppColors.TextSecondaryDark)
        }
    }
}

private fun formatLastSeen(ts: Long): String {
    if (ts == 0L) return "—"
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000L -> "в сети"
        diff < 3_600_000L -> "${diff / 60_000} мин назад"
        diff < 3_600_000L -> "${diff / 60_000} мин назад"
        diff < 86_400_000L -> "${diff / 3_600_000} ч назад"
        else -> "${diff / 86_400_000L} дн назад"
    }
}

private fun formatDate(ts: Long): String {
    if (ts == 0L) return "—"
    return SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(ts))
}