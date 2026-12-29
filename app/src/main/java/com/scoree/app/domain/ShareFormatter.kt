package com.scoree.app.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats match scorecards into clean, readable plain text ready for WhatsApp or SMS sharing.
 */
object ShareFormatter {

    fun formatMatchSummary(match: ComputedMatch): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
            .format(Date(match.config.createdAt))

        return buildString {
            appendLine("${match.config.teamAName} vs ${match.config.teamBName} (${match.config.oversPerInnings} ov)")
            appendLine(dateStr)
            if (match.config.resultSummary.isNotBlank()) {
                appendLine("Result: ${match.config.resultSummary}")
            }
            if (match.mvpName.isNotBlank() && match.config.status == MatchStatus.COMPLETED) {
                appendLine("MVP: ${match.mvpName} (${match.mvpSummary})")
            }
            appendLine()
            appendInnings(match.firstInnings, "1st Innings")
            if (match.secondInnings.deliveries.isNotEmpty() || match.config.currentInnings == 2 || match.config.status == MatchStatus.COMPLETED) {
                appendLine()
                appendInnings(match.secondInnings, "2nd Innings")
            }
            appendLine()
            append("Scored with Scoree")
        }
    }

    private fun StringBuilder.appendInnings(inn: InningsState, heading: String) {
        appendLine("--- $heading: ${inn.battingTeamName} ${inn.runs}/${inn.wickets} (${inn.oversText} ov, RR ${CricketFormat.rate(inn.runRate)}) ---")
        if (inn.batters.isNotEmpty()) {
            appendLine("Batting:")
            inn.batters.forEach { b ->
                val star = if (b.isOut) "" else "*"
                appendLine("  ${b.name}$star  ${b.runs}(${b.balls})  4s:${b.fours} 6s:${b.sixes} SR:${CricketFormat.compactRate(b.strikeRate)} [${b.dismissalText}]")
            }
        }
        appendLine("Extras: ${inn.totalExtras} (WD:${inn.wides} NB:${inn.noBalls} B:${inn.byes} LB:${inn.legByes})")
        if (inn.bowlers.isNotEmpty()) {
            appendLine("Bowling:")
            inn.bowlers.forEach { bw ->
                appendLine("  ${bw.name}  ${bw.oversText} ov  ${bw.runsConceded} R  ${bw.wickets} W  Econ:${CricketFormat.compactRate(bw.economy)}")
            }
        }
    }
}
