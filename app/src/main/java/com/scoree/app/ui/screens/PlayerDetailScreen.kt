package com.scoree.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.PlayerCareerStats
import com.scoree.app.domain.PlayerMatchLogItem
import com.scoree.app.ui.theme.ScoreeThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlayerDetailScreen(
    career: PlayerCareerStats?,
    matchLog: List<PlayerMatchLogItem>,
    onBack: () -> Unit,
    onOpenMatch: (Long) -> Unit,
    onRenameOrMerge: (oldKey: String, newName: String) -> Unit
) {
    val ext = ScoreeThemeExtras.colors
    var showRenameDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = career?.displayName ?: "Player Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (career != null) {
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename or merge player")
                }
            }
        }

        if (career == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Player data not found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero career banner
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ext.turfHeader,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = career.displayName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = ext.turfOnHeader
                                    )
                                    Text(
                                        text = "${career.matchesPlayed} match${if (career.matchesPlayed == 1) "" else "es"} recorded locally",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.turfOnHeaderMuted
                                    )
                                }
                                if (career.mvpCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.limeAccent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.EmojiEvents, null, tint = ext.limeOnAccent, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "${career.mvpCount} MVP",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                color = ext.limeOnAccent
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                HeroMetric("Runs", "${career.runs}")
                                HeroMetric("Best", career.highScoreText)
                                HeroMetric("Wickets", "${career.wickets}")
                                HeroMetric("BB", career.bestFiguresText)
                            }
                        }
                    }
                }

                // Batting Career Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Batting Career", style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.fillMaxWidth()) {
                                StatGridItem("Innings", "${career.battingInnings}", Modifier.weight(1f))
                                StatGridItem("Not Outs", "${career.notOuts}", Modifier.weight(1f))
                                StatGridItem("Average", CricketFormat.compactRate(career.battingAverage), Modifier.weight(1f))
                                StatGridItem("SR", CricketFormat.compactRate(career.strikeRate), Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth()) {
                                StatGridItem("Balls", "${career.ballsFaced}", Modifier.weight(1f))
                                StatGridItem("4s / 6s", "${career.fours} / ${career.sixes}", Modifier.weight(1f))
                                StatGridItem("20+ / 50+", "${career.twentiesOrMore} / ${career.fiftiesOrMore}", Modifier.weight(1f))
                                StatGridItem("Ducks", "${career.ducks}", Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Bowling Career Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Bowling Career", style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.fillMaxWidth()) {
                                StatGridItem("Innings", "${career.bowlingInnings}", Modifier.weight(1f))
                                StatGridItem("Overs", career.oversBowledText, Modifier.weight(1f))
                                StatGridItem("Runs", "${career.runsConceded}", Modifier.weight(1f))
                                StatGridItem("Econ", if (career.legalBallsBowled > 0) CricketFormat.compactRate(career.bowlingEconomy) else "-", Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth()) {
                                StatGridItem("Wickets", "${career.wickets}", Modifier.weight(1f))
                                StatGridItem("Best", career.bestFiguresText, Modifier.weight(1f))
                                StatGridItem("Dots", "${career.dotsBowled}", Modifier.weight(1f))
                                StatGridItem("WD / NB", "${career.widesBowled} / ${career.noBallsBowled}", Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Match Log Header
                item {
                    Text(
                        text = "Match-by-Match Log (${matchLog.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(matchLog, key = { it.matchId }) { entry ->
                    val dateStr = remember(entry.dateMillis) {
                        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(entry.dateMillis))
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenMatch(entry.matchId) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.opponentText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.resultSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (entry.battingText != null) {
                                Text(
                                    text = "Bat: ${entry.battingText}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (entry.bowlingText != null) {
                                Text(
                                    text = "Bowl: ${entry.bowlingText}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showRenameDialog && career != null) {
        var newName by remember { mutableStateOf(career.displayName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename or Merge Player") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fix a typo or type another existing player's exact name to merge all stats across every match.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text("New Name") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = CricketFormat.cleanName(newName)
                        if (clean.isNotEmpty()) {
                            onRenameOrMerge(career.normalizedKey, clean)
                            showRenameDialog = false
                        }
                    },
                    enabled = newName.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeroMetric(label: String, value: String) {
    val ext = ScoreeThemeExtras.colors
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.ExtraBold
            ),
            color = ext.limeAccent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ext.turfOnHeaderMuted
        )
    }
}

@Composable
private fun StatGridItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
