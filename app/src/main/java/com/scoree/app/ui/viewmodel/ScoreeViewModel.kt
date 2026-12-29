package com.scoree.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.scoree.app.data.local.PreferencesManager
import com.scoree.app.data.repository.ScoreeRepository
import com.scoree.app.domain.CareerStatsCalculator
import com.scoree.app.domain.ComputedMatch
import com.scoree.app.domain.CricketEngine
import com.scoree.app.domain.DeliveryRecord
import com.scoree.app.domain.DismissalType
import com.scoree.app.domain.ExtraType
import com.scoree.app.domain.MatchConfig
import com.scoree.app.domain.MatchListItem
import com.scoree.app.domain.MatchStatus
import com.scoree.app.domain.PlayerCareerStats
import com.scoree.app.domain.PlayerMatchLogItem
import com.scoree.app.domain.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Snapshot of overall local memory statistics for the Home hub.
 */
data class ArchiveSummary(
    val totalMatches: Int = 0,
    val completedMatches: Int = 0,
    val liveMatches: Int = 0,
    val totalRuns: Int = 0,
    val totalWickets: Int = 0,
    val totalSixes: Int = 0
)

/**
 * Primary ViewModel backing every screen with lifecycle-aware reactive StateFlows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ScoreeViewModel(
    private val repository: ScoreeRepository,
    private val preferences: PreferencesManager
) : ViewModel() {

    val themePreference: StateFlow<ThemePreference> = preferences.themePreference

    val savedPlayerNames: StateFlow<List<String>> = repository.savedPlayerNames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val allMatchesFlow: Flow<List<MatchConfig>> = repository.allMatches
    private val allDeliveriesFlow: Flow<Map<Long, List<DeliveryRecord>>> = repository.allDeliveriesByMatch

    val matchListItems: StateFlow<List<MatchListItem>> = combine(
        allMatchesFlow,
        allDeliveriesFlow
    ) { matches, deliveriesMap ->
        matches.map { match ->
            CricketEngine.toMatchListItem(match, deliveriesMap[match.id].orEmpty())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archiveSummary: StateFlow<ArchiveSummary> = combine(
        allMatchesFlow,
        allDeliveriesFlow
    ) { matches, deliveriesMap ->
        var runs = 0
        var wickets = 0
        var sixes = 0
        deliveriesMap.values.forEach { list ->
            list.forEach { d ->
                runs += d.totalRuns
                if (d.isWicket) wickets += 1
                if (d.runsOffBat == 6) sixes += 1
            }
        }
        ArchiveSummary(
            totalMatches = matches.size,
            completedMatches = matches.count { it.status == MatchStatus.COMPLETED },
            liveMatches = matches.count { it.status != MatchStatus.COMPLETED },
            totalRuns = runs,
            totalWickets = wickets,
            totalSixes = sixes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArchiveSummary())

    val playerCareers: StateFlow<List<PlayerCareerStats>> = combine(
        allMatchesFlow,
        allDeliveriesFlow
    ) { matches, deliveriesMap ->
        CareerStatsCalculator.computeAllPlayers(matches, deliveriesMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedMatchId = MutableStateFlow<Long?>(null)
    val selectedMatchId: StateFlow<Long?> = _selectedMatchId.asStateFlow()

    val selectedMatch: StateFlow<ComputedMatch?> = _selectedMatchId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeComputedMatch(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _lastToast = MutableStateFlow<String?>(null)
    val lastToast: StateFlow<String?> = _lastToast.asStateFlow()

    fun selectMatch(matchId: Long?) {
        _selectedMatchId.value = matchId
    }

    fun observePlayerMatchLog(normalizedKey: String): Flow<List<PlayerMatchLogItem>> = combine(
        allMatchesFlow,
        allDeliveriesFlow
    ) { matches, deliveriesMap ->
        CareerStatsCalculator.buildPlayerMatchLog(normalizedKey, matches, deliveriesMap)
    }

    fun observePlayerCareer(normalizedKey: String): Flow<PlayerCareerStats?> =
        playerCareers.map { list -> list.firstOrNull { it.normalizedKey == normalizedKey } }

    fun toggleTheme() {
        val next = when (themePreference.value) {
            ThemePreference.DARK -> ThemePreference.LIGHT
            ThemePreference.LIGHT, ThemePreference.SYSTEM -> ThemePreference.DARK
        }
        preferences.setTheme(next)
    }

    fun clearToast() {
        _lastToast.value = null
    }

    fun createAndStartMatch(
        config: MatchConfig,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.createMatch(config)
            _selectedMatchId.value = id
            onCreated(id)
        }
    }

    fun recordRun(matchId: Long, runs: Int) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsOffBat = runs,
                extraType = ExtraType.NONE,
                extraRuns = 0
            )
        }
    }

    fun recordExtra(matchId: Long, extraType: ExtraType, extraRuns: Int, runsOffBat: Int = 0) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsOffBat = runsOffBat,
                extraType = extraType,
                extraRuns = extraRuns
            )
        }
    }

    fun recordWicket(
        matchId: Long,
        dismissalType: DismissalType,
        dismissedPlayerName: String,
        nextBatterName: String,
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0
    ) {
        viewModelScope.launch {
            repository.recordDelivery(
                matchId = matchId,
                runsOffBat = runsOffBat,
                extraType = extraType,
                extraRuns = extraRuns,
                isWicket = true,
                dismissalType = dismissalType,
                dismissedPlayerName = dismissedPlayerName,
                nextBatterName = nextBatterName
            )
        }
    }

    fun undoLastBall(matchId: Long) {
        viewModelScope.launch {
            val ok = repository.undoLastDelivery(matchId)
            _lastToast.value = if (ok) "Last ball undone" else "Nothing to undo"
        }
    }

    fun swapStrike(matchId: Long) {
        viewModelScope.launch {
            repository.swapStrike(matchId)
        }
    }

    fun updateActivePlayers(
        matchId: Long,
        striker: String? = null,
        nonStriker: String? = null,
        bowler: String? = null
    ) {
        viewModelScope.launch {
            repository.updateActivePlayers(matchId, striker, nonStriker, bowler)
        }
    }

    fun startSecondInnings(
        matchId: Long,
        striker: String,
        nonStriker: String,
        bowler: String
    ) {
        viewModelScope.launch {
            repository.startSecondInnings(matchId, striker, nonStriker, bowler)
        }
    }

    fun endCurrentInningsEarly(matchId: Long) {
        viewModelScope.launch {
            repository.endCurrentInningsEarly(matchId)
        }
    }

    fun deleteMatch(matchId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
            if (_selectedMatchId.value == matchId) {
                _selectedMatchId.value = null
            }
            _lastToast.value = "Match deleted"
            onDeleted()
        }
    }

    fun renameOrMergePlayer(oldKey: String, newName: String, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.renameOrMergePlayer(oldKey, newName)
            _lastToast.value = "Player updated across all matches"
            onDone(com.scoree.app.domain.CricketFormat.normalizeKey(newName))
        }
    }

    class Factory(
        private val repository: ScoreeRepository,
        private val preferences: PreferencesManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScoreeViewModel(repository, preferences) as T
        }
    }
}
