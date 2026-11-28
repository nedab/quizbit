package com.nedab.quizbit.ui

import com.nedab.quizbit.ui.components.breadcrumbLabel
import com.nedab.quizbit.ui.navigation.Collections
import com.nedab.quizbit.ui.navigation.QrScan
import com.nedab.quizbit.ui.navigation.QrShow
import com.nedab.quizbit.ui.navigation.Quiz
import com.nedab.quizbit.ui.navigation.SetDetail
import com.nedab.quizbit.ui.navigation.SetsList
import com.nedab.quizbit.ui.navigation.Settings
import com.nedab.quizbit.ui.navigation.Summary
import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit-Tests für die Breadcrumb-Anzeigenamen der NavKeys. */
class BreadcrumbTest {

    @Test
    fun `Labels der Ebenen sind sprechend`() {
        assertEquals("Meine Sets", breadcrumbLabel(SetsList()))
        assertEquals("Schule", breadcrumbLabel(SetsList(collectionId = "c1", collectionName = "Schule")))
        assertEquals("Sammlungen", breadcrumbLabel(Collections))
        assertEquals("Mathe LaTeX", breadcrumbLabel(SetDetail("id", "Mathe LaTeX")))
        assertEquals("Set", breadcrumbLabel(SetDetail("id"))) // Fallback ohne Name
        assertEquals("Quiz", breadcrumbLabel(Quiz("s1")))
        assertEquals("Auswertung", breadcrumbLabel(Summary("s1", 3, 10)))
        assertEquals("Einstellungen", breadcrumbLabel(Settings))
        assertEquals("QR teilen", breadcrumbLabel(QrShow("s1")))
        assertEquals("Mathe LaTeX", breadcrumbLabel(QrShow("s1", "Mathe LaTeX"))) // Name statt ID
        assertEquals("QR scannen", breadcrumbLabel(QrScan))
    }
}
