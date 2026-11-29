package com.nedab.quizbit.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room-Migrationen – eine pro Version. Das Schema wird nach `app/schemas/` exportiert
 * (KSP-Argument `room.schemaLocation`), neue Versionen landen dort als neue JSON-Datei.
 */

/** v1 -> v2: stats columns in `level_states` (accuracy + answer time). */
val MIGRATION_1_2 = Migration(1, 2) {
    it.execSQL("ALTER TABLE level_states ADD COLUMN correctCount INTEGER NOT NULL DEFAULT 0")
    it.execSQL("ALTER TABLE level_states ADD COLUMN totalAnswerTimeMs INTEGER NOT NULL DEFAULT 0")
}

/** v2 -> v3: `lastAnsweredAt` in `level_states` (for "last used" in the sets overview). */
val MIGRATION_2_3 = Migration(2, 3) {
    it.execSQL("ALTER TABLE level_states ADD COLUMN lastAnsweredAt INTEGER NOT NULL DEFAULT 0")
}

/** v3 -> v4: guest profiles + round scores (arcade leaderboard). */
val MIGRATION_3_4 = Migration(3, 4) {
    it.execSQL(
        "CREATE TABLE IF NOT EXISTS profiles (" +
            "id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, createdAt INTEGER NOT NULL)"
    )
    it.execSQL(
        "CREATE TABLE IF NOT EXISTS round_scores (" +
            "id TEXT NOT NULL PRIMARY KEY, profileId TEXT NOT NULL, setName TEXT NOT NULL, " +
            "correct INTEGER NOT NULL, total INTEGER NOT NULL, avgAnswerMs INTEGER NOT NULL DEFAULT 0, at INTEGER NOT NULL, " +
            "FOREIGN KEY(profileId) REFERENCES profiles(id) ON DELETE CASCADE)"
    )
    it.execSQL("CREATE INDEX IF NOT EXISTS index_round_scores_profileId ON round_scores(profileId)")
}
