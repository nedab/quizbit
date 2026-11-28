package com.nedab.quizbit.ui.components

/**
 * Mini-LaTeX-parser (nur Lesen) for the Mathe-Teilmenge unserer questions – **without WebView/JS**
 * (the KaTeX-WebView-Ansatz funktionierte not, Nutzer-Meldung 2026-11-27).
 *
 * Supports: `\frac{a}{b}` (incl. dfrac/tfrac), `\sqrt{x}` / `\sqrt[n]{x}`, superscript/subscript
 * `x^{2}` / `x_i`, griechische Buchstaben and Operatoren (→ Unicode-chars, siehe [symbolChar]),
 * `\left`/`\right` (are ignored, the bracket stays plain text), spacing (`\, \; \quad`).
 * Unbekannte Befehle werden als Klartext `\name` gerendert – the parser crasht never.
 *
 * security: Verschachtelung ist auf [MAX_DEPTH] begrenzt (malicious `$…$`-Inhalte from CSV
 * can't cause a StackOverflow); on error [parse] returns null -> plain-text fallback.
 */

/** Ein Segment eines Textes: Klartext or Mathe (`$…$`). */
sealed interface MathSegment {
    data class Plain(val text: String) : MathSegment
    data class Math(val latex: String) : MathSegment
}

/** Ein Knoten the Math-Baums. */
sealed interface MathNode {
    data class Seq(val items: List<MathNode>) : MathNode
    data class Text(val s: String) : MathNode
    data class Frac(val num: MathNode, val den: MathNode) : MathNode
    data class Script(val base: MathNode, val sup: MathNode?, val sub: MathNode?) : MathNode
    data class Sqrt(val index: MathNode?, val radicand: MathNode) : MathNode
    data class Symbol(val name: String) : MathNode
}

/** Zerlegt [text] an `$…$` in Klartext-/Mathe-Segmente. `\$` ist a literales Dollarzeichen. */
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
    // ungerades $ am Ende: Rest ist Klartext (with dem $ davor)
    out.add(if (inMath) MathSegment.Plain("$" + rest) else MathSegment.Plain(rest))
    return out
        .filter { it !is MathSegment.Plain || it.text.isNotEmpty() }
        .map { seg -> if (seg is MathSegment.Plain) seg.copy(text = seg.text.replace("\\$", "$")) else seg }
}

object MathLatex {

    /** Maximale Verschachtelungstiefe (Schutz gegen malicious input). */
    const val MAX_DEPTH = 32

    /**
     * Parst a Mathe-Teilmenge (content zwischen `$` and `$`) zu a Math-Baum.
     * Returns null on invalid LaTeX – the caller then shows the raw text.
     */
    fun parse(input: String): List<MathNode>? = Parser(input).parseSeq(depth = 0, stop = null)

    /** Bildet einen LaTeX-Befehlsnamen auf a Unicode-chars ab; unbekannt → `\name` als text. */
    fun symbolChar(name: String): String = SYMBOLS[name] ?: "\\$name"

    /** Greek letters + operators + arrows (small, common subset). */
    private val SYMBOLS = mapOf(
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε",
        "zeta" to "ζ", "eta" to "η", "theta" to "θ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ", "pi" to "π", "rho" to "ρ",
        "sigma" to "σ", "tau" to "τ", "phi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω",
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ", "Xi" to "Ξ",
        "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        // multiplication as a dot (·), as usual in Germany – not × (user request 2026-11-27)
        "times" to "·", "div" to "÷", "cdot" to "·", "pm" to "±", "mp" to "∓",
        "neq" to "≠", "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "approx" to "≈",
        "equiv" to "≡", "infty" to "∞", "partial" to "∂", "nabla" to "∇", "in" to "∈",
        "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆", "cup" to "∪", "cap" to "∩",
        "sum" to "∑", "prod" to "∏", "int" to "∫", "forall" to "∀", "exists" to "∃",
        "to" to "→", "rightarrow" to "→", "leftarrow" to "←", "Rightarrow" to "⇒",
        "circ" to "∘", "deg" to "°", "propto" to "∝", "perp" to "⊥", "oplus" to "⊕",
        "otimes" to "⊗", "ldots" to "…", "cdots" to "⋯",
    )

    // ---------------------------------------------------------- parser

    private class Parser(val s: String) {
        var pos = 0

        fun atEnd() = pos >= s.length
        fun peek(): Char = if (atEnd()) '\u0000' else s[pos]

        /** Parst bis Dateiende (stop = null) or bis [stop] (not konsumiert). null bei error. */
        fun parseSeq(depth: Int, stop: Char?): List<MathNode>? {
            if (depth > MAX_DEPTH) return null
            val out = mutableListOf<MathNode>()
            while (!atEnd()) {
                val c = s[pos]
                if (stop != null && c == stop) return out
                when (c) {
                    '}' -> return null // closing brace without group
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
                            "left", "right" -> Unit // bracket size doesn't matter: the next char stays plain text
                            "quad" -> out.add(MathNode.Text("    "))
                            "qquad" -> out.add(MathNode.Text("        "))
                            ",", ":", ";", "!", " " -> out.add(MathNode.Text(" ")) // spacing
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

        /** Liest einen Befehlsnamen after `\` (Buchstaben) or a Einzelzeichen (`\,`, `\(` …). */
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

        /** Liest a Gruppe `{…}` or a einzelnes Atom (chars/Befehl) als einen Knoten. */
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

        /** Ein einzelner Knoten, otherwise Seq – aufeinanderfolgende text-Nodes werden verschmolzen. */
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
