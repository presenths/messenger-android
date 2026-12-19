package com.example.messenger.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.data.User
import com.example.messenger.ui.Avatar
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.MediaUtils
import com.example.messenger.ui.theme.AppColors
import com.example.messenger.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: User?,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSave: (String, String, String, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(user) { mutableStateOf(user?.name ?: "") }
    var bio by remember(user) { mutableStateOf(user?.bio ?: "") }
    var avatarBase64 by remember(user) { mutableStateOf(user?.avatarBase64 ?: "") }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) MediaUtils.uriToAvatarBase64(context, uri)?.let { avatarBase64 = it }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) } },
                title = { Text("Профиль", color = Color.White, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                Avatar(name.ifBlank { "?" }, user?.uid ?: name, avatarBase64, 104.dp)
                Surface(
                    shape = RoundedCornerShape(50), color = AppColors.Accent,
                    modifier = Modifier.align(Alignment.BottomEnd).size(32.dp).clickable {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CameraAlt, null, tint = Color(0xFF00251F), modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(user?.email ?: "", color = AppColors.TextSecondaryDark)
            Spacer(Modifier.height(20.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it; savedMsg = null },
                        label = { Text("Имя") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                            cursorColor = AppColors.Accent
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio, onValueChange = { bio = it; savedMsg = null },
                        label = { Text("О себе") }, maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = AppColors.Accent, unfocusedBorderColor = Color(0xFF2A3A52),
                            cursorColor = AppColors.Accent
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSave(name, bio, avatarBase64) { ok -> savedMsg = if (ok) "Сохранено" else "Ошибка" } },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color(0xFF00251F)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Сохранить профиль", fontWeight = FontWeight.Bold) }
                    if (savedMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(savedMsg!!, color = AppColors.Accent, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Тема", color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeChip("Тёмная", themeMode == ThemeMode.DARK) { onThemeChange(ThemeMode.DARK) }
                        ThemeChip("AMOLED", themeMode == ThemeMode.AMOLED) { onThemeChange(ThemeMode.AMOLED) }
                        ThemeChip("Светлая", themeMode == ThemeMode.LIGHT) { onThemeChange(ThemeMode.LIGHT) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onSignOut, shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Danger, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Default.Logout, null); Spacer(Modifier.width(8.dp))
                Text("Выйти из аккаунта", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AppColors.Accent, selectedLabelColor = Color(0xFF00251F), labelColor = Color.White
        )
    )
}