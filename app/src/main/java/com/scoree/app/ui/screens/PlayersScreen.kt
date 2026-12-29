package com.scoree.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.PlayerCareerStats
import com.scoree.app.domain.PlayerSortOption
import com.scoree.app.ui.components.SelectPill
import com.scoree.app.ui.theme.ScoreeThemeExtras

@Composable
fun PlayersScreen(
    players: List<PlayerCareerStats>,
    onPlayerClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(PlayerSortOption.RUNS) }

    val sortedAndFiltered = remember(players, searchQuery, sortOption) {
        val q = searchQuery.trim().lowercase()
        val filtered = players.filter { q.isEmpty() || it.displayName.lowercase().contains(q) }
        when (sortOption) {
            PlayerSortOption.RUNS -> filtered.sortedWith(compareByDescending<PlayerCareerStats> { it.runs }.thenByDescending { it.strikeRate })
            PlayerSortOption.WICKETS -> filtered.sortedWith(compareByDescending<PlayerCareerStats> { it.wickets }.thenBy { it.bowlingEconomy })
            PlayerSortOption.STRIKE_RATE -> filtered.sortedWith(compareByDescending<PlayerCareerStats> { if (it.ballsFaced >= 1) it.strikeRate else -1.0 }.thenByDescending { it.runs })
            PlayerSortOption.SIXES -> filtered.sortedWith(compareByDescending<PlayerCareerStats> { it.sixes }.thenByDescending { it.runs })
            PlayerSortOption.MATCHES -> filtered.sortedWith(compareByDescending<PlayerCareerStats> { it.matchesPlayed }.thenByDescending { it.runs })
            PlayerSortOption.ECONOMY -> filtered.sortedWith(
                compareBy<PlayerCareerStats> { if (it.legalBallsBowled >= 6) it.bowlingEconomy else 999.0 }
                    .thenByDescending { it.wickets }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Player Stats",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${players.size} players",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search player name") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerSortOption.entries.forEach { option ->
                    SelectPill(
                        label = option.label,
                        selected = sortOption == option,
                        onClick = { sortOption = option }
                    )
                }
            }
        }

        if (sortedAndFiltered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (players.isEmpty()) "No player stats yet" else "No matching player",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (players.isEmpty()) {
                            "Stats build automatically across all matches as you type batter and bowler names."
                        } else {
                            "Try another name or clear the search box."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(sortedAndFiltered, key = { _, p -> p.normalizedKey }) { index, player ->
                    PlayerLeaderboardRow(
                        rank = index + 1,
                        player = player,
                        sortOption = sortOption,
                        onClick = { onPlayerClick(player.normalizedKey) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun PlayerLeaderboardRow(
    rank: Int,
    player: PlayerCareerStats,
    sortOption: PlayerSortOption,
    onClick: () -> Unit
) {
    val ext = ScoreeThemeExtras.colors
    val isTopThree = rank <= 3
    val highlightStat = when (sortOption) {
        PlayerSortOption.RUNS -> "${player.runs}" to "RUNS"
        PlayerSortOption.WICKETS -> "${player.wickets}" to "WKTS"
        PlayerSortOption.STRIKE_RATE -> CricketFormat.compactRate(player.strikeRate) to "SR"
        PlayerSortOption.SIXES -> "${player.sixes}" to "SIXES"
        PlayerSortOption.MATCHES -> "${player.matchesPlayed}" to "MATCHES"
        PlayerSortOption.ECONOMY -> {
            if (player.legalBallsBowled > 0) CricketFormat.compactRate(player.bowlingEconomy) to "ECON"
            else "-" to "ECON"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (rank == 1) MaterialTheme.colorScheme.primary else ext.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isTopThree) ext.turfHeader else ext.surfaceSubtle,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = if (isTopThree) ext.limeAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val summaryParts = buildList {
                    add("${player.matchesPlayed}m")
                    if (player.battingInnings > 0) add("Bat ${player.runs} (${player.highScoreText})")
                    if (player.bowlingInnings > 0) add("Bowl ${player.wickets}/${player.runsConceded}")
                }.joinToString("  •  ")
                Text(
                    text = summaryParts,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detailParts = buildList {
                    if (player.battingInnings > 0) {
                        add("4s:${player.fours} 6s:${player.sixes}")
                        add("SR:${CricketFormat.compactRate(player.strikeRate)}")
                    }
                    if (player.bowlingInnings > 0) {
                        add("Econ:${if (player.legalBallsBowled > 0) CricketFormat.compactRate(player.bowlingEconomy) else "-"}")
                    }
                }.joinToString("  •  ")
                Text(
                    text = detailParts,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = highlightStat.first,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = highlightStat.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
