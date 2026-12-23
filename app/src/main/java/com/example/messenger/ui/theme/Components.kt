package com.example.messenger.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlin.math.abs

private val gradients = listOf(
    listOf(Color(0xFF5288C1), Color(0xFF2B5278)),
    listOf(Color(0xFF8774E1), Color(0xFF5E4BB8)),
    listOf(Color(0xFFE17076), Color(0xFFB84A52)),
    listOf(Color(0xFF7BC862), Color(0xFF4A9E38)),
    listOf(Color(0xFF65AADD), Color(0xFF3D7DB0)),
    listOf(Color(0xFFEE7AE6), Color(0xFFB84BB0)),
    listOf(Color(0xFFFAA774), Color(0xFFC97A4A)),
    listOf(Color(0xFF6EC9CB), Color(0xFF3E9A9C))
)

fun gradientForId(id: String): List<Color> {
    val index = abs(id.hashCode()) % gradients.size
    return gradients[index]
}

@Composable
fun Avatar(
    name: String,
    id: String,
    avatarBase64: String = "",
    size: Dp = 48.dp,
    showOnline: Boolean = false,
    isOnline: Boolean = false
) {
    Box(modifier = Modifier.size(size)) {
        val isUrl = avatarBase64.startsWith("http")
        if (isUrl) {
            AsyncImage(
                model = avatarBase64,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            val bitmap = remember(avatarBase64) { MediaUtils.base64ToBitmap(avatarBase64) }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                val brush = Brush.linearGradient(colors = gradientForId(id))
                Box(
                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(brush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.firstOrNull()?.uppercase() ?: "?",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = (size.value * 0.44f).sp
                    )
                }
            }
        }
        if (showOnline) {
            Box(
                modifier = Modifier
                    .size(size * 0.28f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(
                        if (isOnline) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
            )
        }
    }
}

@Composable
fun ChatBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(content = content)
    }
}