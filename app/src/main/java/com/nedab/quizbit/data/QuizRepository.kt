package com.nedab.quizbit.data

import androidx.room.Transaction

import com.nedab.quizbit.model.Question
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central repository (data layer): wraps all DB access behind an interface so
 * ViewModels/domain stay testable (MockK can mock the repository).
 *
 * All writes are `suspend` and belong on `Dispatchers.IO` – the repository itself does not
 * switch dispatchers; the caller (ViewModel via viewModelScope on Main) should wrap DB calls
 * in `withContext(Dispatchers.IO)` or use suspend calls directly (Room suspend APIs switch to
 * the IO executor internally).
 */
@Singleton
class QuizRepository @Inject constructor(
    private val dao: QuizDao,
    private val settingsRepository: SettingsRepository,
) {

    // ------------------------------------------------------------- Sets

    /** Sets incl. question count as a stream (one list for the set list). */
    fun observeSetsWithCounts(): Flow<List<SetWithCount>> = dao.observeSetsWithCounts()

    /**
     * Imports a parsed file as a new set.
     * [legacyBoxes] is the old SharedPreferences box distribution (see [LegacyMigration]) so
     * re-imported questions keep their old learning state.
     * [setNameOverride] overrides the set name from the file (import preview: user edited it).
     * Duplicate (same set name) -> [ImportOutcome.Conflict], nothing is written.
     */
    suspend fun importText(
        content: String,
        fileName: String,
        legacyBoxes: Map<String, Int> = emptyMap(),
        setNameOverride: String? = null,
    ): ImportOutcome {
        return when (val parsed = QuestionParser.parse(content, fileName)) {
        is ParseResult.Error -> ImportOutcome.Invalid(parsed.message)
        is ParseResult.Success -> {
            val setName = setNameOverride?.trim()?.ifBlank { null } ?: parsed.setName
            val existing = findSetByName(setName)
            if (existing != null) return ImportOutcome.Conflict(existing.id, existing.name)

            val setId = UUID.randomUUID().toString()
            val set = QuestionSetEntity(
                id = setId,
                name = setName,
                sourceFileName = fileName,
                createdAt = System.currentTimeMillis(),
            )
            val questions = parsed.questions.map { q ->
                QuestionEntity(
                    id = UUID.randomUUID().toString(),
                    setId = setId,
                    text = q.text,
                    options = q.options,
                    correctIndex = q.correctIndex,
                    thema = q.thema,
                )
            }
            // create level states: keep migrated old values, else L0
            val levels = parsed.questions.zip(questions).map { (pq, qe) ->
                LevelStateEntity(
                    questionId = qe.id,
                    level = LegacyMigration.levelFor(pq.text, legacyBoxes),
                )
            }
            dao.importSetWithLevels(set, questions, levels)
            ImportOutcome.Imported(setId, setName, questions.size, parsed.warnings)
        }
        }
    }

    /**
     * Builds the next round for a set: questions from low levels first (random within a level),
     * max [ROUND_SIZE] questions. [onlyDue] = true -> only "due" questions (L0..[DUE_MAX_LEVEL]), else all.
     */
    suspend fun startRound(setId: String, onlyDue: Boolean = false, size: Int = ROUND_SIZE, wrongOnly: Boolean = false): List<Question> {
        val entities = dao.getQuestionsOfSet(setId)
        // low levels first (L0..L4), shuffled within a level; "onlyDue" keeps L0..L1
        var pool = entities
        if (wrongOnly) pool = dao.observeWrongQuestions(setId).first().ifEmpty { emptyList() }
        val ordered = pool
            .map { it to (dao.getLevelState(it.id)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL) }
            .filter { !onlyDue || it.second <= DUE_MAX_LEVEL }
            .groupBy { it.second }
            .toSortedMap()
            .flatMap { (_, pairs) -> pairs.shuffled().map { it.first } }
        val roundSize = size.coerceAtLeast(1)
        if (ordered.isEmpty()) return emptyList()
        // fewer questions than ROUND_SIZE -> rotate (res shuffled per cycle) instead of a short round
        // (user request 2026-11-28: small sets should still fill a round)
        val result = mutableListOf<QuestionEntity>()
        while (result.size < roundSize) {
            result.addAll(ordered.shuffled().take(roundSize - result.size))
        }
        return result.map { it.toDomain() }
    }

    private fun QuestionEntity.toDomain() = Question(
        id = id, text = text, options = options, correctIndex = correctIndex,
    )

    suspend fun findSetByName(name: String): QuestionSetEntity? = dao.findSetByName(name)

    /** Loads set + all questions (e.g. for export) – null if the set no longer exists. */
    suspend fun loadSetWithQuestions(setId: String): Pair<QuestionSetEntity, List<QuestionEntity>>? {
        val set = dao.getSet(setId) ?: return null
        return set to dao.getQuestionsOfSet(setId)
    }

    /** Deletes a whole set (questions + level states cascade). */
    suspend fun deleteSet(setId: String) = dao.deleteSet(setId)

    /**
     * Saves a set created/edited in the editor (set name + questions).
     * When editing (setId != null): questions are replaced; level states are kept for questions
     * with the same text (like re-import), new questions start at L0.
     * @return setId of the saved set
     */
    suspend fun saveEditedSet(
        setId: String?,
        name: String,
        questions: List<ParsedQuestion>,
    ): String {
        require(questions.isNotEmpty()) { "mindestens eine Frage nötig" }
        require(name.isNotBlank()) { "Set-Name darf nicht leer sein" }
        val safeName = name.trim().take(QuestionParser.MAX_FIELD_CHARS)
        val id = setId ?: UUID.randomUUID().toString()
        val existing = dao.getSet(id)
        if (existing == null) {
            dao.importSetWithLevels(
                QuestionSetEntity(id = id, name = safeName, sourceFileName = "editor", createdAt = System.currentTimeMillis()),
                questions.map { it.toEntity(id) },
                questions.map { LevelStateEntity(questionId = it.toEntity(id).id) },
            )
        } else {
            // remember old level states per question text, then replace the questions
            val oldLevels = dao.getQuestionsOfSet(id).associate { it.text to (dao.getLevelState(it.id)?.level ?: NEW_LEVEL) }
            dao.deleteQuestionsOfSetTransaction(id, questions.map { it.toEntity(id) }, oldLevels)
        }
        return id
    }

    private fun ParsedQuestion.toEntity(setId: String) = QuestionEntity(
        id = UUID.randomUUID().toString(),
        setId = setId,
        text = text,
        options = options,
        correctIndex = correctIndex,
        thema = thema,
    )

    /**
     * Partial delete: deletes only the questions of a set whose level is in [levels].
     * @return number of deleted questions
     */
    suspend fun deleteQuestionsInLevels(setId: String, levels: List<Int>): Int =
        dao.deleteQuestionsInLevels(setId, levels)

    suspend fun assignToCollection(setId: String, collectionId: String?) =
        dao.assignToCollection(setId, collectionId)

    // ------------------------------------------------------------- Level-System

    /** Current level of a question; unknown questions count as L0 (new). */
    suspend fun levelOf(questionId: String): Int =
        dao.getLevelState(questionId)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL

    /**
     * Records an answer and computes the new level (correct -> +1 up to L4, wrong -> L0).
     * [durationMs] is the answer time (measured from showing the question to tapping)
     * and feeds the stats (avg answer time).
     */
    suspend fun recordAnswer(questionId: String, correct: Boolean, durationMs: Long) {
        val current = levelOf(questionId)
        dao.recordAnswer(
            questionId, nextLevel(current, correct), correct,
            if (correct) 1 else 0, durationMs, System.currentTimeMillis(),
        )
        // streak only counts if there was actually something to learn (question not yet at L4 "mastered")
        settingsRepository.markStudied(learnedSomething = current < MAX_LEVEL)
    }

    /** Stats of a set (answers, accuracy, avg answer time) – reactive. */
    fun observeSetStats(setId: String): Flow<SetStats> = dao.observeSetStats(setId)

    /** Level distribution of a set for the L chips (L0..L4 with count). */
    fun observeLevelDistribution(setId: String): Flow<List<LevelCount>> =
        dao.observeLevelDistribution(setId)

    /** Questions of a set in a given level (level view) – reactive and one-shot. */
    /** Questions by ids (restores a paused round queue). */
    suspend fun getQuestionsByIds(ids: List<String>): List<QuestionEntity> = dao.getQuestionsByIds(ids)

    /** Wrong-last-answered questions of a set (Fehler wiederholen). */
    fun observeWrongQuestions(setId: String): Flow<List<QuestionEntity>> = dao.observeWrongQuestions(setId)

    /** Count of wrong-last-answered questions in a set (button label). */
    fun observeWrongCount(setId: String): Flow<Int> = dao.observeWrongCount(setId)

    fun observeQuestionsInLevel(setId: String, level: Int): Flow<List<QuestionEntity>> =
        dao.observeQuestionsInLevel(setId, level)

    suspend fun getQuestionsInLevel(setId: String, level: Int, thema: String? = null): List<QuestionEntity> =
        dao.getQuestionsInLevel(setId, level, thema)

    /** Distinct topics of a set (for the topic filter chips). */
    fun observeThemasOfSet(setId: String): Flow<List<String>> = dao.observeThemasOfSet(setId)

    /** Total answered questions across all sets (badge stats). */
    fun observeTotalAnswered(): Flow<Int> = dao.observeTotalAnswered()

    /** Per-guest answer timestamps (round scores). */
    fun observeProfileTimestamps(profileId: String): Flow<List<Long>> = dao.observeProfileTimestamps(profileId)

    /** Per-guest stats (rounds/correct/avg time). */
    fun observeProfileStats(profileId: String): Flow<SetStats> = dao.observeProfileStats(profileId)

    /** All answer timestamps (for the per-day stats chart). */
    fun observeAnswerTimestamps(): Flow<List<Long>> = dao.observeAnswerTimestamps()

    /** Global stats across all sets (accuracy + avg answer time) – one-shot. */
    suspend fun globalStats(): SetStats = dao.globalStats()

    /** Number of fully mastered sets (all questions at L4, badge stats). */
    fun observeMasteredSetCount(): Flow<Int> = dao.observeMasteredSetCount()

    /**
     * Replaces an existing set with the new import ("Replace" in the conflict dialog):
     * the old set is deleted (questions + level states cascade), then [content] is imported fresh.
     */
    suspend fun replaceSet(
        existingSetId: String,
        content: String,
        fileName: String,
        legacyBoxes: Map<String, Int> = emptyMap(),
    ): ImportOutcome {
        dao.deleteSet(existingSetId)
        return importText(content, fileName, legacyBoxes)
    }

    /**
     * Appends the questions from [content] to an existing set ("Append" in the conflict dialog).
     * Duplicate detection by question text: questions already in the set are skipped and reported
     * as a warning. [ImportOutcome.Imported.questionCount] = number of new questions.
     */
    suspend fun appendToSet(
        existingSetId: String,
        content: String,
        fileName: String,
        legacyBoxes: Map<String, Int> = emptyMap(),
    ): ImportOutcome {
        return when (val parsed = QuestionParser.parse(content, fileName)) {
            is ParseResult.Error -> ImportOutcome.Invalid(parsed.message)
            is ParseResult.Success -> {
                val existingTexts = dao.getQuestionsOfSet(existingSetId).map { it.text }.toHashSet()
                val warnings = parsed.warnings.toMutableList()
                val fresh = parsed.questions.filter { q ->
                    if (q.text in existingTexts) {
                        warnings.add("„${q.text.take(50)}“ gibt es schon im Set – übersprungen.")
                        false
                    } else true
                }
                if (fresh.isEmpty()) {
                    return ImportOutcome.Imported(existingSetId, parsed.setName, 0, warnings)
                }
                val questions = fresh.map { q ->
                    QuestionEntity(
                        id = UUID.randomUUID().toString(),
                        setId = existingSetId,
                        text = q.text,
                        options = q.options,
                        correctIndex = q.correctIndex,
                        thema = q.thema,
                    )
                }
                val levels = fresh.zip(questions).map { (pq, qe) ->
                    LevelStateEntity(
                        questionId = qe.id,
                        level = LegacyMigration.levelFor(pq.text, legacyBoxes),
                    )
                }
                dao.appendQuestionsToSet(questions, levels)
                ImportOutcome.Imported(existingSetId, parsed.setName, fresh.size, warnings)
            }
        }
    }

    // ------------------------------------------------------------- Sammlungen

    /** All collections incl. set count as a stream (collections list + filter chips). */
    fun observeCollectionsWithCounts(): Flow<List<CollectionWithCount>> = dao.observeCollectionsWithCounts()

    suspend fun findCollectionByName(name: String): CollectionEntity? = dao.findCollectionByName(name)

    suspend fun insertCollection(collection: CollectionEntity) = dao.insertCollection(collection)

    /** Deletes a collection; assigned sets remain (their collectionId is set to null). */
    suspend fun deleteCollectionCascade(collectionId: String) = dao.deleteCollectionCascade(collectionId)

    // ------------------------------------------------------------- Gäste / Rangliste (2026-11-29)

    /** All guest profiles (reactive). */
    fun observeProfiles(): Flow<List<ProfileEntity>> = dao.observeProfiles()

    /** Creates a guest profile and returns it. */
    suspend fun addProfile(name: String): ProfileEntity {
        val p = ProfileEntity(id = UUID.randomUUID().toString(), name = name.trim(), createdAt = System.currentTimeMillis())
        dao.insertProfile(p)
        return p
    }

    /** Deletes a guest profile (its round scores cascade). */
    suspend fun deleteProfile(profileId: String) {
        dao.deleteProfile(profileId)
        if (settingsRepository.activeProfileId.first() == profileId) settingsRepository.setActiveProfile(null)
    }

    /** Arcade leaderboard (points = correct answers), sorted desc. */
    fun observeLeaderboard(): Flow<List<LeaderboardRow>> = dao.observeLeaderboard()

    /** Records a finished round for the active profile (leaderboard points). */
    suspend fun recordRoundScore(setName: String, correct: Int, total: Int, avgAnswerMs: Long = 0) {
        val profileId = settingsRepository.activeProfileId.first() ?: return
        dao.insertRoundScore(
            RoundScoreEntity(
                id = UUID.randomUUID().toString(),
                profileId = profileId,
                setName = setName,
                correct = correct,
                total = total,
                avgAnswerMs = avgAnswerMs,
                at = System.currentTimeMillis(),
            )
        )
    }

    /** Exportiert ALLE Sets als eine ZIP in den Cache (Backup/Weitergabe via ShareSheet). */
    suspend fun exportAllBackup(context: android.content.Context): java.io.File {
        val sets = dao.observeSetsWithCounts().first()
        val pairs = sets.mapNotNull { swc ->
            dao.getSet(swc.id)?.let { it to dao.getQuestionsOfSet(swc.id) }
        }
        return Backup.exportAllZip(context, pairs)
    }

    /**
     * Default-Gast „Du“ (Gerätebesitzer:in): beim ersten Start automatisch angelegt + aktiv,
     * wenn noch keine Profile existieren (User 2026-11-30).
     */
    suspend fun ensureDefaultProfile() {
        if (dao.observeProfiles().first().isEmpty()) {
            val p = addProfile("Du")
            settingsRepository.setActiveProfile(p.id)
        }
    }

    /** Gast umbenennen (User 2026-11-30). */
    suspend fun renameProfile(profileId: String, newName: String) {
        dao.getProfile(profileId)?.let { dao.insertProfile(it.copy(name = newName.trim().take(40).ifBlank { it.name })) }
    }

    /** Löscht ALLE App-Daten (Sets, Fortschritt, Gäste, Sammlungen) – Factory-Reset (User 2026-11-30). */
    @Transaction
    suspend fun wipeAllData() {
        dao.deleteAllRoundScores(); dao.deleteAllLevelStates(); dao.deleteAllQuestions()
        dao.deleteAllSets(); dao.deleteAllCollections(); dao.deleteAllProfiles()
    }
}
