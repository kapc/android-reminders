package com.focusreminders.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusreminders.R
import com.focusreminders.data.Note
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(viewModel: NotesViewModel) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var showComposer by remember { mutableStateOf(false) }
    val appVersion = rememberAppVersionName()

    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftDetails by rememberSaveable { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    val isEditing = editingNote != null

    val noteEmptyError = stringResource(R.string.note_empty_error)
    val feedbackSaved = stringResource(R.string.feedback_saved)
    val noteAdded = stringResource(R.string.note_added)
    val feedbackDeleted = stringResource(R.string.feedback_deleted)

    fun showBrief(message: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    fun showError(message: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
        }
    }

    val composerVisible = showComposer || isEditing

    fun clearComposer() {
        draftTitle = ""
        draftDetails = ""
        editingNote = null
        showComposer = false
        focusManager.clearFocus()
    }

    LaunchedEffect(Unit) {
        showComposer = false
        editingNote = null
        focusManager.clearFocus()
    }

    fun save() {
        val title = draftTitle.trim()
        val details = draftDetails.trim()
        if (title.isEmpty() && details.isEmpty()) {
            showError(noteEmptyError)
            return
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (isEditing) {
            viewModel.update(
                note = editingNote!!,
                title = title,
                details = details,
                onSuccess = {
                    clearComposer()
                    showBrief(feedbackSaved)
                },
                onError = { showError(it) },
            )
        } else {
            viewModel.add(
                title = title,
                details = details,
                onSuccess = {
                    clearComposer()
                    showBrief(noteAdded)
                },
                onError = { showError(it) },
            )
        }
    }

    fun startEdit(note: Note) {
        editingNote = note
        showComposer = true
        draftTitle = note.title
        draftDetails = note.details
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.notes_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    Text(
                        text = "v$appVersion",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            AnimatedVisibility(visible = !composerVisible) {
                ExtendedFloatingActionButton(
                    onClick = { showComposer = true },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(R.string.new_note)) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (notes.isNotEmpty()) {
                item(key = "header") {
                    Text(
                        text = stringResource(R.string.section_notes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    )
                }
            } else if (!composerVisible) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.notes_empty_state),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    )
                }
            }

            items(notes, key = { "note-${it.id}" }) { note ->
                AnimatedVisibility(
                    visible = editingNote?.id != note.id,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut(),
                ) {
                    NoteCard(
                        note = note,
                        onEdit = { startEdit(note) },
                        onDelete = {
                            viewModel.delete(note)
                            showBrief(feedbackDeleted)
                        },
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                    )
                }
            }

            if (composerVisible) {
                item(key = "composer") {
                    NoteComposer(
                        title = draftTitle,
                        details = draftDetails,
                        onTitleChange = { draftTitle = it },
                        onDetailsChange = { draftDetails = it },
                        isEditing = isEditing,
                        onSave = ::save,
                        onCancelEdit = { clearComposer() },
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteComposer(
    title: String,
    details: String,
    onTitleChange: (String) -> Unit,
    onDetailsChange: (String) -> Unit,
    isEditing: Boolean,
    onSave: () -> Unit,
    onCancelEdit: () -> Unit,
) {
    val titleFocusRequester = remember { FocusRequester() }
    val detailsFocusRequester = remember { FocusRequester() }

    val voiceTitlePrompt = stringResource(R.string.voice_input_note_title)
    val voiceDetailsPrompt = stringResource(R.string.voice_input_note_details)
    val voiceLabel = stringResource(R.string.voice_input)
    val startTitleVoice = rememberVoiceInputHandler(voiceTitlePrompt) { spoken ->
        onTitleChange(VoiceInput.merge(title, spoken, multiline = false))
    }
    val startDetailsVoice = rememberVoiceInputHandler(voiceDetailsPrompt) { spoken ->
        onDetailsChange(VoiceInput.merge(details, spoken, multiline = true))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (isEditing) {
                    stringResource(R.string.edit_note)
                } else {
                    stringResource(R.string.new_note_hint)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester),
                placeholder = {
                    Text(
                        text = stringResource(R.string.note_title_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { runCatching { detailsFocusRequester.requestFocus() } },
                ),
                trailingIcon = {
                    VoiceInputMicButton(
                        onClick = startTitleVoice,
                        contentDescription = voiceLabel,
                    )
                },
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = details,
                onValueChange = onDetailsChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(detailsFocusRequester)
                    .heightIn(min = 140.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.note_details_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = false,
                minLines = 6,
                maxLines = Int.MAX_VALUE,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    // None = Enter inserts a newline instead of treating it as "Done".
                    imeAction = ImeAction.None,
                ),
                trailingIcon = {
                    VoiceInputMicButton(
                        onClick = startDetailsVoice,
                        contentDescription = voiceLabel,
                    )
                },
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onCancelEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isEditing) R.string.save else R.string.add_note),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayTitle = note.title.ifBlank {
        note.details.lineSequence().firstOrNull().orEmpty().take(60).ifBlank { "Untitled" }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
            )
            if (note.details.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = note.details,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}