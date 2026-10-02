package com.contactsapp.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val BgGradientTop = Color(0xFFD5EBFE)
val BgGradientMid = Color(0xFFE8F3FD)
val BgGradientBottom = Color(0xFFF8FAFC)

val PrimaryBlue = Color(0xFF007AFF)
val PrimaryBlueHover = Color(0xFF0056B3)
val PrimaryBlueLight = Color(0xFFE0EFFF)
val AccentSkyBlue = Color(0xFF38BDF8)
val AccentCyan = Color(0xFF06B6D4)

val ElectricBlueGradient = Brush.horizontalGradient(
    listOf(Color(0xFF0066FF), Color(0xFF0091FF), Color(0xFF38BDF8))
)
val PrimaryButtonGradient = ElectricBlueGradient

val ElectricEmeraldGradient = Brush.horizontalGradient(
    listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF34D399))
)
val CallButtonGradient = ElectricEmeraldGradient

val ElectricAmberGradient = Brush.horizontalGradient(
    listOf(Color(0xFFD97706), Color(0xFFF59E0B), Color(0xFFFBBF24))
)

val ElectricRoseGradient = Brush.horizontalGradient(
    listOf(Color(0xFFE11D48), Color(0xFFF43F5E), Color(0xFFFB7185))
)

val AppBgGradient = Brush.verticalGradient(
    listOf(BgGradientTop, BgGradientMid, BgGradientBottom)
)

val CardBg = Color.White
val CardBorder = Color(0xFFE2E8F0)
val InputBorder = Color(0xFFCBD5E1)
val InputBg = Color.White

val GlassCardBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFFFFFFF),
        Color(0xFFF8FAFC)
    )
)

val GlassCardPressedBrush = Brush.verticalGradient(
    listOf(
        Color(0xFFF1F5F9),
        Color(0xFFE2E8F0)
    )
)

val GlassHeaderCardBrush = GlassCardBrush
val FrostedPillBrush = GlassCardBrush
val GlassBorderBrush = Brush.linearGradient(
    listOf(
        Color(0xFFE2E8F0),
        Color(0xFFCBD5E1)
    )
)

val GlassBorderSubtleBrush = GlassBorderBrush

val GlassCardBg = Color.White
val GlassCardBgLight = Color.White
val GlassCardBorder = Color(0xFFE2E8F0)
val GlassInputBg = Color.White

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF94A3B8)
val TextOnColor = Color(0xFFFFFFFF)

val CallGreen = Color(0xFF10B981)
val CallGreenBg = Color(0xFFDCFCE7)
val EditOrange = Color(0xFFF59E0B)
val EditOrangeBg = Color(0xFFFEF3C7)
val DeleteRed = Color(0xFFEF4444)
val DeleteRedBg = Color(0xFFFEE2E2)
val ShareBlue = Color(0xFF007AFF)
val ShareBlueBg = Color(0xFFDBEAFE)

val GlassGlowBlue = Color(0x10000000)
val GlassGlowCyan = Color(0x10000000)
val SoftShadowBlue = Color(0x0A000000)

data class AvatarGradientPair(val start: Color, val end: Color, val glow: Color)

val AvatarGradients = listOf(
    AvatarGradientPair(Color(0xFF007AFF), Color(0xFF00E5FF), Color(0x4000E5FF)),
    AvatarGradientPair(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0x40EC4899)),
    AvatarGradientPair(Color(0xFF059669), Color(0xFF10B981), Color(0x4010B981)),
    AvatarGradientPair(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0x40EF4444)),
    AvatarGradientPair(Color(0xFF4F46E5), Color(0xFF06B6D4), Color(0x4006B6D4)),
    AvatarGradientPair(Color(0xFFD946EF), Color(0xFFF43F5E), Color(0x40F43F5E)),
    AvatarGradientPair(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0x4038BDF8))
)

