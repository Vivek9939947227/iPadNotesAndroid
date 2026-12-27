package com.ipadnotes.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipadnotes.app.data.AttachmentSize
import com.ipadnotes.app.data.ChecklistItem
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.NoteJson
import com.ipadnotes.app.data.PaperStyle
import com.ipadnotes.app.data.TableBlock
import com.ipadnotes.app.data.TextFormatSpan
import com.ipadnotes.app.data.TextStylePreset
import com.ipadnotes.app.ui.components.PaperBackground
import com.ipadnotes.app.ui.components.PencilKitCanvas
import com.ipadnotes.app.ui.theme.EightColorPalette
import com.ipadnotes.app.ui.theme.LiquidGlassPill
import com.ipadnotes.app.util.OcrHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    note: NoteEntity,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onUpdateNote: (NoteEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDrawingMode by remember { mutableStateOf(false) }
    var showFormatSheet by remember { mutableStateOf(false) }
    var showPaperSheet by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var activePdfUri by remember { mutableStateOf<Uri?>(null) }

    val paperStyle = remember(note.paperStyle) { PaperStyle.entries.firstOrNull { it.name == note.paperStyle } ?: PaperStyle.BLANK }
    val textPreset = remember(note.textPreset) { TextStylePreset.entries.firstOrNull { it.name == note.textPreset } ?: TextStylePreset.BODY }
    val attachmentSize = remember(note.attachmentSize) { AttachmentSize.entries.firstOrNull { it.name == note.attachmentSize } ?: AttachmentSize.MEDIUM }
    val spans = remember(note.spansJson) { NoteJson.decodeSpans(note.spansJson) }
    val strokes = remember(note.strokesJson) { NoteJson.decodeStrokes(note.strokesJson) }
    val checklist = remember(note.checklistJson) { NoteJson.decodeChecklist(note.checklistJson) }
    val attachments = remember(note.attachmentsJson) { NoteJson.decodeStrings(note.attachmentsJson) }
    val tables = remember(note.tablesJson) { NoteJson.decodeTables(note.tablesJson) }

    var contentField by remember(note.id) {
        mutableStateOf(TextFieldValue(buildStyledText(note.content, spans, findQuery)))
    }
    LaunchedEffect(note.content, note.spansJson, findQuery) {
        val styled = buildStyledText(note.content, spans, findQuery)
        if (contentField.annotatedString != styled) {
            contentField = contentField.copy(annotatedString = styled)
        }
    }

    val mathHint = remember(note.content) { detectTrailingMathExpression(note.content) }

    fun applySpanToSelection(transform: (TextFormatSpan) -> TextFormatSpan) {
        val sel = contentField.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, note.content.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, note.content.length)
        if (start == end) {
            Toast.makeText(context, "Select words first to format them", Toast.LENGTH_SHORT).show()
            return
        }
        val updatedSpans = spans + transform(TextFormatSpan(start = start, end = end))
        onUpdateNote(note.copy(spansJson = NoteJson.encodeSpans(updatedSpans), updatedAt = System.currentTimeMillis()))
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            onUpdateNote(note.copy(attachmentsJson = NoteJson.encodeStrings(attachments + uri.toString()), updatedAt = System.currentTimeMillis()))
        }
    }

    val ocrImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { OcrHelper.decodeExifAwareBitmap(context, uri) }
                if (bmp == null) {
                    Toast.makeText(context, "Could not decode image", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                OcrHelper.recognizeFromBitmap(bmp).onSuccess { scanned ->
                    if (scanned.isBlank()) Toast.makeText(context, "No text detected", Toast.LENGTH_SHORT).show()
                    else {
                        val merged = if (note.content.isBlank()) scanned else "${note.content}\n\n$scanned"
                        onUpdateNote(note.copy(content = merged, updatedAt = System.currentTimeMillis()))
                        Toast.makeText(context, "Scanned text inserted", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) activePdfUri = uri
    }

    if (activePdfUri != null) {
        PdfMarkupScreen(pdfUri = activePdfUri!!, onClose = { activePdfUri = null })
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        PaperBackground(style = paperStyle)

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            // Top Floating Liquid Glass Toolbar (Horizontally Scrollable like iPadOS 26)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    LiquidGlassPill(cornerRadius = 22.dp) {
                        Row(
                            modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Notes", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }
                } else Spacer(Modifier.width(4.dp))

                LiquidGlassPill(cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showFormatSheet = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.TextFormat, contentDescription = "Aa Formatting", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showPaperSheet = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.GridOn, contentDescription = "Lines & Grids", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showFindBar = !showFindBar }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.FindInPage, contentDescription = "Find in Note", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { ocrImagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = "Scan OCR", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Markup", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { isDrawingMode = !isDrawingMode }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Draw, contentDescription = "PencilKit", tint = if (isDrawingMode) Color(0xFFFF3B30) else MaterialTheme.colorScheme.primary)
                        }
                        // iPadOS 26 Markdown Export
                        IconButton(
                            onClick = {
                                val md = buildMarkdownExport(note, checklist)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "${note.title.ifBlank { "Note" }}.md")
                                    putExtra(Intent.EXTRA_TEXT, md)
                                    type = "text/markdown"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Markdown"))
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = "Export Markdown", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Note"))
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Find in Note Bar
            if (showFindBar && !isDrawingMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(modifier = Modifier.weight(1f), cornerRadius = 14.dp) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (findQuery.isEmpty()) Text("Find in note...", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    inner()
                                }
                            )
                            Icon(Icons.Filled.Close, contentDescription = "Close Find", modifier = Modifier.size(18.dp).clickable { findQuery = ""; showFindBar = false })
                        }
                    }
                }
            }

            if (isDrawingMode) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PencilKitCanvas(
                        strokes = strokes,
                        onStrokesChanged = { updatedStrokes ->
                            onUpdateNote(note.copy(strokesJson = NoteJson.encodeStrokes(updatedStrokes), updatedAt = System.currentTimeMillis()))
                        },
                        onConvertHandwritingToText = {
                            if (strokes.isEmpty()) {
                                Toast.makeText(context, "Draw something first!", Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.Default) { OcrHelper.strokesToBitmap(strokes) }
                                    OcrHelper.recognizeFromBitmap(bmp).onSuccess { text ->
                                        if (text.isBlank()) Toast.makeText(context, "Could not recognize handwriting", Toast.LENGTH_SHORT).show()
                                        else {
                                            val merged = if (note.content.isBlank()) text else "${note.content}\n$text"
                                            onUpdateNote(note.copy(content = merged, updatedAt = System.currentTimeMillis()))
                                            isDrawingMode = false
                                            Toast.makeText(context, "Handwriting converted to text", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    val formattedDate = remember(note.updatedAt) {
                        SimpleDateFormat("d MMMM yyyy 'at' h:mm a", Locale.getDefault()).format(Date(note.updatedAt))
                    }
                    Text(formattedDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(12.dp))

                    BasicTextField(
                        value = note.title,
                        onValueChange = { onUpdateNote(note.copy(title = it, updatedAt = System.currentTimeMillis())) },
                        textStyle = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (note.title.isEmpty()) Text("Title", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                            inner()
                        }
                    )
                    Spacer(Modifier.height(10.dp))

                    val bodyColor = if (note.textColorArgb == 0xFF1C1C1EL) MaterialTheme.colorScheme.onSurface else Color(note.textColorArgb)
                    BasicTextField(
                        value = contentField,
                        onValueChange = { nextVal ->
                            contentField = nextVal
                            if (nextVal.text != note.content) {
                                onUpdateNote(note.copy(content = nextVal.text, updatedAt = System.currentTimeMillis()))
                            }
                        },
                        textStyle = TextStyle(
                            fontSize = textPreset.sizeSp.sp,
                            fontWeight = if (note.isBold || textPreset.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (note.isItalic) FontStyle.Italic else FontStyle.Normal,
                            fontFamily = if (textPreset.isMono) FontFamily.Monospace else FontFamily.Default,
                            textDecoration = if (note.isStrikethrough) TextDecoration.LineThrough else TextDecoration.None,
                            color = bodyColor,
                            lineHeight = (textPreset.sizeSp + 8f).sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        decorationBox = { inner ->
                            if (note.content.isEmpty()) Text("Type, add #tags, try '245 * 18 =' for Math Notes, or tap Pen to sketch...", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            inner()
                        }
                    )

                    if (mathHint != null) {
                        LiquidGlassPill(
                            modifier = Modifier.padding(vertical = 6.dp).clickable {
                                val updated = "${note.content.trimEnd()} $mathHint\n"
                                onUpdateNote(note.copy(content = updated, updatedAt = System.currentTimeMillis()))
                            },
                            cornerRadius = 18.dp
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Insert = $mathHint", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }

                    if (tables.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        tables.forEachIndexed { tIdx, table ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            ) {
                                table.rows.forEachIndexed { rIdx, rowCells ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        rowCells.forEachIndexed { cIdx, cellText ->
                                            BasicTextField(
                                                value = cellText,
                                                onValueChange = { edited ->
                                                    val nextTables = tables.toMutableList()
                                                    val nextRows = table.rows.map { it.toMutableList() }.toMutableList()
                                                    nextRows[rIdx][cIdx] = edited
                                                    nextTables[tIdx] = table.copy(rows = nextRows)
                                                    onUpdateNote(note.copy(tablesJson = NoteJson.encodeTables(nextTables), updatedAt = System.currentTimeMillis()))
                                                },
                                                textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                                                modifier = Modifier.weight(1f).border(0.5.dp, MaterialTheme.colorScheme.outlineVariant).padding(8.dp)
                                            )
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("+ Row", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                                        val cols = table.rows.firstOrNull()?.size ?: 2
                                        val nextTables = tables.toMutableList()
                                        nextTables[tIdx] = table.copy(rows = table.rows + listOf(List(cols) { "" }))
                                        onUpdateNote(note.copy(tablesJson = NoteJson.encodeTables(nextTables), updatedAt = System.currentTimeMillis()))
                                    }.padding(4.dp))
                                    Text("Remove Table", fontSize = 12.sp, color = Color(0xFFFF3B30), modifier = Modifier.clickable {
                                        val nextTables = tables.toMutableList().also { it.removeAt(tIdx) }
                                        onUpdateNote(note.copy(tablesJson = NoteJson.encodeTables(nextTables), updatedAt = System.currentTimeMillis()))
                                    }.padding(4.dp))
                                }
                            }
                        }
                    }

                    if (checklist.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        checklist.forEachIndexed { idx, item ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val next = checklist.toMutableList()
                                        next[idx] = item.copy(isChecked = !item.isChecked)
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(if (item.isChecked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, contentDescription = "Check", tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                BasicTextField(
                                    value = item.text,
                                    onValueChange = { txt ->
                                        val next = checklist.toMutableList()
                                        next[idx] = item.copy(text = txt)
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    textStyle = TextStyle(fontSize = 16.sp, color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None),
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val next = checklist.toMutableList().also { it.removeAt(idx) }
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }

                    if (attachments.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Attachments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttachmentSize.entries.forEach { sz ->
                                    Text(
                                        sz.label.first().toString(), fontSize = 12.sp,
                                        fontWeight = if (sz == attachmentSize) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sz == attachmentSize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                            onUpdateNote(note.copy(attachmentSize = sz.name, updatedAt = System.currentTimeMillis()))
                                        }.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            attachments.forEach { uriStr ->
                                val bmp = remember(uriStr) { OcrHelper.decodeExifAwareBitmap(context, Uri.parse(uriStr), 720) }
                                Box(modifier = Modifier.size(attachmentSize.sizeDp.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                    if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Attachment", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    IconButton(
                                        onClick = {
                                            onUpdateNote(note.copy(attachmentsJson = NoteJson.encodeStrings(attachments.filterNot { it == uriStr }), updatedAt = System.currentTimeMillis()))
                                        },
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                    ) { Icon(Icons.Filled.Delete, contentDescription = "Delete Photo", tint = Color.White, modifier = Modifier.size(14.dp)) }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(80.dp))
                }

                // Bottom Liquid Glass Quick Action Bar
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.Center) {
                    LiquidGlassPill(cornerRadius = 24.dp) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(checklist + ChecklistItem(text = "")), updatedAt = System.currentTimeMillis())) }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Checklist", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onUpdateNote(note.copy(tablesJson = NoteJson.encodeTables(tables + TableBlock()), updatedAt = System.currentTimeMillis())) }) {
                                Icon(Icons.Filled.TableChart, contentDescription = "Table", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) {
                                Icon(Icons.Filled.Image, contentDescription = "Photo", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { isDrawingMode = true }) {
                                Icon(Icons.Filled.Draw, contentDescription = "PencilKit", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { showFormatSheet = true }) {
                                Icon(Icons.Filled.TextFormat, contentDescription = "Aa Style", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormatSheet) {
        ModalBottomSheet(onDismissRequest = { showFormatSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Format", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextStylePreset.entries.forEach { preset ->
                        FilterChip(selected = textPreset == preset, onClick = { onUpdateNote(note.copy(textPreset = preset.name, updatedAt = System.currentTimeMillis())) }, label = { Text(preset.label) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Apply to Selected Text", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(selected = false, onClick = { applySpanToSelection { it.copy(bold = true) } }, label = { Icon(Icons.Filled.FormatBold, contentDescription = "Bold") })
                    FilterChip(selected = false, onClick = { applySpanToSelection { it.copy(italic = true) } }, label = { Icon(Icons.Filled.FormatItalic, contentDescription = "Italic") })
                    FilterChip(selected = false, onClick = { applySpanToSelection { it.copy(underline = true) } }, label = { Icon(Icons.Filled.FormatUnderlined, contentDescription = "Underline") })
                    FilterChip(selected = false, onClick = { applySpanToSelection { it.copy(strikethrough = true) } }, label = { Icon(Icons.Filled.FormatStrikethrough, contentDescription = "Strike") })
                }
                Spacer(Modifier.height(14.dp))
                Text("Text Color (Selection or Note)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EightColorPalette.forEach { argb ->
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(argb))
                                .border(if (note.textColorArgb == argb) 3.dp else 1.dp, if (note.textColorArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                                .clickable {
                                    val sel = contentField.selection
                                    if (sel.start != sel.end) applySpanToSelection { it.copy(colorArgb = argb) }
                                    else onUpdateNote(note.copy(textColorArgb = argb, updatedAt = System.currentTimeMillis()))
                                }
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    if (showPaperSheet) {
        ModalBottomSheet(onDismissRequest = { showPaperSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Lines & Grids", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PaperStyle.entries.forEach { style ->
                        val selected = style == paperStyle
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                            onUpdateNote(note.copy(paperStyle = style.name, updatedAt = System.currentTimeMillis()))
                            showPaperSheet = false
                        }) {
                            Box(modifier = Modifier.size(72.dp, 92.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(12.dp))) {
                                PaperBackground(style = style)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(style.label, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

private fun buildStyledText(raw: String, spans: List<TextFormatSpan>, highlightQuery: String): AnnotatedString {
    return buildAnnotatedString {
        append(raw)
        spans.forEach { sp ->
            val s = sp.start.coerceIn(0, raw.length)
            val e = min(sp.end, raw.length)
            if (s < e) {
                val deco = when {
                    sp.underline && sp.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                    sp.underline -> TextDecoration.Underline
                    sp.strikethrough -> TextDecoration.LineThrough
                    else -> null
                }
                addStyle(
                    SpanStyle(
                        fontWeight = if (sp.bold) FontWeight.Bold else null,
                        fontStyle = if (sp.italic) FontStyle.Italic else null,
                        textDecoration = deco,
                        color = sp.colorArgb?.let { Color(it) } ?: Color.Unspecified
                    ), s, e
                )
            }
        }
        val q = highlightQuery.trim()
        if (q.isNotEmpty()) {
            var idx = raw.indexOf(q, ignoreCase = true)
            while (idx >= 0) {
                addStyle(SpanStyle(background = Color(0x88FFD60A), fontWeight = FontWeight.Bold), idx, idx + q.length)
                idx = raw.indexOf(q, idx + q.length, ignoreCase = true)
            }
        }
    }
}

private fun buildMarkdownExport(note: NoteEntity, checklist: List<ChecklistItem>): String {
    val sb = StringBuilder()
    if (note.title.isNotBlank()) sb.append("# ${note.title}\n\n")
    if (note.content.isNotBlank()) sb.append("${note.content}\n\n")
    if (checklist.isNotEmpty()) {
        checklist.forEach { item ->
            sb.append("- [${if (item.isChecked) "x" else " "}] ${item.text}\n")
        }
    }
    return sb.toString().trim()
}

private fun detectTrailingMathExpression(text: String): String? {
    val line = text.trimEnd().substringAfterLast('\n').trim()
    if (!line.endsWith("=")) return null
    val expr = line.dropLast(1).trim()
    val match = Regex("""^(-?\d+(?:\.\d+)?)\s*([+\-*/x×÷])\s*(-?\d+(?:\.\d+)?)$""").matchEntire(expr) ?: return null
    val a = match.groupValues[1].toDoubleOrNull() ?: return null
    val op = match.groupValues[2]
    val b = match.groupValues[3].toDoubleOrNull() ?: return null
    val res = when (op) {
        "+" -> a + b; "-" -> a - b; "*", "x", "×" -> a * b
        "/", "÷" -> if (b != 0.0) a / b else return null
        else -> return null
    }
    return if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
}
