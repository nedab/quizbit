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

    /** Lädt ein Beispiel-CSV aus den Assets als Text (UTF-8). */
    fun load(context: Context, assetPath: String): String =
        context.assets.open(assetPath).use { it.readBytes().toString(Charsets.UTF_8) }
}
