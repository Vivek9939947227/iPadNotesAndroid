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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipadnotes.app.data.ChecklistItem
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.NoteJson
import com.ipadnotes.app.data.PaperStyle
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
    var activePdfUri by remember { mutableStateOf<Uri?>(null) }

    val paperStyle = remember(note.paperStyle) {
        PaperStyle.entries.firstOrNull { it.name == note.paperStyle } ?: PaperStyle.BLANK
    }
    val textPreset = remember(note.textPreset) {
        TextStylePreset.entries.firstOrNull { it.name == note.textPreset } ?: TextStylePreset.BODY
    }
    val strokes = remember(note.strokesJson) { NoteJson.decodeStrokes(note.strokesJson) }
    val checklist = remember(note.checklistJson) { NoteJson.decodeChecklist(note.checklistJson) }
    val attachments = remember(note.attachmentsJson) { NoteJson.decodeStrings(note.attachmentsJson) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val updated = attachments + uri.toString()
            onUpdateNote(note.copy(attachmentsJson = NoteJson.encodeStrings(updated), updatedAt = System.currentTimeMillis()))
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
                val result = OcrHelper.recognizeFromBitmap(bmp)
                result.onSuccess { scanned ->
                    if (scanned.isBlank()) {
                        Toast.makeText(context, "No text detected in image", Toast.LENGTH_SHORT).show()
                    } else {
                        val merged = if (note.content.isBlank()) scanned else "${note.content}\n\n$scanned"
                        onUpdateNote(note.copy(content = merged, updatedAt = System.currentTimeMillis()))
                        Toast.makeText(context, "Scanned text inserted", Toast.LENGTH_SHORT).show()
                    }
                }.onFailure {
                    Toast.makeText(context, "OCR failed: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            activePdfUri = uri
        }
    }

    if (activePdfUri != null) {
        PdfMarkupScreen(
            pdfUri = activePdfUri!!,
            onClose = { activePdfUri = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        PaperBackground(style = paperStyle)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Top Floating Liquid Glass Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    LiquidGlassPill {
                        Row(
                            modifier = Modifier
                                .clickable(onClick = onBack)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Notes",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(4.dp))
                }

                LiquidGlassPill {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showFormatSheet = true }) {
                            Icon(Icons.Filled.TextFormat, contentDescription = "Aa Formatting", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showPaperSheet = true }) {
                            Icon(Icons.Filled.GridOn, contentDescription = "Lines & Grids", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { ocrImagePicker.launch(arrayOf("image/*")) }) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = "Scan Text OCR", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Markup", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { isDrawingMode = !isDrawingMode }) {
                            Icon(
                                Icons.Filled.Draw,
                                contentDescription = "Drawing Mode",
                                tint = if (isDrawingMode) Color(0xFFFF3B30) else MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_SUBJECT, note.title)
                                putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Note"))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (isDrawingMode) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PencilKitCanvas(
                        strokes = strokes,
                        onStrokesChanged = { updatedStrokes ->
                            onUpdateNote(
                                note.copy(
                                    strokesJson = NoteJson.encodeStrokes(updatedStrokes),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        },
                        onConvertHandwritingToText = {
                            if (strokes.isEmpty()) {
                                Toast.makeText(context, "Draw something first!", Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.Default) { OcrHelper.strokesToBitmap(strokes) }
                                    OcrHelper.recognizeFromBitmap(bmp).onSuccess { text ->
                                        if (text.isBlank()) {
                                            Toast.makeText(context, "Could not recognize handwriting", Toast.LENGTH_SHORT).show()
                                        } else {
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
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    val formattedDate = remember(note.updatedAt) {
                        SimpleDateFormat("d MMMM yyyy 'at' h:mm a", Locale.getDefault()).format(Date(note.updatedAt))
                    }
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(Modifier.height(12.dp))

                    BasicTextField(
                        value = note.title,
                        onValueChange = {
                            onUpdateNote(note.copy(title = it, updatedAt = System.currentTimeMillis()))
                        },
                        textStyle = TextStyle(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (note.title.isEmpty()) {
                                Text(
                                    "Title",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                            inner()
                        }
                    )

                    Spacer(Modifier.height(10.dp))

                    val bodyColor = if (note.textColorArgb == 0xFF1C1C1EL) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color(note.textColorArgb)
                    }

                    BasicTextField(
                        value = note.content,
                        onValueChange = {
                            onUpdateNote(note.copy(content = it, updatedAt = System.currentTimeMillis()))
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        decorationBox = { inner ->
                            if (note.content.isEmpty()) {
                                Text(
                                    "Start typing, or tap the pen icon above to sketch...",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                            inner()
                        }
                    )

                    // Interactive Checklist Section
                    if (checklist.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Checklist", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        checklist.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = checklist.toMutableList()
                                        next[idx] = item.copy(isChecked = !item.isChecked)
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        if (item.isChecked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = "Toggle Check",
                                        tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = item.text,
                                    onValueChange = { txt ->
                                        val next = checklist.toMutableList()
                                        next[idx] = item.copy(text = txt)
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 16.sp,
                                        color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val next = checklist.toMutableList().also { it.removeAt(idx) }
                                        onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(next), updatedAt = System.currentTimeMillis()))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Item", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Photo Attachments Strip
                    if (attachments.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text("Attachments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            attachments.forEach { uriStr ->
                                val bmp = remember(uriStr) {
                                    OcrHelper.decodeExifAwareBitmap(context, Uri.parse(uriStr), 512)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Attachment",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = attachments.filterNot { it == uriStr }
                                            onUpdateNote(note.copy(attachmentsJson = NoteJson.encodeStrings(updated), updatedAt = System.currentTimeMillis()))
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Photo", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(72.dp))
                }

                // Bottom Liquid Glass Quick Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    LiquidGlassPill {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                val updated = checklist + ChecklistItem(text = "")
                                onUpdateNote(note.copy(checklistJson = NoteJson.encodeChecklist(updated), updatedAt = System.currentTimeMillis()))
                            }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Add Checklist", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) {
                                Icon(Icons.Filled.Image, contentDescription = "Attach Photo", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { isDrawingMode = true }) {
                                Icon(Icons.Filled.Draw, contentDescription = "Sketch", tint = MaterialTheme.colorScheme.primary)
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

    // Aa Formatting Bottom Sheet
    if (showFormatSheet) {
        ModalBottomSheet(onDismissRequest = { showFormatSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Format", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextStylePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = textPreset == preset,
                            onClick = {
                                onUpdateNote(note.copy(textPreset = preset.name, updatedAt = System.currentTimeMillis()))
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterChip(
                        selected = note.isBold,
                        onClick = { onUpdateNote(note.copy(isBold = !note.isBold, updatedAt = System.currentTimeMillis())) },
                        label = { Icon(Icons.Filled.FormatBold, contentDescription = "Bold") }
                    )
                    FilterChip(
                        selected = note.isItalic,
                        onClick = { onUpdateNote(note.copy(isItalic = !note.isItalic, updatedAt = System.currentTimeMillis())) },
                        label = { Icon(Icons.Filled.FormatItalic, contentDescription = "Italic") }
                    )
                    FilterChip(
                        selected = note.isStrikethrough,
                        onClick = { onUpdateNote(note.copy(isStrikethrough = !note.isStrikethrough, updatedAt = System.currentTimeMillis())) },
                        label = { Icon(Icons.Filled.FormatStrikethrough, contentDescription = "Strikethrough") }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("Text Color", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EightColorPalette.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (note.textColorArgb == argb) 3.dp else 1.dp,
                                    color = if (note.textColorArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    onUpdateNote(note.copy(textColorArgb = argb, updatedAt = System.currentTimeMillis()))
                                }
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    // Lines & Grids Live Preview Bottom Sheet
    if (showPaperSheet) {
        ModalBottomSheet(onDismissRequest = { showPaperSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Lines & Grids", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PaperStyle.entries.forEach { style ->
                        val selected = style == paperStyle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                onUpdateNote(note.copy(paperStyle = style.name, updatedAt = System.currentTimeMillis()))
                                showPaperSheet = false
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp, 92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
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
