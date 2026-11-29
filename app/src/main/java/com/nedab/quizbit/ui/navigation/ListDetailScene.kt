package com.nedab.quizbit.ui.navigation

// Zweispaltiges Master-Detail (Tablet), adaptiert from dem offiziellen Nav3-Recipe
// (github.com/android/nav3-recipes, ListDetailScene.kt – Apache-2.0, © 2025 The Android Open Source Project,
//  siehe CREDITS.md). Angepasst: eigenes Package, Detail-Placeholder, Dp-Schwelle statt WindowSizeClass.

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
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

/** Two-pane from this width on (tablet). */
const val LIST_DETAIL_MIN_WIDTH_DP = 700f // ab 700 dp zweispaltig – Tablets (~800 dp) nutzen die Breite voll aus (User 2026-11-29)

/**
 * Szene with Liste links (40 %) and Detail rechts (60 %) – auf breiten Screens (≥ [LIST_DETAIL_MIN_WIDTH_DP] dp).
 * Auf schmalen Screens greift the Default (Single-Pane) – then ist alles how gehabt.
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
                    // no back button in the detail pane (the list is visible)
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

/** Metadata keys (top-level so they are referenceable everywhere). */
object ListPaneKey : NavMetadataKey<Boolean>
object DetailPaneKey : NavMetadataKey<Boolean>

// typed aliases for map lookups (the metadata map is Map<NavMetadataKey<*>, Any>)
val listPaneKey: NavMetadataKey<Boolean> = ListPaneKey
val detailPaneKey: NavMetadataKey<Boolean> = DetailPaneKey

/** Metadata for the list entry (two-pane list). */
fun listPaneMetadata() = metadata { put(ListPaneKey, true) }

/** Metadata for the detail entry (right column). */
fun detailPaneMetadata() = metadata { put(DetailPaneKey, true) }

/** In the detail pane (two-pane) the back button should be hidden (default: true). */
val LocalBackButtonVisibility = compositionLocalOf { true }

class ListDetailSceneStrategy<T : Any>(
    private val isWide: Boolean,
    private val detailPlaceholder: @Composable (() -> Unit)?,
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isWide) return null
        val listEntry = entries.findLast { it.metadata.containsKey(ListPaneKey.toString()) } ?: return null
        // without offenes Detail (last entry ist not detail) -> null, then Single-Pane (vermeidet ANR durch Doppel-Entry)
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

/** Scene-Strategy, the ab [isWide] (z. B. maxWidth ≥ 840 dp) zweispaltig rendert; [detailPlaceholder] rechts, when no Detail offen. */
@Composable
fun <T : Any> rememberListDetailSceneStrategy(
    isWide: Boolean,
    detailPlaceholder: @Composable (() -> Unit)? = null,
): ListDetailSceneStrategy<T> = remember(isWide, detailPlaceholder) { ListDetailSceneStrategy(isWide, detailPlaceholder) }

/** Placeholder text for the empty detail pane. */
@Composable
fun DetailPlaceholderText() {
    Text(stringResource(R.string.set_pick_hint), style = MaterialTheme.typography.bodyLarge)
}

/** Width in dp (for the threshold) – from BoxWithConstraints. */
fun Dp.toDpFloat(): Float = value
