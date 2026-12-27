package com.ipadnotes.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val AppleNotesYellowLight = Color(0xFFD69F00)
val AppleNotesYellowDark = Color(0xFFFFD60A)
val ApplePaperLight = Color(0xFFFDFCF9)
val ApplePaperDark = Color(0xFF1C1C1E)
val AppleSidebarLight = Color(0xFFF2F2F7)
val AppleSidebarDark = Color(0xFF121214)
val AppleCardLight = Color(0xFFFFFFFF)
val AppleCardDark = Color(0xFF2C2C2E)

val EightColorPalette = listOf(
    0xFF1C1C1EL, // Graphite Black
    0xFF007AFFL, // iOS Blue
    0xFFFF3B30L, // iOS Red
    0xFF34C759L, // iOS Green
    0xFFFF9500L, // iOS Orange
    0xFFAF52DEL, // iOS Purple
    0xFFFF2D55L, // iOS Pink
    0xFFD69F00L  // Notes Gold
)

private val LightColors = lightColorScheme(
    primary = AppleNotesYellowLight,
    onPrimary = Color.White,
    background = AppleSidebarLight,
    surface = ApplePaperLight,
    surfaceVariant = AppleCardLight,
    onBackground = Color(0xFF1C1C1E),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF636366)
)

private val DarkColors = darkColorScheme(
    primary = AppleNotesYellowDark,
    onPrimary = Color.Black,
    background = AppleSidebarDark,
    surface = ApplePaperDark,
    surfaceVariant = AppleCardDark,
    onBackground = Color(0xFFF2F2F7),
    onSurface = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFFAEAEB2)
)

@Composable
fun IPadNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val containerColor = if (dark) {
        Color(0xD92C2C2E)
    } else {
        Color(0xE8FFFFFF)
    }
    val borderColor = if (dark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(0.75.dp, borderColor),
        content = content
    )
}
