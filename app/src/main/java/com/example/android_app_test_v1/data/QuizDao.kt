package com.example.android_app_test_v1.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * DAO für alle DB-Zugriffe. Lesezugriffe liefern [Flow], damit die UI reaktiv bleibt;
 * Schreibzugriffe sind `suspend` (laufen vom Aufrufer auf Dispatchers.IO).
 */
@Dao
interface QuizDao {

    // ------------------------------------------------------------- Sets

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: QuestionSetEntity)

    @Query("SELECT * FROM sets WHERE id = :setId")
    suspend fun getSet(setId: String): QuestionSetEntity?

    @Query("SELECT * FROM sets WHERE name = :name LIMIT 1")
    suspend fun findSetByName(name: String): QuestionSetEntity?

    /** Löscht ein komplettes Set; Fragen und Level-Stände kaskadieren mit. */
    @Query("DELETE FROM sets WHERE id = :setId")
    suspend fun deleteSet(setId: String)

    @Query("UPDATE sets SET collectionId = :collectionId WHERE id = :setId")
    suspend fun assignToCollection(setId: String, collectionId: String?)

    /** Alle Sets inkl. Fragenanzahl + letzter Nutzung, neueste zuerst – eine Liste für die UI. */
    @Query(
        "SELECT s.id, s.name, s.sourceFileName, s.createdAt, s.collectionId, " +
            "(SELECT COUNT(*) FROM questions q WHERE q.setId = s.id) AS questionCount, " +
            "COALESCE((SELECT MAX(ls.lastAnsweredAt) FROM level_states ls " +
            "  JOIN questions q ON q.id = ls.questionId WHERE q.setId = s.id), 0) AS lastUsedAt " +
            "FROM sets s ORDER BY s.createdAt DESC"
    )
    fun observeSetsWithCounts(): Flow<List<SetWithCount>>

    // ------------------------------------------------------------- Fragen

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    /**
     * Teillöschung: löscht nur die Fragen eines Sets, deren Level in [levels] liegt.
     * Die Level-Stände kaskadieren mit. Liefert die Anzahl der gelöschten Fragen.
     */
    @Query("DELETE FROM questions WHERE setId = :setId AND id IN (SELECT questionId FROM level_states WHERE level IN (:levels))")
    suspend fun deleteQuestionsInLevels(setId: String, levels: List<Int>): Int

    // ------------------------------------------------------------- Level-Stände

    @Query("SELECT * FROM level_states WHERE questionId = :questionId")
    suspend fun getLevelState(questionId: String): LevelStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelState(state: LevelStateEntity)

    /**
     * Trägt eine Antwort ein: [newLevel] wurde zuvor mit [nextLevel] berechnet.
     * Zusätzlich werden die Statistik-Zähler gepflegt: [correctBoost] (1/0) für die
     * Richtigkeitsquote und [durationMs] für die Ø Antwortzeit.
     */
    @Query(
        "UPDATE level_states SET level = :newLevel, answeredCount = answeredCount + 1, lastCorrect = :correct, " +
            "correctCount = correctCount + :correctBoost, totalAnswerTimeMs = totalAnswerTimeMs + :durationMs, " +
            "lastAnsweredAt = :answeredAt WHERE questionId = :questionId"
    )
    suspend fun recordAnswer(
        questionId: String,
        newLevel: Int,
        correct: Boolean,
        correctBoost: Int,
        durationMs: Long,
        answeredAt: Long,
    )

    /** Löscht alle Fragen eines Sets (für Bearbeiten/Ersetzen im Editor); Level-Stände kaskadieren. */
    @Query("DELETE FROM questions WHERE setId = :setId")
    suspend fun deleteQuestionsOfSet(setId: String)

    /** Aggregierte Statistik eines Sets (für die Statistik-Card im Set-Detail). */
    @Query(
        "SELECT (SELECT COUNT(*) FROM questions q WHERE q.setId = :setId) AS questionCount, " +
            "COALESCE(SUM(ls.answeredCount), 0) AS answeredCount, " +
            "COALESCE(SUM(ls.correctCount), 0) AS correctCount, " +
            "COALESCE(SUM(ls.totalAnswerTimeMs), 0) AS totalAnswerTimeMs " +
            "FROM level_states ls WHERE ls.questionId IN (SELECT id FROM questions WHERE setId = :setId)"
    )
    fun observeSetStats(setId: String): Flow<SetStats>

    /** Level-Verteilung eines Sets (für die L-Chips). */
    @Query(
        "SELECT level, COUNT(*) AS count FROM level_states " +
            "WHERE questionId IN (SELECT id FROM questions WHERE setId = :setId) GROUP BY level"
    )
    fun observeLevelDistribution(setId: String): Flow<List<LevelCount>>

    // ------------------------------------------------------------- Sammlungen

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity)

    @Query("SELECT * FROM collections WHERE name = :name LIMIT 1")
    suspend fun findCollectionByName(name: String): CollectionEntity?

    /** Alle Sammlungen inkl. Anzahl zugeordneter Sets – für die Sammlungsliste. */
    @Query(
        "SELECT c.id, c.name, c.createdAt, " +
            "(SELECT COUNT(*) FROM sets s WHERE s.collectionId = c.id) AS setCount " +
            "FROM collections c ORDER BY c.name"
    )
    fun observeCollectionsWithCounts(): Flow<List<CollectionWithCount>>

    @Query("UPDATE sets SET collectionId = NULL WHERE collectionId = :collectionId")
    suspend fun clearCollectionAssignments(collectionId: String)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: String)

    /**
     * Löscht eine Sammlung – atomar. Zugeordnete Sets bleiben erhalten,
     * ihre `collectionId` wird auf null gesetzt (kein Dangling-Verweis).
     */
    @Transaction
    suspend fun deleteCollectionCascade(collectionId: String) {
        clearCollectionAssignments(collectionId)
        deleteCollection(collectionId)
    }

    // ------------------------------------------------------------- Import (atomar)

    /** Import inkl. Level-Ständen (z. B. gemigrerte alte Fortschritte) – atomar, bei Fehler bleibt die DB unverändert. */
    @Transaction
    suspend fun importSetWithLevels(
        set: QuestionSetEntity,
        questions: List<QuestionEntity>,
        levels: List<LevelStateEntity>,
    ) {
        insertSet(set)
        insertQuestions(questions)
        levels.forEach { upsertLevelState(it) }
    }

    /** Hängt neue Fragen (+ Level-Stände) an ein bestehendes Set an – atomar. */
    @Transaction
    suspend fun appendQuestionsToSet(
        questions: List<QuestionEntity>,
        levels: List<LevelStateEntity>,
    ) {
        insertQuestions(questions)
        levels.forEach { upsertLevelState(it) }
    }

    /** Editor: alle Fragen eines Sets ersetzen (atomar); Level pro Fragetext aus [oldLevelsByText] übernehmen. */
    @Transaction
    suspend fun deleteQuestionsOfSetTransaction(
        setId: String,
        newQuestions: List<QuestionEntity>,
        oldLevelsByText: Map<String, Int>,
    ) {
        deleteQuestionsOfSet(setId)
        insertQuestions(newQuestions)
        newQuestions.forEach { q ->
            upsertLevelState(LevelStateEntity(questionId = q.id, level = oldLevelsByText[q.text]?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL))
        }
    }

    /** Alle Fragen eines Sets als Liste (einmalig, z. B. für den Runden-Start). */
    @Query("SELECT * FROM questions WHERE setId = :setId")
    suspend fun getQuestionsOfSet(setId: String): List<QuestionEntity>

    /** Fragen eines Sets in einem bestimmten Level (für die Level-Ansicht). */
    @Query(
        "SELECT q.* FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "WHERE q.setId = :setId AND ls.level = :level ORDER BY q.text"
    )
    fun observeQuestionsInLevel(setId: String, level: Int): Flow<List<QuestionEntity>>

    @Query(
        "SELECT q.* FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "WHERE q.setId = :setId AND ls.level = :level ORDER BY q.text"
    )
    suspend fun getQuestionsInLevel(setId: String, level: Int): List<QuestionEntity>
}
