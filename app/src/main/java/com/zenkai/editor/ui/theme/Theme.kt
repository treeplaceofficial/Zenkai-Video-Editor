package com.zenkai.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Zenkai Studio Design System (0.5.x)
val ZenkaiAccent = Color(0xFFE53935)        // Zenkai Red (Export, Playhead, active tool)
val ZenkaiAccentBright = Color(0xFFFF3B30)
val ZenkaiAccentText = Color(0xFFFF6B66)
val ZenkaiCyan = Color(0xFF00D4FF)          // Secondary accent (keyframes, beat markers)
val ZenkaiSuccess = Color(0xFF66BB6A)
val ZenkaiWarning = Color(0xFFE0A84B)
val ZenkaiDanger = Color(0xFFE53935)
val ZenkaiBg = Color(0xFF0A0A0C)            // OLED black workspace & timeline
val ZenkaiSurface = Color(0xFF141418)       // Panels & Bottom Sheets
val ZenkaiSurfaceElevated = Color(0xFF1B1B21)
val ZenkaiBorder = Color(0xFF24242C)        // Dividers & borders

private val ZenkaiDarkColorScheme = darkColorScheme(
    primary = ZenkaiAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B1416),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = ZenkaiCyan,
    onSecondary = Color(0xFF0A0A0C),
    secondaryContainer = Color(0xFF1B1B21),
    onSecondaryContainer = Color.White,
    background = ZenkaiBg,
    onBackground = Color.White,
    surface = ZenkaiSurface,
    onSurface = Color.White,
    surfaceVariant = ZenkaiSurfaceElevated,
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = ZenkaiBorder,
    error = ZenkaiDanger,
    onError = Color.White,
)

@Composable
fun ZenkaiEditorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZenkaiDarkColorScheme,
        content = content,
    )
}
