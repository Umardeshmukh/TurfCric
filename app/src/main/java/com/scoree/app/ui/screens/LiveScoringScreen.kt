package com.scoree.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.scoree.app.domain.ComputedMatch
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.DismissalType
import com.scoree.app.domain.ExtraType
import com.scoree.app.domain.MatchStatus
import com.scoree.app.domain.ShareFormatter
import com.scoree.app.ui.components.OverBallChip
import com.scoree.app.ui.components.PlayerNameInput
import com.scoree.app.ui.components.SelectPill
import com.scoree.app.ui.theme.ScoreeThemeExtras

private enum class EditPlayerSlot {
    STRIKER, NON_STRIKER, BOWLER
}

/**
 * Primary live scoring console built for fast, one-hand thumb tapping in box cricket.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScoringScreen(
    match: ComputedMatch,
    savedPlayerNames: List<String>,
    onBack: () -> Unit,
    onOpenScorecard: (Long) -> Unit,
    onRecordRun: (Int) -> Unit,
    onRecordExtra: (ExtraType, Int, Int) -> Unit,
    onRecordWicket: (DismissalType, String, String, Int, ExtraType, Int) -> Unit,
    onUndo: () -> Unit,
    onSwapStrike: () -> Unit,
    onUpdatePlayers: (striker: String?, nonStriker: String?, bowler: String?) -> Unit,
    onStartSecondInnings: (striker: String, nonStriker: String, bowler: String) -> Unit,
    onEndInningsEarly: () -> Unit,
    onStartNewMatch: () -> Unit
) {
    val ext = ScoreeThemeExtras.colors
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val config = match.config
    val inn = match.activeInnings

    var showWicketSheet by remember { mutableStateOf(false) }
    var showOverCompleteSheet by remember { mutableStateOf(false) }
    var showEndInningsConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var editSlot by remember { mutableStateOf<EditPlayerSlot?>(null) }
    var activeExtraTray by remember { mutableStateOf<ExtraType?>(null) }

    // Automatically open Next Bowler prompt after completing a 6-ball over
    LaunchedEffect(inn.legalBalls, config.status, config.bowlerName, inn.isOverJustCompleted) {
        if (config.status == MatchStatus.IN_PROGRESS &&
            inn.isOverJustCompleted &&
            config.bowlerName.isBlank()
        ) {
            showOverCompleteSheet = true
        }
    }

    // Build smart suggestions prioritizing players already used in this match + memory
    val playerSuggestions = remember(savedPlayerNames, inn.batters, inn.bowlers, match.firstInnings) {
        val currentMatchPlayers = buildList {
            match.firstInnings.bowlers.forEach { add(it.name) }
            match.firstInnings.batters.forEach { add(it.name) }
            inn.bowlers.forEach { add(it.name) }
            inn.batters.forEach { add(it.name) }
        }
        (currentMatchPlayers + savedPlayerNames)
            .map { CricketFormat.cleanName(it) }
            .filter { it.isNotEmpty() }
            .distinctBy { CricketFormat.normalizeKey(it) }
    }

    val strikerName = match.activeStrikerName.ifBlank { "Tap to set batter" }
    val nonStrikerName = match.activeNonStrikerName
    val bowlerName = match.activeBowlerName.ifBlank { "Tap to set bowler" }
    val strikerStats = inn.findBatter(match.activeStrikerName)
    val nonStrikerStats = inn.findBatter(match.activeNonStrikerName)
    val bowlerStats = inn.findBowler(match.activeBowlerName)

    fun shareScorecard() {
        val text = ShareFormatter.formatMatchSummary(match)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Scorecard"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // 1. Deep Turf Header Scoreboard (full-bleed top)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ext.turfHeader)
                .statusBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ext.turfOnHeader
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${config.teamAName} vs ${config.teamBName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ext.turfOnHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (config.currentInnings == 1) "1st" else "2nd"} Innings • ${config.oversPerInnings} ov match",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.turfOnHeaderMuted
                    )
                }
                IconButton(onClick = { onOpenScorecard(config.id) }) {
                    Icon(
                        Icons.Rounded.Assessment,
                        contentDescription = "Full Scorecard",
                        tint = ext.turfOnHeader
                    )
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = ext.turfOnHeader
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share Scorecard") },
                            leadingIcon = { Icon(Icons.Rounded.Share, null) },
                            onClick = {
                                showMenu = false
                                shareScorecard()
                            }
                        )
                        if (config.status == MatchStatus.IN_PROGRESS) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (config.currentInnings == 1) "End 1st Innings" else "End Match Now")
                                },
                                leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                                onClick = {
                                    showMenu = false
                                    showEndInningsConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            // Big Bold Score Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = inn.battingTeamName,
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.turfOnHeaderMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (inn.nextBallIsFreeHit && config.status == MatchStatus.IN_PROGRESS) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.extraBg
                            ) {
                                Text(
                                    text = "FREE HIT",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${inn.runs}/${inn.wickets}",
                            style = MaterialTheme.typography.displayLarge,
                            color = ext.turfOnHeader,
                            maxLines = 1
                        )
                        Text(
                            text = "(${inn.oversText} / ${config.oversPerInnings})",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = ext.limeAccent,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "CRR ${CricketFormat.rate(inn.runRate)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = ext.turfOnHeader
                    )
                    Text(
                        text = "Extras ${inn.totalExtras}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = ext.turfOnHeaderMuted
                    )
                }
            }

            // Chase Target Strip (2nd innings)
            if (config.currentInnings == 2 && match.target != null) {
                val needed = match.runsNeeded ?: 0
                val ballsLeft = match.ballsRemaining ?: 0
                val rrr = match.requiredRunRate?.let { CricketFormat.rate(it) } ?: "-"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.turfHeaderDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (config.status == MatchStatus.COMPLETED) {
                            config.resultSummary
                        } else {
                            "Target ${match.target}  •  Need $needed off $ballsLeft ball${if (ballsLeft == 1) "" else "s"}  •  RRR $rrr"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = ext.limeAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // This Over Ball-by-Ball Tape
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (inn.isOverJustCompleted) "OVER DONE" else "THIS OVER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.turfOnHeaderMuted
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ballsToShow = if (inn.currentOverDeliveries.isNotEmpty()) {
                        inn.currentOverDeliveries
                    } else {
                        inn.overs.lastOrNull()?.deliveries.orEmpty()
                    }
                    if (ballsToShow.isEmpty()) {
                        Text(
                            text = "Ready for ball 1",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.turfOnHeaderMuted
                        )
                    } else {
                        ballsToShow.forEach { d ->
                            OverBallChip(delivery = d, size = 30.dp)
                        }
                    }
                }
            }
        }

        // Branch cleanly by match status
        when (config.status) {
            MatchStatus.INNINGS_BREAK -> {
                InningsBreakPanel(
                    match = match,
                    savedPlayerNames = playerSuggestions,
                    onStartSecondInnings = onStartSecondInnings,
                    onUndo = onUndo,
                    modifier = Modifier.weight(1f)
                )
            }

            MatchStatus.COMPLETED -> {
                MatchCompletePanel(
                    match = match,
                    onOpenScorecard = { onOpenScorecard(config.id) },
                    onShare = ::shareScorecard,
                    onUndo = onUndo,
                    onNewMatch = onStartNewMatch,
                    modifier = Modifier.weight(1f)
                )
            }

            MatchStatus.IN_PROGRESS -> {
                // 2. Active Players Card (Compact, Tappable!)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Batters row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Striker
                            PlayerCreaseCell(
                                name = strikerName,
                                statsPrimary = "${strikerStats?.runs ?: 0} (${strikerStats?.balls ?: 0})",
                                statsSecondary = "4s:${strikerStats?.fours ?: 0}  6s:${strikerStats?.sixes ?: 0}  SR:${CricketFormat.compactRate(strikerStats?.strikeRate ?: 0.0)}",
                                isStriker = true,
                                isBowler = false,
                                onClick = { editSlot = EditPlayerSlot.STRIKER },
                                modifier = Modifier.weight(1f)
                            )

                            if (!config.singleBatterMode && nonStrikerName.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSwapStrike()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "Swap Strike",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (!config.singleBatterMode) {
                                PlayerCreaseCell(
                                    name = nonStrikerName.ifBlank { "Set batter" },
                                    statsPrimary = "${nonStrikerStats?.runs ?: 0} (${nonStrikerStats?.balls ?: 0})",
                                    statsSecondary = "4s:${nonStrikerStats?.fours ?: 0}  6s:${nonStrikerStats?.sixes ?: 0}",
                                    isStriker = false,
                                    isBowler = false,
                                    onClick = { editSlot = EditPlayerSlot.NON_STRIKER },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ext.hairline)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Current Bowler row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editSlot = EditPlayerSlot.BOWLER }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.SportsBaseball,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = bowlerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit bowler",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "${bowlerStats?.wickets ?: 0}-${bowlerStats?.runsConceded ?: 0} (${bowlerStats?.oversText ?: "0.0"})  •  Econ ${CricketFormat.compactRate(bowlerStats?.economy ?: 0.0)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Needs New Bowler Alert Banner if dismissed over sheet
                AnimatedVisibility(visible = config.bowlerName.isBlank() && inn.isOverJustCompleted) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.extraTintBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showOverCompleteSheet = true }
                    ) {
                        Text(
                            text = "Over complete — tap here to select next bowler",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.extraTintFg,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }

                // Inline Quick Extra Run Picker (Bye / Leg Bye / Wide+ / NoBall+)
                AnimatedVisibility(
                    visible = activeExtraTray != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val trayType = activeExtraTray
                    if (trayType != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.extraTintBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when (trayType) {
                                            ExtraType.WIDE -> "Wide + extra runs (penalty +${config.wideRuns})"
                                            ExtraType.NO_BALL -> "No Ball + runs off bat (penalty +${config.noBallRuns})"
                                            ExtraType.BYE -> "Bye runs"
                                            ExtraType.LEG_BYE -> "Leg Bye runs"
                                            ExtraType.NONE -> ""
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.extraTintFg
                                    )
                                    IconButton(
                                        onClick = { activeExtraTray = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = ext.extraTintFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val choices = when (trayType) {
                                        ExtraType.WIDE -> listOf(0, 1, 2, 3, 4)
                                        ExtraType.NO_BALL -> listOf(0, 1, 2, 4, 6)
                                        ExtraType.BYE, ExtraType.LEG_BYE -> listOf(1, 2, 3, 4)
                                        ExtraType.NONE -> emptyList()
                                    }
                                    choices.forEach { r ->
                                        val label = when (trayType) {
                                            ExtraType.WIDE -> if (r == 0) "WD" else "WD+$r"
                                            ExtraType.NO_BALL -> if (r == 0) "NB" else "NB+$r"
                                            ExtraType.BYE -> "${r}B"
                                            ExtraType.LEG_BYE -> "${r}LB"
                                            ExtraType.NONE -> ""
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = ext.extraBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    when (trayType) {
                                                        ExtraType.WIDE -> onRecordExtra(ExtraType.WIDE, config.wideRuns + r, 0)
                                                        ExtraType.NO_BALL -> onRecordExtra(ExtraType.NO_BALL, config.noBallRuns, r)
                                                        ExtraType.BYE -> onRecordExtra(ExtraType.BYE, r, 0)
                                                        ExtraType.LEG_BYE -> onRecordExtra(ExtraType.LEG_BYE, r, 0)
                                                        ExtraType.NONE -> {}
                                                    }
                                                    activeExtraTray = null
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    color = ext.extraFg,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Match Pulse Strip (Partnership, Projected / Target, Last Ball)
                val partnership = remember(inn.deliveries) {
                    val lastWicketIdx = inn.deliveries.indexOfLast { it.isWicket }
                    val sinceWicket = if (lastWicketIdx >= 0) inn.deliveries.drop(lastWicketIdx + 1) else inn.deliveries
                    val pRuns = sinceWicket.sumOf { it.totalRuns }
                    val pBalls = sinceWicket.count { it.isLegalDelivery }
                    pRuns to pBalls
                }
                val projectedRuns = if (inn.legalBalls > 0) {
                    ((inn.runs.toDouble() / inn.legalBalls.toDouble()) * config.maxLegalBalls).toInt()
                } else 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PARTNERSHIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${partnership.first} (${partnership.second}b)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (config.currentInnings == 1) "PROJECTED" else "REMAINING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (config.currentInnings == 1) {
                                    if (inn.legalBalls > 0) "$projectedRuns" else "-"
                                } else {
                                    "${match.runsNeeded ?: 0} off ${match.ballsRemaining ?: 0}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "BOUNDARIES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${inn.fours}×4  ${inn.sixes}×6",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 3. BIG BOLD SCORING PAD (Thumb Zone!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Row 1: 0, 1, 2, 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigScoreButton("0", "DOT", ext.runDotBg, ext.runDotFg, border = ext.hairline, height = 88.dp, fontSize = 34.sp, modifier = Modifier.weight(1f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRecordRun(0)
                        }
                        BigScoreButton("1", "RUN", ext.neutralTileBg, ext.neutralTileFg, border = ext.hairline, height = 88.dp, fontSize = 34.sp, modifier = Modifier.weight(1f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRecordRun(1)
                        }
                        BigScoreButton("2", "RUNS", ext.neutralTileBg, ext.neutralTileFg, border = ext.hairline, height = 88.dp, fontSize = 34.sp, modifier = Modifier.weight(1f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRecordRun(2)
                        }
                        BigScoreButton("3", "RUNS", ext.neutralTileBg, ext.neutralTileFg, border = ext.hairline, height = 88.dp, fontSize = 34.sp, modifier = Modifier.weight(1f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRecordRun(3)
                        }
                    }

                    // Row 2: 4, 6, OUT (MASSIVE & BOLD!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigScoreButton(
                            mainText = "4",
                            subText = "FOUR",
                            background = ext.runFourBg,
                            contentColor = ext.runFourFg,
                            height = 104.dp,
                            fontSize = 42.sp,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRecordRun(4)
                        }
                        BigScoreButton(
                            mainText = "6",
                            subText = "SIX",
                            background = ext.runSixBg,
                            contentColor = ext.runSixFg,
                            height = 104.dp,
                            fontSize = 42.sp,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRecordRun(6)
                        }
                        BigScoreButton(
                            mainText = "OUT",
                            subText = "WICKET",
                            background = ext.wicketBg,
                            contentColor = ext.wicketFg,
                            height = 104.dp,
                            fontSize = 30.sp,
                            modifier = Modifier.weight(1.15f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showWicketSheet = true
                        }
                    }

                    // Row 3: Extras (WD, NB, B, LB)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigScoreButton(
                            mainText = "WD",
                            subText = if (activeExtraTray == ExtraType.WIDE) "PICK +" else "WIDE +${config.wideRuns}",
                            background = if (activeExtraTray == ExtraType.WIDE) ext.extraBg else ext.extraTintBg,
                            contentColor = if (activeExtraTray == ExtraType.WIDE) ext.extraFg else ext.extraTintFg,
                            height = 76.dp,
                            fontSize = 22.sp,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeExtraTray = if (activeExtraTray == ExtraType.WIDE) null else ExtraType.WIDE
                        }
                        BigScoreButton(
                            mainText = "NB",
                            subText = if (activeExtraTray == ExtraType.NO_BALL) "PICK +" else "NO BALL",
                            background = if (activeExtraTray == ExtraType.NO_BALL) ext.extraBg else ext.extraTintBg,
                            contentColor = if (activeExtraTray == ExtraType.NO_BALL) ext.extraFg else ext.extraTintFg,
                            height = 76.dp,
                            fontSize = 22.sp,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeExtraTray = if (activeExtraTray == ExtraType.NO_BALL) null else ExtraType.NO_BALL
                        }
                        BigScoreButton(
                            mainText = "B",
                            subText = "BYE",
                            background = if (activeExtraTray == ExtraType.BYE) ext.extraBg else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (activeExtraTray == ExtraType.BYE) ext.extraFg else MaterialTheme.colorScheme.onSecondaryContainer,
                            height = 76.dp,
                            fontSize = 22.sp,
                            modifier = Modifier.weight(0.9f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeExtraTray = if (activeExtraTray == ExtraType.BYE) null else ExtraType.BYE
                        }
                        BigScoreButton(
                            mainText = "LB",
                            subText = "LEG BYE",
                            background = if (activeExtraTray == ExtraType.LEG_BYE) ext.extraBg else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (activeExtraTray == ExtraType.LEG_BYE) ext.extraFg else MaterialTheme.colorScheme.onSecondaryContainer,
                            height = 76.dp,
                            fontSize = 22.sp,
                            modifier = Modifier.weight(0.9f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeExtraTray = if (activeExtraTray == ExtraType.LEG_BYE) null else ExtraType.LEG_BYE
                        }
                    }

                    // Row 4: Utility Action Strip (Undo last ball, Bowler, End Innings)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val lastBall = inn.lastDelivery
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndo()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ext.hairline),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(54.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lastBall != null) "Undo ${lastBall.shortBadge}" else "Undo",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { editSlot = EditPlayerSlot.BOWLER },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ext.hairline),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("Bowler", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showEndInningsConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ext.hairline),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text(
                                text = if (config.currentInnings == 1) "End Inn" else "Finish",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet: Record Wicket
    if (showWicketSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWicketSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            WicketBottomSheetContent(
                strikerName = match.activeStrikerName,
                nonStrikerName = match.activeNonStrikerName,
                isFreeHit = inn.nextBallIsFreeHit,
                willEndInnings = (inn.wickets + 1) >= config.maxWickets,
                singleBatterMode = config.singleBatterMode,
                suggestions = playerSuggestions,
                onCancel = { showWicketSheet = false },
                onConfirm = { dismissal, dismissedPlayer, nextBatter, runsOnBall ->
                    onRecordWicket(dismissal, dismissedPlayer, nextBatter, runsOnBall, ExtraType.NONE, 0)
                    showWicketSheet = false
                }
            )
        }
    }

    // Bottom Sheet: Over Complete — Pick Next Bowler
    if (showOverCompleteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOverCompleteSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            var nextBowler by remember { mutableStateOf("") }
            val excludePrev = setOf(CricketFormat.normalizeKey(match.activePreviousBowlerName))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Over ${inn.legalBalls / 6} Complete",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Score is ${inn.runs}/${inn.wickets}. Type the next bowler's name.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PlayerNameInput(
                    value = nextBowler,
                    onValueChange = { nextBowler = it },
                    label = "Next Bowler (${inn.bowlingTeamName})",
                    suggestions = playerSuggestions,
                    excludeKeys = excludePrev,
                    imeAction = ImeAction.Done
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showOverCompleteSheet = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Text("Later")
                    }
                    Button(
                        onClick = {
                            val clean = CricketFormat.cleanName(nextBowler)
                            if (clean.isNotEmpty()) {
                                onUpdatePlayers(null, null, clean)
                                showOverCompleteSheet = false
                            }
                        },
                        enabled = nextBowler.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.turfHeader,
                            contentColor = ext.limeAccent
                        ),
                        modifier = Modifier.weight(1.4f).height(52.dp)
                    ) {
                        Text("Start Next Over", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Bottom Sheet: Edit / Change Active Player
    editSlot?.let { slot ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val initialName = when (slot) {
            EditPlayerSlot.STRIKER -> match.activeStrikerName
            EditPlayerSlot.NON_STRIKER -> match.activeNonStrikerName
            EditPlayerSlot.BOWLER -> match.activeBowlerName
        }
        val title = when (slot) {
            EditPlayerSlot.STRIKER -> "Change Striker"
            EditPlayerSlot.NON_STRIKER -> "Change Non-Striker"
            EditPlayerSlot.BOWLER -> "Change Bowler"
        }
        ModalBottomSheet(
            onDismissRequest = { editSlot = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            var typedName by remember(slot) { mutableStateOf(initialName) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                PlayerNameInput(
                    value = typedName,
                    onValueChange = { typedName = it },
                    label = "Player Name",
                    suggestions = playerSuggestions,
                    imeAction = ImeAction.Done
                )
                Button(
                    onClick = {
                        val clean = CricketFormat.cleanName(typedName)
                        if (clean.isNotEmpty()) {
                            when (slot) {
                                EditPlayerSlot.STRIKER -> onUpdatePlayers(clean, null, null)
                                EditPlayerSlot.NON_STRIKER -> onUpdatePlayers(null, clean, null)
                                EditPlayerSlot.BOWLER -> onUpdatePlayers(null, null, clean)
                            }
                            editSlot = null
                        }
                    },
                    enabled = typedName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.turfHeader,
                        contentColor = ext.limeAccent
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Save Player", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Confirm End Innings / Finish Match Dialog
    if (showEndInningsConfirm) {
        AlertDialog(
            onDismissRequest = { showEndInningsConfirm = false },
            title = {
                Text(if (config.currentInnings == 1) "End 1st Innings?" else "Finish Match Now?")
            },
            text = {
                Text(
                    if (config.currentInnings == 1) {
                        "${inn.battingTeamName} is on ${inn.runs}/${inn.wickets} (${inn.oversText} ov). Target will be ${inn.runs + 1}."
                    } else {
                        "This will finalize the result based on current scores (${match.firstInnings.runs} vs ${inn.runs}) and save it to History."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndInningsConfirm = false
                        onEndInningsEarly()
                    }
                ) {
                    Text(if (config.currentInnings == 1) "End Innings" else "Finish Match")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndInningsConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BigScoreButton(
    mainText: String,
    subText: String,
    background: Color,
    contentColor: Color,
    border: Color? = null,
    height: Dp = 80.dp,
    fontSize: TextUnit = 32.sp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = background,
        border = border?.let { BorderStroke(1.5.dp, it) },
        shadowElevation = if (border != null) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = mainText,
                color = contentColor,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = fontSize,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subText,
                color = contentColor.copy(alpha = 0.82f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayerCreaseCell(
    name: String,
    statsPrimary: String,
    statsSecondary: String,
    isStriker: Boolean,
    isBowler: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isStriker) MaterialTheme.colorScheme.primaryContainer else ext.surfaceSubtle,
        border = if (isStriker) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isStriker) {
                    Icon(
                        Icons.Rounded.SportsCricket,
                        contentDescription = "On Strike",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = if (isStriker) "$name*" else name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isStriker) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = statsPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (isStriker) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = statsSecondary,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (isStriker) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WicketBottomSheetContent(
    strikerName: String,
    nonStrikerName: String,
    isFreeHit: Boolean,
    willEndInnings: Boolean,
    singleBatterMode: Boolean,
    suggestions: List<String>,
    onCancel: () -> Unit,
    onConfirm: (DismissalType, String, String, Int) -> Unit
) {
    val ext = ScoreeThemeExtras.colors
    val allowedTypes = remember(isFreeHit) {
        listOf(
            DismissalType.BOWLED,
            DismissalType.CAUGHT,
            DismissalType.RUN_OUT,
            DismissalType.STUMPED,
            DismissalType.LBW,
            DismissalType.HIT_WICKET,
            DismissalType.RETIRED
        ).filter { !isFreeHit || it.allowedOnFreeHit }
    }

    var selectedType by remember(isFreeHit) {
        mutableStateOf(if (isFreeHit) DismissalType.RUN_OUT else DismissalType.BOWLED)
    }
    var dismissedName by remember(strikerName) { mutableStateOf(strikerName) }
    var runsOnBall by remember { mutableIntStateOf(0) }
    var nextBatter by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isFreeHit) "Wicket on Free Hit" else "How Out?",
            style = MaterialTheme.typography.headlineSmall
        )

        // Dismissal type chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allowedTypes.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { type ->
                        val selected = selectedType == type
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ext.wicketBg else ext.surfaceSubtle,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedType = type
                                    if (type != DismissalType.RUN_OUT) dismissedName = strikerName
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = type.label,
                                    color = if (selected) ext.wicketFg else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Who got out (for Run Out)
        if (selectedType == DismissalType.RUN_OUT && !singleBatterMode && nonStrikerName.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Who was run out?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectPill(
                        label = "$strikerName (Striker)",
                        selected = dismissedName == strikerName,
                        onClick = { dismissedName = strikerName },
                        modifier = Modifier.weight(1f)
                    )
                    SelectPill(
                        label = nonStrikerName,
                        selected = dismissedName == nonStrikerName,
                        onClick = { dismissedName = nonStrikerName },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Runs completed before out", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 2).forEach { r ->
                        SelectPill(
                            label = "$r",
                            selected = runsOnBall == r,
                            onClick = { runsOnBall = r },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (!willEndInnings) {
            PlayerNameInput(
                value = nextBatter,
                onValueChange = { nextBatter = it },
                label = "Next Batter (optional)",
                suggestions = suggestions,
                excludeKeys = setOf(
                    CricketFormat.normalizeKey(strikerName),
                    CricketFormat.normalizeKey(nonStrikerName)
                ),
                placeholder = "Type next batter's name",
                imeAction = ImeAction.Done
            )
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.extraTintBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Final wicket — this will end the innings!",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.extraTintFg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onConfirm(selectedType, dismissedName, nextBatter, runsOnBall)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.wicketBg,
                    contentColor = ext.wicketFg
                ),
                modifier = Modifier.weight(1.6f).height(54.dp)
            ) {
                Text("CONFIRM OUT", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun InningsBreakPanel(
    match: ComputedMatch,
    savedPlayerNames: List<String>,
    onStartSecondInnings: (String, String, String) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    val config = match.config
    val inn1 = match.firstInnings
    val chasingTeam = config.battingTeamName(2)
    val bowlingTeam = config.bowlingTeamName(2)

    var striker by remember { mutableStateOf("") }
    var nonStriker by remember { mutableStateOf("") }
    var bowler by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Innings Break",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$chasingTeam need ${inn1.runs + 1} runs in ${config.oversPerInnings} overs",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Required Rate: ${CricketFormat.rate((inn1.runs + 1).toDouble() / config.oversPerInnings.coerceAtLeast(1))} RPO",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.hairline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("2nd Innings Openers", style = MaterialTheme.typography.titleMedium)
                PlayerNameInput(
                    value = striker,
                    onValueChange = { striker = it; error = null },
                    label = "Striker ($chasingTeam)",
                    suggestions = savedPlayerNames,
                    excludeKeys = setOf(CricketFormat.normalizeKey(nonStriker), CricketFormat.normalizeKey(bowler))
                )
                if (!config.singleBatterMode) {
                    PlayerNameInput(
                        value = nonStriker,
                        onValueChange = { nonStriker = it; error = null },
                        label = "Non-Striker ($chasingTeam)",
                        suggestions = savedPlayerNames,
                        excludeKeys = setOf(CricketFormat.normalizeKey(striker), CricketFormat.normalizeKey(bowler))
                    )
                }
                PlayerNameInput(
                    value = bowler,
                    onValueChange = { bowler = it; error = null },
                    label = "Opening Bowler ($bowlingTeam)",
                    suggestions = savedPlayerNames,
                    excludeKeys = setOf(CricketFormat.normalizeKey(striker), CricketFormat.normalizeKey(nonStriker)),
                    imeAction = ImeAction.Done
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = {
                        val s = CricketFormat.cleanName(striker)
                        val ns = CricketFormat.cleanName(nonStriker)
                        val b = CricketFormat.cleanName(bowler)
                        when {
                            s.isEmpty() -> error = "Enter striker's name"
                            !config.singleBatterMode && ns.isEmpty() -> error = "Enter non-striker's name"
                            b.isEmpty() -> error = "Enter bowler's name"
                            else -> onStartSecondInnings(s, ns, b)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.turfHeader,
                        contentColor = ext.limeAccent
                    ),
                    modifier = Modifier.fillMaxWidth().height(58.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("START 2ND INNINGS", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }

        OutlinedButton(
            onClick = onUndo,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Undo last ball of 1st innings")
        }
    }
}

@Composable
private fun MatchCompletePanel(
    match: ComputedMatch,
    onOpenScorecard: () -> Unit,
    onShare: () -> Unit,
    onUndo: () -> Unit,
    onNewMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = ScoreeThemeExtras.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ext.limeAccent,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = "Winner",
                            tint = ext.limeOnAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "Match Complete",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = match.config.resultSummary,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                if (match.mvpName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Player of the Match: ${match.mvpName} (${match.mvpSummary})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(match.firstInnings.battingTeamName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${match.firstInnings.runs}/${match.firstInnings.wickets}", style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"))
                        Text("${match.firstInnings.oversText} ov", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(match.secondInnings.battingTeamName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${match.secondInnings.runs}/${match.secondInnings.wickets}", style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"))
                        Text("${match.secondInnings.oversText} ov", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenScorecard,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ext.turfHeader, contentColor = ext.limeAccent),
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Icon(Icons.Rounded.Assessment, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scorecard", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = onNewMatch,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("Start New Match", fontWeight = FontWeight.ExtraBold)
        }

        TextButton(
            onClick = onUndo,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Undo last ball & reopen match")
        }
    }
}
