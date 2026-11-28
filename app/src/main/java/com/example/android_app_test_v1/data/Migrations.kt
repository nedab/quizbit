package com.example.android_app_test_v1.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room-Migrationen – eine pro Version. Das Schema wird nach `app/schemas/` exportiert
 * (KSP-Argument `room.schemaLocation`), neue Versionen landen dort als neue JSON-Datei.
 */

/** v1 → v2: Statistik-Spalten in `level_states` (Richtigkeitsquote + Antwortzeit). */
val MIGRATION_1_2 = Migration(1, 2) {
    it.execSQL("ALTER TABLE level_states ADD COLUMN correctCount INTEGER NOT NULL DEFAULT 0")
    it.execSQL("ALTER TABLE level_states ADD COLUMN totalAnswerTimeMs INTEGER NOT NULL DEFAULT 0")
}

/** v2 → v3: `lastAnsweredAt` in `level_states` (für „zuletzt genutzt“ in der Sets-Übersicht). */
val MIGRATION_2_3 = Migration(2, 3) {
    it.execSQL("ALTER TABLE level_states ADD COLUMN lastAnsweredAt INTEGER NOT NULL DEFAULT 0")
}
