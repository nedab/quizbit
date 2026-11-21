package com.example.android_app_test_v1

/**
 * Eine Quiz-Frage mit mehreren Antwortmöglichkeiten.
 * [correctIndex] ist der 0-basierte Index der richtigen Option in [options].
 */
data class Question(
    val id: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
) {
    val correctAnswer: String get() = options[correctIndex]
}
