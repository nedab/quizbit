package com.example.android_app_test_v1.ui.navigation

// Zweispaltiges Master-Detail (Tablet), adaptiert aus dem offiziellen Nav3-Recipe
// (github.com/android/nav3-recipes, ListDetailScene.kt – Apache-2.0, © 2025 The Android Open Source Project,
//  siehe CREDITS.md). Angepasst: eigenes Package, Detail-Placeholder, Dp-Schwelle statt WindowSizeClass.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/** Ab dieser Breite zweispaltig (Tablet). */
const val LIST_DETAIL_MIN_WIDTH_DP = 840f

/**
 * Szene mit Liste links (40 %) und Detail rechts (60 %) – auf breiten Screens (≥ [LIST_DETAIL_MIN_WIDTH_DP] dp).
 * Auf schmalen Screens greift der Default (Single-Pane) – dann ist alles wie gehabt.
 */
data class ListDetailScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    val listEntry: NavEntry<T>,
    val detailEntry: NavEntry<T>?,
    val detailPlaceholder: @Composable (() -> Unit)?,
) : Scene<T> {
    override val entries: List<NavEntry<T>> =
        if (detailEntry != null) listOf(listEntry, detailEntry) else listOf(listEntry)

    override val content: @Composable (() -> Unit) = {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(0.4f)) {
                listEntry.Content()
            }
            Column(modifier = Modifier.weight(0.6f)) {
                if (detailEntry != null) {
                    // im Detail-Pane kein Zurück-Button (Liste ist ja sichtbar)
                    CompositionLocalProvider(LocalBackButtonVisibility provides false) {
                        detailEntry.Content()
                    }
                } else {
                    detailPlaceholder?.let {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) { it() }
                    }
                }
            }
        }
    }

    companion object
}

/** Metadata-Keys (top-level, damit sie überall referenzierbar sind). */
object ListPaneKey : NavMetadataKey<Boolean>
object DetailPaneKey : NavMetadataKey<Boolean>

// typisierte Aliase für Map-Lookups (Metadata-Map ist Map<NavMetadataKey<*>, Any>)
val listPaneKey: NavMetadataKey<Boolean> = ListPaneKey
val detailPaneKey: NavMetadataKey<Boolean> = DetailPaneKey

/** Metadata für den Listen-Eintrag (zweispaltige Liste). */
fun listPaneMetadata() = metadata { put(ListPaneKey, true) }

/** Metadata für den Detail-Eintrag (rechte Spalte). */
fun detailPaneMetadata() = metadata { put(DetailPaneKey, true) }

/** Im Detail-Pane (zweispaltig) soll der Zurück-Button ausgeblendet sein (Default: true). */
val LocalBackButtonVisibility = compositionLocalOf { true }

class ListDetailSceneStrategy<T : Any>(
    private val isWide: Boolean,
    private val detailPlaceholder: @Composable (() -> Unit)?,
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isWide) return null
        val listEntry = entries.findLast { it.metadata.containsKey(ListPaneKey.toString()) } ?: return null
        // ohne offenes Detail (last entry ist nicht detail) -> null, dann Single-Pane (vermeidet ANR durch Doppel-Entry)
        val detailEntry = entries.lastOrNull()?.takeIf { it.metadata.containsKey(DetailPaneKey.toString()) } ?: return null
        return ListDetailScene(
            key = listEntry.contentKey,
            previousEntries = entries.dropLast(if (detailEntry != null) 1 else 0),
            listEntry = listEntry,
            detailEntry = detailEntry,
            detailPlaceholder = detailPlaceholder,
        )
    }
}

/** Scene-Strategy, die ab [isWide] (z. B. maxWidth ≥ 840 dp) zweispaltig rendert; [detailPlaceholder] rechts, wenn kein Detail offen. */
@Composable
fun <T : Any> rememberListDetailSceneStrategy(
    isWide: Boolean,
    detailPlaceholder: @Composable (() -> Unit)? = null,
): ListDetailSceneStrategy<T> = remember(isWide, detailPlaceholder) { ListDetailSceneStrategy(isWide, detailPlaceholder) }

/** Platzhalter-Text fürs leere Detail-Pane. */
@Composable
fun DetailPlaceholderText() {
    Text("Set links wählen", style = MaterialTheme.typography.bodyLarge)
}

/** Breite in dp (für die Schwelle) – aus BoxWithConstraints. */
fun Dp.toDpFloat(): Float = value
