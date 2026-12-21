package com.mjh.studentlifetracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HeaderColor = Color(0xFF5559B5)
val Green = Color(0xFF2F9E62)
val OnPastel = Color(0xFF22243A)

val SubjectBg = listOf(
    Color(0xFFDCE6FB), Color(0xFFD9F1E3), Color(0xFFFCE6CF),
    Color(0xFFE8DAF6), Color(0xFFFAD9D9), Color(0xFFD5EFF4)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5559B5), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E4FA), onPrimaryContainer = Color(0xFF1A1C5E),
    secondary = Color(0xFF2F9E62),
    background = Color(0xFFF5F6FB), surface = Color.White,
    surfaceVariant = Color(0xFFECEDF7), onSurfaceVariant = Color(0xFF55576B),
    outline = Color(0xFFC7C8D9)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7B9FF), onPrimary = Color(0xFF1E2069),
    primaryContainer = Color(0xFF3A3D8F), onPrimaryContainer = Color(0xFFE3E4FA),
    secondary = Color(0xFF6FD3A0),
    background = Color(0xFF111218), surface = Color(0xFF1B1C25),
    surfaceVariant = Color(0xFF2A2B38), onSurfaceVariant = Color(0xFFC3C4D6),
    outline = Color(0xFF4A4B5E)
)

@Composable
fun SltTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
