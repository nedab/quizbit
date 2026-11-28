package com.example.android_app_test_v1.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Type-Safe Navigation 3: Jede Destination ist ein eigener, serialisierbarer Key
 * (Argumente liegen direkt auf dem Key – kein String-Routing, kein "type-unsafe" Bundle).
 */
sealed interface AppNavKey : NavKey

/** Setliste (Start); [collectionId]/[collectionName] = aktiver Sammlungs-Filter (für Breadcrumb). */
@Serializable
data class SetsList(val collectionId: String? = null, val collectionName: String? = null) : AppNavKey

/** Sammlungen-Verwaltung (anlegen, löschen, Sets zuordnen). */
@Serializable
data object Collections : AppNavKey

/** Menü/Settings-Screen (Dark Mode, Sammlungen, Über & Lizenz). */
@Serializable
data object Settings : AppNavKey

/** QR-Codes eines Sets anzeigen; [setName] nur für die Breadcrumb (menschenlesbar, keine IDs). */
@Serializable
data class QrShow(val setId: String, val setName: String = "") : AppNavKey

/** QR-Codes scannen (Import von anderem Gerät). */
@Serializable
data object QrScan : AppNavKey

/** Alle Sets als übersichtliche Liste (sortierbar) – eigene Unterseite, weil der Start voll wird. */
@Serializable
data object SetsOverview : AppNavKey

/** Level-Ansicht eines Sets: Level-Chips + Fragen des gewählten Levels. */
@Serializable
data class SetLevels(val setId: String, val setName: String = "") : AppNavKey

/** Set-Editor (neu erstellen oder bearbeiten) – direkt am Handy, ohne PC. */
@Serializable
data class SetEditor(val setId: String? = null) : AppNavKey

/** Detail eines Sets; [setName] nur für die Breadcrumb-Anzeige. */
@Serializable
data class SetDetail(val setId: String, val setName: String = "") : AppNavKey

/** Quiz-Runde für ein Set; [onlyDue] = nur fällige Fragen (L0–L1) statt alle. */
@Serializable
data class Quiz(val setId: String, val onlyDue: Boolean = false) : AppNavKey

/** Auswertung nach einer Runde (Ergebnis direkt im Key, inkl. Ø Antwortzeit der Runde in ms). */
@Serializable
data class Summary(val setId: String, val correct: Int, val total: Int, val avgAnswerMs: Long = 0) : AppNavKey
