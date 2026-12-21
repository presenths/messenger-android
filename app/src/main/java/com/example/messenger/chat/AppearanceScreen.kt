package com.example.messenger.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.theme.AppColors
import com.example.messenger.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    accent: Color,
    onAccentChange: (Color) -> Unit,
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text("Оформление", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, null, tint = AppColors.Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Тема", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Тёмная", themeMode == ThemeMode.DARK) { onThemeChange(ThemeMode.DARK) }
                        ChoiceChip("AMOLED", themeMode == ThemeMode.AMOLED) { onThemeChange(ThemeMode.AMOLED) }
                        ChoiceChip("Светлая", themeMode == ThemeMode.LIGHT) { onThemeChange(ThemeMode.LIGHT) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, null, tint = AppColors.Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Акцентный цвет", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppColors.accentPresets.forEach { c ->
                            Box(Modifier.size(36.dp).clip(CircleShape)) {
                                Surface(
                                    shape = CircleShape,
                                    color = c,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape).clickable { onAccentChange(c) }
                                ) {}
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TextFields, null, tint = AppColors.Accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Размер текста", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Мал.", fontSize == 0) { onFontSizeChange(0) }
                        ChoiceChip("Сред.", fontSize == 1) { onFontSizeChange(1) }
                        ChoiceChip("Бол.", fontSize == 2) { onFontSizeChange(2) }
                        ChoiceChip("Огром.", fontSize == 3) { onFontSizeChange(3) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AppColors.Accent,
            selectedLabelColor = Color(0xFF00251F),
            labelColor = MaterialTheme.colorScheme.onSurface
        )
    )
}