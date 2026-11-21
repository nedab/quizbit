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

    @Query("SELECT * FROM sets ORDER BY createdAt DESC")
    fun observeSets(): Flow<List<QuestionSetEntity>>

    @Query("SELECT * FROM sets WHERE id = :setId")
    suspend fun getSet(setId: String): QuestionSetEntity?

    @Query("SELECT * FROM sets WHERE name = :name LIMIT 1")
    suspend fun findSetByName(name: String): QuestionSetEntity?

    /** Löscht ein komplettes Set; Fragen und Level-Stände kaskadieren mit. */
    @Query("DELETE FROM sets WHERE id = :setId")
    suspend fun deleteSet(setId: String)

    @Query("UPDATE sets SET collectionId = :collectionId WHERE id = :setId")
    suspend fun assignToCollection(setId: String, collectionId: String?)

    @Query("SELECT COUNT(*) FROM questions WHERE setId = :setId")
    fun observeQuestionCount(setId: String): Flow<Int>

    /** Alle Sets inkl. Fragenanzahl, neueste zuerst – eine Liste für die UI. */
    @Query(
        "SELECT s.id, s.name, s.sourceFileName, s.createdAt, s.collectionId, " +
            "(SELECT COUNT(*) FROM questions q WHERE q.setId = s.id) AS questionCount " +
            "FROM sets s ORDER BY s.createdAt DESC"
    )
    fun observeSetsWithCounts(): Flow<List<SetWithCount>>

    // ------------------------------------------------------------- Fragen

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Query("SELECT * FROM questions WHERE setId = :setId ORDER BY text")
    fun observeQuestionsOfSet(setId: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE setId = :setId AND id IN (SELECT questionId FROM level_states WHERE level IN (:levels))")
    suspend fun getQuestionsInLevels(setId: String, levels: List<Int>): List<QuestionEntity>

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

    /** Trägt eine Antwort ein: [newLevel] wurde zuvor mit [nextLevel] berechnet. */
    @Query(
        "UPDATE level_states SET level = :newLevel, answeredCount = answeredCount + 1, lastCorrect = :correct " +
            "WHERE questionId = :questionId"
    )
    suspend fun recordAnswer(questionId: String, newLevel: Int, correct: Boolean)

    /** Level-Verteilung eines Sets (für die L-Chips). */
    @Query(
        "SELECT level, COUNT(*) AS count FROM level_states " +
            "WHERE questionId IN (SELECT id FROM questions WHERE setId = :setId) GROUP BY level"
    )
    fun observeLevelDistribution(setId: String): Flow<List<LevelCount>>

    // ------------------------------------------------------------- Sammlungen

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity)

    @Query("SELECT * FROM collections ORDER BY name")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: String)

    // ------------------------------------------------------------- Import (atomar)

    /** Importiert Set + Fragen in einer Transaktion – bei Fehler bleibt die DB unverändert. */
    @Transaction
    suspend fun importSet(set: QuestionSetEntity, questions: List<QuestionEntity>) {
        insertSet(set)
        insertQuestions(questions)
    }

    /** Import inkl. Level-Ständen (z. B. gemigrerte alte Fortschritte) – atomar. */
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

    /** Alle Fragen eines Sets als Liste (einmalig, z. B. für den Runden-Start). */
    @Query("SELECT * FROM questions WHERE setId = :setId")
    suspend fun getQuestionsOfSet(setId: String): List<QuestionEntity>
}
