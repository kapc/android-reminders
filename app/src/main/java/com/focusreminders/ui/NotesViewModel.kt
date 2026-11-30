package com.focusreminders.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusreminders.data.AppDatabase
import com.focusreminders.data.Note
import com.focusreminders.data.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NoteRepository(AppDatabase.get(application).noteDao())

    val notes: StateFlow<List<Note>> = repository.observeAll()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(title: String, details: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repository.add(title, details) }
                onSuccess()
            }.onFailure { onError(it.message ?: "Could not save") }
        }
    }

    fun update(
        note: Note,
        title: String,
        details: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repository.update(note, title, details) }
                onSuccess()
            }.onFailure { onError(it.message ?: "Could not save") }
        }
    }

    fun delete(note: Note) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.delete(note) }
        }
    }
}