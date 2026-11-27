package com.example.android_app_test_v1.ui.components

/**
 * Mini-LaTeX-Parser (nur Lesen) für die Mathe-Teilmenge unserer Fragen – **ohne WebView/JS**
 * (der KaTeX-WebView-Ansatz funktionierte nicht, Nutzer-Meldung 2026-11-27).
 *
 * Unterstützt: `\frac{a}{b}` (auch dfrac/tfrac), `\sqrt{x}` / `\sqrt[n]{x}`, Hoch-/Tiefstellung
 * `x^{2}` / `x_i`, griechische Buchstaben und Operatoren (→ Unicode-Zeichen, siehe [symbolChar]),
 * `\left`/`\right` (werden ignoriert, Klammer bleibt Klartext), Abstände (`\, \; \quad`).
 * Unbekannte Befehle werden als Klartext `\name` gerendert – der Parser crasht nie.
 *
 * Sicherheit: Verschachtelung ist auf [MAX_DEPTH] begrenzt (bösartige `$…$`-Inhalte aus CSV
 * können keinen StackOverflow auslösen); bei Fehler liefert [parse] null → Klartext-Fallback.
 */

/** Ein Segment eines Textes: Klartext oder Mathe (`$…$`). */
sealed interface MathSegment {
    data class Plain(val text: String) : MathSegment
    data class Math(val latex: String) : MathSegment
}

/** Ein Knoten des Math-Baums. */
sealed interface MathNode {
    data class Seq(val items: List<MathNode>) : MathNode
    data class Text(val s: String) : MathNode
    data class Frac(val num: MathNode, val den: MathNode) : MathNode
    data class Script(val base: MathNode, val sup: MathNode?, val sub: MathNode?) : MathNode
    data class Sqrt(val index: MathNode?, val radicand: MathNode) : MathNode
    data class Symbol(val name: String) : MathNode
}

/** Zerlegt [text] an `$…$` in Klartext-/Mathe-Segmente. `\$` ist ein literales Dollarzeichen. */
fun splitMathSegments(text: String): List<MathSegment> {
    val out = mutableListOf<MathSegment>()
    var start = 0
    var inMath = false
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '\\' && i + 1 < text.length && text[i + 1] == '$') {
            i += 2 // \$ -> literales $, kein Mathe-Anfang
            continue
        }
        if (c == '$') {
            out.add(if (inMath) MathSegment.Math(text.substring(start, i)) else MathSegment.Plain(text.substring(start, i)))
            inMath = !inMath
            start = i + 1
        }
        i++
    }
    val rest = text.substring(start)
    // ungerades $ am Ende: Rest ist Klartext (mit dem $ davor)
    out.add(if (inMath) MathSegment.Plain("$" + rest) else MathSegment.Plain(rest))
    return out
        .filter { it !is MathSegment.Plain || it.text.isNotEmpty() }
        .map { seg -> if (seg is MathSegment.Plain) seg.copy(text = seg.text.replace("\\$", "$")) else seg }
}

object MathLatex {

    /** Maximale Verschachtelungstiefe (Schutz gegen bösartige Eingaben). */
    const val MAX_DEPTH = 32

    /**
     * Parst eine Mathe-Teilmenge (Inhalt zwischen `$` und `$`) zu einem Math-Baum.
     * Liefert null bei ungültigem LaTeX – der Aufrufer zeigt dann den Rohtext an.
     */
    fun parse(input: String): List<MathNode>? = Parser(input).parseSeq(depth = 0, stop = null)

    /** Bildet einen LaTeX-Befehlsnamen auf ein Unicode-Zeichen ab; unbekannt → `\name` als Text. */
    fun symbolChar(name: String): String = SYMBOLS[name] ?: "\\$name"

    /** Griechische Buchstaben + Operatoren + Pfeile (kleine, übliche Teilmenge). */
    private val SYMBOLS = mapOf(
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε",
        "zeta" to "ζ", "eta" to "η", "theta" to "θ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ", "pi" to "π", "rho" to "ρ",
        "sigma" to "σ", "tau" to "τ", "phi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω",
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ", "Xi" to "Ξ",
        "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        // Mal-Zeichen als Punkt (·), wie in Deutschland üblich – nicht × (User-Wunsch 2026-11-27)
        "times" to "·", "div" to "÷", "cdot" to "·", "pm" to "±", "mp" to "∓",
        "neq" to "≠", "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "approx" to "≈",
        "equiv" to "≡", "infty" to "∞", "partial" to "∂", "nabla" to "∇", "in" to "∈",
        "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆", "cup" to "∪", "cap" to "∩",
        "sum" to "∑", "prod" to "∏", "int" to "∫", "forall" to "∀", "exists" to "∃",
        "to" to "→", "rightarrow" to "→", "leftarrow" to "←", "Rightarrow" to "⇒",
        "circ" to "∘", "deg" to "°", "propto" to "∝", "perp" to "⊥", "oplus" to "⊕",
        "otimes" to "⊗", "ldots" to "…", "cdots" to "⋯",
    )

    // ---------------------------------------------------------- Parser

    private class Parser(val s: String) {
        var pos = 0

        fun atEnd() = pos >= s.length
        fun peek(): Char = if (atEnd()) '\u0000' else s[pos]

        /** Parst bis Dateiende (stop = null) oder bis [stop] (nicht konsumiert). null bei Fehler. */
        fun parseSeq(depth: Int, stop: Char?): List<MathNode>? {
            if (depth > MAX_DEPTH) return null
            val out = mutableListOf<MathNode>()
            while (!atEnd()) {
                val c = s[pos]
                if (stop != null && c == stop) return out
                when (c) {
                    '}' -> return null // schließende Klammer ohne Gruppe
                    '{' -> return null
                    '\\' -> {
                        pos++
                        val name = readCommandName() ?: return null
                        when (name) {
                            "frac", "dfrac", "tfrac" -> {
                                val num = readGroup(depth) ?: return null
                                val den = readGroup(depth) ?: return null
                                out.add(MathNode.Frac(num, den))
                            }
                            "sqrt" -> {
                                val index = if (peek() == '[') {
                                    pos++
                                    val g = parseSeq(depth + 1, stop = ']') ?: return null
                                    if (peek() != ']') return null
                                    pos++
                                    wrap(g)
                                } else null
                                val radicand = readGroup(depth) ?: return null
                                out.add(MathNode.Sqrt(index, radicand))
                            }
                            "left", "right" -> Unit // Klammer-Größe egal: nächstes Zeichen bleibt Klartext
                            "quad" -> out.add(MathNode.Text("    "))
                            "qquad" -> out.add(MathNode.Text("        "))
                            ",", ":", ";", "!", " " -> out.add(MathNode.Text(" ")) // Abstände
                            "(", ")", "[", "]" -> out.add(MathNode.Text(name)) // \( \) \[ \]
                            else -> out.add(MathNode.Symbol(name))
                        }
                    }
                    '^', '_' -> {
                        pos++
                        val arg = readGroup(depth) ?: return null
                        val base = out.removeLastOrNull() ?: MathNode.Text("")
                        val old = base as? MathNode.Script
                        out.add(
                            if (c == '^') MathNode.Script(base = old?.base ?: base, sup = arg, sub = old?.sub)
                            else MathNode.Script(base = old?.base ?: base, sup = old?.sup, sub = arg)
                        )
                    }
                    else -> {
                        out.add(MathNode.Text(c.toString()))
                        pos++
                    }
                }
            }
            return if (stop != null) null else out // Dateiende bei offenem Block → Fehler
        }

        /** Liest einen Befehlsnamen nach `\` (Buchstaben) oder ein Einzelzeichen (`\,`, `\(` …). */
        private fun readCommandName(): String? {
            if (atEnd()) return null
            val c = s[pos]
            if (!c.isLetter()) {
                pos++
                return c.toString()
            }
            val start = pos
            while (!atEnd() && s[pos].isLetter()) pos++
            return s.substring(start, pos)
        }

        /** Liest eine Gruppe `{…}` oder ein einzelnes Atom (Zeichen/Befehl) als einen Knoten. */
        private fun readGroup(depth: Int): MathNode? {
            if (peek() == '{') {
                pos++
                val inner = parseSeq(depth + 1, stop = '}') ?: return null
                if (peek() != '}') return null
                pos++
                return wrap(inner)
            }
            if (atEnd()) return null
            return if (peek() == '\\') {
                pos++
                val name = readCommandName() ?: return null
                when (name) {
                    "frac", "dfrac", "tfrac", "sqrt", "left", "right" -> null // braucht Gruppe
                    else -> MathNode.Symbol(name)
                }
            } else {
                val c = s[pos++]
                MathNode.Text(c.toString())
            }
        }

        /** Ein einzelner Knoten, sonst Seq – aufeinanderfolgende Text-Nodes werden verschmolzen. */
        private fun wrap(nodes: List<MathNode>): MathNode {
            val merged = mutableListOf<MathNode>()
            for (n in nodes) {
                val last = merged.lastOrNull()
                if (last is MathNode.Text && n is MathNode.Text) {
                    merged[merged.size - 1] = MathNode.Text(last.s + n.s)
                } else {
                    merged.add(n)
                }
            }
            return if (merged.size == 1) merged[0] else MathNode.Seq(merged)
        }
    }
}
