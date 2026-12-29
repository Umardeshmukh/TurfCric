package com.scoree.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.MatchConfig
import com.scoree.app.ui.components.PlayerNameInput
import com.scoree.app.ui.components.SelectPill
import com.scoree.app.ui.theme.ScoreeThemeExtras

@Composable
fun SetupScreen(
    savedPlayerNames: List<String>,
    onBack: () -> Unit,
    onStartMatch: (MatchConfig) -> Unit
) {
    val ext = ScoreeThemeExtras.colors

    var teamA by remember { mutableStateOf("Team A") }
    var teamB by remember { mutableStateOf("Team B") }
    var overs by remember { mutableIntStateOf(6) }
    var wickets by remember { mutableIntStateOf(6) }
    var battingFirst by remember { mutableIntStateOf(1) }

    var striker by remember { mutableStateOf("") }
    var nonStriker by remember { mutableStateOf("") }
    var bowler by remember { mutableStateOf("") }

    var showRules by remember { mutableStateOf(false) }
    var wideRuns by remember { mutableIntStateOf(1) }
    var noBallRuns by remember { mutableIntStateOf(1) }
    var freeHitOnNoBall by remember { mutableStateOf(true) }
    var lastManStands by remember { mutableStateOf(false) }
    var singleBatterMode by remember { mutableStateOf(false) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val battingTeamName = if (battingFirst == 1) teamA.ifBlank { "Team A" } else teamB.ifBlank { "Team B" }
    val bowlingTeamName = if (battingFirst == 1) teamB.ifBlank { "Team B" } else teamA.ifBlank { "Team A" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "New Box Match",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Teams section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Teams",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = teamA,
                            onValueChange = { teamA = it },
                            label = { Text("Team 1") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = teamB,
                            onValueChange = { teamB = it },
                            label = { Text("Team 2") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Batting first",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectPill(
                            label = teamA.ifBlank { "Team A" },
                            selected = battingFirst == 1,
                            onClick = { battingFirst = 1 },
                            modifier = Modifier.weight(1f)
                        )
                        SelectPill(
                            label = teamB.ifBlank { "Team B" },
                            selected = battingFirst == 2,
                            onClick = { battingFirst = 2 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Overs & Wickets
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Overs per innings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StepperControl(
                            value = overs,
                            min = 1,
                            max = 50,
                            onValueChange = { overs = it }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 4, 5, 6, 8, 10, 12, 15, 20).forEach { o ->
                            SelectPill(
                                label = "$o ov",
                                selected = overs == o,
                                onClick = { overs = o }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(ext.hairline)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Wickets per side",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (lastManStands) "Final batter plays solo" else "$wickets wickets = all out",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StepperControl(
                            value = wickets,
                            min = 1,
                            max = 11,
                            onValueChange = { wickets = it }
                        )
                    }
                }
            }

            // Opening Players
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Opening Players",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PlayerNameInput(
                        value = striker,
                        onValueChange = {
                            striker = it
                            validationError = null
                        },
                        label = "Striker ($battingTeamName)",
                        suggestions = savedPlayerNames,
                        excludeKeys = setOf(CricketFormat.normalizeKey(nonStriker), CricketFormat.normalizeKey(bowler)),
                        placeholder = "e.g. Rohan"
                    )
                    AnimatedVisibility(visible = !singleBatterMode) {
                        PlayerNameInput(
                            value = nonStriker,
                            onValueChange = {
                                nonStriker = it
                                validationError = null
                            },
                            label = "Non-Striker ($battingTeamName)",
                            suggestions = savedPlayerNames,
                            excludeKeys = setOf(CricketFormat.normalizeKey(striker), CricketFormat.normalizeKey(bowler)),
                            placeholder = "e.g. Aryan"
                        )
                    }
                    PlayerNameInput(
                        value = bowler,
                        onValueChange = {
                            bowler = it
                            validationError = null
                        },
                        label = "Opening Bowler ($bowlingTeamName)",
                        suggestions = savedPlayerNames,
                        excludeKeys = setOf(CricketFormat.normalizeKey(striker), CricketFormat.normalizeKey(nonStriker)),
                        placeholder = "e.g. Kabir",
                        imeAction = ImeAction.Done
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Optional Box Rules
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.hairline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRules = !showRules }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Box Cricket Rules",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "WD +$wideRuns • NB +$noBallRuns • ${if (freeHitOnNoBall) "Free Hit ON" else "No Free Hit"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showRules) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle rules"
                        )
                    }

                    AnimatedVisibility(visible = showRules) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Wide extra runs", style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0, 1, 2).forEach { r ->
                                        SelectPill(
                                            label = "+$r",
                                            selected = wideRuns == r,
                                            onClick = { wideRuns = r }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("No-Ball extra runs", style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0, 1, 2).forEach { r ->
                                        SelectPill(
                                            label = "+$r",
                                            selected = noBallRuns == r,
                                            onClick = { noBallRuns = r }
                                        )
                                    }
                                }
                            }
                            RuleSwitchRow(
                                title = "Free Hit on No-Ball",
                                subtitle = "Next ball only Run Out allowed",
                                checked = freeHitOnNoBall,
                                onCheckedChange = { freeHitOnNoBall = it }
                            )
                            RuleSwitchRow(
                                title = "Last Man Stands",
                                subtitle = "Final batter continues solo after wickets fall",
                                checked = lastManStands,
                                onCheckedChange = { lastManStands = it }
                            )
                            RuleSwitchRow(
                                title = "Single Batter Mode",
                                subtitle = "1v1 or turf drills with one batter at a time",
                                checked = singleBatterMode,
                                onCheckedChange = { singleBatterMode = it }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Fixed Bottom Start Button
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = {
                    val s = CricketFormat.cleanName(striker)
                    val ns = CricketFormat.cleanName(nonStriker)
                    val b = CricketFormat.cleanName(bowler)
                    when {
                        s.isEmpty() -> validationError = "Type the striker's name to start"
                        !singleBatterMode && ns.isEmpty() -> validationError = "Type the non-striker's name (or enable Single Batter Mode)"
                        b.isEmpty() -> validationError = "Type the opening bowler's name to start"
                        else -> {
                            onStartMatch(
                                MatchConfig(
                                    teamAName = CricketFormat.cleanName(teamA).ifBlank { "Team A" },
                                    teamBName = CricketFormat.cleanName(teamB).ifBlank { "Team B" },
                                    oversPerInnings = overs,
                                    wicketsPerInnings = wickets,
                                    wideRuns = wideRuns,
                                    noBallRuns = noBallRuns,
                                    freeHitOnNoBall = freeHitOnNoBall,
                                    lastManStands = lastManStands,
                                    singleBatterMode = singleBatterMode,
                                    battingFirstTeam = battingFirst,
                                    strikerName = s,
                                    nonStrikerName = if (singleBatterMode) "" else ns,
                                    bowlerName = b
                                )
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.turfHeader,
                    contentColor = ext.limeAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "START MATCH",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@Composable
private fun StepperControl(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = value > min) { onValueChange((value - 1).coerceAtLeast(min)) }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
            }
        }
        Text(
            text = "$value",
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = value < max) { onValueChange((value + 1).coerceAtMost(max)) }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun RuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
