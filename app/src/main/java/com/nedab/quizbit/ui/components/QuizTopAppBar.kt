package com.nedab.quizbit.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import android.content.res.Configuration
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme

/**
 * Unified top app bar for all screens: primary color as background,
 * optionaler back-Button (48 dp touch target, TalkBack-text „back“).
 * Ersetzt the vierfach kopierte TopAppBar-Konfiguration in the Screens.
 *
 * @param title angezeigter Titel
 * @param onBack when gesetzt, erscheint links a back-Button (otherwise keiner, z. B. Start-Screen)
 * @param large true for the start screen (LargeTopAppBar with a big headline)
 * @param actions rechts in the Bar (z. B. ⋮-menu or Ordner-Icon for collections)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizTopAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    // same color config everywhere – centralized instead of copied in every screen
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onPrimary,
        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
    )
    val navigationIcon: (@Composable () -> Unit)? = onBack?.let { back ->
        {
            IconButton(onClick = back, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.back))
            }
        }
    }
    if (large) {
        LargeTopAppBar(
            title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
            navigationIcon = { navigationIcon?.invoke() },
            colors = colors,
            actions = actions,
        )
    } else {
        TopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            navigationIcon = { navigationIcon?.invoke() },
            colors = colors,
            actions = actions,
        )
    }
}

// ---- Previews: light, dark, large system font ----

@Preview(name = "QuizTopAppBar hell")
@Preview(name = "QuizTopAppBar dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "QuizTopAppBar große Schrift", fontScale = 1.5f)
@Composable
private fun QuizTopAppBarPreview() {
    Androidapptestv1Theme {
        Box {
            QuizTopAppBar(title = "Mathe LaTeX", onBack = {})
        }
    }
}
