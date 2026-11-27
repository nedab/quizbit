package com.example.android_app_test_v1.ui

import com.example.android_app_test_v1.ui.components.MathLatex
import com.example.android_app_test_v1.ui.components.MathNode
import com.example.android_app_test_v1.ui.components.MathSegment
import com.example.android_app_test_v1.ui.components.splitMathSegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-Tests für den Mini-LaTeX-Parser (MathLatex) – inkl. Sicherheitsfälle
 * (kaputtes LaTeX → null/Fallback, zu tiefe Verschachtelung → kein StackOverflow).
 */
class MathLatexTest {

    @Test
    fun `Bruch wird geparst`() {
        val nodes = MathLatex.parse("\\frac{1}{2}")
        assertEquals(listOf(MathNode.Frac(MathNode.Text("1"), MathNode.Text("2"))), nodes)
    }

    @Test
    fun `Hochstellung wird an die vorherige Zahl gehängt`() {
        val nodes = MathLatex.parse("3^3")
        assertEquals(
            listOf(MathNode.Script(base = MathNode.Text("3"), sup = MathNode.Text("3"), sub = null)),
            nodes,
        )
    }

    @Test
    fun `Hoch und Tief kombiniert`() {
        val nodes = MathLatex.parse("x_{i+1}^{2n}")
        val script = nodes!!.single() as MathNode.Script
        assertEquals(MathNode.Text("x"), script.base)
        assertEquals(MathNode.Text("2n"), script.sup)   // Text-Nodes werden verschmolzen
        assertEquals(MathNode.Text("i+1"), script.sub)
    }

    @Test
    fun `Wurzel mit und ohne Index`() {
        assertEquals(
            listOf(MathNode.Sqrt(index = null, radicand = MathNode.Text("16"))),
            MathLatex.parse("\\sqrt{16}"),
        )
        assertEquals(
            listOf(MathNode.Sqrt(index = MathNode.Text("3"), radicand = MathNode.Text("8"))),
            MathLatex.parse("\\sqrt[3]{8}"),
        )
    }

    @Test
    fun `griechische Buchstaben und Operatoren werden auf Unicode gemappt`() {
        assertEquals("α", MathLatex.symbolChar("alpha"))
        assertEquals("·", MathLatex.symbolChar("times")) // Punkt statt ×, wie in DE üblich (User 2026-11-27)
        assertEquals("÷", MathLatex.symbolChar("div"))
        assertEquals("≤", MathLatex.symbolChar("leq"))
        assertEquals("∞", MathLatex.symbolChar("infty"))
        assertEquals("\\unbekannt", MathLatex.symbolChar("unbekannt")) // Fallback: Rohtext
    }

    @Test
    fun `kaputtes LaTeX liefert null statt Crash`() {
        assertNull(MathLatex.parse("\\frac{1")) // unvollständig
        assertNull(MathLatex.parse("}"))         // Klammer zu
        assertNull(MathLatex.parse("\\frac{1}{2")) // zweite Gruppe fehlt
    }

    @Test
    fun `zu tiefe Verschachtelung liefert null statt StackOverflow`() {
        val tief = "\\frac{".repeat(100) + "1" + "}".repeat(100)
        assertNull(MathLatex.parse(tief))
    }

    @Test
    fun `splitMathSegments trennt Mathe-Bereiche und laesst Rest als Klartext`() {
        assertEquals(
            listOf(
                MathSegment.Plain("Was ist "),
                MathSegment.Math("7 \\times 8"),
                MathSegment.Plain("?"),
            ),
            splitMathSegments("Was ist \$7 \\times 8\$?"),
        )
        // ungerades $ am Ende -> Rest bleibt Klartext mit $
        assertEquals(
            listOf(MathSegment.Plain("offen "), MathSegment.Plain("\$x")),
            splitMathSegments("offen \$x"),
        )
        // \$ ist ein literales Dollarzeichen
        assertEquals(listOf(MathSegment.Plain("Preis: 5\$")), splitMathSegments("Preis: 5\\\$"))
    }
}
