package com.example.android_app_test_v1.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.android_app_test_v1.ui.navigation.AppNavKey
import com.example.android_app_test_v1.ui.navigation.Collections
import com.example.android_app_test_v1.ui.navigation.DetailPlaceholderText
import com.example.android_app_test_v1.ui.navigation.LIST_DETAIL_MIN_WIDTH_DP
import com.example.android_app_test_v1.ui.navigation.detailPaneMetadata
import com.example.android_app_test_v1.ui.navigation.listPaneMetadata
import com.example.android_app_test_v1.ui.navigation.rememberListDetailSceneStrategy
import com.example.android_app_test_v1.ui.navigation.QrScan
import com.example.android_app_test_v1.ui.navigation.QrShow
import com.example.android_app_test_v1.ui.navigation.Quiz
import com.example.android_app_test_v1.ui.navigation.SetDetail
import com.example.android_app_test_v1.ui.navigation.SetsList
import com.example.android_app_test_v1.ui.navigation.SetEditor
import com.example.android_app_test_v1.ui.navigation.SetLevels
import com.example.android_app_test_v1.ui.navigation.SetsOverview
import com.example.android_app_test_v1.ui.navigation.Settings
import com.example.android_app_test_v1.ui.navigation.Summary
import com.example.android_app_test_v1.ui.components.BreadcrumbBar
import com.example.android_app_test_v1.ui.screens.CollectionsScreen
import com.example.android_app_test_v1.ui.screens.QrScanScreen
import com.example.android_app_test_v1.ui.screens.QrShowScreen
import com.example.android_app_test_v1.ui.screens.QuizScreen
import com.example.android_app_test_v1.ui.screens.SetDetailScreen
import com.example.android_app_test_v1.ui.screens.SetsScreen
import com.example.android_app_test_v1.ui.screens.SetEditorScreen
import com.example.android_app_test_v1.ui.screens.SetLevelsScreen
import com.example.android_app_test_v1.ui.screens.SetsOverviewScreen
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

    // Master-Detail: ab 840 dp Breite zweispaltig (Liste+Detail), darunter einzelner Screen
    // Adaptiv: Content nie gestreckt – bis 840 dp zentriert mit max 600 dp, darüber volle Breite (zweispaltig)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth.value >= LIST_DETAIL_MIN_WIDTH_DP
        val listDetailStrategy: androidx.navigation3.scene.SceneStrategy<androidx.navigation3.runtime.NavKey> =
            rememberListDetailSceneStrategy<androidx.navigation3.runtime.NavKey>(
                isWide = wide,
                detailPlaceholder = { DetailPlaceholderText() },
            )

        Column(modifier = Modifier.fillMaxSize()) {
        // Breadcrumb oben (wie Browser-Adressleiste): zeigt die aktuelle Ebene, Klick springt zurück
        BreadcrumbBar(
            backStack = backStack,
            onNavigateTo = { index ->
                while (backStack.size > index + 1) backStack.removeLastOrNull()
            },
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            NavDisplay(
                modifier = if (wide) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.align(Alignment.TopCenter).widthIn(max = 600.dp).fillMaxHeight()
                },
                backStack = backStack,
                sceneStrategies = listOf(listDetailStrategy),
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
            entry<SetsList>(
                metadata = listPaneMetadata(),
            ) { key ->
                SetsScreen(
                    collectionId = key.collectionId,
                    onSetClick = { set -> backStack.add(SetDetail(set.id, set.name)) },
                    onCollectionsClick = { backStack.add(Collections) },
                    onOpenSettings = { backStack.add(Settings) },
                    onScanQr = { backStack.add(QrScan) },
                    onQuickStart = { setId -> backStack.add(Quiz(setId)) },
                    onSetsOverview = { backStack.add(SetsOverview) },
                )
            }
            entry<SetsOverview> {
                SetsOverviewScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onSetClick = { set -> backStack.add(SetDetail(set.id, set.name)) },
                    onEditSet = { setId -> backStack.add(SetEditor(setId)) },
                    onNewSet = { backStack.add(SetEditor(null)) },
                )
            }
            entry<SetLevels> { key ->
                SetLevelsScreen(setId = key.setId, setName = key.setName, onBack = { backStack.removeLastOrNull() })
            }
            entry<SetEditor> { key ->
                SetEditorScreen(
                    setId = key.setId,
                    onBack = { backStack.removeLastOrNull() },
                    onSaved = {
                        while (backStack.isNotEmpty() && backStack.last() !is SetsOverview && backStack.last() !is SetsList) {
                            backStack.removeLastOrNull()
                        }
                    },
                )
            }
            entry<QrScan> {
                QrScanScreen(onBack = { backStack.removeLastOrNull() })
            }
            entry<QrShow> { key ->
                QrShowScreen(setId = key.setId, setName = key.setName, onBack = { backStack.removeLastOrNull() })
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
            entry<SetDetail>(metadata = detailPaneMetadata()) { key ->
                SetDetailScreen(
                    setId = key.setId,
                    onBack = { backStack.removeLastOrNull() },
                    onStartQuiz = { onlyDue -> backStack.add(Quiz(key.setId, onlyDue)) },
                    onShowQr = { setName -> backStack.add(QrShow(key.setId, setName)) },
                        onShowLevels = { backStack.add(SetLevels(key.setId, key.setName)) },
                )
            }
            entry<Quiz> { key ->
                QuizScreen(
                    setId = key.setId,
                    onlyDue = key.onlyDue,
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
                        backStack.add(Quiz(key.setId, onlyDue = false))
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
    }
}
