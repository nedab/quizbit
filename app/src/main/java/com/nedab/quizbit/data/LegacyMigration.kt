package com.nedab.quizbit.data

import android.content.Context

/**
 * One-time migration of the old SharedPreferences progress (phase 0–2) into the new level system (Room).
 *
 * Old: progress in "quiz_prefs" as "id:box;…" with box 1..5 and id = "q" + text.hashCode().
 * New: level 0..4 (L0..L4) in the Room table level_states -> box 1..5 becomes L0..L4 (box - 1).
 */
object LegacyMigration {

    private const val PREFS_NAME = "quiz_prefs"
    private const val KEY_BOXES = "boxes"

    /** Reads the old box distribution as a map legacyId -> box (1..5). */
    fun readLegacyBoxes(context: Context): Map<String, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_BOXES, null)
            ?.split(';')
            ?.filter { it.contains(':') }
            ?.mapNotNull {
                val (id, box) = it.split(':', limit = 2)
                id to (box.toIntOrNull() ?: 1)
            }
            ?.toMap()
            ?: emptyMap()
    }

    /**
     * Level (0..4) for a newly imported question with text [questionText]:
     * if there is an old entry (same text -> same legacyId), its box is kept (box 1..5 -> L0..L4), else [NEW_LEVEL] (L0).
     */
    fun levelFor(questionText: String, legacyBoxes: Map<String, Int>): Int {
        val legacyId = "q${questionText.hashCode()}"
        val oldBox = legacyBoxes[legacyId] ?: return NEW_LEVEL
        return (oldBox - 1).coerceIn(0, MAX_LEVEL) // kasten 1..5 -> L0..L4
    }
}
