package com.nedab.quizbit.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A question set – created by importing a file (CSV/JSON) or via the built-in sample sets. IDs are UUIDs so re-imports are detected. */
@Entity(tableName = "sets")
data class QuestionSetEntity(
    @PrimaryKey val id: String,          // UUID
    val name: String,                    // Anzeigename, z. B. Dateiname ohne Endung
    val sourceFileName: String,          // original file name
    val createdAt: Long,                 // Zeitstempel des Imports (Millis)
    val collectionId: String? = null,    // null = keiner Sammlung zugeordnet
)

/** A collection that groups several sets (e.g. "School", "Hobbies"). */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,          // UUID
    val name: String,
    val createdAt: Long,
)

/** A single question within a set. [options] is stored as a JSON string via TypeConverter (see [Converters]). [thema] is the optional topic within the set (CSV column "Thema", default "Allgemein"). */
@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = QuestionSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE, // deleting a set cascades to its questions
        ),
    ],
    indices = [Index("setId")],
)
data class QuestionEntity(
    @PrimaryKey val id: String,          // UUID
    val setId: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,               // 0-based index into [options]
    val thema: String = "Allgemein",
)

/**
 * Learning state of a question in the level system: [level] 0..4 = L0..L4.
 * Cascade-deleted together with the question.
 *
 * Also carries the statistics counters (since DB v2): [correctCount] and
 * [totalAnswerTimeMs] – the basis for accuracy and avg answer time per set.
 */
@Entity(
    tableName = "level_states",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("questionId")],
)
data class LevelStateEntity(
    @PrimaryKey val questionId: String,
    val level: Int = NEW_LEVEL,          // 0..4 = L0..L4
    val answeredCount: Int = 0,
    val lastCorrect: Boolean? = null,
    val correctCount: Int = 0,          // correct attempts (stats)
    val totalAnswerTimeMs: Long = 0,     // sum of answer times in ms (stats)
    val lastAnsweredAt: Long = 0,        // last answered at (for "last used" in the sets overview)
)

/**
 * Aggregated stats of a set (SQL: SUM over the level states of its questions).
 * [correctQuote] and [avgAnswerMs] are derived values for the display.
 */
data class SetStats(
    val questionCount: Int,
    val answeredCount: Int,   // beantwortete Versuche gesamt
    val correctCount: Int,    // davon richtig
    val totalAnswerTimeMs: Long,
) {
    /** Anteil richtiger Antworten (0..1); 0 wenn noch keine Antwort gegeben wurde. */
    val correctQuote: Float get() = if (answeredCount == 0) 0f else correctCount.toFloat() / answeredCount
    /** Durchschnittliche Antwortzeit in ms; 0 wenn noch keine Antwort gegeben wurde. */
    val avgAnswerMs: Long get() = if (answeredCount == 0) 0L else totalAnswerTimeMs / answeredCount
}

/** One row of a set's level distribution (SQL: GROUP BY level). */
data class LevelCount(
    val level: Int,
    val count: Int,
)

/** Collection incl. number of assigned sets – for the collections list (one Flow query, see [QuizDao]). */
data class CollectionWithCount(
    val id: String,
    val name: String,
    val createdAt: Long,
    val setCount: Int,
)

/** Set incl. question count + last used – for the set list/overview (one Flow query, see [QuizDao]). */
data class SetWithCount(
    val id: String,
    val name: String,
    val sourceFileName: String,
    val createdAt: Long,
    val collectionId: String?,
    val questionCount: Int,
    val lastUsedAt: Long = 0,            // MAX(level_states.lastAnsweredAt) – 0 = never played
)

/**
 * A guest profile ("Gast-Konto") – local only, deletable. Shares the question sets with everyone
 * but keeps its own game state (round scores → leaderboard). User feature 2026-11-29.
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String, // UUID
    val name: String,
    val createdAt: Long,
)

/** One finished quiz round of a profile – the points for the arcade leaderboard. */
@Entity(
    tableName = "round_scores",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE, // deleting a guest deletes its scores
        ),
    ],
    indices = [Index("profileId")],
)
data class RoundScoreEntity(
    @PrimaryKey val id: String, // UUID
    val profileId: String,
    val setName: String,
    val correct: Int,
    val total: Int,
    val avgAnswerMs: Long,   // für den Zeitbonus (User 2026-11-29)
    val at: Long,
)

/** One leaderboard row: profile + points (sum of round scores) + rounds + best accuracy %. */
data class LeaderboardRow(
    val profileId: String,
    val name: String,
    val points: Int,
    val rounds: Int,
    val bestPct: Int,
)
