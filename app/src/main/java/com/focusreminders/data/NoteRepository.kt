package com.focusreminders.data

import kotlinx.coroutines.flow.Flow

class NoteRepository(private val dao: NoteDao) {
    fun observeAll(): Flow<List<Note>> = dao.observeAll()

    suspend fun getById(id: Long): Note? = dao.getById(id)

    suspend fun add(title: String, details: String): Long {
        val trimmedTitle = title.trim()
        val trimmedDetails = details.trim()
        require(trimmedTitle.isNotEmpty() || trimmedDetails.isNotEmpty()) { "Note is empty" }
        return dao.insert(Note(title = trimmedTitle, details = trimmedDetails))
    }

    suspend fun update(note: Note, title: String, details: String) {
        val trimmedTitle = title.trim()
        val trimmedDetails = details.trim()
        require(trimmedTitle.isNotEmpty() || trimmedDetails.isNotEmpty()) { "Note is empty" }
        dao.update(
            note.copy(
                title = trimmedTitle,
                details = trimmedDetails,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun delete(note: Note) = dao.delete(note)
}