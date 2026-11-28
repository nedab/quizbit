package com.example.android_app_test_v1.data

/**
 * Konstanten für das Level-System (L0..L4).
 *
 * L0 ist das Sammelbecken für alle neuen Fragen. Richtig beantwortet steigt eine Frage
 * eine Stufe auf (bis max. L4 = „sitzt"), falsch beantwortet fällt sie zurück auf L0.
 */

/** Anzahl der Level-Bereiche: L0, L1, L2, L3, L4. */
const val LEVEL_COUNT = 5

/** Wie viele Fragen eine Runde (Session) umfasst (Microlearning: kurz). */
const val ROUND_SIZE = 10

/** Höchstes Level (L4). */
const val MAX_LEVEL = LEVEL_COUNT - 1

/** Start-Level jeder neuen Frage (L0 = Sammelbecken). */
const val NEW_LEVEL = 0

/** „Fällig" für den Modus „nur fällige Fragen üben": Level L0..L1. */
const val DUE_MAX_LEVEL = 1

/**
 * Berechnet das nächste Level nach einer Antwort:
 * richtig -> [current] + 1 (gedeckelt auf [MAX_LEVEL]), falsch -> [NEW_LEVEL] (L0).
 */
fun nextLevel(current: Int, correct: Boolean): Int =
    if (correct) minOf(MAX_LEVEL, current + 1) else NEW_LEVEL
