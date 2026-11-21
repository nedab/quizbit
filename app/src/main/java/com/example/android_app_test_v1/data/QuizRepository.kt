package com.example.android_app_test_v1.data

import com.example.android_app_test_v1.Question
import com.example.android_app_test_v1.ROUND_SIZE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Zentrales Repository (Data-Layer): kapselt alle DB-Zugriffe hinter einem Interface,
 * damit ViewModels/Domain testbar bleiben (MockK kann das Repository mocken).
 *
 * Alle Schreibzugriffe sind `suspend` und gehören auf `Dispatchers.IO` – das Repository
 * selbst wechselt den Dispatcher nicht; der Aufrufer (ViewModel via viewModelScope auf Main)
 * sollte DB-Calls in `withContext(Dispatchers.IO)` legen oder suspend-Calls direkt nutzen
 * (Room suspend-APIs wechseln intern auf den IO-Executor).
 */
@Singleton
class QuizRepository @Inject constructor(
    private val dao: QuizDao,
) {

    // ------------------------------------------------------------- Sets

    fun observeSets(): Flow<List<QuestionSetEntity>> = dao.observeSets()

    /** Sets inkl. Fragenanzahl als Stream (eine Liste für die Setliste). */
    fun observeSetsWithCounts(): Flow<List<SetWithCount>> = dao.observeSetsWithCounts()

    /**
     * Importiert eine geparste Datei als neues Set.
     * [legacyBoxes] ist die alte SharedPreferences-Box-Verteilung (siehe [LegacyMigration]),
     * damit re-importierte Fragen ihren alten Lernstand behalten.
     * Duplikat (gleicher Set-Name) → [ImportOutcome.Conflict], ohne etwas zu schreiben.
     */
    suspend fun importText(
        content: String,
        fileName: String,
        legacyBoxes: Map<String, Int> = emptyMap(),
    ): ImportOutcome {
        return when (val parsed = QuestionParser.parse(content, fileName)) {
        is ParseResult.Error -> ImportOutcome.Invalid(parsed.message)
        is ParseResult.Success -> {
            val existing = findSetByName(parsed.setName)
            if (existing != null) return ImportOutcome.Conflict(existing.id, existing.name)

            val setId = UUID.randomUUID().toString()
            val set = QuestionSetEntity(
                id = setId,
                name = parsed.setName,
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
            // Level-Stände anlegen: gemigrerte alte Werte übernehmen, sonst L0
            val levels = parsed.questions.zip(questions).map { (pq, qe) ->
                LevelStateEntity(
                    questionId = qe.id,
                    level = LegacyMigration.levelFor(pq.text, legacyBoxes),
                )
            }
            dao.importSetWithLevels(set, questions, levels)
            ImportOutcome.Imported(setId, parsed.setName, questions.size, parsed.warnings)
        }
        }
    }

    /**
     * Baut die nächste Runde für ein Set: Fragen aus niedrigen Leveln zuerst
     * (innerhalb eines Levels zufällig), max. [ROUND_SIZE] Fragen.
     */
    suspend fun startRound(setId: String): List<Question> {
        val entities = dao.getQuestionsOfSet(setId)
        return entities
            .map { it to (dao.getLevelState(it.id)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL) }
            .groupBy { it.second }
            .toSortedMap()
            .flatMap { (_, pairs) -> pairs.shuffled().map { it.first } }
            .take(ROUND_SIZE)
            .map { it.toDomain() }
    }

    private fun QuestionEntity.toDomain() = Question(
        id = id, text = text, options = options, correctIndex = correctIndex,
    )

    suspend fun findSetByName(name: String): QuestionSetEntity? = dao.findSetByName(name)

    fun observeQuestionCount(setId: String): Flow<Int> = dao.observeQuestionCount(setId)

    /** Atomarer Import: Set + alle Fragen in einer Transaktion. */
    suspend fun importSet(set: QuestionSetEntity, questions: List<QuestionEntity>) =
        dao.importSet(set, questions)

    /** Löscht ein komplettes Set (Fragen + Level-Stände kaskadieren). */
    suspend fun deleteSet(setId: String) = dao.deleteSet(setId)

    /**
     * Teillöschung: löscht nur die Fragen eines Sets, deren Level in [levels] liegt.
     * @return Anzahl der gelöschten Fragen
     */
    suspend fun deleteQuestionsInLevels(setId: String, levels: List<Int>): Int =
        dao.deleteQuestionsInLevels(setId, levels)

    suspend fun assignToCollection(setId: String, collectionId: String?) =
        dao.assignToCollection(setId, collectionId)

    // ------------------------------------------------------------- Fragen

    fun observeQuestionsOfSet(setId: String): Flow<List<QuestionEntity>> =
        dao.observeQuestionsOfSet(setId)

    suspend fun getQuestionsInLevels(setId: String, levels: List<Int>): List<QuestionEntity> =
        dao.getQuestionsInLevels(setId, levels)

    // ------------------------------------------------------------- Level-System

    /** Aktuelles Level einer Frage; unbekannte Fragen gelten als L0 (neu). */
    suspend fun levelOf(questionId: String): Int =
        dao.getLevelState(questionId)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL

    /** Antwort eintragen und neues Level berechnen (richtig -> +1 bis L4, falsch -> L0). */
    suspend fun recordAnswer(questionId: String, correct: Boolean) {
        val current = levelOf(questionId)
        dao.recordAnswer(questionId, nextLevel(current, correct), correct)
    }

    /** Level-Verteilung eines Sets für die L-Chips (L0..L4 mit Anzahl). */
    fun observeLevelDistribution(setId: String): Flow<List<LevelCount>> =
        dao.observeLevelDistribution(setId)

    // ------------------------------------------------------------- Sammlungen

    fun observeCollections(): Flow<List<CollectionEntity>> = dao.observeCollections()

    suspend fun insertCollection(collection: CollectionEntity) = dao.insertCollection(collection)

    suspend fun deleteCollection(collectionId: String) = dao.deleteCollection(collectionId)
}
