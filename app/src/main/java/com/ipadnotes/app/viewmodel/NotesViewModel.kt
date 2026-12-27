package com.ipadnotes.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ipadnotes.app.data.FolderEntity
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.NoteJson
import com.ipadnotes.app.data.NotesDatabase
import com.ipadnotes.app.data.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = NotesDatabase.getInstance(application).notesDao()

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

    val allTags: StateFlow<List<String>> = allNotes
        .combine(_selectedFolderId) { notes, _ ->
            notes.flatMap { NoteJson.extractTags("${it.title} ${it.content}") }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleNotes: StateFlow<List<NoteEntity>> = combine(
        allNotes,
        selectedFolderId,
        searchQuery,
        selectedTag,
        sortOrder
    ) { notes, folderId, query, tag, sort ->
        val filtered = notes.filter { note ->
            val matchesFolder = folderId == "all" || note.folderId == folderId
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                (!note.isLocked && note.content.lowercase().contains(q))
            val matchesTag = tag == null || NoteJson.extractTags("${note.title} ${note.content}").contains(tag)
            matchesFolder && matchesQuery && matchesTag
        }
        when (sort) {
            SortOrder.DATE_EDITED -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            SortOrder.DATE_CREATED -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenByDescending { it.createdAt })
            SortOrder.TITLE -> filtered.sortedWith(compareByDescending<NoteEntity> { it.isPinned }.thenBy { it.title.lowercase() })
        }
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
}
