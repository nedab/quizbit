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
}
