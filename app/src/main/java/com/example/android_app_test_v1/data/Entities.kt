package com.example.android_app_test_v1.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Ein Fragen-Set – entsteht durch den Import einer Datei (CSV/JSON) oder über die
 * Beispielfragen. IDs sind UUIDs, damit ein erneuter Import erkannt werden kann.
 */
@Entity(tableName = "sets")
data class QuestionSetEntity(
    @PrimaryKey val id: String,          // UUID
    val name: String,                    // Anzeigename, z. B. Dateiname ohne Endung
    val sourceFileName: String,          // ursprünglicher Dateiname
    val createdAt: Long,                 // Zeitstempel des Imports (Millis)
    val collectionId: String? = null,    // null = keiner Sammlung zugeordnet
)

/**
 * Eine Sammlung, der mehrere Sets zugeordnet werden können (z. B. „Schule“, „Hobbys“).
 */
@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,          // UUID
    val name: String,
    val createdAt: Long,
)

/**
 * Eine einzelne Frage innerhalb eines Sets.
 * [options] wird per TypeConverter als JSON-String gespeichert (siehe [Converters]).
 * [thema] ist das optionale Thema innerhalb des Sets (CSV-Spalte „Thema“, Default „Allgemein“).
 */
@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = QuestionSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE, // Set löschen -> seine Fragen werden mitgelöscht
        ),
    ],
    indices = [Index("setId")],
)
data class QuestionEntity(
    @PrimaryKey val id: String,          // UUID
    val setId: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,               // 0-basierter Index in [options]
    val thema: String = "Allgemein",
)

/**
 * Lernstand einer Frage im Level-System: [level] 0..4 entspricht L0..L4.
 * Wird zusammen mit der Frage kaskadiert gelöscht.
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
)

/** Eine Zeile der Level-Verteilung eines Sets (SQL: GROUP BY level). */
data class LevelCount(
    val level: Int,
    val count: Int,
)

/** Sammlung inkl. Anzahl zugeordneter Sets – für die Sammlungsliste (ein Flow-Query, siehe [QuizDao]). */
data class CollectionWithCount(
    val id: String,
    val name: String,
    val createdAt: Long,
    val setCount: Int,
)

/** Set inkl. Fragenanzahl – für die Setliste (ein einziges Flow-Query, siehe [QuizDao]). */
data class SetWithCount(
    val id: String,
    val name: String,
    val sourceFileName: String,
    val createdAt: Long,
    val collectionId: String?,
    val questionCount: Int,
)
