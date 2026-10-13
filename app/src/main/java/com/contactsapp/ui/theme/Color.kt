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

val ElectricBlueGradient = Brush.horizontalGradient(
    listOf(Color(0xFF0066FF), Color(0xFF0091FF), Color(0xFF38BDF8))
)

val AppBgGradient = Brush.verticalGradient(
    listOf(BgGradientTop, BgGradientMid, BgGradientBottom)
)

val CardBg = Color.White
val CardBorder = Color(0xFFE2E8F0)
val InputBorder = Color(0xFFCBD5E1)

val GlassCardBg = Color.White

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF94A3B8)
val TextOnColor = Color(0xFFFFFFFF)

val CallGreen = Color(0xFF10B981)
val CallGreenBg = Color(0xFFDCFCE7)
val DeleteRed = Color(0xFFEF4444)
val DeleteRedBg = Color(0xFFFEE2E2)
