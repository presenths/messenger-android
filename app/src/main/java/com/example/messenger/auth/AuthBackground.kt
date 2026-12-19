package com.example.messenger.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun AuthBackground(content: @Composable () -> Unit) {
    val brush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A0F1A),
            Color(0xFF0F1B2E),
            Color(0xFF0A0F1A)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    ) {
        content()
    }
}
