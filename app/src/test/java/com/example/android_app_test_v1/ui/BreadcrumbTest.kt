package com.nedab.quizbit.ui

import com.nedab.quizbit.ui.components.BreadcrumbText
import com.nedab.quizbit.ui.components.breadcrumbText
import com.nedab.quizbit.ui.navigation.Collections
import com.nedab.quizbit.ui.navigation.QrScan
import com.nedab.quizbit.ui.navigation.QrShow
import com.nedab.quizbit.ui.navigation.Quiz
import com.nedab.quizbit.ui.navigation.SetDetail
import com.nedab.quizbit.ui.navigation.SetsList
import com.nedab.quizbit.ui.navigation.SetsOverview
import com.nedab.quizbit.ui.navigation.Settings
import com.nedab.quizbit.ui.navigation.Summary
import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit-Tests für die Breadcrumb-Anzeigenamen der NavKeys. */
class BreadcrumbTest {

    @Test
    fun `Labels der Ebenen sind sprechend`() {
        fun label(key: com.nedab.quizbit.ui.navigation.AppNavKey): String = when (val t = breadcrumbText(key)) {
            is BreadcrumbText.Name -> t.value
            is BreadcrumbText.Res -> when (t.resId) {
                com.nedab.quizbit.R.string.my_sets -> "Meine Sets"
                com.nedab.quizbit.R.string.collections_title -> "Sammlungen"
                com.nedab.quizbit.R.string.set_fallback -> "Set"
                com.nedab.quizbit.R.string.quiz_title -> "Quiz"
                com.nedab.quizbit.R.string.summary_title -> "Auswertung"
                com.nedab.quizbit.R.string.settings -> "Einstellungen"
                com.nedab.quizbit.R.string.qr_share_fallback -> "QR teilen"
                com.nedab.quizbit.R.string.qr_scan_title -> "QR scannen"
                com.nedab.quizbit.R.string.all_sets -> "Alle Sets"
                com.nedab.quizbit.R.string.edit_set_title -> "Set bearbeiten"
                com.nedab.quizbit.R.string.new_set -> "Neues Set erstellen"
                com.nedab.quizbit.R.string.levels_questions -> "Level & Fragen"
                else -> "Seite"
            }
        }
        assertEquals("Meine Sets", label(SetsList()))
        assertEquals("Schule", label(SetsList(collectionId = "c1", collectionName = "Schule")))
        assertEquals("Sammlungen", label(Collections))
        assertEquals("Mathe LaTeX", label(SetDetail("id", "Mathe LaTeX")))
        assertEquals("Set", label(SetDetail("id"))) // fallback without name
        assertEquals("Quiz", label(Quiz("s1")))
        assertEquals("Auswertung", label(Summary("s1", 3, 10)))
        assertEquals("Einstellungen", label(Settings))
        assertEquals("QR teilen", label(QrShow("s1")))
        assertEquals("Mathe LaTeX", label(QrShow("s1", "Mathe LaTeX"))) // name instead of ID
        assertEquals("QR scannen", label(QrScan))
        assertEquals("Alle Sets", label(SetsOverview))
        assertEquals("Set bearbeiten", label(com.nedab.quizbit.ui.navigation.SetEditor("s1")))
        assertEquals("Neues Set erstellen", label(com.nedab.quizbit.ui.navigation.SetEditor(null)))
        assertEquals("Mathe LaTeX", label(com.nedab.quizbit.ui.navigation.SetLevels("s1", "Mathe LaTeX")))
        assertEquals("Level & Fragen", label(com.nedab.quizbit.ui.navigation.SetLevels("s1")))
    }
}
