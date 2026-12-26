package com.zenkai.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ZenkaiAccent = Color(0xFFC94A4A)
val ZenkaiAccentText = Color(0xFFE57373)
val ZenkaiSuccess = Color(0xFF66BB6A)
val ZenkaiWarning = Color(0xFFE0A84B)
val ZenkaiDanger = Color(0xFFB3261E)
val ZenkaiBg = Color(0xFF0B0B0C)
val ZenkaiSurface = Color(0xFF141417)
val ZenkaiSurfaceElevated = Color(0xFF1C1C1F)
val ZenkaiBorder = Color(0xFF2B2B30)

private val ZenkaiDarkColorScheme = darkColorScheme(
    primary = ZenkaiAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2C1717),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF161618),
    secondaryContainer = Color(0xFF222226),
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
