package com.contactsapp.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.contactsapp.ui.theme.PrimaryBlue

val UserAvatarGradients = listOf(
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
fun UserAvatar(
    name: String,
    avatarUrl: String?,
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

    val colorIndex = Math.floorMod(name.hashCode(), UserAvatarGradients.size)
    val avatarBrush = UserAvatarGradients[colorIndex]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(avatarBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(size * 0.45f)
                        )
                    }
                },
                error = {
                    UserInitialsBox(initials = initials, brush = avatarBrush, size = size)
                }
            )
        } else {
            UserInitialsBox(initials = initials, brush = avatarBrush, size = size)
        }
    }
}

@Composable
private fun UserInitialsBox(
    initials: String,
    brush: Brush,
    size: Dp
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (initials.length > 1) (size.value * 0.36).sp else (size.value * 0.42).sp,
            letterSpacing = (-0.5).sp
        )
    }
}
