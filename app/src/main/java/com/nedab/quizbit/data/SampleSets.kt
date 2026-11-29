package com.nedab.quizbit.data

import android.content.Context
import com.nedab.quizbit.R

/**
 * Built-in sample sets as real CSV files under `assets/beispiele/` – no `$`/escaping needed in
 * Kotlin code, and creators can use the files directly as templates for their own sets.
 */

/** A built-in sample set: asset path, DB name (CSV "Set" column), label string res, icon. */
data class SampleDef(
    val path: String,
    val dbName: String,
    val labelRes: Int,
    val iconRes: Int,
)

object SampleSets {

    /** File name (without path) of the "Allgemeinwissen" sample set. */
    const val ALLGEMEINWISSEN = "beispiele/allgemeinwissen__q2__v1__a2.csv"

    /** File name of the "Mathe LaTeX" sample set (with $…$ formulas). */
    const val MATHE_LATEX = "beispiele/mathe__q2__v1__a2.csv"

    /** Sample set geography: North Sea (German secondary school, fits in 1 QR code). */
    const val ERDKUNDE_NORDSEE = "beispiele/geografie-nordsee__q1__v1__a2.csv"

    /** Sample set chemistry: petroleum (German secondary school, fits in 1 QR code). */
    const val CHEMIE_ERDOEL = "beispiele/chemie-erdoel__q1__v1__b1.csv"

    /** Sample set French grade 7: asking for directions (2 QR codes). */
    const val FRANZOESISCH_WEG = "beispiele/franzoesisch-weg__q2__v1__a1.csv"

    /** All sample sets (for the sample-questions dialog). */
    val ALL = listOf(ALLGEMEINWISSEN, MATHE_LATEX, ERDKUNDE_NORDSEE, CHEMIE_ERDOEL, FRANZOESISCH_WEG)

    /** All sample sets with DB name + label/icon (for tiles on the start screen + preload on first launch). */
    val ALL_DEF = listOf(
        SampleDef(ALLGEMEINWISSEN, "Allgemeinwissen", R.string.sample_general, R.drawable.ic_book),
        SampleDef(MATHE_LATEX, "Mathe LaTeX", R.string.sample_math, R.drawable.ic_school),
        SampleDef(ERDKUNDE_NORDSEE, "Erdkunde: Nordsee", R.string.sample_geo, R.drawable.ic_map),
        SampleDef(CHEMIE_ERDOEL, "Chemie: Erdoel", R.string.sample_chem, R.drawable.ic_flask),
        SampleDef(FRANZOESISCH_WEG, "Franzoesisch 7: Weg fragen", R.string.sample_french, R.drawable.ic_language),
    )

    /** Loads a sample CSV from the assets as text (UTF-8). */
    fun load(context: Context, assetPath: String): String =
        context.assets.open(assetPath).use { it.readBytes().toString(Charsets.UTF_8) }
}
