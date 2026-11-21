package com.example.android_app_test_v1.data

import android.content.Context

/**
 * Einmalige Migration des alten SharedPreferences-Fortschritts (Phase 0–2)
 * in das neue Level-System (Room).
 *
 * Alt: Fortschritt in "quiz_prefs" als "id:kasten;…" mit kasten 1..5 und id = "q" + text.hashCode().
 * Neu: Level 0..4 (L0..L4) in der Room-Tabelle level_states → kasten 1..5 wird zu L0..L4 (kasten - 1).
 */
object LegacyMigration {

    private const val PREFS_NAME = "quiz_prefs"
    private const val KEY_BOXES = "boxes"

    /** Liest die alte Box-Verteilung als Map legacyId -> kasten (1..5). */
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
     * Level (0..4) für eine neu importierte Frage mit Text [questionText]:
     * gibt es einen alten Eintrag (gleicher Text → gleiche legacyId), wird dessen
     * Kasten übernommen (kasten 1..5 → L0..L4), sonst [NEW_LEVEL] (L0).
     */
    fun levelFor(questionText: String, legacyBoxes: Map<String, Int>): Int {
        val legacyId = "q${questionText.hashCode()}"
        val oldBox = legacyBoxes[legacyId] ?: return NEW_LEVEL
        return (oldBox - 1).coerceIn(0, MAX_LEVEL) // kasten 1..5 -> L0..L4
    }
}
