package com.scoree.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scoree.app.domain.ThemePreference
import com.scoree.app.ui.screens.HistoryScreen
import com.scoree.app.ui.screens.HomeScreen
import com.scoree.app.ui.screens.LiveScoringScreen
import com.scoree.app.ui.screens.MatchDetailScreen
import com.scoree.app.ui.screens.PlayerDetailScreen
import com.scoree.app.ui.screens.PlayersScreen
import com.scoree.app.ui.screens.SetupScreen
import com.scoree.app.ui.viewmodel.ScoreeViewModel

/**
 * Typed navigation destinations without extra navigation-compose dependency bloat.
 */
sealed class ScoreeRoute {
    data object Home : ScoreeRoute()
    data object History : ScoreeRoute()
    data object Players : ScoreeRoute()
    data object Setup : ScoreeRoute()
    data class LiveScoring(val matchId: Long) : ScoreeRoute()
    data class MatchDetail(val matchId: Long) : ScoreeRoute()
    data class PlayerDetail(val normalizedKey: String) : ScoreeRoute()
}

@Composable
fun ScoreeRoot(viewModel: ScoreeViewModel) {
    val backStack = remember { mutableStateListOf<ScoreeRoute>(ScoreeRoute.Home) }
    val current = backStack.last()

    val snackbarHostState = remember { SnackbarHostState() }
    val lastToast by viewModel.lastToast.collectAsStateWithLifecycle()

    LaunchedEffect(lastToast) {
        val msg = lastToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun navigate(route: ScoreeRoute) {
        backStack.add(route)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun switchTab(tab: ScoreeRoute) {
        backStack.clear()
        backStack.add(tab)
    }

    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
    val isDark = when (themePref) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val matches by viewModel.matchListItems.collectAsStateWithLifecycle()
    val summary by viewModel.archiveSummary.collectAsStateWithLifecycle()
    val players by viewModel.playerCareers.collectAsStateWithLifecycle()
    val savedNames by viewModel.savedPlayerNames.collectAsStateWithLifecycle()

    val showBottomBar = current is ScoreeRoute.Home ||
        current is ScoreeRoute.History ||
        current is ScoreeRoute.Players

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    NavigationBarItem(
                        selected = current is ScoreeRoute.Home,
                        onClick = { switchTab(ScoreeRoute.Home) },
                        icon = { Icon(Icons.Rounded.SportsCricket, contentDescription = "Match") },
                        label = { Text("Match") }
                    )
                    NavigationBarItem(
                        selected = current is ScoreeRoute.History,
                        onClick = { switchTab(ScoreeRoute.History) },
                        icon = { Icon(Icons.Rounded.History, contentDescription = "History") },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = current is ScoreeRoute.Players,
                        onClick = { switchTab(ScoreeRoute.Players) },
                        icon = { Icon(Icons.Rounded.Groups, contentDescription = "Players") },
                        label = { Text("Players") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBottomBar) innerPadding else androidx.compose.foundation.layout.PaddingValues())
        ) {
            Crossfade(
                targetState = current,
                animationSpec = tween(durationMillis = 160),
                label = "route_fade"
            ) { route ->
                when (route) {
                    is ScoreeRoute.Home -> {
                        HomeScreen(
                            summary = summary,
                            matches = matches,
                            isDarkTheme = isDark,
                            onToggleTheme = { viewModel.toggleTheme() },
                            onNewMatch = { navigate(ScoreeRoute.Setup) },
                            onResumeMatch = { id ->
                                viewModel.selectMatch(id)
                                navigate(ScoreeRoute.LiveScoring(id))
                            },
                            onOpenMatch = { id ->
                                viewModel.selectMatch(id)
                                navigate(ScoreeRoute.MatchDetail(id))
                            },
                            onSeeAllHistory = { switchTab(ScoreeRoute.History) }
                        )
                    }

                    is ScoreeRoute.History -> {
                        HistoryScreen(
                            matches = matches,
                            onOpenMatch = { id ->
                                viewModel.selectMatch(id)
                                navigate(ScoreeRoute.MatchDetail(id))
                            },
                            onResumeMatch = { id ->
                                viewModel.selectMatch(id)
                                navigate(ScoreeRoute.LiveScoring(id))
                            }
                        )
                    }

                    is ScoreeRoute.Players -> {
                        PlayersScreen(
                            players = players,
                            onPlayerClick = { key -> navigate(ScoreeRoute.PlayerDetail(key)) }
                        )
                    }

                    is ScoreeRoute.Setup -> {
                        SetupScreen(
                            savedPlayerNames = savedNames,
                            onBack = { popBack() },
                            onStartMatch = { config ->
                                viewModel.createAndStartMatch(config) { matchId ->
                                    backStack.removeAt(backStack.lastIndex)
                                    navigate(ScoreeRoute.LiveScoring(matchId))
                                }
                            }
                        )
                    }

                    is ScoreeRoute.LiveScoring -> {
                        LaunchedEffect(route.matchId) { viewModel.selectMatch(route.matchId) }
                        val computedMatch by viewModel.selectedMatch.collectAsStateWithLifecycle()
                        val m = computedMatch?.takeIf { it.config.id == route.matchId }
                        if (m != null) {
                            LiveScoringScreen(
                                match = m,
                                savedPlayerNames = savedNames,
                                onBack = { popBack() },
                                onOpenScorecard = { id -> navigate(ScoreeRoute.MatchDetail(id)) },
                                onRecordRun = { runs -> viewModel.recordRun(route.matchId, runs) },
                                onRecordExtra = { type, extra, bat -> viewModel.recordExtra(route.matchId, type, extra, bat) },
                                onRecordWicket = { type, outName, nextName, runs, extraType, extraRuns ->
                                    viewModel.recordWicket(route.matchId, type, outName, nextName, runs, extraType, extraRuns)
                                },
                                onUndo = { viewModel.undoLastBall(route.matchId) },
                                onSwapStrike = { viewModel.swapStrike(route.matchId) },
                                onUpdatePlayers = { s, ns, b -> viewModel.updateActivePlayers(route.matchId, s, ns, b) },
                                onStartSecondInnings = { s, ns, b -> viewModel.startSecondInnings(route.matchId, s, ns, b) },
                                onEndInningsEarly = { viewModel.endCurrentInningsEarly(route.matchId) },
                                onStartNewMatch = {
                                    switchTab(ScoreeRoute.Home)
                                    navigate(ScoreeRoute.Setup)
                                }
                            )
                        }
                    }

                    is ScoreeRoute.MatchDetail -> {
                        LaunchedEffect(route.matchId) { viewModel.selectMatch(route.matchId) }
                        val computedMatch by viewModel.selectedMatch.collectAsStateWithLifecycle()
                        val m = computedMatch?.takeIf { it.config.id == route.matchId }
                        if (m != null) {
                            MatchDetailScreen(
                                match = m,
                                onBack = { popBack() },
                                onResumeScoring = { id ->
                                    popBack()
                                    navigate(ScoreeRoute.LiveScoring(id))
                                },
                                onPlayerClick = { key -> navigate(ScoreeRoute.PlayerDetail(key)) },
                                onDeleteMatch = { id ->
                                    viewModel.deleteMatch(id) {
                                        switchTab(ScoreeRoute.History)
                                    }
                                }
                            )
                        }
                    }

                    is ScoreeRoute.PlayerDetail -> {
                        val careerFlow = remember(route.normalizedKey) {
                            viewModel.observePlayerCareer(route.normalizedKey)
                        }
                        val logFlow = remember(route.normalizedKey) {
                            viewModel.observePlayerMatchLog(route.normalizedKey)
                        }
                        val career by careerFlow.collectAsStateWithLifecycle(initialValue = null)
                        val matchLog by logFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                        PlayerDetailScreen(
                            career = career,
                            matchLog = matchLog,
                            onBack = { popBack() },
                            onOpenMatch = { id ->
                                viewModel.selectMatch(id)
                                navigate(ScoreeRoute.MatchDetail(id))
                            },
                            onRenameOrMerge = { oldKey, newName ->
                                viewModel.renameOrMergePlayer(oldKey, newName) { newKey ->
                                    if (newKey != oldKey) {
                                        backStack[backStack.lastIndex] = ScoreeRoute.PlayerDetail(newKey)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
