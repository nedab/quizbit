package com.example.android_app_test_v1.data

import com.example.android_app_test_v1.model.Question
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
    private val settingsRepository: SettingsRepository,
) {

    // ------------------------------------------------------------- Sets

    /** Sets inkl. Fragenanzahl als Stream (eine Liste für die Setliste). */
    fun observeSetsWithCounts(): Flow<List<SetWithCount>> = dao.observeSetsWithCounts()

    /**
     * Importiert eine geparste Datei als neues Set.
     * [legacyBoxes] ist die alte SharedPreferences-Box-Verteilung (siehe [LegacyMigration]),
     * damit re-importierte Fragen ihren alten Lernstand behalten.
     * [setNameOverride] überschreibt den Set-Namen aus der Datei (Import-Vorschau: Nutzer hat ihn editiert).
     * Duplikat (gleicher Set-Name) → [ImportOutcome.Conflict], ohne etwas zu schreiben.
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
            // Level-Stände anlegen: gemigrerte alte Werte übernehmen, sonst L0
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
     * Baut die nächste Runde für ein Set: Fragen aus niedrigen Leveln zuerst
     * (innerhalb eines Levels zufällig), max. [ROUND_SIZE] Fragen.
     * [onlyDue] = true → nur „fällige" Fragen (L0..[DUE_MAX_LEVEL]), sonst alle.
     */
    suspend fun startRound(setId: String, onlyDue: Boolean = false): List<Question> {
        val entities = dao.getQuestionsOfSet(setId)
        return entities
            .map { it to (dao.getLevelState(it.id)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL) }
            .filter { !onlyDue || it.second <= DUE_MAX_LEVEL }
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

    /** Lädt Set + alle Fragen (z. B. für den Export) – null, wenn das Set nicht mehr existiert. */
    suspend fun loadSetWithQuestions(setId: String): Pair<QuestionSetEntity, List<QuestionEntity>>? {
        val set = dao.getSet(setId) ?: return null
        return set to dao.getQuestionsOfSet(setId)
    }

    /** Löscht ein komplettes Set (Fragen + Level-Stände kaskadieren). */
    suspend fun deleteSet(setId: String) = dao.deleteSet(setId)

    /**
     * Speichert ein im Editor erstelltes/bearbeitetes Set (Set-Name + Fragen).
     * Bei Bearbeitung (setId != null): Fragen werden ersetzt; Level-Stände bleiben für Fragen
     * mit gleichem Text erhalten (wie beim Re-Import), neue Fragen starten auf L0.
     * @return setId des gespeicherten Sets
     */
    suspend fun saveEditedSet(
        setId: String?,
        name: String,
        questions: List<ParsedQuestion>,
    ): String {
        require(questions.isNotEmpty()) { "mindestens eine Frage nötig" }
        require(name.isNotBlank()) { "Set-Name darf nicht leer sein" }
        val id = setId ?: UUID.randomUUID().toString()
        val existing = dao.getSet(id)
        if (existing == null) {
            dao.importSetWithLevels(
                QuestionSetEntity(id = id, name = name.trim(), sourceFileName = "editor", createdAt = System.currentTimeMillis()),
                questions.map { it.toEntity(id) },
                questions.map { LevelStateEntity(questionId = it.toEntity(id).id) },
            )
        } else {
            // alte Level-Stände pro Fragetext merken, dann Fragen ersetzen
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
     * Teillöschung: löscht nur die Fragen eines Sets, deren Level in [levels] liegt.
     * @return Anzahl der gelöschten Fragen
     */
    suspend fun deleteQuestionsInLevels(setId: String, levels: List<Int>): Int =
        dao.deleteQuestionsInLevels(setId, levels)

    suspend fun assignToCollection(setId: String, collectionId: String?) =
        dao.assignToCollection(setId, collectionId)

    // ------------------------------------------------------------- Level-System

    /** Aktuelles Level einer Frage; unbekannte Fragen gelten als L0 (neu). */
    suspend fun levelOf(questionId: String): Int =
        dao.getLevelState(questionId)?.level?.coerceIn(0, MAX_LEVEL) ?: NEW_LEVEL

    /**
     * Antwort eintragen und neues Level berechnen (richtig -> +1 bis L4, falsch -> L0).
     * [durationMs] ist die Antwortzeit (gemessen vom Anzeigen der Frage bis zum Tippen)
     * und fließt in die Statistik (Ø Antwortzeit) ein.
     */
    suspend fun recordAnswer(questionId: String, correct: Boolean, durationMs: Long) {
        val current = levelOf(questionId)
        dao.recordAnswer(
            questionId, nextLevel(current, correct), correct,
            if (correct) 1 else 0, durationMs, System.currentTimeMillis(),
        )
        // Streak zählt nur, wenn wirklich etwas zu lernen war (Frage noch nicht auf L4 „sitzt“)
        settingsRepository.markStudied(learnedSomething = current < MAX_LEVEL)
    }

    /** Statistik eines Sets (Antworten, Richtig-Quote, Ø Antwortzeit) – reaktiv. */
    fun observeSetStats(setId: String): Flow<SetStats> = dao.observeSetStats(setId)

    /** Level-Verteilung eines Sets für die L-Chips (L0..L4 mit Anzahl). */
    fun observeLevelDistribution(setId: String): Flow<List<LevelCount>> =
        dao.observeLevelDistribution(setId)

    /** Fragen eines Sets in einem Level (Level-Ansicht) – reaktiv und einmalig. */
    fun observeQuestionsInLevel(setId: String, level: Int): Flow<List<QuestionEntity>> =
        dao.observeQuestionsInLevel(setId, level)

    suspend fun getQuestionsInLevel(setId: String, level: Int): List<QuestionEntity> =
        dao.getQuestionsInLevel(setId, level)

    /**
     * Ersetzt ein vorhandenes Set durch den neuen Import („Ersetzen" im Konflikt-Dialog):
     * altes Set wird gelöscht (Fragen + Level-Stände kaskadieren), dann [content] neu importiert.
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
     * Ergänzt ein vorhandenes Set um die Fragen aus [content] („Ergänzen" im Konflikt-Dialog).
     * Duplikat-Erkennung per Fragetext: Fragen, die es im Set schon gibt, werden übersprungen
     * und als Warnung gemeldet. [ImportOutcome.Imported.questionCount] = Anzahl neuer Fragen.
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

    /** Alle Sammlungen inkl. Set-Anzahl als Stream (Sammlungsliste + Filter-Chips). */
    fun observeCollectionsWithCounts(): Flow<List<CollectionWithCount>> = dao.observeCollectionsWithCounts()

    suspend fun findCollectionByName(name: String): CollectionEntity? = dao.findCollectionByName(name)

    suspend fun insertCollection(collection: CollectionEntity) = dao.insertCollection(collection)

    /** Löscht eine Sammlung; zugeordnete Sets bleiben erhalten (ihre collectionId wird null). */
    suspend fun deleteCollectionCascade(collectionId: String) = dao.deleteCollectionCascade(collectionId)
}
