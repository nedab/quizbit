package com.example.android_app_test_v1.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
// (Column in Previews genutzt)
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme

/**
 * Text-Composable mit Mathe-Rendering: Segmente zwischen `$…$` werden vom eigenen
 * [MathLatex]-Renderer als native Compose-Layouts gezeichnet (kein WebView – der
 * KaTeX-Ansatz funktionierte nicht), alles andere bleibt normaler Text.
 * Ungültiges LaTeX wird als Rohtext angezeigt (Fallback), nie ein Crash.
 *
 * Nutzt nur Theme-Typografie/Farbe; ohne `$` im Text ist es ein normales [Text].
 */
@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val segments = remember(text) { splitMathSegments(text) }
    // schneller Pfad: kein $ im Text -> normales Text (maxLines/overflow wie gewohnt)
    if (segments.all { it is MathSegment.Plain }) {
        Text(text, modifier = modifier, style = style, color = color, maxLines = maxLines, overflow = overflow)
        return
    }
    val lineColor = if (color == Color.Unspecified) LocalContentColor.current else color
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        segments.forEach { segment ->
            when (segment) {
                is MathSegment.Plain ->
                    Text(segment.text, style = style, color = color, maxLines = maxLines, overflow = overflow)
                is MathSegment.Math -> {
                    val nodes = remember(segment.latex) { MathLatex.parse(segment.latex) }
                    if (nodes == null) {
                        // Fallback: ungültiges LaTeX als Klartext
                        Text("$${segment.latex}$", style = style, color = color, maxLines = maxLines, overflow = overflow)
                    } else {
                        nodes.forEach { MathNodeView(it, style, lineColor) }
                    }
                }
            }
        }
    }
}

/** Rendert einen [MathNode] als natives Compose-Layout (Row/Column/Text). */
@Composable
private fun MathNodeView(node: MathNode, style: TextStyle, color: Color) {
    when (node) {
        is MathNode.Seq ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                node.items.forEach { MathNodeView(it, style, color) }
            }
        is MathNode.Text -> Text(node.s, style = style, color = color)
        is MathNode.Symbol -> Text(MathLatex.symbolChar(node.name), style = style, color = color)
        is MathNode.Frac -> {
            // Bruch EINZEILIG als Zähler/Nenner – in engen Zeilen (Optionen-Buttons 56 dp)
            // ist ein gestapelter Bruch abgeschnitten/quetscht (User-Feedback 2026-11-27)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MathNodeView(node.num, style, color)
                Text("/", style = style, color = color)
                MathNodeView(node.den, style, color)
            }
        }
        is MathNode.Script -> {
            val small = style.copy(fontSize = style.fontSize * 0.7f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MathNodeView(node.base, style, color)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (node.sup != null) MathNodeView(node.sup, small, color)
                    if (node.sub != null) MathNodeView(node.sub, small, color)
                }
            }
        }
        is MathNode.Sqrt -> {
            val small = style.copy(fontSize = style.fontSize * 0.7f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (node.index != null) {
                    Text("[", style = small, color = color)
                    MathNodeView(node.index, small, color)
                    Text("]", style = small, color = color)
                }
                Text("√", style = style, color = color)
                MathNodeView(node.radicand, style, color)
            }
        }
    }
}

// ---- Previews: hell, dunkel, große Systemschrift (mit Formel) ----

@Preview(name = "MathText hell")
@Preview(name = "MathText dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "MathText große Schrift", fontScale = 1.5f)
@Composable
private fun MathTextPreview() {
    Androidapptestv1Theme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MathText("Was ist \$\\frac{1}{2} \\cdot 10\$?", style = MaterialTheme.typography.headlineSmall)
            MathText("Wurzel: \$\\sqrt[3]{27}\$ und \$x^{2} + \\alpha \\leq 5\$", style = MaterialTheme.typography.bodyLarge)
            MathText("Normaler Text ohne Mathe", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
