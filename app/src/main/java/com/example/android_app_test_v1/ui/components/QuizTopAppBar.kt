package com.example.android_app_test_v1.ui.components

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
import com.example.android_app_test_v1.R
import com.example.android_app_test_v1.ui.theme.Androidapptestv1Theme

/**
 * Einheitliche Top-App-Bar für alle Screens: Primärfarbe als Hintergrund,
 * optionaler Zurück-Button (48 dp Touch-Ziel, TalkBack-Text „Zurück“).
 * Ersetzt die vierfach kopierte TopAppBar-Konfiguration in den Screens.
 *
 * @param title angezeigter Titel
 * @param onBack wenn gesetzt, erscheint links ein Zurück-Button (sonst keiner, z. B. Start-Screen)
 * @param large true für den Start-Screen (LargeTopAppBar mit großer Überschrift)
 * @param actions rechts in der Bar (z. B. ⋮-Menü oder Ordner-Icon für Sammlungen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizTopAppBar(
    title: String,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    // Gleiche Farb-Konfiguration überall – zentral statt in jedem Screen kopiert
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.primary,
        titleContentColor = MaterialTheme.colorScheme.onPrimary,
        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
    )
    val navigationIcon: (@Composable () -> Unit)? = onBack?.let { back ->
        {
            IconButton(onClick = back, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "Zurück")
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

// ---- Previews: hell, dunkel, große Systemschrift ----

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
