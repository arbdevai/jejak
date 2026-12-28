package com.arbdevai.jejak.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Gelap premium netral + aksen biru iOS (keputusan user 2026-12-29).
// Layout final menunggu acc mockup redesain; kartu tetap netral.
object JejakColors {
    val Bg = Color(0xFF0F0F0F)
    val Surface = Color(0xFF1A1A1A)
    val Border = Color(0xFF2A2A2A)
    val Text = Color(0xFFF5F5F5)
    val Muted = Color(0xFFA3A3A3)
    val Accent = Color(0xFF0A84FF)
    val OnAccent = Color(0xFFFFFFFF)
    val Danger = Color(0xFFFF453A)
}

private val scheme = darkColorScheme(
    primary = JejakColors.Accent,
    onPrimary = JejakColors.OnAccent,
    background = JejakColors.Bg,
    onBackground = JejakColors.Text,
    surface = JejakColors.Surface,
    onSurface = JejakColors.Text,
    surfaceVariant = JejakColors.Surface,
    onSurfaceVariant = JejakColors.Muted,
    outline = JejakColors.Border,
    error = JejakColors.Danger
)

@Composable
fun JejakTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
