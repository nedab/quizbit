package com.nedab.quizbit.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** DAO for all DB access. Reads return [Flow] so the UI stays reactive; writes are `suspend` (run on Dispatchers.IO by the caller). */
@Dao
interface QuizDao {

    // ------------------------------------------------------------- Sets

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: QuestionSetEntity)

    @Query("SELECT * FROM sets WHERE id = :setId")
    suspend fun getSet(setId: String): QuestionSetEntity?

    @Query("SELECT * FROM sets WHERE name = :name LIMIT 1")
    suspend fun findSetByName(name: String): QuestionSetEntity?

    /** Deletes a whole set; questions and level states cascade. */
    @Query("DELETE FROM sets WHERE id = :setId")
    suspend fun deleteSet(setId: String)

    @Query("UPDATE sets SET collectionId = :collectionId WHERE id = :setId")
    suspend fun assignToCollection(setId: String, collectionId: String?)

    /** All sets incl. question count + last used, newest first – one list for the UI. */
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
     * Partial delete: deletes only the questions of a set whose level is in [levels].
     * Level states cascade along. Returns the number of deleted questions.
     */
    @Query("DELETE FROM questions WHERE setId = :setId AND id IN (SELECT questionId FROM level_states WHERE level IN (:levels))")
    suspend fun deleteQuestionsInLevels(setId: String, levels: List<Int>): Int

    // ------------------------------------------------------------- Level states

    @Query("SELECT * FROM level_states WHERE questionId = :questionId")
    suspend fun getLevelState(questionId: String): LevelStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelState(state: LevelStateEntity)

    /**
     * Records an answer: [newLevel] was computed beforehand via [nextLevel].
     * Also updates the stats counters: [correctBoost] (1/0) for accuracy and [durationMs] for the avg answer time.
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

    /** Deletes all questions of a set (for edit/replace in the editor); level states cascade. */
    @Query("DELETE FROM questions WHERE setId = :setId")
    suspend fun deleteQuestionsOfSet(setId: String)

    /** Aggregated stats of a set (for the stats card in the set detail). */
    @Query(
        "SELECT (SELECT COUNT(*) FROM questions q WHERE q.setId = :setId) AS questionCount, " +
            "COALESCE(SUM(ls.answeredCount), 0) AS answeredCount, " +
            "COALESCE(SUM(ls.correctCount), 0) AS correctCount, " +
            "COALESCE(SUM(ls.totalAnswerTimeMs), 0) AS totalAnswerTimeMs " +
            "FROM level_states ls WHERE ls.questionId IN (SELECT id FROM questions WHERE setId = :setId)"
    )
    fun observeSetStats(setId: String): Flow<SetStats>

    /** Level distribution of a set (for the L chips). */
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

    /** All collections incl. number of assigned sets – for the collections list. */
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
     * Deletes a collection – atomically. Assigned sets remain, their `collectionId` is set to null (no dangling reference).
     */
    @Transaction
    suspend fun deleteCollectionCascade(collectionId: String) {
        clearCollectionAssignments(collectionId)
        deleteCollection(collectionId)
    }

    // ------------------------------------------------------------- Import (atomar)

    /** Import incl. level states (e.g. migrated old progress) – atomic; on error the DB stays unchanged. */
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

    /** Appends new questions (+ level states) to an existing set – atomically. */
    @Transaction
    suspend fun appendQuestionsToSet(
        questions: List<QuestionEntity>,
        levels: List<LevelStateEntity>,
    ) {
        insertQuestions(questions)
        levels.forEach { upsertLevelState(it) }
    }

    /** Editor: replace all questions of a set (atomic); keep the level per question text from [oldLevelsByText]. */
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

    /** Questions by id list (to restore a paused round's queue in order). */
    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<QuestionEntity>

    /** All questions of a set as a list (one-shot, e.g. for starting a round). */
    @Query("SELECT * FROM questions WHERE setId = :setId")
    suspend fun getQuestionsOfSet(setId: String): List<QuestionEntity>

    /** Questions of a set in a given level (for the level view). */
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

    /** Questions of a set answered WRONG last time (lastCorrect = false) – for "Fehler wiederholen". */
    @Query(
        "SELECT q.* FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "WHERE q.setId = :setId AND ls.lastCorrect = 0"
    )
    fun observeWrongQuestions(setId: String): Flow<List<QuestionEntity>>

    /** Count of wrong-last-answered questions in a set (for the button label). */
    @Query(
        "SELECT COUNT(*) FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "WHERE q.setId = :setId AND ls.lastCorrect = 0"
    )
    fun observeWrongCount(setId: String): Flow<Int>

    /** Distinct topics (thema) of a set – for the topic filter chips (level view). */
    @Query("SELECT DISTINCT thema FROM questions WHERE setId = :setId ORDER BY thema")
    fun observeThemasOfSet(setId: String): Flow<List<String>>

    /** Questions of a set in a level, optionally filtered by topic ([thema] = null -> all topics). */
    @Query(
        "SELECT q.* FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "WHERE q.setId = :setId AND ls.level = :level AND (:thema IS NULL OR q.thema = :thema) ORDER BY q.text"
    )
    suspend fun getQuestionsInLevel(setId: String, level: Int, thema: String?): List<QuestionEntity>

    // ------------------------------------------------------------- Badges (global stats)

    /** Total answered questions across all sets – badge "100 answers". */
    @Query("SELECT COALESCE(SUM(answeredCount), 0) FROM level_states")
    fun observeTotalAnswered(): Flow<Int>

    /** All answer timestamps (ms) – for the per-day stats chart. */
    @Query("SELECT lastAnsweredAt FROM level_states WHERE lastAnsweredAt > 0")
    fun observeAnswerTimestamps(): Flow<List<Long>>

    /** Global stats across ALL sets (accuracy, avg time) – one-shot for the stats screen. */
    @Query(
        "SELECT COALESCE(SUM(answeredCount), 0) AS answeredCount, " +
            "COALESCE(SUM(correctCount), 0) AS correctCount, " +
            "COALESCE(SUM(totalAnswerTimeMs), 0) AS totalAnswerTimeMs, " +
            "0 AS questionCount FROM level_states"
    )
    suspend fun globalStats(): SetStats

    /** Per-guest answer timestamps (round_scores.at) – stats screen per guest. */
    @Query("SELECT at FROM round_scores WHERE profileId = :profileId")
    fun observeProfileTimestamps(profileId: String): Flow<List<Long>>

    /** Per-guest totals: rounds, correct, avg time (ms). */
    @Query(
        "SELECT COUNT(*) AS answeredCount, COALESCE(SUM(correct), 0) AS correctCount, " +
            "COALESCE(SUM(total), 0) AS questionCount, COALESCE(SUM(avgAnswerMs), 0) AS totalAnswerTimeMs " +
            "FROM round_scores WHERE profileId = :profileId"
    )
    fun observeProfileStats(profileId: String): Flow<SetStats>

    /** Löscht ALLE Tabelleninhalte (Factory-Reset, User 2026-11-30). */
    @Query("DELETE FROM round_scores")
    suspend fun deleteAllRoundScores()
    @Query("DELETE FROM level_states")
    suspend fun deleteAllLevelStates()
    @Query("DELETE FROM questions")
    suspend fun deleteAllQuestions()
    @Query("DELETE FROM sets")
    suspend fun deleteAllSets()
    @Query("DELETE FROM collections")
    suspend fun deleteAllCollections()
    @Query("DELETE FROM profiles")
    suspend fun deleteAllProfiles()

    /** Number of due questions across ALL sets (level L0–L1) – for the home-screen widget. */
    @Query("SELECT COUNT(*) FROM level_states WHERE level IN (0, 1)")
    suspend fun countDueQuestions(): Int

    /** Number of sets whose questions are ALL at L4 ("mastered") – badge "set mastered". */
    @Query(
        "SELECT COUNT(*) FROM (" +
            "  SELECT q.setId AS sid, COUNT(*) AS total, SUM(CASE WHEN ls.level = 4 THEN 1 ELSE 0 END) AS l4 " +
            "  FROM questions q JOIN level_states ls ON ls.questionId = q.id " +
            "  GROUP BY q.setId HAVING total > 0 AND l4 = total" +
            ")"
    )
    fun observeMasteredSetCount(): Flow<Int>

    // ------------------------------------------------------------- Gäste / Rangliste

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :profileId") // scores cascade
    suspend fun deleteProfile(profileId: String)

    @Query("SELECT * FROM profiles WHERE id = :profileId")
    suspend fun getProfile(profileId: String): ProfileEntity?

    @Query("SELECT * FROM profiles ORDER BY createdAt")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoundScore(score: RoundScoreEntity)

    /** Arcade leaderboard: points = sum of correct answers, sorted desc. */
    @Query(
        "SELECT p.id AS profileId, p.name AS name, " +
            "COALESCE(SUM(CAST(s.correct AS REAL) * 100 / s.total + (20 - MIN(s.avgAnswerMs / 1000.0, 20) * 2)), 0) AS points, " +
            "COUNT(s.id) AS rounds, " +
            "COALESCE(MAX(CAST(s.correct AS REAL) * 100 / s.total), 0) AS bestPct " +
            "FROM profiles p LEFT JOIN round_scores s ON s.profileId = p.id " +
            "GROUP BY p.id ORDER BY points DESC, p.createdAt ASC"
    )
    fun observeLeaderboard(): Flow<List<LeaderboardRow>>
}
