package com.ipadnotes.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Straighten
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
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
    var rulerVisible by remember { mutableStateOf(false) }
    var rulerAngleDeg by remember { mutableFloatStateOf(0f) }
    var rulerCenterY by remember { mutableFloatStateOf(520f) }
    var toolbarMinimized by remember { mutableStateOf(true) }

    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val redoStack = remember { mutableStateListOf<DrawingStroke>() }
    var livePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var lassoPolygon by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedStrokeIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = scale, scaleY = scale, translationX = panOffset.x, translationY = panOffset.y)
                .pointerInput(
                    activeTool, activeColor, strokeWidth, shapeSnapEnabled,
                    palmRejectionStylusOnly, rulerVisible, rulerAngleDeg, rulerCenterY,
                    strokes, selectedStrokeIds
                ) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (palmRejectionStylusOnly && down.type != PointerType.Stylus) return@awaitEachGesture

                        if (activeTool == ToolType.LASSO && selectedStrokeIds.isNotEmpty()) {
                            var lastPos = down.position
                            var moved = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.filter { it.pressed }
                                if (active.isEmpty()) break
                                val change = active.first()
                                val dx = change.position.x - lastPos.x
                                val dy = change.position.y - lastPos.y
                                if (hypot(dx, dy) > 1.5f) {
                                    moved = true
                                    lastPos = change.position
                                    val updated = strokes.map { st ->
                                        if (st.id in selectedStrokeIds) {
                                            st.copy(points = st.points.map { it.copy(x = it.x + dx, y = it.y + dy) })
                                        } else st
                                    }
                                    onStrokesChanged(updated)
                                }
                                change.consume()
                            }
                            if (!moved) selectedStrokeIds = emptySet()
                            return@awaitEachGesture
                        }

                        val collected = mutableListOf(
                            StrokePoint(down.position.x, down.position.y, down.pressure.coerceIn(0.35f, 1.5f))
                        )
                        if (activeTool == ToolType.LASSO) lassoPolygon = listOf(down.position)
                        else livePoints = collected.toList()
                        var wasMultiTouch = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                wasMultiTouch = true
                                livePoints = emptyList()
                                lassoPolygon = emptyList()
                                scale = (scale * event.calculateZoom()).coerceIn(1f, 4f)
                                panOffset = if (scale > 1.02f) panOffset + event.calculatePan() else Offset.Zero
                                activeChanges.forEach { it.consume() }
                                continue
                            }

                            val change = activeChanges.first()
                            change.consume()

                            when (activeTool) {
                                ToolType.ERASER -> {
                                    val eraseRadius = (strokeWidth * 3.2f).coerceAtLeast(24f)
                                    val remaining = strokes.filterNot { existing ->
                                        existing.points.any { pt -> hypot(pt.x - change.position.x, pt.y - change.position.y) <= eraseRadius }
                                    }
                                    if (remaining.size != strokes.size) onStrokesChanged(remaining)
                                }
                                ToolType.LASSO -> lassoPolygon = lassoPolygon + change.position
                                else -> {
                                    val pt = if (rulerVisible) {
                                        snapPointToRuler(change.position, size.width / 2f, rulerCenterY, rulerAngleDeg)
                                    } else change.position
                                    val last = collected.last()
                                    if (hypot(pt.x - last.x, pt.y - last.y) >= 2f) {
                                        collected.add(StrokePoint(pt.x, pt.y, change.pressure.coerceIn(0.35f, 1.5f)))
                                        livePoints = collected.toList()
                                    }
                                }
                            }
                        }

                        if (!wasMultiTouch) {
                            if (activeTool == ToolType.LASSO && lassoPolygon.size >= 3) {
                                val minX = lassoPolygon.minOf { it.x }
                                val maxX = lassoPolygon.maxOf { it.x }
                                val minY = lassoPolygon.minOf { it.y }
                                val maxY = lassoPolygon.maxOf { it.y }
                                selectedStrokeIds = strokes.filter { st ->
                                    st.points.any { p -> p.x in minX..maxX && p.y in minY..maxY }
                                }.map { it.id }.toSet()
                                lassoPolygon = emptyList()
                            } else if (activeTool != ToolType.ERASER && activeTool != ToolType.LASSO && collected.size >= 2) {
                                val smoothed = smoothPoints3Pass(collected)
                                val finalPoints = if (shapeSnapEnabled && !rulerVisible) trySnapShape(smoothed) else smoothed
                                val (effWidth, effAlpha) = brushMetrics(activeTool, strokeWidth)
                                val newStroke = DrawingStroke(
                                    tool = activeTool,
                                    colorArgb = activeColor,
                                    strokeWidth = effWidth,
                                    alpha = effAlpha,
                                    points = finalPoints
                                )
                                redoStack.clear()
                                onStrokesChanged(strokes + newStroke)
                            }
                        }
                        livePoints = emptyList()
                    }
                }
        ) {
            strokes.forEach { stroke ->
                drawStyledBrushStroke(
                    points = stroke.points,
                    color = Color(stroke.colorArgb).copy(alpha = stroke.alpha),
                    width = stroke.strokeWidth,
                    tool = stroke.tool,
                    isSelected = stroke.id in selectedStrokeIds
                )
            }

            if (livePoints.size >= 2 && activeTool != ToolType.ERASER && activeTool != ToolType.LASSO) {
                val (effWidth, effAlpha) = brushMetrics(activeTool, strokeWidth)
                drawStyledBrushStroke(
                    points = livePoints,
                    color = Color(activeColor).copy(alpha = effAlpha),
                    width = effWidth,
                    tool = activeTool,
                    isSelected = false
                )
            }

            if (lassoPolygon.size >= 2) {
                val lp = Path().apply {
                    moveTo(lassoPolygon.first().x, lassoPolygon.first().y)
                    lassoPolygon.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(lp, Color(0xFF8E8E93), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
            }

            if (rulerVisible) {
                val cx = size.width / 2f
                val cy = rulerCenterY
                rotate(degrees = rulerAngleDeg, pivot = Offset(cx, cy)) {
                    val rulerW = size.width * 1.4f
                    val rulerH = 74f
                    val top = cy - rulerH / 2f
                    val left = cx - rulerW / 2f
                    drawRoundRect(Color(0xCCF2F2F7), Offset(left, top), Size(rulerW, rulerH), CornerRadius(10f, 10f))
                    drawRoundRect(Color(0x883C3C43), Offset(left, top), Size(rulerW, rulerH), CornerRadius(10f, 10f), style = Stroke(1.5f))
                    var tickX = left + 20f
                    var i = 0
                    while (tickX < left + rulerW - 20f) {
                        val tickH = if (i % 5 == 0) 20f else 11f
                        drawLine(Color(0xFF3C3C43), Offset(tickX, top), Offset(tickX, top + tickH), 1.5f)
                        tickX += 16f
                        i++
                    }
                }
            }
        }

        if (selectedStrokeIds.isNotEmpty()) {
            LiquidGlassPill(modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp), cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${selectedStrokeIds.size} selected (drag to move)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    IconButton(
                        onClick = {
                            onStrokesChanged(strokes.filterNot { it.id in selectedStrokeIds })
                            selectedStrokeIds = emptySet()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Selected", tint = Color(0xFFFF3B30), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (rulerVisible) {
            LiquidGlassPill(modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp), cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${rulerAngleDeg.toInt()}°", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(value = rulerAngleDeg, onValueChange = { rulerAngleDeg = it }, valueRange = -90f..90f, modifier = Modifier.width(100.dp))
                }
            }
        }

        if (showToolbar) {
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp, start = 12.dp, end = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGlassPill(cornerRadius = 30.dp) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        // Horizontally Scrollable Full Apple PencilKit + iPadOS 26 Brush Palette
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                ToolType.PEN, ToolType.FOUNTAIN_PEN, ToolType.REED_PEN,
                                ToolType.HIGHLIGHTER, ToolType.PENCIL, ToolType.WATERCOLOR,
                                ToolType.CRAYON, ToolType.ERASER, ToolType.LASSO
                            ).forEach { tool ->
                                ApplePencilTip(
                                    tool = tool,
                                    tipColor = when (tool) {
                                        ToolType.ERASER -> Color(0xFFFF8A80)
                                        ToolType.LASSO -> Color(0xFF8E8E93)
                                        else -> Color(activeColor)
                                    },
                                    selected = activeTool == tool,
                                    onClick = {
                                        activeTool = tool
                                        if (tool != ToolType.LASSO) selectedStrokeIds = emptySet()
                                    }
                                )
                            }

                            IconButton(onClick = { rulerVisible = !rulerVisible }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Filled.Straighten, contentDescription = "Ruler", tint = if (rulerVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(
                                onClick = {
                                    if (strokes.isNotEmpty()) {
                                        redoStack.add(strokes.last())
                                        onStrokesChanged(strokes.dropLast(1))
                                    }
                                },
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(20.dp)) }

                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        onStrokesChanged(strokes + redoStack.removeAt(redoStack.lastIndex))
                                    }
                                },
                                enabled = redoStack.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Filled.Redo, contentDescription = "Redo", modifier = Modifier.size(20.dp)) }

                            IconButton(onClick = { toolbarMinimized = !toolbarMinimized }, modifier = Modifier.size(34.dp)) {
                                Icon(if (toolbarMinimized) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize")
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
                                                .size(if (selected) 26.dp else 21.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f), CircleShape)
                                                .clickable { activeColor = argb }
                                        )
                                    }
                                }
                                Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(activeTool.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                    Slider(value = strokeWidth, onValueChange = { strokeWidth = it }, valueRange = 2f..24f, modifier = Modifier.width(100.dp))
                                    IconButton(onClick = { shapeSnapEnabled = !shapeSnapEnabled }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Filled.AutoFixHigh, contentDescription = "Shape Snap", tint = if (shapeSnapEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { palmRejectionStylusOnly = !palmRejectionStylusOnly }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Filled.PanTool, contentDescription = "Palm Rejection", tint = if (palmRejectionStylusOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = onConvertHandwritingToText, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Filled.TextFields, contentDescription = "Handwriting to Text", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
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

private fun brushMetrics(tool: ToolType, baseWidth: Float): Pair<Float, Float> = when (tool) {
    ToolType.HIGHLIGHTER -> Pair(baseWidth * 3.4f, 0.35f)
    ToolType.WATERCOLOR -> Pair(baseWidth * 2.8f, 0.28f)
    ToolType.CRAYON -> Pair(baseWidth * 1.9f, 0.65f)
    ToolType.PENCIL -> Pair((baseWidth * 0.72f).coerceAtLeast(2f), 0.72f)
    ToolType.FOUNTAIN_PEN -> Pair(baseWidth * 1.25f, 0.92f)
    ToolType.REED_PEN -> Pair(baseWidth * 1.6f, 0.95f)
    else -> Pair(baseWidth, 1f)
}

@Composable
private fun ApplePencilTip(tool: ToolType, tipColor: Color, selected: Boolean, onClick: () -> Unit) {
    val liftY by animateDpAsState(targetValue = if (selected) (-8).dp else 0.dp, label = "toolLift")
    Canvas(
        modifier = Modifier
            .size(width = 28.dp, height = 42.dp)
            .offset(y = liftY)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        val w = size.width
        val h = size.height
        when (tool) {
            ToolType.PEN, ToolType.FOUNTAIN_PEN, ToolType.REED_PEN -> {
                drawRoundRect(Color(0xFFE5E5EA), Offset(w * 0.22f, h * 0.42f), Size(w * 0.56f, h * 0.58f), CornerRadius(4f, 4f))
                drawRect(tipColor, Offset(w * 0.22f, h * 0.50f), Size(w * 0.56f, h * 0.14f))
                val coneColor = if (tool == ToolType.REED_PEN) Color(0xFFD9B382) else Color(0xFFD1D1D6)
                val cone = Path().apply { moveTo(w * 0.22f, h * 0.42f); lineTo(w * 0.50f, h * 0.08f); lineTo(w * 0.78f, h * 0.42f); close() }
                drawPath(cone, coneColor)
                val nib = Path().apply { moveTo(w * 0.38f, h * 0.22f); lineTo(w * 0.50f, h * 0.05f); lineTo(w * 0.62f, h * 0.22f); close() }
                drawPath(nib, tipColor)
            }
            ToolType.HIGHLIGHTER, ToolType.WATERCOLOR -> {
                drawRoundRect(Color(0xFFE5E5EA), Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.64f), CornerRadius(5f, 5f))
                drawRect(tipColor.copy(alpha = 0.75f), Offset(w * 0.16f, h * 0.46f), Size(w * 0.68f, h * 0.18f))
                val chisel = Path().apply { moveTo(w * 0.26f, h * 0.36f); lineTo(w * 0.34f, h * 0.12f); lineTo(w * 0.66f, h * 0.22f); lineTo(w * 0.74f, h * 0.36f); close() }
                drawPath(chisel, tipColor.copy(alpha = 0.85f))
            }
            ToolType.PENCIL, ToolType.CRAYON -> {
                drawRoundRect(if (tool == ToolType.CRAYON) tipColor.copy(alpha = 0.55f) else Color(0xFFE5E5EA), Offset(w * 0.24f, h * 0.42f), Size(w * 0.52f, h * 0.58f), CornerRadius(3f, 3f))
                val wood = Path().apply { moveTo(w * 0.24f, h * 0.42f); lineTo(w * 0.50f, h * 0.08f); lineTo(w * 0.76f, h * 0.42f); close() }
                drawPath(wood, if (tool == ToolType.CRAYON) tipColor.copy(alpha = 0.8f) else Color(0xFFE8C99B))
                val lead = Path().apply { moveTo(w * 0.42f, h * 0.20f); lineTo(w * 0.50f, h * 0.08f); lineTo(w * 0.58f, h * 0.20f); close() }
                drawPath(lead, tipColor)
            }
            ToolType.ERASER -> {
                drawRoundRect(Color(0xFFFFB2B2), Offset(w * 0.18f, h * 0.14f), Size(w * 0.64f, h * 0.42f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFFE5E5EA), Offset(w * 0.16f, h * 0.46f), Size(w * 0.68f, h * 0.54f), CornerRadius(4f, 4f))
            }
            ToolType.LASSO -> {
                drawRoundRect(Color(0xFFD1D1D6), Offset(w * 0.22f, h * 0.42f), Size(w * 0.56f, h * 0.58f), CornerRadius(4f, 4f))
                drawCircle(Color(0xFF636366), w * 0.28f, Offset(w * 0.50f, h * 0.24f), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))))
            }
        }
    }
}

private fun snapPointToRuler(pt: Offset, cx: Float, cy: Float, angleDeg: Float): Offset {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = cos(rad).toFloat()
    val dy = sin(rad).toFloat()
    val proj = (pt.x - cx) * dx + (pt.y - cy) * dy
    return Offset(cx + proj * dx, cy + proj * dy)
}

private fun DrawScope.drawStyledBrushStroke(
    points: List<StrokePoint>,
    color: Color,
    width: Float,
    tool: ToolType,
    isSelected: Boolean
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
    if (isSelected) {
        drawPath(path, Color(0xFF007AFF).copy(alpha = 0.28f), style = Stroke(width * avgPressure + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    val cap = when (tool) {
        ToolType.HIGHLIGHTER, ToolType.REED_PEN -> StrokeCap.Square
        else -> StrokeCap.Round
    }
    drawPath(path, color, style = Stroke(width * avgPressure, cap = cap, join = StrokeJoin.Round))
}

private fun smoothPoints3Pass(raw: List<StrokePoint>): List<StrokePoint> {
    if (raw.size < 4) return raw
    var current = raw
    repeat(3) {
        val next = mutableListOf(current.first())
        for (i in 1 until current.lastIndex) {
            val p0 = current[i - 1]; val p1 = current[i]; val p2 = current[i + 1]
            next.add(StrokePoint((p0.x + 2f * p1.x + p2.x) / 4f, (p0.y + 2f * p1.y + p2.y) / 4f, (p0.pressure + p1.pressure + p2.pressure) / 3f))
        }
        next.add(current.last())
        current = next
    }
    return current
}

private fun trySnapShape(points: List<StrokePoint>): List<StrokePoint> {
    if (points.size < 10) return points
    val first = points.first(); val last = points.last()
    var pathLen = 0f
    for (i in 1 until points.size) pathLen += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
    val chord = hypot(last.x - first.x, last.y - first.y)
    if (chord > 80f && pathLen / chord < 1.07f) return listOf(first, last)
    if (chord < pathLen * 0.16f && pathLen > 140f) {
        val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
        val cx = (minX + maxX) / 2f; val cy = (minY + maxY) / 2f
        val rx = (maxX - minX) / 2f; val ry = (maxY - minY) / 2f
        if (rx > 25f && ry > 25f) {
            val avgR = (rx + ry) / 2f
            if (points.map { abs(hypot(it.x - cx, it.y - cy) - avgR) / avgR }.average() < 0.17) {
                return (0..48).map { step ->
                    val angle = 2.0 * PI * step / 48.0
                    StrokePoint(cx + (rx * cos(angle)).toFloat(), cy + (ry * sin(angle)).toFloat(), 1f)
                }
            }
        }
    }
    return points
}
