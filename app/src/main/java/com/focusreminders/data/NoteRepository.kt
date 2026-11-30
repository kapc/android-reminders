package com.focusreminders.data

import kotlinx.coroutines.flow.Flow

class NoteRepository(private val dao: NoteDao) {
    fun observeAll(): Flow<List<Note>> = dao.observeAll()

    suspend fun getById(id: Long): Note? = dao.getById(id)

    suspend fun add(content: String): Long {
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Note is empty" }
        return dao.insert(Note(content = trimmed))
    }

    suspend fun update(note: Note, content: String) {
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Note is empty" }
        dao.update(
            note.copy(
                content = trimmed,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun delete(note: Note) = dao.delete(note)
}