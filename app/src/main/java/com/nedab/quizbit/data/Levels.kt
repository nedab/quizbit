package com.nedab.quizbit.data

/**
 * Constants for the level system (L0..L4).
 *
 * L0 is the inbox for all new questions. A correct answer moves a question up one
 * level (up to max L4 = "mastered"), a wrong answer drops it back to L0.
 */

/** Number of level ranges: L0, L1, L2, L3, L4. */
const val LEVEL_COUNT = 5

/** Selectable round sizes (settings) – rounds always fill up to this size (rotation). */
val ROUND_SIZE_OPTIONS = listOf(3, 5, 10, 20) // 3 = Mikro-Runde (User 2026-11-29)

/** How many questions a round (session) contains (microlearning: short). */
const val ROUND_SIZE = 10

/** Highest level (L4). */
const val MAX_LEVEL = LEVEL_COUNT - 1

/** Starting level of every new question (L0 = inbox). */
const val NEW_LEVEL = 0

/** "Due" for the "only due questions" mode: levels L0..L1. */
const val DUE_MAX_LEVEL = 1

/**
 * Computes the next level after an answer:
 * correct -> [current] + 1 (capped at [MAX_LEVEL]), wrong -> [NEW_LEVEL] (L0).
 */
fun nextLevel(current: Int, correct: Boolean): Int =
    if (correct) minOf(MAX_LEVEL, current + 1) else NEW_LEVEL
