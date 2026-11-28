package com.nedab.quizbit.data

import android.content.Context
import com.nedab.quizbit.R

/**
 * Built-in Beispiel-Sets als echte CSV-Dateien unter `assets/beispiele/` –
 * dadurch ist kein `$`/Escaping im Kotlin-Code nötig, und Ersteller:innen können
 * die Dateien direkt als Vorlage für eigene Sets verwenden.
 */

/** Ein built-in Beispiel-Set: Asset-Pfad, DB-Name (Set-Spalte der CSV), Label-String-Res, Icon. */
data class SampleDef(
    val path: String,
    val dbName: String,
    val labelRes: Int,
    val iconRes: Int,
)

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

    /** Alle Beispiel-Sets (für den Beispielfragen-Dialog). */
    val ALL = listOf(ALLGEMEINWISSEN, MATHE_LATEX, ERDKUNDE_NORDSEE, CHEMIE_ERDOEL, FRANZOESISCH_WEG)

    /** Alle Beispiel-Sets mit DB-Namen + Label/Icon (für Kacheln auf dem Start + Vorladen beim ersten Start). */
    val ALL_DEF = listOf(
        SampleDef(ALLGEMEINWISSEN, "Allgemeinwissen", R.string.sample_general, R.drawable.ic_book),
        SampleDef(MATHE_LATEX, "Mathe LaTeX", R.string.sample_math, R.drawable.ic_school),
        SampleDef(ERDKUNDE_NORDSEE, "Erdkunde: Nordsee", R.string.sample_geo, R.drawable.ic_map),
        SampleDef(CHEMIE_ERDOEL, "Chemie: Erdoel", R.string.sample_chem, R.drawable.ic_flask),
        SampleDef(FRANZOESISCH_WEG, "Franzoesisch 7: Weg fragen", R.string.sample_french, R.drawable.ic_language),
    )

    /** Lädt ein Beispiel-CSV aus den Assets als Text (UTF-8). */
    fun load(context: Context, assetPath: String): String =
        context.assets.open(assetPath).use { it.readBytes().toString(Charsets.UTF_8) }
}
