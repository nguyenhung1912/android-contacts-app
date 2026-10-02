package com.contactsapp.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

val SimpleAvatarBrushes = listOf(
    Brush.verticalGradient(listOf(Color(0xFF4A8BF5), Color(0xFF2563EB))),
    Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
    Brush.verticalGradient(listOf(Color(0xFF2DD4BF), Color(0xFF0D9488))),
    Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFF6366F1))),
    Brush.verticalGradient(listOf(Color(0xFFA78BFA), Color(0xFF7C3AED))),
    Brush.verticalGradient(listOf(Color(0xFFFB923C), Color(0xFFEA580C))),
    Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))),
    Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669)))
)

@Composable
fun ContactAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {

    val initials = if (name.isNotBlank()) {
        val words = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        if (words.size >= 2) {
            "${words.first().first().uppercase()}${words.last().first().uppercase()}"
        } else {
            words.first().first().uppercase()
        }
    } else "?"

    val colorIndex = abs(name.hashCode()) % SimpleAvatarBrushes.size
    val avatarBrush = SimpleAvatarBrushes[colorIndex]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (initials.length > 1) (size.value * 0.36).sp else (size.value * 0.42).sp,
            letterSpacing = (-0.5).sp
        )
    }
}
