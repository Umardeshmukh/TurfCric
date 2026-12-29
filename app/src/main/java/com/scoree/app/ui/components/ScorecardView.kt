package com.scoree.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.InningsState
import com.scoree.app.ui.theme.ScoreeThemeExtras

/**
 * Full innings scorecard showing batting table, extras, bowling figures, FOW, and over-by-over balls.
 */
@Composable
fun InningsScorecardView(
    innings: InningsState,
    onPlayerClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Innings total strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ext.turfHeader,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = innings.battingTeamName,
                        style = MaterialTheme.typography.titleLarge,
                        color = ext.turfOnHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "RR ${CricketFormat.rate(innings.runRate)} • 4s: ${innings.fours}  6s: ${innings.sixes}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.turfOnHeaderMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${innings.runs}/${innings.wickets}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = ext.limeAccent
                    )
                    Text(
                        text = "${innings.oversText} ov",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.turfOnHeaderMuted
                    )
                }
            }
        }

        // Batting table
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BATTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    StatHeader("R", 34.dp)
                    StatHeader("B", 34.dp)
                    StatHeader("4s", 30.dp)
                    StatHeader("6s", 30.dp)
                    StatHeader("SR", 48.dp)
                }
                DividerLine()
                if (innings.batters.isEmpty()) {
                    Text(
                        text = "No balls bowled yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    innings.batters.forEachIndexed { index, b ->
                        val rowClick = if (onPlayerClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPlayerClick(b.name) }
                        } else Modifier
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(rowClick)
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (b.isOut) b.name else "${b.name} *",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (b.isOut) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = b.dismissalText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatCell("${b.runs}", 34.dp, bold = true)
                            StatCell("${b.balls}", 34.dp)
                            StatCell("${b.fours}", 30.dp)
                            StatCell("${b.sixes}", 30.dp)
                            StatCell(CricketFormat.compactRate(b.strikeRate), 48.dp)
                        }
                        if (index < innings.batters.lastIndex) DividerLine()
                    }
                }
                DividerLine()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Extras",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${innings.totalExtras}  (WD ${innings.wides}, NB ${innings.noBalls}, B ${innings.byes}, LB ${innings.legByes})",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Bowling table
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BOWLER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    StatHeader("O", 36.dp)
                    StatHeader("M", 28.dp)
                    StatHeader("R", 34.dp)
                    StatHeader("W", 30.dp)
                    StatHeader("ECON", 48.dp)
                }
                DividerLine()
                if (innings.bowlers.isEmpty()) {
                    Text(
                        text = "No overs bowled yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    innings.bowlers.forEachIndexed { index, bw ->
                        val rowClick = if (onPlayerClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPlayerClick(bw.name) }
                        } else Modifier
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(rowClick)
                                .padding(horizontal = 4.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bw.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatCell(bw.oversText, 36.dp)
                            StatCell("${bw.maidens}", 28.dp)
                            StatCell("${bw.runsConceded}", 34.dp)
                            StatCell("${bw.wickets}", 30.dp, bold = true)
                            StatCell(CricketFormat.compactRate(bw.economy), 48.dp)
                        }
                        if (index < innings.bowlers.lastIndex) DividerLine()
                    }
                }
            }
        }

        // Fall of wickets
        if (innings.fallOfWickets.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Fall of Wickets",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        innings.fallOfWickets.forEach { fow ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.surfaceSubtle
                            ) {
                                Text(
                                    text = "${fow.scoreAtWicket}-${fow.wicketNumber} (${fow.batterName}, ${fow.overText})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Over-by-over ball breakdown
        if (innings.overs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Over-by-Over",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    innings.overs.forEachIndexed { idx, over ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Over ${over.overNumber} • ${over.bowlerName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${over.runsInOver} run${if (over.runsInOver == 1) "" else "s"}${if (over.wicketsInOver > 0) " • ${over.wicketsInOver} W" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                over.deliveries.forEach { d ->
                                    OverBallChip(delivery = d, size = 32.dp)
                                }
                            }
                        }
                        if (idx < innings.overs.lastIndex) DividerLine()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatHeader(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun StatCell(text: String, width: androidx.compose.ui.unit.Dp, bold: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFeatureSettings = "tnum",
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ScoreeThemeExtras.colors.hairline)
    )
}
