package com.example.android_app_test_v1.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.android_app_test_v1.ui.navigation.AppNavKey
import com.example.android_app_test_v1.ui.navigation.Collections
import com.example.android_app_test_v1.ui.navigation.Quiz
import com.example.android_app_test_v1.ui.navigation.SetDetail
import com.example.android_app_test_v1.ui.navigation.SetsList
import com.example.android_app_test_v1.ui.navigation.Settings
import com.example.android_app_test_v1.ui.navigation.Summary
import com.example.android_app_test_v1.ui.components.BreadcrumbBar
import com.example.android_app_test_v1.ui.screens.CollectionsScreen
import com.example.android_app_test_v1.ui.screens.QuizScreen
import com.example.android_app_test_v1.ui.screens.SetDetailScreen
import com.example.android_app_test_v1.ui.screens.SetsScreen
import com.example.android_app_test_v1.ui.screens.SettingsScreen
import com.example.android_app_test_v1.ui.screens.SummaryScreen

/**
 * Navigation 3 (type-safe): Der Backstack ist eine eigene Liste von [AppNavKey]s –
 * Hinzufügen = Key anhängen, Zurück = letztes entfernen. Argumente liegen direkt am Key.
 *
 * Die Entry-Decorators (offizieller Nav3-Standard) sorgen dafür, dass jeder Screen
 * seinen eigenen ViewModel und SaveableState bekommt – z. B. startet „Nochmal üben"
 * eine frische Quiz-Runde statt den alten ViewModel zu teilen.
 */
@Composable
fun QuizNavHost() {
    val backStack = rememberNavBackStack(SetsList())

    Column(modifier = Modifier.fillMaxSize()) {
        // Breadcrumb oben (wie Browser-Adressleiste): zeigt die aktuelle Ebene, Klick springt zurück
        BreadcrumbBar(
            backStack = backStack,
            onNavigateTo = { index ->
                while (backStack.size > index + 1) backStack.removeLastOrNull()
            },
        )
        NavDisplay(
            modifier = Modifier.weight(1f),
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
            entry<SetsList> { key ->
                SetsScreen(
                    collectionId = key.collectionId,
                    onSetClick = { set -> backStack.add(SetDetail(set.id, set.name)) },
                    onCollectionsClick = { backStack.add(Collections) },
                    onOpenSettings = { backStack.add(Settings) },
                )
            }
            entry<Settings> {
                SettingsScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onCollectionsClick = { backStack.add(Collections) },
                )
            }
            entry<Collections> {
                CollectionsScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenCollection = { collection ->
                        // zur gefilterten Setliste: Sammlungen-Screen raus, SetsList mit Filter + Name drauf
                        backStack.removeLastOrNull()
                        backStack.add(SetsList(collection.id, collection.name))
                    },
                )
            }
            entry<SetDetail> { key ->
                SetDetailScreen(
                    setId = key.setId,
                    onBack = { backStack.removeLastOrNull() },
                    onStartQuiz = { backStack.add(Quiz(key.setId)) },
                )
            }
            entry<Quiz> { key ->
                QuizScreen(
                    setId = key.setId,
                    onFinished = { correct, total, avgAnswerMs ->
                        backStack.removeLastOrNull()
                        backStack.add(Summary(key.setId, correct, total, avgAnswerMs))
                    },
                    onQuit = { backStack.removeLastOrNull() },
                )
            }
            entry<Summary> { key ->
                SummaryScreen(
                    setId = key.setId,
                    correct = key.correct,
                    total = key.total,
                    avgAnswerMs = key.avgAnswerMs,
                    onAgain = {
                        backStack.removeLastOrNull()
                        backStack.add(Quiz(key.setId))
                    },
                    onBackToSets = {
                        // Summary und evtl. Detail aus dem Stack nehmen, zur Liste
                        while (backStack.isNotEmpty() && backStack.last() !is SetsList) {
                            backStack.removeLastOrNull()
                        }
                    },
                )
            }
            },
        )
    }
}
