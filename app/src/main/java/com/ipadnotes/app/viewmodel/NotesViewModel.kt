package com.ipadnotes.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipadnotes.app.data.FolderEntity
import com.ipadnotes.app.data.MathResultsMode
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.NoteJson
import com.ipadnotes.app.data.NotesDatabase
import com.ipadnotes.app.data.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = NotesDatabase.getInstance(application).notesDao()
    private val prefs = application.getSharedPreferences("ipad_notes_preferences", android.content.Context.MODE_PRIVATE)

    private val _showWelcome = MutableStateFlow(!prefs.getBoolean("welcome_completed", false))
    val showWelcome: StateFlow<Boolean> = _showWelcome.asStateFlow()

    private val _sortNewestFirst = MutableStateFlow(prefs.getBoolean("sort_newest_first", true))
    val sortNewestFirst: StateFlow<Boolean> = _sortNewestFirst.asStateFlow()

    private val _groupByDate = MutableStateFlow(prefs.getBoolean("group_by_date", true))
    val groupByDate: StateFlow<Boolean> = _groupByDate.asStateFlow()

    private val _recentNoteIds = MutableStateFlow(prefs.getString("recent_note_ids", "")?.split(',')
        ?.filter { it.isNotBlank() } ?: emptyList())
    val recentNoteIds: StateFlow<List<String>> = _recentNoteIds.asStateFlow()

    private val _mathMode = MutableStateFlow(
        runCatching {
            MathResultsMode.valueOf(prefs.getString("math_mode", MathResultsMode.SUGGEST.name)!!)
        }.getOrDefault(MathResultsMode.SUGGEST)
    )
    val mathMode: StateFlow<MathResultsMode> = _mathMode.asStateFlow()

    private val _selectedFolderId = MutableStateFlow("all")
    val selectedFolderId: StateFlow<String> = _selectedFolderId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.DATE_EDITED)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _selectedNoteId = MutableStateFlow<String?>(null)
    val selectedNoteId: StateFlow<String?> = _selectedNoteId.asStateFlow()

    val folders: StateFlow<List<FolderEntity>> = dao.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotes: StateFlow<List<NoteEntity>> = dao.getAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNotes: StateFlow<List<NoteEntity>> = allNotes
        .map { notes -> notes.filterNot { it.isDeleted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedNotes: StateFlow<List<NoteEntity>> = allNotes
        .map { notes -> notes.filter { it.isDeleted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<String>> = allNotes
        .combine(_selectedFolderId) { notes, _ ->
            notes.flatMap { NoteJson.extractTags("${it.title} ${it.content}") }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleNotes: StateFlow<List<NoteEntity>> = combine(
        allNotes,
        folders,
        selectedFolderId,
        searchQuery,
        selectedTag
    ) { notes, folderList, folderId, query, tag ->
        val filtered = notes.filter { note ->
            val inDeletedFolder = folderId == "deleted" && note.isDeleted
            val inActiveFolder = !note.isDeleted && when (folderId) {
                "all" -> true
                "deleted" -> false
                else -> {
                    val folder = folderList.firstOrNull { it.id == folderId }
                    if (folder?.isSmartFolder == true) matchesSmartFolder(note, folder)
                    else note.folderId == folderId
                }
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                (!note.isLocked && note.content.lowercase().contains(q))
            val matchesTag = tag == null || NoteJson.extractTags("${note.title} ${note.content}").contains(tag)
            (inDeletedFolder || inActiveFolder) && matchesQuery && matchesTag
        }
        filtered
    }.combine(combine(sortOrder, sortNewestFirst) { sort, newest -> sort to newest }) { filtered, sortPreferences ->
        val (sort, newestFirst) = sortPreferences
        val sorted = when (sort) {
            SortOrder.DATE_EDITED -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            SortOrder.DATE_CREATED -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.createdAt })
            SortOrder.TITLE -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.title.lowercase() })
        }
        if (newestFirst) sorted else sorted.reversed()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeNote: StateFlow<NoteEntity?> = combine(allNotes, selectedNoteId) { notes, id ->
        notes.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            if (dao.folderCount() == 0) {
                dao.insertFolder(FolderEntity(id = "all", name = "All Notes", iconName = "notes"))
                dao.insertFolder(FolderEntity(id = "quick", name = "Quick Notes", iconName = "bolt"))
                dao.insertFolder(FolderEntity(id = "study", name = "Study", iconName = "school"))
                dao.insertFolder(FolderEntity(id = "personal", name = "Personal", iconName = "person"))
                dao.upsertNote(
                    NoteEntity(
                        folderId = "quick",
                        title = "Welcome to iPad Notes",
                        content = "Try #tags, Math Notes (type 245 * 18 =), PencilKit brushes (Pen, Fountain, Reed, Highlighter, Pencil, Watercolor, Crayon, Lasso, Ruler), Find in Note, Markdown Export, PDF Markup & Offline OCR! #welcome #tips",
                        isPinned = true
                    )
                )
            }
        }
    }

    fun selectFolder(folderId: String) {
        _selectedFolderId.value = folderId
        _selectedTag.value = null
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun updateSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun openNote(noteId: String?) {
        _selectedNoteId.value = noteId
        if (noteId != null) {
            val updated = listOf(noteId) + _recentNoteIds.value.filterNot { it == noteId }
            _recentNoteIds.value = updated.take(20)
            prefs.edit().putString("recent_note_ids", _recentNoteIds.value.joinToString(",")).apply()
        }
    }

    fun createNewNote() {
        viewModelScope.launch {
            val targetFolder = if (_selectedFolderId.value == "all") "quick" else _selectedFolderId.value
            val newNote = NoteEntity(folderId = targetFolder)
            dao.upsertNote(newNote)
            _selectedNoteId.value = newNote.id
        }
    }

    fun updateNote(note: NoteEntity) {
        viewModelScope.launch { dao.upsertNote(note) }
    }

    fun togglePin(note: NoteEntity) {
        viewModelScope.launch {
            dao.upsertNote(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun setNoteLock(note: NoteEntity, pin: String) {
        viewModelScope.launch {
            dao.upsertNote(note.copy(isLocked = pin.isNotEmpty(), lockPin = pin, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            if (_selectedNoteId.value == note.id) _selectedNoteId.value = null
            dao.deleteNote(note)
        }
    }

    fun moveNote(noteId: String, targetFolderId: String) {
        viewModelScope.launch { dao.moveNote(noteId, targetFolderId) }
    }

    fun createFolder(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { dao.insertFolder(FolderEntity(name = clean)) }
    }

    fun dismissWelcome() {
        _showWelcome.value = false
        prefs.edit().putBoolean("welcome_completed", true).apply()
    }

    fun setGroupByDate(enabled: Boolean) {
        _groupByDate.value = enabled
        prefs.edit().putBoolean("group_by_date", enabled).apply()
    }

    fun setSortNewestFirst(enabled: Boolean) {
        _sortNewestFirst.value = enabled
        prefs.edit().putBoolean("sort_newest_first", enabled).apply()
    }

    fun setMathMode(mode: MathResultsMode) {
        _mathMode.value = mode
        prefs.edit().putString("math_mode", mode.name).apply()
    }

    fun createSmartFolder(
        name: String,
        tag: String,
        pinned: Boolean,
        locked: Boolean,
        checklists: Boolean,
        attachments: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            dao.insertFolder(
                FolderEntity(
                    name = cleanName,
                    iconName = "smart",
                    isSmartFolder = true,
                    smartTag = tag.trim().removePrefix("#"),
                    smartPinned = pinned,
                    smartLocked = locked,
                    smartChecklists = checklists,
                    smartAttachments = attachments
                )
            )
        }
    }

    fun matchesSmartFolder(note: NoteEntity, folder: FolderEntity): Boolean {
        if (!folder.isSmartFolder) return false
        val tags = NoteJson.extractTags("${note.title} ${note.content}")
        if (folder.smartTag.isNotBlank() && !tags.contains("#${folder.smartTag.lowercase()}")) return false
        if (folder.smartPinned && !note.isPinned) return false
        if (folder.smartLocked && !note.isLocked) return false
        if (folder.smartChecklists && NoteJson.decodeChecklist(note.checklistJson).isEmpty()) return false
        if (folder.smartAttachments &&
            NoteJson.decodeStrings(note.attachmentsJson).isEmpty() &&
            NoteJson.decodeAudio(note.audioJson).isEmpty()
        ) return false
        return true
    }

    fun softDeleteNote(note: NoteEntity) {
        viewModelScope.launch {
            dao.upsertNote(note.copy(isDeleted = true, deletedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
            if (_selectedNoteId.value == note.id) _selectedNoteId.value = null
        }
    }

    fun restoreNote(note: NoteEntity) {
        viewModelScope.launch {
            dao.upsertNote(note.copy(isDeleted = false, deletedAt = null, updatedAt = System.currentTimeMillis()))
        }
    }

    fun batchDeleteNotes(notes: List<NoteEntity>) {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            notes.forEach { note ->
                dao.upsertNote(note.copy(isDeleted = true, deletedAt = timestamp, updatedAt = timestamp))
            }
            if (_selectedNoteId.value in notes.map { it.id }) _selectedNoteId.value = null
        }
    }

    fun emptyRecentlyDeleted() {
        viewModelScope.launch {
            deletedNotes.value.forEach { dao.deleteNote(it) }
        }
    }

    fun restoreAllDeleted() {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            deletedNotes.value.forEach { note ->
                dao.upsertNote(note.copy(isDeleted = false, deletedAt = null, updatedAt = timestamp))
            }
        }
    }
}
