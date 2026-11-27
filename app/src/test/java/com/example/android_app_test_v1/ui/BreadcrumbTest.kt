package com.example.android_app_test_v1.ui

import com.example.android_app_test_v1.ui.components.breadcrumbLabel
import com.example.android_app_test_v1.ui.navigation.Collections
import com.example.android_app_test_v1.ui.navigation.QrScan
import com.example.android_app_test_v1.ui.navigation.QrShow
import com.example.android_app_test_v1.ui.navigation.Quiz
import com.example.android_app_test_v1.ui.navigation.SetDetail
import com.example.android_app_test_v1.ui.navigation.SetsList
import com.example.android_app_test_v1.ui.navigation.Settings
import com.example.android_app_test_v1.ui.navigation.Summary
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
