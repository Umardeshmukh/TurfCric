package com.scoree.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.DeliveryRecord
import com.scoree.app.domain.ExtraType
import com.scoree.app.domain.MatchListItem
import com.scoree.app.domain.MatchStatus
import com.scoree.app.ui.theme.ScoreeThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Circular color-coded ball indicator used in live over tape & over-by-over breakdown.
 */
@Composable
fun OverBallChip(
    delivery: DeliveryRecord,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    val (bg, fg) = when {
        delivery.isWicket -> ext.wicketBg to ext.wicketFg
        delivery.extraType == ExtraType.WIDE || delivery.extraType == ExtraType.NO_BALL ->
            ext.extraBg to ext.extraFg
        delivery.extraType == ExtraType.BYE || delivery.extraType == ExtraType.LEG_BYE ->
            ext.extraTintBg to ext.extraTintFg
        delivery.runsOffBat == 6 -> ext.runSixBg to ext.runSixFg
        delivery.runsOffBat == 4 -> ext.runFourBg to ext.runFourFg
        delivery.runsOffBat == 0 -> ext.runDotBg to ext.runDotFg
        else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
    }
    val label = delivery.shortBadge
    val isCompactText = label.length >= 2

    Surface(
        modifier = modifier
            .height(size)
            .widthIn(min = size),
        shape = CircleShape,
        color = bg,
        border = if (delivery.runsOffBat in 1..3 && delivery.extraType == ExtraType.NONE && !delivery.isWicket) {
            BorderStroke(1.dp, ext.hairline)
        } else null
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = if (isCompactText) 8.dp else 0.dp)
        ) {
            Text(
                text = label,
                color = fg,
                fontSize = if (label.length >= 4) 10.sp else if (isCompactText) 12.sp else 15.sp,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
    }
}

/**
 * Reusable text input for player names with live horizontal autocomplete chips from match history.
 */
@Composable
fun PlayerNameInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    excludeKeys: Set<String> = emptySet(),
    placeholder: String = "Type player name",
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filteredSuggestions = remember(value, suggestions, excludeKeys) {
        val query = CricketFormat.normalizeKey(value)
        suggestions
            .filter { name ->
                val key = CricketFormat.normalizeKey(name)
                key.isNotEmpty() && key !in excludeKeys &&
                    (query.isEmpty() || key.contains(query)) &&
                    key != query
            }
            .take(8)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(onAny = { onImeAction() }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (filteredSuggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredSuggestions.forEach { name ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onValueChange(name) }
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact match summary card used on both Home and History screens.
 */
@Composable
fun MatchSummaryCard(
    item: MatchListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    val isLive = item.status != MatchStatus.COMPLETED
    val dateLabel = remember(item.createdAt) {
        SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(item.createdAt))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isLive) MaterialTheme.colorScheme.primary else ext.hairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isLive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ext.wicketBg
                        ) {
                            Text(
                                text = if (item.status == MatchStatus.INNINGS_BREAK) "BREAK" else "LIVE",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${item.oversPerInnings} ov • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.SportsCricket,
                    contentDescription = null,
                    tint = if (isLive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            TeamScoreRow(
                teamName = item.firstInningsTeam,
                score = item.firstInningsScore,
                overs = "${item.firstInningsOvers} ov"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TeamScoreRow(
                teamName = item.secondInningsTeam,
                score = item.secondInningsScore,
                overs = if (item.secondInningsScore == "-") "Yet to bat" else "${item.secondInningsOvers} ov"
            )

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ext.hairline)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.resultSummary.ifBlank {
                        if (item.status == MatchStatus.INNINGS_BREAK) "Innings break — tap to resume"
                        else "Match in progress — tap to score"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isLive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.mvpName.isNotBlank() && item.status == MatchStatus.COMPLETED) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MVP: ${item.mvpName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamScoreRow(teamName: String, score: String, overs: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = teamName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = overs,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = score,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Reusable pill chip selector used for overs, wickets, filters, and sort options.
 */
@Composable
fun SelectPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    padding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (selected) MaterialTheme.colorScheme.primary else ScoreeThemeExtras.colors.hairline

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(padding)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
