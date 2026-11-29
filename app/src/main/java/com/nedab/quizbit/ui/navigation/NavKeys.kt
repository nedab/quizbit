package com.nedab.quizbit.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Type-Safe Navigation 3: Jede Destination ist a eigener, serialisierbarer Key
 * (Argumente liegen direkt auf dem Key – no String-Routing, no "type-unsafe" Bundle).
 */
sealed interface AppNavKey : NavKey

/** Set list (start); [collectionId]/[collectionName] = active collection filter (for the breadcrumb). */
@Serializable
data class SetsList(val collectionId: String? = null, val collectionName: String? = null) : AppNavKey

/** Collections management (create, delete, assign sets). */
@Serializable
data object Collections : AppNavKey

/** "More questions …" screen: sources (GitHub) → categories → sets → download. */
@Serializable
data object MoreQuestions : AppNavKey

/** Statistics screen (answers per day chart + totals). */
@Serializable
data object Stats : AppNavKey

/** Guests (local profiles) + arcade leaderboard. */
@Serializable
data object Profiles : AppNavKey

/** Menu/settings screen (dark mode, collections, about & license). */
@Serializable
data object Settings : AppNavKey

/** Show QR codes of a set; [setName] only for the breadcrumb (human-readable, no IDs). */
@Serializable
data class QrShow(val setId: String, val setName: String = "") : AppNavKey

/** scan QR codes (import from another device). */
@Serializable
data object QrScan : AppNavKey

/** All sets as a sortable overview list – own page because the start screen gets crowded. */
@Serializable
data object SetsOverview : AppNavKey

/** level view of a set: level chips + questions of the selected level. */
@Serializable
data class SetLevels(val setId: String, val setName: String = "") : AppNavKey

/** Set-Editor (new erstellen or edit) – direkt am phone, without PC. */
@Serializable
data class SetEditor(val setId: String? = null) : AppNavKey

/** Detail of a set; [setName] only for the breadcrumb display. */
@Serializable
data class SetDetail(val setId: String, val setName: String = "") : AppNavKey

/** Quiz round for a set; [onlyDue] = only due questions (L0–L1); [selfCheck] = self-grading mode (no options, reveal + rate yourself). */
@Serializable
data class Quiz(val setId: String, val onlyDue: Boolean = false, val selfCheck: Boolean = false, val setName: String = "", val wrongOnly: Boolean = false) : AppNavKey

/** Summary after a round (result directly in the key, incl. avg answer time of the round in ms and the count of "almost correct" self-graded answers). */
@Serializable
data class Summary(val setId: String, val correct: Int, val total: Int, val avgAnswerMs: Long = 0, val fast: Int = 0, val setName: String = "") : AppNavKey
