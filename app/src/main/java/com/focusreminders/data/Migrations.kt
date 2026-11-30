package com.focusreminders.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE reminders ADD COLUMN completedAtMillis INTEGER")
        db.execSQL(
            """
            UPDATE reminders
            SET completedAtMillis = COALESCE(createdAtMillis, triggerAtMillis)
            WHERE isDone = 1
            """.trimIndent(),
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                content TEXT NOT NULL,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notes_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                title TEXT NOT NULL,
                details TEXT NOT NULL,
                createdAtMillis INTEGER NOT NULL,
                updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent(),
        )

        val cursor = db.query("SELECT id, content, createdAtMillis, updatedAtMillis FROM notes")
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val content = cursor.getString(1) ?: ""
            val createdAt = cursor.getLong(2)
            val updatedAt = cursor.getLong(3)
            val (title, details) = splitLegacyNoteContent(content)
            db.execSQL(
                """
                INSERT INTO notes_new (id, title, details, createdAtMillis, updatedAtMillis)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf(id, title, details, createdAt, updatedAt),
            )
        }
        cursor.close()

        db.execSQL("DROP TABLE notes")
        db.execSQL("ALTER TABLE notes_new RENAME TO notes")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE reminders ADD COLUMN alertSoundUri TEXT")
    }
}