package com.focusreminders.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

fun splitLegacyNoteContent(content: String): Pair<String, String> {
    val trimmed = content.trim()
    if (trimmed.isEmpty()) return "" to ""
    val lineBreak = trimmed.indexOf('\n')
    return if (lineBreak < 0) {
        trimmed to ""
    } else {
        trimmed.substring(0, lineBreak).trim() to trimmed.substring(lineBreak + 1).trim()
    }
}