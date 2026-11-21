package com.example.android_app_test_v1.data

import kotlinx.coroutines.flow.Flow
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
