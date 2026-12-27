package com.ipadnotes.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipadnotes.app.data.DrawingStroke
import com.ipadnotes.app.data.StrokePoint
import com.ipadnotes.app.data.ToolType
import com.ipadnotes.app.ui.theme.EightColorPalette
import com.ipadnotes.app.ui.theme.LiquidGlassPill
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun PencilKitCanvas(
    strokes: List<DrawingStroke>,
    onStrokesChanged: (List<DrawingStroke>) -> Unit,
    onConvertHandwritingToText: () -> Unit,
    modifier: Modifier = Modifier,
    showToolbar: Boolean = true
) {
    var activeTool by remember { mutableStateOf(ToolType.PEN) }
    var activeColor by remember { mutableLongStateOf(0xFF1C1C1EL) }
    var strokeWidth by remember { mutableFloatStateOf(6f) }
    var shapeSnapEnabled by remember { mutableStateOf(true) }
    var palmRejectionStylusOnly by remember { mutableStateOf(false) }
    var toolbarMinimized by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val redoStack = remember { mutableStateListOf<DrawingStroke>() }
    var livePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
                .pointerInput(activeTool, activeColor, strokeWidth, shapeSnapEnabled, palmRejectionStylusOnly, strokes) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (palmRejectionStylusOnly && down.type != PointerType.Stylus) {
                            return@awaitEachGesture
                        }

                        val collected = mutableListOf(
                            StrokePoint(
                                x = down.position.x,
                                y = down.position.y,
                                pressure = down.pressure.coerceIn(0.35f, 1.5f)
                            )
                        )
                        livePoints = collected.toList()
                        var wasMultiTouch = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                wasMultiTouch = true
                                livePoints = emptyList()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                scale = (scale * zoomChange).coerceIn(1f, 4f)
                                if (scale > 1.02f) {
                                    panOffset += panChange
                                } else {
                                    panOffset = Offset.Zero
                                }
                                activeChanges.forEach { it.consume() }
                                continue
                            }

                            val change = activeChanges.first()
                            change.consume()

                            if (activeTool == ToolType.ERASER) {
                                val eraseRadius = (strokeWidth * 3f).coerceAtLeast(24f)
                                val remaining = strokes.filterNot { existing ->
                                    existing.points.any { pt ->
                                        hypot(pt.x - change.position.x, pt.y - change.position.y) <= eraseRadius
                                    }
                                }
                                if (remaining.size != strokes.size) {
                                    onStrokesChanged(remaining)
                                }
                            } else {
                                val last = collected.last()
                                if (hypot(change.position.x - last.x, change.position.y - last.y) >= 2f) {
                                    collected.add(
                                        StrokePoint(
                                            x = change.position.x,
                                            y = change.position.y,
                                            pressure = change.pressure.coerceIn(0.35f, 1.5f)
                                        )
                                    )
                                    livePoints = collected.toList()
                                }
                            }
                        }

                        if (!wasMultiTouch && activeTool != ToolType.ERASER && collected.size >= 2) {
                            val smoothed = smoothPoints3Pass(collected)
                            val finalPoints = if (shapeSnapEnabled) trySnapShape(smoothed) else smoothed
                            val alpha = when (activeTool) {
                                ToolType.HIGHLIGHTER -> 0.35f
                                ToolType.PENCIL -> 0.72f
                                else -> 1f
                            }
                            val effectiveWidth = when (activeTool) {
                                ToolType.HIGHLIGHTER -> strokeWidth * 3.2f
                                ToolType.PENCIL -> (strokeWidth * 0.75f).coerceAtLeast(2f)
                                else -> strokeWidth
                            }
                            val newStroke = DrawingStroke(
                                tool = activeTool,
                                colorArgb = activeColor,
                                strokeWidth = effectiveWidth,
                                alpha = alpha,
                                points = finalPoints
                            )
                            redoStack.clear()
                            onStrokesChanged(strokes + newStroke)
                        }
                        livePoints = emptyList()
                    }
                }
        ) {
            strokes.forEach { stroke ->
                drawSmoothStroke(
                    points = stroke.points,
                    color = Color(stroke.colorArgb).copy(alpha = stroke.alpha),
                    width = stroke.strokeWidth,
                    isHighlighter = stroke.tool == ToolType.HIGHLIGHTER
                )
            }
            if (livePoints.size >= 2 && activeTool != ToolType.ERASER) {
                val alpha = if (activeTool == ToolType.HIGHLIGHTER) 0.35f else 1f
                val w = if (activeTool == ToolType.HIGHLIGHTER) strokeWidth * 3.2f else strokeWidth
                drawSmoothStroke(
                    points = livePoints,
                    color = Color(activeColor).copy(alpha = alpha),
                    width = w,
                    isHighlighter = activeTool == ToolType.HIGHLIGHTER
                )
            }
        }

        if (showToolbar) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 12.dp, end = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGlassPill(cornerRadius = 28.dp) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ToolIconChip(
                                selected = activeTool == ToolType.PEN,
                                icon = Icons.Filled.Create,
                                label = "Pen"
                            ) { activeTool = ToolType.PEN }

                            ToolIconChip(
                                selected = activeTool == ToolType.HIGHLIGHTER,
                                icon = Icons.Filled.Brush,
                                label = "Highlighter"
                            ) { activeTool = ToolType.HIGHLIGHTER }

                            ToolIconChip(
                                selected = activeTool == ToolType.PENCIL,
                                icon = Icons.Filled.Edit,
                                label = "Pencil"
                            ) { activeTool = ToolType.PENCIL }

                            ToolIconChip(
                                selected = activeTool == ToolType.ERASER,
                                icon = Icons.Filled.CleaningServices,
                                label = "Eraser"
                            ) { activeTool = ToolType.ERASER }

                            IconButton(
                                onClick = {
                                    if (strokes.isNotEmpty()) {
                                        redoStack.add(strokes.last())
                                        onStrokesChanged(strokes.dropLast(1))
                                    }
                                },
                                enabled = strokes.isNotEmpty()
                            ) {
                                Icon(Icons.Filled.Undo, contentDescription = "Undo")
                            }

                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        val restored = redoStack.removeAt(redoStack.lastIndex)
                                        onStrokesChanged(strokes + restored)
                                    }
                                },
                                enabled = redoStack.isNotEmpty()
                            ) {
                                Icon(Icons.Filled.Redo, contentDescription = "Redo")
                            }

                            IconButton(onClick = onConvertHandwritingToText) {
                                Icon(
                                    Icons.Filled.TextFields,
                                    contentDescription = "Handwriting to Text",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(onClick = { toolbarMinimized = !toolbarMinimized }) {
                                Icon(
                                    if (toolbarMinimized) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Auto-Minimize Palette"
                                )
                            }
                        }

                        AnimatedVisibility(visible = !toolbarMinimized) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EightColorPalette.forEach { argb ->
                                        val selected = activeColor == argb
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 28.dp else 22.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                                    shape = CircleShape
                                                )
                                                .clickable { activeColor = argb }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Size", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Slider(
                                        value = strokeWidth,
                                        onValueChange = { strokeWidth = it },
                                        valueRange = 2f..22f,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    IconButton(onClick = { shapeSnapEnabled = !shapeSnapEnabled }) {
                                        Icon(
                                            Icons.Filled.AutoFixHigh,
                                            contentDescription = "Shape Snap",
                                            tint = if (shapeSnapEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { palmRejectionStylusOnly = !palmRejectionStylusOnly }) {
                                        Icon(
                                            Icons.Filled.PanTool,
                                            contentDescription = "Palm Rejection (Stylus Only)",
                                            tint = if (palmRejectionStylusOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolIconChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothStroke(
    points: List<StrokePoint>,
    color: Color,
    width: Float,
    isHighlighter: Boolean
) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            quadraticBezierTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
        }
        lineTo(points.last().x, points.last().y)
    }
    val avgPressure = points.map { it.pressure }.average().toFloat().coerceIn(0.6f, 1.4f)
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = width * avgPressure,
            cap = if (isHighlighter) StrokeCap.Square else StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun smoothPoints3Pass(raw: List<StrokePoint>): List<StrokePoint> {
    if (raw.size < 4) return raw
    var current = raw
    repeat(3) {
        val next = mutableListOf(current.first())
        for (i in 1 until current.lastIndex) {
            val p0 = current[i - 1]
            val p1 = current[i]
            val p2 = current[i + 1]
            next.add(
                StrokePoint(
                    x = (p0.x + 2f * p1.x + p2.x) / 4f,
                    y = (p0.y + 2f * p1.y + p2.y) / 4f,
                    pressure = (p0.pressure + p1.pressure + p2.pressure) / 3f
                )
            )
        }
        next.add(current.last())
        current = next
    }
    return current
}

private fun trySnapShape(points: List<StrokePoint>): List<StrokePoint> {
    if (points.size < 10) return points
    val first = points.first()
    val last = points.last()

    var pathLen = 0f
    for (i in 1 until points.size) {
        pathLen += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
    }
    val chord = hypot(last.x - first.x, last.y - first.y)

    // 1. Straight Line Snap
    if (chord > 80f && pathLen / chord < 1.07f) {
        return listOf(first, last)
    }

    // 2. Circle / Ellipse Snap if closed loop
    if (chord < pathLen * 0.16f && pathLen > 140f) {
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val rx = (maxX - minX) / 2f
        val ry = (maxY - minY) / 2f
        if (rx > 25f && ry > 25f) {
            val avgR = (rx + ry) / 2f
            val deviations = points.map { abs(hypot(it.x - cx, it.y - cy) - avgR) / avgR }
            if (deviations.average() < 0.17) {
                return (0..48).map { step ->
                    val angle = (2.0 * PI * step / 48.0)
                    StrokePoint(
                        x = cx + (rx * cos(angle)).toFloat(),
                        y = cy + (ry * sin(angle)).toFloat(),
                        pressure = 1f
                    )
                }
            }
        }
    }
    return points
}
