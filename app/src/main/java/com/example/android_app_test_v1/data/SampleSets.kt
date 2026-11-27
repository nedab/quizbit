package com.example.android_app_test_v1.data

import android.content.Context

/**
 * Eingebaute Beispiel-Sets als echte CSV-Dateien unter `assets/beispiele/` –
 * dadurch ist kein `$`/Escaping im Kotlin-Code nötig, und Ersteller:innen können
 * die Dateien direkt als Vorlage für eigene Sets verwenden.
 */
object SampleSets {

    /** Dateiname (ohne Pfad) des Beispiel-Sets „Allgemeinwissen“. */
    const val ALLGEMEINWISSEN = "beispiele/allgemeinwissen.csv"

    /** Dateiname des Beispiel-Sets „Mathe LaTeX“ (mit $…$-Formeln). */
    const val MATHE_LATEX = "beispiele/mathe-latex.csv"

    /** Beispiel-Set Erdkunde: Nordsee (Hauptschule Niedersachsen, passt in 1 QR-Code). */
    const val ERDKUNDE_NORDSEE = "beispiele/erdkunde-nordsee.csv"

    /** Beispiel-Set Chemie: Erdöl (Hauptschule Niedersachsen, passt in 1 QR-Code). */
    const val CHEMIE_ERDOEL = "beispiele/chemie-erdoel.csv"

    /** Beispiel-Set Französisch Kl. 7: nach dem Weg fragen (2 QR-Codes). */
    const val FRANZOESISCH_WEG = "beispiele/franzoesisch-weg.csv"

    /** Alle Beispiel-Sets (für den Beispiele-Dialog). */
    val ALL = listOf(ALLGEMEINWISSEN, MATHE_LATEX, ERDKUNDE_NORDSEE, CHEMIE_ERDOEL, FRANZOESISCH_WEG)

    /** Lädt ein Beispiel-CSV aus den Assets als Text (UTF-8). */
    fun load(context: Context, assetPath: String): String =
        context.assets.open(assetPath).use { it.readBytes().toString(Charsets.UTF_8) }
}
