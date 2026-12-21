package com.example.messenger.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.messenger.ui.GlassCard
import com.example.messenger.ui.Strings
import com.example.messenger.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyScreen(
    energySaving: Boolean,
    onEnergySavingChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground) } },
                title = { Text(Strings.get("energy"), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.BatterySaver, null, tint = AppColors.Accent)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (energySaving) Strings.get("energy_enabled") else Strings.get("energy_disabled"),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(Strings.get("energy_sub"), color = AppColors.TextSecondaryDark, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Switch(
                            checked = energySaving,
                            onCheckedChange = onEnergySavingChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00251F), checkedTrackColor = AppColors.Accent)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        Strings.get("energy_desc"),
                        color = AppColors.TextSecondaryDark,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}