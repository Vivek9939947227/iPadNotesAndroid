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

enum class ToolType(val label: String) {
    PEN("Pen"),
    HIGHLIGHTER("Highlighter"),
    PENCIL("Pencil"),
    ERASER("Eraser")
}

enum class TextStylePreset(val label: String, val sizeSp: Float, val isBold: Boolean, val isMono: Boolean = false) {
    TITLE("Title", 28f, true),
    HEADING("Heading", 22f, true),
    SUBHEADING("Subheading", 18f, true),
    BODY("Body", 16f, false),
    MONOSPACED("Monospaced", 15f, false, true)
}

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

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconName: String = "folder",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val folderId: String = "all",
    val title: String = "",
    val content: String = "",
    val isPinned: Boolean = false,
    val paperStyle: String = PaperStyle.BLANK.name,
    val textPreset: String = TextStylePreset.BODY.name,
    val textColorArgb: Long = 0xFF1C1C1E,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isStrikethrough: Boolean = false,
    val strokesJson: String = "[]",
    val checklistJson: String = "[]",
    val attachmentsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object NoteJson {
    private val gson = Gson()

    fun encodeStrokes(strokes: List<DrawingStroke>): String = gson.toJson(strokes)

    fun decodeStrokes(json: String): List<DrawingStroke> = try {
        val type = object : TypeToken<List<DrawingStroke>>() {}.type
        gson.fromJson<List<DrawingStroke>>(json, type) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun encodeChecklist(items: List<ChecklistItem>): String = gson.toJson(items)

    fun decodeChecklist(json: String): List<ChecklistItem> = try {
        val type = object : TypeToken<List<ChecklistItem>>() {}.type
        gson.fromJson<List<ChecklistItem>>(json, type) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    fun encodeStrings(items: List<String>): String = gson.toJson(items)

    fun decodeStrings(json: String): List<String> = try {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(json, type) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}
