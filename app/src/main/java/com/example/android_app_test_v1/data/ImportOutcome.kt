package com.example.android_app_test_v1.data

/**
 * Ergebnis eines Datei-Imports – die UI entscheidet anhand des Typs,
 * was angezeigt wird (z. B. Duplikat-Dialog bei [Conflict]).
 */
sealed interface ImportOutcome {
    /** Import erfolgreich: [setId], [setName], Anzahl Fragen, Warnungen (zeilenweise). */
    data class Imported(
        val setId: String,
        val setName: String,
        val questionCount: Int,
        val warnings: List<String>,
    ) : ImportOutcome

    /** Ein Set mit diesem Namen existiert schon → UI fragt: ersetzen / ergänzen / abbrechen. */
    data class Conflict(val existingSetId: String, val setName: String) : ImportOutcome

    /** Datei ungültig – [message] ist eine fertige, einfache Fehlermeldung. */
    data class Invalid(val message: String) : ImportOutcome
}
