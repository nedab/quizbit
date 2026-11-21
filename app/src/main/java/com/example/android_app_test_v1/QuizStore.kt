package com.example.android_app_test_v1

import android.content.Context

/** Maximale Kasten-Nummer im Karteikasten-System. */
const val MAX_BOX = 5

/** Wie viele Fragen eine Runde (Session) umfasst. */
const val ROUND_SIZE = 10

/**
 * Karteikasten-Speicher (Leitner-System): Jede Frage liegt in einem Kasten 1..[MAX_BOX].
 * Richtig beantwortet -> ein Kasten hoeher (max. [MAX_BOX]); falsch -> zurueck in Kasten 1.
 * Der Fortschritt wird in SharedPreferences dauerhaft gespeichert (Format: "id:kasten;id:kasten").
 */
class QuizStore(context: Context) {
    private val prefs = context.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE)

    private val boxes: MutableMap<String, Int> = run {
        val map = mutableMapOf<String, Int>()
        prefs.getString("boxes", null)
            ?.split(';')
            ?.filter { it.contains(':') }
            ?.forEach {
                val (id, box) = it.split(':', limit = 2)
                map[id] = box.toIntOrNull()?.coerceIn(1, MAX_BOX) ?: 1
            }
        map
    }

    fun boxOf(id: String): Int = boxes[id] ?: 1

    fun recordAnswer(id: String, correct: Boolean) {
        boxes[id] = if (correct) minOf(MAX_BOX, boxOf(id) + 1) else 1
        prefs.edit()
            .putString("boxes", boxes.entries.joinToString(";") { (k, v) -> "$k:$v" })
            .apply()
    }

    /** Verteilung der Fragen auf die Kasten, z. B. fuer die Anzeige. */
    fun distribution(questions: List<Question>): Map<Int, Int> =
        (1..MAX_BOX).associateWith { box -> questions.count { boxOf(it.id) == box } }
}

/**
 * Baut die naechste Runde: Fragen aus niedrigen Kasten (viele Wiederholungen noetig)
 * kommen zuerst, innerhalb eines Kastens zufaellig, insgesamt hoechstens [ROUND_SIZE].
 */
fun buildQueue(questions: List<Question>, store: QuizStore): List<Question> =
    questions.groupBy { store.boxOf(it.id) }
        .toSortedMap()
        .flatMap { (_, qs) -> qs.shuffled() }
        .take(ROUND_SIZE)
