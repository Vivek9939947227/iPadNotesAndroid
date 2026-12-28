package com.ipadnotes.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ipadnotes.app.data.AudioRecordingItem
import com.ipadnotes.app.data.DrawingStroke
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.NoteJson
import com.ipadnotes.app.data.StrokePoint
import com.ipadnotes.app.data.ToolType
import com.ipadnotes.app.ui.theme.LiquidGlassCircleButton
import com.ipadnotes.app.util.AudioRecorderHelper
import com.ipadnotes.app.util.OcrHelper
import kotlinx.coroutines.delay
import java.util.Locale

// 1. Exact Apple "Welcome to Notes" Onboarding Screen
@Composable
fun AppleWelcomeScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Text(
            text = "Welcome to Notes",
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(42.dp))

        WelcomeFeatureRow(
            icon = Icons.Filled.AttachFile,
            iconTint = Color(0xFF34C759),
            title = "Add Almost Anything",
            desc = "Capture documents, audio, photos, sketches, and more for a richer Notes experience."
        )
        Spacer(Modifier.height(26.dp))
        WelcomeFeatureRow(
            icon = Icons.Filled.Group,
            iconTint = Color(0xFF007AFF),
            title = "Organize with Smart Folders",
            desc = "Use #tags, Smart Folders, PIN locks, and Recently Deleted to keep everything safe."
        )
        Spacer(Modifier.height(26.dp))
        WelcomeFeatureRow(
            icon = Icons.Filled.EditNote,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "Create Quick Notes Anywhere",
            desc = "Sketch with Apple PencilKit brushes, solve Math Notes, and scan text offline."
        )

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Continue", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

@Composable
private fun WelcomeFeatureRow(icon: ImageVector, iconTint: Color, title: String, desc: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(34.dp).padding(top = 2.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// 2. Exact Apple Audio Recording Sheet (Live Waveform + Timer + Done)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleAudioRecorderSheet(
    onDismiss: () -> Unit,
    onSaveRecording: (AudioRecordingItem) -> Unit
) {
    val context = LocalContext.current
    val helper = remember { AudioRecorderHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableIntStateOf(0) }
    var savedPath by remember { mutableStateOf("") }
    val bars = remember { mutableStateListOf<Float>() }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val path = helper.startRecording()
            if (path != null) {
                savedPath = path
                isRecording = true
            } else Toast.makeText(context, "Mic unavailable", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(100)
            elapsedMs += 100
            bars.add(helper.getAmplitudeNormalized())
            if (bars.size > 48) bars.removeAt(0)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) helper.stopRecording()
            helper.stopPlayback()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("New Recording", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            // Live Red Waveform Canvas (like Apple Notes)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val midY = size.height / 2f
                val step = size.width / 50f
                bars.forEachIndexed { idx, amp ->
                    val x = idx * step + 12f
                    val halfH = (amp * size.height * 0.42f).coerceAtLeast(3f)
                    drawLine(
                        color = Color(0xFFFF3B30),
                        start = Offset(x, midY - halfH),
                        end = Offset(x, midY + halfH),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            val secs = elapsedMs / 1000
            val mins = secs / 60
            val remSec = secs % 60
            val tenths = (elapsedMs % 1000) / 10
            Text(
                text = String.format(Locale.US, "%02d:%02d.%02d", mins, remSec, tenths),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) Color(0xFFFF3B30).copy(alpha = 0.15f) else Color(0xFFFF3B30))
                        .border(3.dp, Color(0xFFFF3B30), CircleShape)
                        .clickable {
                            if (isRecording) {
                                savedPath = helper.stopRecording()
                                isRecording = false
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val path = helper.startRecording()
                                    if (path != null) { savedPath = path; isRecording = true }
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Record",
                        tint = if (isRecording) Color(0xFFFF3B30) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                TextButton(
                    onClick = {
                        if (isRecording) savedPath = helper.stopRecording()
                        if (savedPath.isNotEmpty()) {
                            onSaveRecording(
                                AudioRecordingItem(
                                    title = "New Recording",
                                    filePath = savedPath,
                                    durationSec = (elapsedMs / 1000).coerceAtLeast(1)
                                )
                            )
                        }
                        onDismiss()
                    },
                    enabled = savedPath.isNotEmpty()
                ) {
                    Text("Done", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// 3. Exact Apple "New Signature" Pad Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleSignatureSheet(
    onDismiss: () -> Unit,
    onSaveSignature: (List<DrawingStroke>) -> Unit
) {
    val sigStrokes = remember { mutableStateListOf<DrawingStroke>() }
    var currentPts by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                Text("New Signature", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(
                    onClick = {
                        if (sigStrokes.isNotEmpty()) onSaveSignature(sigStrokes.toList())
                        onDismiss()
                    },
                    enabled = sigStrokes.isNotEmpty()
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Save", tint = Color(0xFF007AFF))
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset -> currentPts = listOf(StrokePoint(offset.x, offset.y)) },
                            onDrag = { change, _ ->
                                change.consume()
                                currentPts = currentPts + StrokePoint(change.position.x, change.position.y)
                            },
                            onDragEnd = {
                                if (currentPts.size >= 2) {
                                    sigStrokes.add(DrawingStroke(tool = ToolType.PEN, strokeWidth = 5f, points = currentPts))
                                }
                                currentPts = emptyList()
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val all = sigStrokes + if (currentPts.size >= 2) listOf(DrawingStroke(points = currentPts)) else emptyList()
                    all.forEach { st ->
                        val p = Path().apply {
                            moveTo(st.points.first().x, st.points.first().y)
                            st.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, Color.Black, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    // Baseline
                    drawLine(Color.Gray.copy(alpha = 0.4f), Offset(24f, size.height - 44f), Offset(size.width - 24f, size.height - 44f), 2f)
                }
                Text(
                    "Sign your name using your finger",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                )
            }

            TextButton(onClick = { sigStrokes.clear() }) {
                Text("Clear", color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

// 4. Exact Apple "New Smart Folder" Creator Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleSmartFolderSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, tag: String, pinned: Boolean, locked: Boolean, checklists: Boolean, attachments: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var checklists by remember { mutableStateOf(false) }
    var attachments by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Text("New Smart Folder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = {
                        onCreate(name, tag, pinned, locked, checklists, attachments)
                        onDismiss()
                    },
                    enabled = name.isNotBlank()
                ) { Text("Done", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                placeholder = { Text("Smart Folder Name") }, singleLine = true,
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = tag, onValueChange = { tag = it },
                placeholder = { Text("Filter by #tag (optional)") }, singleLine = true,
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            FilterSwitchRow("Pinned Notes Only", pinned) { pinned = it }
            FilterSwitchRow("Locked Notes Only", locked) { locked = it }
            FilterSwitchRow("Has Checklists", checklists) { checklists = it }
            FilterSwitchRow("Has Attachments / Audio", attachments) { attachments = it }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FilterSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// 5. Exact Apple "View Attachments" Dashboard
@Composable
fun AttachmentsBrowserScreen(
    notes: List<NoteEntity>,
    onBack: () -> Unit,
    onOpenNote: (NoteEntity) -> Unit
) {
    val context = LocalContext.current
    val photos = remember(notes) {
        notes.flatMap { n -> NoteJson.decodeStrings(n.attachmentsJson).map { uri -> uri to n } }
    }
    val audios = remember(notes) {
        notes.flatMap { n -> NoteJson.decodeAudio(n.audioJson).map { rec -> rec to n } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            LiquidGlassCircleButton(onClick = onBack, size = 38.dp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text("Attachments", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (photos.isEmpty() && audios.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No Attachments", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Photos, audio, and files added to your notes appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
                if (photos.isNotEmpty()) {
                    item {
                        Text("Photos (${photos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            photos.take(6).forEach { (uriStr, note) ->
                                val bmp = remember(uriStr) { OcrHelper.decodeExifAwareBitmap(context, Uri.parse(uriStr), 400) }
                                Box(
                                    modifier = Modifier.size(100.dp).clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { onOpenNote(note) }
                                ) {
                                    if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }
                if (audios.isNotEmpty()) {
                    item {
                        Text("Audio Recordings (${audios.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(audios) { (rec, note) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenNote(note) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, fontWeight = FontWeight.SemiBold)
                                Text("${rec.durationSec}s • ${note.title.ifBlank { "Untitled Note" }}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
