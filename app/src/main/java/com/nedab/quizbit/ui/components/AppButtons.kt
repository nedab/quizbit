package com.nedab.quizbit.ui.components

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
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
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme

/**
 * Primary app button: full width, touch target min 48 dp (accessibility),
 * pill-shaped (extraLarge radius), optional icon left of the text.
 * Ersetzt the sechsfach kopierte Button-Muster in the Screens.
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
    // flow: soft "press-in" on tap (97 % scale)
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
 * Secondary app button (outline variant) – same dimensions as [AppButton],
 * z. B. for „Set delete …“ with Fehlerfarbe.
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
    // flow: soft "press-in" on tap (97 % scale)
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

/** Gemeinsamer content: Icon (dekorativ, TalkBack ignoriert es) + text. */
@Composable
private fun ButtonContent(text: String, icon: Painter?) {
    if (icon != null) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.padding(horizontal = 4.dp))
    }
    Text(text)
}

// ---- Previews: light, dark, large system font (accessibility) ----

@Preview(name = "AppButtons hell")
@Preview(name = "AppButtons dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "AppButtons große Schrift", fontScale = 1.5f)
@Composable
private fun AppButtonsPreview() {
    Androidapptestv1Theme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppButton(text = stringResource(R.string.start_quiz_btn), onClick = {})
            AppOutlinedButton(text = stringResource(R.string.delete_set_btn), onClick = {})
        }
    }
}
