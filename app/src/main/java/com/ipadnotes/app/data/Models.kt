package com.ipadnotes.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

enum class PaperStyle(val label: String) {
    BLANK("Blank"),
    LINES_SMALL("Small Lines"),
    LINES_MEDIUM("Medium Lines"),
    LINES_LARGE("Large Lines"),
    GRID_SMALL("Small Grid"),
    GRID_MEDIUM("Medium Grid"),
    GRID_LARGE("Large Grid")
}

// Complete Apple PencilKit + iPadOS 26 Brush Palette
enum class ToolType(val label: String) {
    PEN("Pen"),
    FOUNTAIN_PEN("Fountain"),
    REED_PEN("Reed"),
    HIGHLIGHTER("Highlighter"),
    PENCIL("Pencil"),
    WATERCOLOR("Watercolor"),
    CRAYON("Crayon"),
    ERASER("Eraser"),
    LASSO("Lasso")
}

enum class SortOrder(val label: String) {
    DATE_EDITED("Date Edited"),
    DATE_CREATED("Date Created"),
    TITLE("Title")
}

enum class MathResultsMode(val label: String) {
    OFF("Off"),
    SUGGEST("Suggest"),
    AUTO("Auto")
}

enum class AttachmentSize(val label: String, val sizeDp: Int) {
    SMALL("Small", 84),
    MEDIUM("Medium", 140),
    LARGE("Large", 240)
}

enum class TextStylePreset(val label: String, val sizeSp: Float, val isBold: Boolean, val isMono: Boolean = false) {
    TITLE("Title", 28f, true),
    HEADING("Heading", 22f, true),
    SUBHEADING("Subheading", 18f, true),
    BODY("Body", 17f, false),
    MONOSPACED("Monospaced", 15f, false, true)
}

data class TextFormatSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val colorArgb: Long? = null
)

data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: ToolType = ToolType.PEN,
    val colorArgb: Long = 0xFF1C1C1E,
    val strokeWidth: Float = 6f,
    val alpha: Float = 1f,
    val points: List<StrokePoint> = emptyList()
)

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false
)

data class TableBlock(
    val id: String = UUID.randomUUID().toString(),
    val rows: List<List<String>> = listOf(listOf("", ""), listOf("", ""))
)

data class AudioRecordingItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Recording",
    val filePath: String,
    val durationSec: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconName: String = "folder",
    val isSmartFolder: Boolean = false,
    val smartTag: String = "",
    val smartPinned: Boolean = false,
    val smartLocked: Boolean = false,
    val smartChecklists: Boolean = false,
    val smartAttachments: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val folderId: String = "all",
    val title: String = "",
    val content: String = "",
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val lockPin: String = "",
    val paperStyle: String = PaperStyle.BLANK.name,
    val textPreset: String = TextStylePreset.BODY.name,
    val textColorArgb: Long = 0xFF1C1C1E,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isStrikethrough: Boolean = false,
    val spansJson: String = "[]",
    val strokesJson: String = "[]",
    val checklistJson: String = "[]",
    val attachmentsJson: String = "[]",
    val tablesJson: String = "[]",
    val attachmentSize: String = AttachmentSize.MEDIUM.name,
    val audioJson: String = "[]",
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object NoteJson {
    private val gson = Gson()

    fun encodeStrokes(strokes: List<DrawingStroke>): String = gson.toJson(strokes)
    fun decodeStrokes(json: String): List<DrawingStroke> = try {
        gson.fromJson(json, object : TypeToken<List<DrawingStroke>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun encodeChecklist(items: List<ChecklistItem>): String = gson.toJson(items)
    fun decodeChecklist(json: String): List<ChecklistItem> = try {
        gson.fromJson(json, object : TypeToken<List<ChecklistItem>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun encodeStrings(items: List<String>): String = gson.toJson(items)
    fun decodeStrings(json: String): List<String> = try {
        gson.fromJson(json, object : TypeToken<List<String>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun encodeSpans(spans: List<TextFormatSpan>): String = gson.toJson(spans)
    fun decodeSpans(json: String): List<TextFormatSpan> = try {
        gson.fromJson(json, object : TypeToken<List<TextFormatSpan>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun encodeTables(tables: List<TableBlock>): String = gson.toJson(tables)
    fun decodeTables(json: String): List<TableBlock> = try {
        gson.fromJson(json, object : TypeToken<List<TableBlock>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun encodeAudio(recordings: List<AudioRecordingItem>): String = gson.toJson(recordings)
    fun decodeAudio(json: String): List<AudioRecordingItem> = try {
        gson.fromJson(json, object : TypeToken<List<AudioRecordingItem>>() {}.type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun extractTags(text: String): List<String> {
        return Regex("#[A-Za-z0-9_]+").findAll(text).map { it.value.lowercase() }.distinct().toList()
    }
}
