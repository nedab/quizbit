package com.example.android_app_test_v1.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme

/**
 * Primärer App-Button: volle Breite, Touch-Ziel mind. 48 dp (Barrierefreiheit),
 * pill-förmig (extraLarge-Radius), optional mit Icon links vom Text.
 * Ersetzt das sechsfach kopierte Button-Muster in den Screens.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
    // Flow: sanftes „Eindrücken" beim Tippen (97 % Scale)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.97f else 1f, label = "press_scale")
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale),
        shape = MaterialTheme.shapes.extraLarge,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
    ) {
        ButtonContent(text = text, icon = icon)
    }
}

/**
 * Sekundärer App-Button (Outline-Variante) – gleiche Maße wie [AppButton],
 * z. B. für „Set löschen …“ mit Fehlerfarbe.
 */
@Composable
fun AppOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
) {
    // Flow: sanftes „Eindrücken" beim Tippen (97 % Scale)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.97f else 1f, label = "press_scale")
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale),
        shape = MaterialTheme.shapes.extraLarge,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
    ) {
        ButtonContent(text = text, icon = icon)
    }
}

/** Gemeinsamer Inhalt: Icon (dekorativ, TalkBack ignoriert es) + Text. */
@Composable
private fun ButtonContent(text: String, icon: Painter?) {
    if (icon != null) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.padding(horizontal = 4.dp))
    }
    Text(text)
}

// ---- Previews: hell, dunkel, große Systemschrift (Barrierefreiheit) ----

@Preview(name = "AppButtons hell")
@Preview(name = "AppButtons dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "AppButtons große Schrift", fontScale = 1.5f)
@Composable
private fun AppButtonsPreview() {
    Androidapptestv1Theme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(text = "▶ Quiz starten", onClick = {})
            AppOutlinedButton(text = "🗑️ Set löschen …", onClick = {})
        }
    }
}
