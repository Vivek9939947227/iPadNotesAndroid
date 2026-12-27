package com.ipadnotes.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipadnotes.app.data.FolderEntity
import com.ipadnotes.app.data.NoteEntity
import com.ipadnotes.app.data.SortOrder
import com.ipadnotes.app.ui.theme.LiquidGlassCircleButton
import com.ipadnotes.app.ui.theme.LiquidGlassPill
import com.ipadnotes.app.viewmodel.NotesViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PhonePane { FOLDERS, NOTES_LIST }

@Composable
fun MainNotesScreen(viewModel: NotesViewModel) {
    val context = LocalContext.current
    val folders by viewModel.folders.collectAsState()
    val allNotes by viewModel.allNotes.collectAsState()
    val notes by viewModel.visibleNotes.collectAsState()
    val allTags by viewModel.allTags.collectAsState()
    val selectedFolderId by viewModel.selectedFolderId.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val activeNote by viewModel.activeNote.collectAsState()

    val isTabletLayout = LocalConfiguration.current.screenWidthDp >= 700
    var phonePane by remember { mutableStateOf(PhonePane.NOTES_LIST) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var movingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var lockingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var unlockingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var isGridView by remember { mutableStateOf(false) }

    val folderCounts = remember(allNotes, folders) {
        folders.associate { f -> f.id to if (f.id == "all") allNotes.size else allNotes.count { it.folderId == f.id } }
    }

    fun requestOpenNote(note: NoteEntity) {
        if (note.isLocked && note.lockPin.isNotEmpty()) unlockingNote = note
        else viewModel.openNote(note.id)
    }

    if (isTabletLayout) {
        Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            AppleFolderSidebar(
                folders = folders, folderCounts = folderCounts, allTags = allTags,
                selectedFolderId = selectedFolderId, selectedTag = selectedTag,
                onSelectFolder = { viewModel.selectFolder(it) },
                onSelectTag = { viewModel.selectTag(it) },
                onCreateFolderClick = { showNewFolderDialog = true },
                modifier = Modifier.width(240.dp).fillMaxHeight()
            )
            Box(Modifier.width(0.5.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)))
            AppleNotesListPane(
                folderTitle = selectedTag ?: (folders.firstOrNull { it.id == selectedFolderId }?.name ?: "All Notes"),
                notes = notes, selectedNoteId = activeNote?.id, searchQuery = searchQuery,
                sortOrder = sortOrder, isGridView = isGridView, showBackToFolders = false,
                onBackToFolders = {}, onToggleGrid = { isGridView = !isGridView },
                onSortChange = viewModel::updateSortOrder, onSearchChange = viewModel::updateSearch,
                onOpenNote = ::requestOpenNote, onCreateNote = viewModel::createNewNote,
                onPinNote = viewModel::togglePin, onLockNote = { lockingNote = it },
                onDeleteNote = viewModel::deleteNote, onMoveNoteRequest = { movingNote = it },
                modifier = Modifier.width(320.dp).fillMaxHeight()
            )
            Box(Modifier.width(0.5.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)))
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (activeNote != null) {
                    NoteEditorScreen(note = activeNote!!, showBackButton = false, onBack = {}, onUpdateNote = viewModel::updateNote)
                } else {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                        Text("No Note Selected", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    } else {
        when {
            activeNote != null -> NoteEditorScreen(
                note = activeNote!!, showBackButton = true,
                onBack = { viewModel.openNote(null); phonePane = PhonePane.NOTES_LIST },
                onUpdateNote = viewModel::updateNote
            )
            phonePane == PhonePane.FOLDERS -> AppleFolderSidebar(
                folders = folders, folderCounts = folderCounts, allTags = allTags,
                selectedFolderId = selectedFolderId, selectedTag = selectedTag,
                onSelectFolder = { viewModel.selectFolder(it); phonePane = PhonePane.NOTES_LIST },
                onSelectTag = { viewModel.selectTag(it); phonePane = PhonePane.NOTES_LIST },
                onCreateFolderClick = { showNewFolderDialog = true },
                modifier = Modifier.fillMaxSize()
            )
            else -> AppleNotesListPane(
                folderTitle = selectedTag ?: (folders.firstOrNull { it.id == selectedFolderId }?.name ?: "All Notes"),
                notes = notes, selectedNoteId = null, searchQuery = searchQuery,
                sortOrder = sortOrder, isGridView = isGridView, showBackToFolders = true,
                onBackToFolders = { phonePane = PhonePane.FOLDERS }, onToggleGrid = { isGridView = !isGridView },
                onSortChange = viewModel::updateSortOrder, onSearchChange = viewModel::updateSearch,
                onOpenNote = ::requestOpenNote, onCreateNote = viewModel::createNewNote,
                onPinNote = viewModel::togglePin, onLockNote = { lockingNote = it },
                onDeleteNote = viewModel::deleteNote, onMoveNoteRequest = { movingNote = it },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, placeholder = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(12.dp)) },
            confirmButton = { TextButton(onClick = { viewModel.createFolder(folderName); showNewFolderDialog = false }) { Text("Save", fontWeight = FontWeight.SemiBold) } },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    movingNote?.let { noteToMove ->
        AlertDialog(
            onDismissRequest = { movingNote = null },
            title = { Text("Move Note", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    val targets = folders.filter { it.id != "all" }
                    targets.forEachIndexed { index, folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.moveNote(noteToMove.id, folder.id); movingNote = null }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(folderIconFor(folder.iconName), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(folder.name, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (index < targets.lastIndex) HorizontalDivider(modifier = Modifier.padding(start = 46.dp), thickness = 0.5.dp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { movingNote = null }) { Text("Cancel") } }
        )
    }

    lockingNote?.let { target ->
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { lockingNote = null },
            title = { Text(if (target.isLocked) "Remove Lock" else "Lock Note with PIN", fontWeight = FontWeight.Bold) },
            text = {
                if (target.isLocked) Text("Remove PIN lock from this note?")
                else OutlinedTextField(value = pinInput, onValueChange = { pinInput = it.take(6) }, placeholder = { Text("Enter 4-digit PIN") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (target.isLocked) viewModel.setNoteLock(target, "")
                    else if (pinInput.length >= 4) viewModel.setNoteLock(target, pinInput)
                    else Toast.makeText(context, "Enter at least 4 digits", Toast.LENGTH_SHORT).show()
                    lockingNote = null
                }) { Text(if (target.isLocked) "Unlock" else "Lock") }
            },
            dismissButton = { TextButton(onClick = { lockingNote = null }) { Text("Cancel") } }
        )
    }

    unlockingNote?.let { locked ->
        var pinTry by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { unlockingNote = null },
            title = { Text("Locked Note", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = pinTry, onValueChange = { pinTry = it.take(6) }, placeholder = { Text("Enter PIN to view") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (pinTry == locked.lockPin) { viewModel.openNote(locked.id); unlockingNote = null }
                    else Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                }) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { unlockingNote = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AppleFolderSidebar(
    folders: List<FolderEntity>,
    folderCounts: Map<String, Int>,
    allTags: List<String>,
    selectedFolderId: String,
    selectedTag: String?,
    onSelectFolder: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onCreateFolderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Folders", style = MaterialTheme.typography.displaySmall)
            LiquidGlassCircleButton(onClick = onCreateFolderClick, size = 38.dp) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = "New Folder", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Text("On My Device", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            folders.forEachIndexed { index, folder ->
                val selected = folder.id == selectedFolderId && selectedTag == null
                Row(
                    modifier = Modifier.fillMaxWidth().background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectFolder(folder.id) }.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(folderIconFor(folder.iconName), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(folder.name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("${folderCounts[folder.id] ?: 0}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                }
                if (index < folders.lastIndex) HorizontalDivider(modifier = Modifier.padding(start = 48.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }

        if (allTags.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text("Tags", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                allTags.forEach { tag ->
                    val active = selectedTag == tag
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSelectTag(tag) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(tag, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleNotesListPane(
    folderTitle: String,
    notes: List<NoteEntity>,
    selectedNoteId: String?,
    searchQuery: String,
    sortOrder: SortOrder,
    isGridView: Boolean,
    showBackToFolders: Boolean,
    onBackToFolders: () -> Unit,
    onToggleGrid: () -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onCreateNote: () -> Unit,
    onPinNote: (NoteEntity) -> Unit,
    onLockNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onMoveNoteRequest: (NoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val pinnedNotes = remember(notes) { notes.filter { it.isPinned } }
    val unpinnedNotes = remember(notes) { notes.filterNot { it.isPinned } }
    val groupedUnpinned = remember(unpinnedNotes) { groupNotesByDate(unpinnedNotes) }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (showBackToFolders) {
                    Row(modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onBackToFolders).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Folders", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Folders", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                    }
                } else Spacer(Modifier.width(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        LiquidGlassCircleButton(onClick = { sortMenuExpanded = true }, size = 36.dp) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort Notes", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(order.label, fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { sortMenuExpanded = false; onSortChange(order) }
                                )
                            }
                        }
                    }
                    LiquidGlassCircleButton(onClick = onToggleGrid, size = 36.dp) {
                        Icon(if (isGridView) Icons.Filled.ViewList else Icons.Filled.GridView, contentDescription = "Toggle View", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(folderTitle, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(bottom = 12.dp))

            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        AppleGalleryCard(note, { onOpenNote(note) }, { onPinNote(note) }, { onLockNote(note) }, { onMoveNoteRequest(note) }, { onDeleteNote(note) })
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    if (pinnedNotes.isNotEmpty()) {
                        item(key = "section_pinned") {
                            AppleGroupedNoteSection("Pinned", pinnedNotes, selectedNoteId, onOpenNote, onPinNote, onLockNote, onMoveNoteRequest, onDeleteNote)
                        }
                    }
                    groupedUnpinned.forEach { (sectionLabel, sectionNotes) ->
                        item(key = "section_$sectionLabel") {
                            AppleGroupedNoteSection(sectionLabel, sectionNotes, selectedNoteId, onOpenNote, onPinNote, onLockNote, onMoveNoteRequest, onDeleteNote)
                        }
                    }
                }
            }
        }

        // Authentic iPadOS 26 Bottom Floating Liquid Glass Search Bar + Compose Button
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassPill(modifier = Modifier.weight(1f), cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) Text("Search ${notes.size} Notes", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            inner()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp).clickable { onSearchChange("") })
                    }
                }
            }
            LiquidGlassCircleButton(onClick = onCreateNote, size = 46.dp) {
                Icon(Icons.Filled.EditNote, contentDescription = "New Note", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun AppleGroupedNoteSection(
    header: String,
    notes: List<NoteEntity>,
    selectedNoteId: String?,
    onOpenNote: (NoteEntity) -> Unit,
    onPinNote: (NoteEntity) -> Unit,
    onLockNote: (NoteEntity) -> Unit,
    onMoveNoteRequest: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit
) {
    Column {
        Text(header, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            notes.forEachIndexed { index, note ->
                AppleNoteRow(note, note.id == selectedNoteId, { onOpenNote(note) }, { onPinNote(note) }, { onLockNote(note) }, { onMoveNoteRequest(note) }, { onDeleteNote(note) })
                if (index < notes.lastIndex) HorizontalDivider(modifier = Modifier.padding(start = 18.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppleNoteRow(
    note: NoteEntity, isSelected: Boolean,
    onClick: () -> Unit, onPin: () -> Unit, onLock: () -> Unit, onMove: () -> Unit, onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val timeText = remember(note.updatedAt) { formatAppleListTime(note.updatedAt) }
    val preview = remember(note.content, note.isLocked) {
        if (note.isLocked) "Locked" else note.content.replace("\n", " ").trim().ifBlank { "No additional text" }
    }

    Box {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = { menuExpanded = true })
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.isLocked) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                }
                Text(note.title.ifBlank { "New Note" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(timeText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(text = { Text(if (note.isPinned) "Unpin Note" else "Pin Note") }, leadingIcon = { Icon(Icons.Filled.PushPin, null, tint = MaterialTheme.colorScheme.primary) }, onClick = { menuExpanded = false; onPin() })
            DropdownMenuItem(text = { Text(if (note.isLocked) "Remove Lock" else "Lock Note") }, leadingIcon = { Icon(if (note.isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock, null) }, onClick = { menuExpanded = false; onLock() })
            DropdownMenuItem(text = { Text("Move to Folder") }, leadingIcon = { Icon(Icons.Filled.DriveFileMove, null) }, onClick = { menuExpanded = false; onMove() })
            DropdownMenuItem(text = { Text("Delete", color = Color(0xFFFF3B30)) }, leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Color(0xFFFF3B30)) }, onClick = { menuExpanded = false; onDelete() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppleGalleryCard(
    note: NoteEntity, onClick: () -> Unit, onPin: () -> Unit, onLock: () -> Unit, onMove: () -> Unit, onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val timeText = remember(note.updatedAt) { formatAppleListTime(note.updatedAt) }
    Box {
        Column(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { menuExpanded = true }), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth().height(135.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
                if (note.isLocked) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.Center).size(32.dp))
                } else {
                    Column {
                        Text(note.title.ifBlank { "New Note" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(note.content.ifBlank { "Empty note" }, fontSize = 11.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(note.title.ifBlank { "New Note" }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(timeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(text = { Text(if (note.isPinned) "Unpin" else "Pin") }, onClick = { menuExpanded = false; onPin() })
            DropdownMenuItem(text = { Text(if (note.isLocked) "Unlock" else "Lock") }, onClick = { menuExpanded = false; onLock() })
            DropdownMenuItem(text = { Text("Move") }, onClick = { menuExpanded = false; onMove() })
            DropdownMenuItem(text = { Text("Delete", color = Color(0xFFFF3B30)) }, onClick = { menuExpanded = false; onDelete() })
        }
    }
}

private fun folderIconFor(name: String): ImageVector = when (name) {
    "notes" -> Icons.Filled.Description; "bolt" -> Icons.Filled.Bolt
    "school" -> Icons.Filled.School; "person" -> Icons.Filled.Person
    else -> Icons.Filled.Folder
}

private fun formatAppleListTime(timestamp: Long): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    return if (now.get(Calendar.YEAR) == cal.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
    } else SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(timestamp))
}

private fun groupNotesByDate(notes: List<NoteEntity>): List<Pair<String, List<NoteEntity>>> {
    val now = System.currentTimeMillis()
    val dayMs = 24L * 60L * 60L * 1000L
    val today = mutableListOf<NoteEntity>(); val prev7 = mutableListOf<NoteEntity>()
    val prev30 = mutableListOf<NoteEntity>(); val earlier = mutableListOf<NoteEntity>()
    notes.forEach { n ->
        val age = now - n.updatedAt
        when { age < dayMs -> today.add(n); age < 7 * dayMs -> prev7.add(n); age < 30 * dayMs -> prev30.add(n); else -> earlier.add(n) }
    }
    return buildList {
        if (today.isNotEmpty()) add("Today" to today)
        if (prev7.isNotEmpty()) add("Previous 7 Days" to prev7)
        if (prev30.isNotEmpty()) add("Previous 30 Days" to prev30)
        if (earlier.isNotEmpty()) add("Earlier" to earlier)
    }
}
