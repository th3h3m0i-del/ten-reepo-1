package com.bosz.drawui.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

object DrawUiPalette {
    val Canvas = Color(0xFF070A10)
    val Surface = Color(0xFF0B1019)
    val Elevated = Color(0xFF121A25)

    val PrimaryText = Color(0xFFEAF0F6)
    val SecondaryText = Color(0xFF8291A3)

    val Build = Color(0xFFF47C3C)
    val Flow = Color(0xFFBCC8D4)
    val Template = Color(0xFF48B783)
}

@Composable
fun DrawUiTheme(
    content: @Composable () -> Unit
) {
    val colors = darkColorScheme(
        primary = DrawUiPalette.Build,
        onPrimary = DrawUiPalette.Canvas,
        secondary = DrawUiPalette.Flow,
        onSecondary = DrawUiPalette.Canvas,
        tertiary = DrawUiPalette.Template,
        onTertiary = DrawUiPalette.Canvas,
        background = DrawUiPalette.Canvas,
        onBackground = DrawUiPalette.PrimaryText,
        surface = DrawUiPalette.Surface,
        onSurface = DrawUiPalette.PrimaryText,
        surfaceVariant = DrawUiPalette.Elevated,
        onSurfaceVariant = DrawUiPalette.SecondaryText
    )

    MaterialTheme(
        colorScheme = colors,
        typography = Typography(
            defaultFontFamily = FontFamily.SansSerif
        ),
        content = content
    )
}
