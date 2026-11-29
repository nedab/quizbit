package com.nedab.quizbit.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nedab.quizbit.R
import com.nedab.quizbit.ui.navigation.AppNavKey
import com.nedab.quizbit.ui.navigation.Collections
import com.nedab.quizbit.ui.navigation.DetailPlaceholderText
import com.nedab.quizbit.ui.navigation.LIST_DETAIL_MIN_WIDTH_DP
import com.nedab.quizbit.ui.navigation.QrScan
import com.nedab.quizbit.ui.navigation.QrShow
import com.nedab.quizbit.ui.navigation.Quiz
import com.nedab.quizbit.ui.navigation.SetDetail
import com.nedab.quizbit.ui.navigation.SetEditor
import com.nedab.quizbit.ui.navigation.SetLevels
import com.nedab.quizbit.ui.navigation.SetsList
import com.nedab.quizbit.ui.navigation.SetsOverview
import com.nedab.quizbit.ui.navigation.MoreQuestions
import com.nedab.quizbit.ui.navigation.Profiles
import com.nedab.quizbit.ui.navigation.Settings
import com.nedab.quizbit.ui.navigation.Stats
import com.nedab.quizbit.ui.navigation.Summary
import com.nedab.quizbit.ui.navigation.detailPaneMetadata
import com.nedab.quizbit.ui.navigation.listPaneMetadata
import com.nedab.quizbit.ui.navigation.rememberListDetailSceneStrategy
import com.nedab.quizbit.ui.components.BreadcrumbBar
import com.nedab.quizbit.ui.screens.CollectionsScreen
import com.nedab.quizbit.ui.screens.QrScanScreen
import com.nedab.quizbit.ui.screens.QrShowScreen
import com.nedab.quizbit.ui.screens.QuizScreen
import com.nedab.quizbit.ui.screens.SetDetailScreen
import com.nedab.quizbit.ui.screens.SetEditorScreen
import com.nedab.quizbit.ui.screens.SetLevelsScreen
import com.nedab.quizbit.ui.screens.SetsOverviewScreen
import com.nedab.quizbit.ui.screens.MoreQuestionsScreen
import com.nedab.quizbit.ui.screens.ProfilesScreen
import com.nedab.quizbit.ui.screens.SetsScreen
import com.nedab.quizbit.ui.screens.StatsScreen
import com.nedab.quizbit.ui.screens.SettingsScreen
import com.nedab.quizbit.ui.screens.SummaryScreen

/**
 * Navigation 3 (type-safe): back stack is a list of [AppNavKey]s – add = push, back = pop.
 *
 * Top-level navigation (M3 adaptive, 2026-11-28, keeps the app flat – no deep nesting):
 * compact width → bottom bar, wide (tablet) → navigation rail, both only on top-level screens.
 * Breadcrumbs on top show the current level and jump back on tap.
 * Entry decorators (official Nav3 standard) give every screen its own ViewModel + saveable state.
 */
@Composable
fun QuizNavHost() {
    val backStack = rememberNavBackStack(SetsList())

    // Master-Detail: zweispaltig ab 840 dp; darunter zentriert max 600 dp
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth.value >= LIST_DETAIL_MIN_WIDTH_DP
        val contentMaxDp = minOf(maxWidth, 700.dp) // volle Breite bis 700 dp (Tablet-Hochformat)
        val listDetailStrategy: androidx.navigation3.scene.SceneStrategy<NavKey> =
            rememberListDetailSceneStrategy<NavKey>(
                isWide = wide,
                detailPlaceholder = { DetailPlaceholderText() },
            )

        // Top-level-Ziele for BottomBar/Rail
        val topLevel: List<Pair<NavKey, Int>> = listOf(
            SetsList() to R.string.all_sets,
            Collections to R.string.collections_title,
            Settings to R.string.settings,
        )
        fun isTopLevel(key: NavKey) = topLevel.any { it.first::class.isInstance(key) }
        fun navigateTop(key: AppNavKey) {
            while (backStack.size > 1 && !isTopLevel(backStack.last())) backStack.removeLastOrNull()
            if (backStack.last() != key) backStack.add(key)
        }
        val showChrome = backStack.lastOrNull()?.let { isTopLevel(it) } == true

        val topItems = listOf(
            Triple(SetsList() as AppNavKey, R.string.all_sets, R.drawable.ic_home),
            Triple(Collections as AppNavKey, R.string.collections_title, R.drawable.ic_folder_open),
            Triple(Settings as AppNavKey, R.string.settings, R.drawable.ic_settings),
        )
        fun selectedFor(key: AppNavKey) =
            backStack.lastOrNull()?.let { last -> isTopLevel(last) && key::class.isInstance(last) } == true


        /** Nav-Bar/Rail colors: active item = solid primary pill with onPrimary icon (WCAG contrast-checked), label always visible. */
        @Composable
        fun navItemColors() = androidx.compose.material3.NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        @Composable
        fun railItemColors() = androidx.compose.material3.NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        @Composable
        fun content() {
            Column(modifier = Modifier.fillMaxSize()) {
                BreadcrumbBar(
                    modifier = Modifier.statusBarsPadding(), // nicht unter die Systemleiste rutschen (User-Bug 2026-11-29)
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
                            Modifier.align(Alignment.TopCenter).widthIn(max = contentMaxDp).fillMaxHeight()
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
                                    onMoreQuestions = { backStack.add(MoreQuestions) },
                                    onProfiles = { backStack.add(Profiles) },
                                    onStats = { backStack.add(Stats) },
                                )
                            }
                            entry<MoreQuestions> {
                                MoreQuestionsScreen(onBack = { backStack.removeLastOrNull() })
                            }
                            entry<Profiles> {
                                ProfilesScreen(onBack = { backStack.removeLastOrNull() })
                            }
                            entry<Stats> {
                                StatsScreen(onBack = { backStack.removeLastOrNull() })
                            }
                            entry<Collections> {
                                CollectionsScreen(
                                    onBack = { backStack.removeLastOrNull() },
                                    onOpenCollection = { collection ->
                                        backStack.removeLastOrNull()
                                        backStack.add(SetsList(collection.id, collection.name))
                                    },
                                )
                            }
                            entry<SetDetail>(metadata = detailPaneMetadata()) { key ->
                                SetDetailScreen(
                                    setId = key.setId,
                                    onBack = { backStack.removeLastOrNull() },
                                    onStartQuiz = { onlyDue, selfCheck, wrongOnly -> backStack.add(Quiz(key.setId, onlyDue, selfCheck, key.setName, wrongOnly)) },
                                    onShowQr = { setName -> backStack.add(QrShow(key.setId, setName)) },
                                    onShowLevels = { backStack.add(SetLevels(key.setId, key.setName)) },
                                )
                            }
                            entry<Quiz> { key ->
                                QuizScreen(
                                    setId = key.setId,
                                    onlyDue = key.onlyDue,
                                    selfCheck = key.selfCheck,
                                    wrongOnly = key.wrongOnly,
                                    setName = key.setName,
                                    onFinished = { correct, total, avgAnswerMs, fast ->
                                        backStack.removeLastOrNull()
                                        backStack.add(Summary(key.setId, correct, total, avgAnswerMs, fast, key.setName))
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
                                    fast = key.fast,
                                    setName = key.setName,
                                    onAgain = {
                                        backStack.removeLastOrNull()
                                        backStack.add(Quiz(key.setId, onlyDue = false, setName = key.setName))
                                    },
                                    onBackToSets = {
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

        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showChrome) {
                    NavigationRail {
                        topItems.forEach { (key, labelRes, iconRes) ->
                            NavigationRailItem(
                                selected = selectedFor(key),
                                onClick = { navigateTop(key) },
                                icon = { Icon(painterResource(iconRes), contentDescription = null) },
                                label = { Text(stringResource(labelRes)) },
                                alwaysShowLabel = true,
                                colors = railItemColors(),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) { content() }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) { content() }
                if (showChrome) {
                    NavigationBar {
                        topItems.forEach { (key, labelRes, iconRes) ->
                            NavigationBarItem(
                                selected = selectedFor(key),
                                onClick = { navigateTop(key) },
                                icon = { Icon(painterResource(iconRes), contentDescription = null) },
                                label = { Text(stringResource(labelRes)) },
                                alwaysShowLabel = true,
                                colors = navItemColors(),
                            )
                        }
                    }
                }
            }
        }
    }
}
