package com.example.android_app_test_v1.model

/**
 * Eine Quiz-Frage mit mehreren Antwortmöglichkeiten (Domain-Modell für die UI-Schicht).
 * Entsteht aus einer [com.example.android_app_test_v1.data.QuestionEntity] beim Laden einer Runde.
 * [correctIndex] ist der 0-basierte Index der richtigen Option in [options].
 */
data class Question(
    val id: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
) {
    /** Text der richtigen Antwort – praktisch für das Feedback nach einer falschen Antwort. */
    val correctAnswer: String get() = options[correctIndex]
}
