package com.harimu.app.feature.studios

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harimu.app.AppContainer
import com.harimu.app.R
import com.harimu.app.core.design.HariMuThemeTokens
import com.harimu.app.core.design.utilities.UtilityScreenScaffold
import com.harimu.app.core.design.utilities.UtilitySectionCard
import com.harimu.app.core.notes.NoteEntity
import com.harimu.app.core.notes.TodoEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Layar Catatan & Todo (PRD-01, Gelombang 2-I).
 *
 * Dua tab dalam satu layar: Catatan (daftar + semat) dan Todo (daftar +
 * tenggat + pengingat). Semua data tinggal di Room lokal; pengingat adalah
 * notifikasi lokal WorkManager. Hapus hanya lewat dialog konfirmasi —
 * tidak pernah otomatis. Izin notifikasi (API 33+) diminta tepat saat
 * pengguna menyalakan pengingat pertama kali; bila ditolak, todo tetap
 * tersimpan dan layar mengatakannya dengan jujur.
 */
fun createNotesTodosViewModel(container: AppContainer): NotesTodosViewModel =
    NotesTodosViewModel(repository = container.notes)

@Composable
fun NotesTodosScreen(container: AppContainer, isEnglish: Boolean, onBack: () -> Unit) {
    val viewModel = remember(container) { createNotesTodosViewModel(container) }
    NotesTodosScreen(viewModel, isEnglish, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesTodosScreen(viewModel: NotesTodosViewModel, isEnglish: Boolean, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val spacing = HariMuThemeTokens.spacing
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showTodoDialog by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var showDeleteNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showDeleteTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var notificationDenied by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationDenied = !granted
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    UtilityScreenScaffold(
        title = stringResource(R.string.notes_screen_title),
        subtitle = stringResource(R.string.notes_screen_subtitle),
        onBack = onBack,
        content = { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = spacing.md)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("notes_tab_notes"),
                        text = { Text(stringResource(R.string.notes_tab_notes)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("notes_tab_todos"),
                        text = { Text(stringResource(R.string.notes_tab_todos)) }
                    )
                }
                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = spacing.sm)
                    )
                }
                if (notificationDenied) {
                    Text(
                        text = stringResource(R.string.notes_notification_needed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = spacing.sm)
                    )
                }
                Button(
                    onClick = {
                        if (selectedTab == 0) {
                            editingNote = null
                            showNoteDialog = true
                        } else {
                            editingTodo = null
                            showTodoDialog = true
                        }
                    },
                    modifier = Modifier
                        .testTag("notes_add_button")
                        .fillMaxWidth()
                        .padding(vertical = spacing.sm)
                ) {
                    Text(
                        stringResource(
                            if (selectedTab == 0) {
                                R.string.notes_add_note
                            } else {
                                R.string.notes_add_todo
                            }
                        )
                    )
                }
                if (selectedTab == 0) {
                    if (notes.isEmpty()) {
                        Text(
                            text = stringResource(R.string.notes_empty_notes),
                            modifier = Modifier.padding(vertical = spacing.lg)
                        )
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        items(notes, key = { it.id }) { note ->
                            UtilitySectionCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                viewModel.toggleNotePin(note.id, !note.pinned)
                                            },
                                            modifier = Modifier.semantics {
                                                contentDescription = if (note.pinned) {
                                                    "Lepas sematan"
                                                } else {
                                                    "Sematkan"
                                                }
                                            }
                                        ) {
                                            Text(if (note.pinned) "★" else "☆")
                                        }
                                        TextButton(onClick = {
                                            editingNote = note
                                            showNoteDialog = true
                                        }) {
                                            Text(stringResource(R.string.notes_edit_note))
                                        }
                                        TextButton(onClick = { showDeleteNote = note }) {
                                            Text(stringResource(R.string.notes_delete))
                                        }
                                    }
                                    if (note.body.isNotBlank()) {
                                        Text(
                                            text = note.body,
                                            maxLines = 3,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (todos.isEmpty()) {
                        Text(
                            text = stringResource(R.string.notes_empty_todos),
                            modifier = Modifier.padding(vertical = spacing.lg)
                        )
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        items(todos, key = { it.id }) { todo ->
                            UtilitySectionCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = todo.done,
                                        onCheckedChange = { viewModel.setTodoDone(todo.id, it) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = todo.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (todo.done) {
                                                TextDecoration.LineThrough
                                            } else {
                                                null
                                            }
                                        )
                                        if (todo.detail.isNotBlank()) {
                                            Text(
                                                text = todo.detail,
                                                maxLines = 2,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (todo.dueAt != null) {
                                            Text(
                                                text = dueLabel(todo, dateFormat, isEnglish),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isOverdue(todo)) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                    TextButton(onClick = {
                                        editingTodo = todo
                                        showTodoDialog = true
                                    }) {
                                        Text(stringResource(R.string.notes_edit_todo))
                                    }
                                    TextButton(onClick = { showDeleteTodo = todo }) {
                                        Text(stringResource(R.string.notes_delete))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showNoteDialog) {
                NoteEditDialog(
                    note = editingNote,
                    onDismiss = { showNoteDialog = false },
                    onSave = { title, body ->
                        val current = editingNote
                        if (current == null) {
                            viewModel.addNote(title, body)
                        } else {
                            viewModel.updateNote(current.copy(title = title, body = body))
                        }
                        showNoteDialog = false
                    }
                )
            }
            if (showTodoDialog) {
                TodoEditDialog(
                    todo = editingTodo,
                    onDismiss = { showTodoDialog = false },
                    onSave = { title, detail, dueAt, remind, priority ->
                        if (remind) ensureNotificationPermission()
                        val current = editingTodo
                        if (current == null) {
                            viewModel.addTodo(title, detail, dueAt, remind, priority)
                        } else {
                            viewModel.updateTodo(
                                current.copy(
                                    title = title,
                                    detail = detail,
                                    dueAt = dueAt,
                                    remind = remind,
                                    priority = priority
                                )
                            )
                        }
                        showTodoDialog = false
                    }
                )
            }
            showDeleteNote?.let { note ->
                ConfirmDeleteDialog(
                    message = stringResource(R.string.notes_delete_message, note.title),
                    onDismiss = { showDeleteNote = null },
                    onConfirm = {
                        viewModel.deleteNote(note.id)
                        showDeleteNote = null
                    }
                )
            }
            showDeleteTodo?.let { todo ->
                ConfirmDeleteDialog(
                    message = stringResource(R.string.notes_delete_message, todo.title),
                    onDismiss = { showDeleteTodo = null },
                    onConfirm = {
                        viewModel.deleteTodo(todo.id)
                        showDeleteTodo = null
                    }
                )
            }
        }
    )
}

private fun isOverdue(todo: TodoEntity): Boolean {
    val due = todo.dueAt ?: return false
    return !todo.done && due < System.currentTimeMillis()
}

private fun dueLabel(todo: TodoEntity, format: SimpleDateFormat, isEnglish: Boolean): String {
    val due = todo.dueAt ?: return ""
    val dateText = format.format(Date(due))
    return if (isOverdue(todo)) {
        if (isEnglish) "Overdue: $dateText" else "Terlambat: $dateText"
    } else {
        dateText
    }
}

@Composable
private fun ConfirmDeleteDialog(message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.notes_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_cancel)) }
        }
    )
}

@Composable
private fun NoteEditDialog(note: NoteEntity?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var body by remember { mutableStateOf(note?.body ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (note == null) R.string.notes_add_note else R.string.notes_edit_note
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.notes_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(stringResource(R.string.notes_body_hint)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, body) }) {
                Text(stringResource(R.string.notes_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoEditDialog(
    todo: TodoEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?, Boolean, Int) -> Unit
) {
    var title by remember { mutableStateOf(todo?.title ?: "") }
    var detail by remember { mutableStateOf(todo?.detail ?: "") }
    var dueAt by remember { mutableStateOf(todo?.dueAt) }
    var remind by remember { mutableStateOf(todo?.remind ?: false) }
    var priority by remember { mutableIntStateOf(todo?.priority ?: 1) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pickedDateMillis by remember { mutableLongStateOf(todo?.dueAt ?: System.currentTimeMillis()) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (todo == null) R.string.notes_add_todo else R.string.notes_edit_todo
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.notes_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text(stringResource(R.string.notes_detail_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text(
                            dueAt?.let { dateFormat.format(Date(it)) }
                                ?: stringResource(R.string.notes_due_label)
                        )
                    }
                    if (dueAt != null) {
                        TextButton(onClick = {
                            dueAt = null
                            remind = false
                        }) {
                            Text(stringResource(R.string.notes_no_due))
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.notes_remind_label))
                    Switch(
                        checked = remind,
                        onCheckedChange = { remind = it },
                        enabled = dueAt != null
                    )
                }
                Text(stringResource(R.string.notes_priority_label))
                Row(horizontalArrangement = Arrangement.spacedBy(HariMuThemeTokens.spacing.sm)) {
                    listOf(0, 1, 2).forEach { level ->
                        FilterChip(
                            selected = priority == level,
                            onClick = { priority = level },
                            label = {
                                Text(
                                    stringResource(
                                        when (level) {
                                            0 -> R.string.notes_priority_low
                                            2 -> R.string.notes_priority_high
                                            else -> R.string.notes_priority_normal
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, detail, dueAt, remind, priority) }) {
                Text(stringResource(R.string.notes_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_cancel)) }
        }
    )
    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = pickedDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { pickedDateMillis = it }
                    showDatePicker = false
                    showTimePicker = true
                }) {
                    Text(stringResource(R.string.notes_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.notes_cancel))
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
    if (showTimePicker) {
        val calendar = Calendar.getInstance().apply { timeInMillis = pickedDateMillis }
        val timeState = rememberTimePickerState(
            initialHour = calendar.get(Calendar.HOUR_OF_DAY),
            initialMinute = calendar.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val picked = Calendar.getInstance().apply {
                        timeInMillis = pickedDateMillis
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    dueAt = picked
                    pickedDateMillis = picked
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.notes_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.notes_cancel))
                }
            }
        )
    }
}
