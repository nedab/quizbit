package com.nedab.quizbit.data

/** Result of a file import – the UI decides what to show based on the type (e.g. duplicate dialog on [Conflict]). */
sealed interface ImportOutcome {
    /** Import succeeded: [setId], [setName], question count, warnings (per line). */
    data class Imported(
        val setId: String,
        val setName: String,
        val questionCount: Int,
        val warnings: List<String>,
    ) : ImportOutcome

    /** A set with this name already exists -> UI asks: replace / append / cancel. */
    data class Conflict(val existingSetId: String, val setName: String) : ImportOutcome

    /** File invalid – [message] is a ready-made, plain-language error message. */
    data class Invalid(val message: String) : ImportOutcome
}
