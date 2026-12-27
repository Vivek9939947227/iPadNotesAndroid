package com.ipadnotes.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ipadnotes.app.data.PaperStyle

@Composable
fun PaperBackground(
    style: PaperStyle,
    modifier: Modifier = Modifier
) {
    if (style == PaperStyle.BLANK) return

    val dark = isSystemInDarkTheme()
    val lineColor = if (dark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color(0xFF3C3C43).copy(alpha = 0.12f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val stepPx = when (style) {
            PaperStyle.LINES_SMALL, PaperStyle.GRID_SMALL -> 22.dp.toPx()
            PaperStyle.LINES_MEDIUM, PaperStyle.GRID_MEDIUM -> 30.dp.toPx()
            PaperStyle.LINES_LARGE, PaperStyle.GRID_LARGE -> 40.dp.toPx()
            PaperStyle.BLANK -> 0f
        }
        if (stepPx <= 0f) return@Canvas

        var y = stepPx
        while (y < size.height) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += stepPx
        }

        if (style == PaperStyle.GRID_SMALL || style == PaperStyle.GRID_MEDIUM || style == PaperStyle.GRID_LARGE) {
            var x = stepPx
            while (x < size.width) {
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += stepPx
            }
        }
    }
}
