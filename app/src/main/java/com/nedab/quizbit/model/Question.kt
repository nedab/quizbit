package com.nedab.quizbit.model

/**
 * A quiz question with several answer options (domain model for the UI layer).
 * Entsteht aus einer [com.nedab.quizbit.data.QuestionEntity] beim Laden einer Runde.
 * [correctIndex] ist der 0-basierte Index der richtigen Option in [options].
 */
data class Question(
    val id: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
) {
    /** Text of the correct answer – handy for the feedback after a wrong answer. */
    val correctAnswer: String get() = options[correctIndex]

    /**
     * Returns a copy with the options in random order and [correctIndex] remapped,
     * so the correct answer is still found after shuffling (quiz rounds shuffle options,
     * otherwise the correct answer would always sit at the same position – user todo 2026-11-28).
     */
    fun shuffled(random: kotlin.random.Random = kotlin.random.Random.Default): Question {
        val order = options.indices.shuffled(random)
        return copy(
            options = order.map { options[it] },
            correctIndex = order.indexOf(correctIndex),
        )
    }
}
