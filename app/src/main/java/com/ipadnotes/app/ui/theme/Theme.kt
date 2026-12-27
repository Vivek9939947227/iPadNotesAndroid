package com.ipadnotes.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val AppleYellowLight = Color(0xFFD69F00)
val AppleYellowDark = Color(0xFFFFD60A)
val AppleGroupedBgLight = Color(0xFFF2F2F7)
val AppleGroupedBgDark = Color(0xFF000000)
val ApplePaperLight = Color(0xFFFFFFFF)
val ApplePaperDark = Color(0xFF1C1C1E)
val AppleCardLight = Color(0xFFFFFFFF)
val AppleCardDark = Color(0xFF1C1C1E)
val AppleSearchBgLight = Color(0xFFE5E5EA)
val AppleSearchBgDark = Color(0xFF1C1C1E)
val AppleSeparatorLight = Color(0xFFC6C6C8)
val AppleSeparatorDark = Color(0xFF38383A)
val AppleSecondaryText = Color(0xFF8E8E93)

val EightColorPalette = listOf(
    0xFF1C1C1EL, 0xFF007AFFL, 0xFFFF3B30L, 0xFF34C759L,
    0xFFFF9500L, 0xFFAF52DEL, 0xFFFF2D55L, 0xFFD69F00L
)

private val AppleTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-0.15).sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp)
)

private val LightColors = lightColorScheme(
    primary = AppleYellowLight, onPrimary = Color.White,
    background = AppleGroupedBgLight, surface = ApplePaperLight, surfaceVariant = AppleCardLight,
    onBackground = Color.Black, onSurface = Color.Black, onSurfaceVariant = AppleSecondaryText,
    outlineVariant = AppleSeparatorLight
)

private val DarkColors = darkColorScheme(
    primary = AppleYellowDark, onPrimary = Color.Black,
    background = AppleGroupedBgDark, surface = ApplePaperDark, surfaceVariant = AppleCardDark,
    onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = AppleSecondaryText,
    outlineVariant = AppleSeparatorDark
)

@Composable
fun IPadNotesTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, typography = AppleTypography, content = content)
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    content: @Composable () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(cornerRadius)
    val glassBrush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xE63A3A3C), Color(0xD9242426)))
    } else {
        Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8F6F6F9)))
    }
    val borderBrush = if (dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.09f)))
    }

    Box(
        modifier = modifier
            .shadow(if (dark) 14.dp else 10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.18f))
            .clip(shape)
            .background(glassBrush)
            .border(BorderStroke(0.8.dp, borderBrush), shape)
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassPill(modifier = modifier.size(size).clickable(onClick = onClick), cornerRadius = size / 2) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center, content = content)
    }
}
