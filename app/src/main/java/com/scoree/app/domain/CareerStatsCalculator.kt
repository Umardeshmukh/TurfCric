package com.scoree.app.domain

/**
 * Computes Match MVP and aggregates career stats across 100+ stored matches.
 */
object CareerStatsCalculator {

    /**
     * Picks the Player of the Match using a simple, transparent box-cricket impact formula:
     * runs (1pt) + 4s (1pt) + 6s (2pt) + wickets (20pt) + dots (1pt) - extras bowled (1pt).
     */
    fun computeMatchMvp(firstInnings: InningsState, secondInnings: InningsState): Pair<String, String> {
        val scores = linkedMapOf<String, Double>()
        val displayNames = linkedMapOf<String, String>()
        val batText = linkedMapOf<String, String>()
        val bowlText = linkedMapOf<String, String>()

        fun addInnings(inn: InningsState) {
            for (b in inn.batters) {
                val key = CricketFormat.normalizeKey(b.name)
                if (key.isEmpty()) continue
                displayNames.putIfAbsent(key, b.name)
                val pts = b.runs + b.fours + (b.sixes * 2) + (if (b.balls >= 4 && b.strikeRate >= 175.0) 4 else 0)
                scores[key] = (scores[key] ?: 0.0) + pts
                if (b.balls > 0 || b.runs > 0) {
                    batText[key] = "${b.runs}${if (b.isOut) "" else "*"}(${b.balls})"
                }
            }
            for (bw in inn.bowlers) {
                val key = CricketFormat.normalizeKey(bw.name)
                if (key.isEmpty()) continue
                displayNames.putIfAbsent(key, bw.name)
                val pts = (bw.wickets * 20) + bw.dots - bw.wides - bw.noBalls + (if (bw.legalBalls >= 6 && bw.economy <= 6.0) 6 else 0)
                scores[key] = (scores[key] ?: 0.0) + pts
                if (bw.legalBalls > 0 || bw.wickets > 0 || bw.runsConceded > 0) {
                    bowlText[key] = "${bw.wickets}/${bw.runsConceded}"
                }
            }
        }

        addInnings(firstInnings)
        addInnings(secondInnings)

        val winner = scores.maxByOrNull { it.value } ?: return "" to ""
        val key = winner.key
        val name = displayNames[key].orEmpty()
        val parts = listOfNotNull(batText[key], bowlText[key])
        return name to parts.joinToString(" • ")
    }

    /**
     * Aggregates lifetime batting, bowling, and MVP stats for every player across all matches.
     */
    fun computeAllPlayers(
        matches: List<MatchConfig>,
        deliveriesByMatch: Map<Long, List<DeliveryRecord>>
    ): List<PlayerCareerStats> {
        val accMap = linkedMapOf<String, MutableCareer>()

        fun getAcc(rawName: String): MutableCareer? {
            val clean = CricketFormat.cleanName(rawName)
            if (clean.isEmpty()) return null
            val key = CricketFormat.normalizeKey(clean)
            return accMap.getOrPut(key) { MutableCareer(key = key, displayName = clean) }
        }

        for (match in matches) {
            val deliveries = deliveriesByMatch[match.id].orEmpty()
            if (deliveries.isEmpty()) continue

            val computed = CricketEngine.computeMatch(match, deliveries)
            val seenInMatch = mutableSetOf<String>()

            fun processInnings(inn: InningsState) {
                for (b in inn.batters) {
                    val acc = getAcc(b.name) ?: continue
                    seenInMatch.add(acc.key)
                    if (b.balls > 0 || b.runs > 0 || b.isOut) {
                        acc.battingInnings += 1
                        if (!b.isOut) acc.notOuts += 1
                        acc.runs += b.runs
                        acc.ballsFaced += b.balls
                        acc.fours += b.fours
                        acc.sixes += b.sixes
                        if (b.runs >= 20) acc.twentiesOrMore += 1
                        if (b.runs >= 50) acc.fiftiesOrMore += 1
                        if (b.isOut && b.runs == 0) acc.ducks += 1
                        if (b.runs > acc.highScore || (b.runs == acc.highScore && !b.isOut && acc.highScoreNotOut.not())) {
                            acc.highScore = b.runs
                            acc.highScoreNotOut = !b.isOut
                        }
                    }
                }
                for (bw in inn.bowlers) {
                    val acc = getAcc(bw.name) ?: continue
                    seenInMatch.add(acc.key)
                    if (bw.legalBalls > 0 || bw.wides > 0 || bw.noBalls > 0 || bw.wickets > 0) {
                        acc.bowlingInnings += 1
                        acc.legalBallsBowled += bw.legalBalls
                        acc.runsConceded += bw.runsConceded
                        acc.wickets += bw.wickets
                        acc.widesBowled += bw.wides
                        acc.noBallsBowled += bw.noBalls
                        acc.dotsBowled += bw.dots
                        if (bw.wickets > acc.bestWickets ||
                            (bw.wickets == acc.bestWickets && bw.runsConceded < acc.bestRuns)
                        ) {
                            acc.bestWickets = bw.wickets
                            acc.bestRuns = bw.runsConceded
                        }
                    }
                }
            }

            processInnings(computed.firstInnings)
            processInnings(computed.secondInnings)

            seenInMatch.forEach { accMap[it]?.matchesPlayed = (accMap[it]?.matchesPlayed ?: 0) + 1 }

            if (match.status == MatchStatus.COMPLETED && computed.mvpName.isNotBlank()) {
                accMap[CricketFormat.normalizeKey(computed.mvpName)]?.let { it.mvpCount += 1 }
            }
        }

        return accMap.values.map { it.toImmutable() }
            .sortedWith(compareByDescending<PlayerCareerStats> { it.runs }.thenByDescending { it.wickets })
    }

    /**
     * Builds the match-by-match performance history for one player.
     */
    fun buildPlayerMatchLog(
        normalizedKey: String,
        matches: List<MatchConfig>,
        deliveriesByMatch: Map<Long, List<DeliveryRecord>>
    ): List<PlayerMatchLogItem> {
        val log = mutableListOf<PlayerMatchLogItem>()
        for (match in matches.sortedByDescending { it.createdAt }) {
            val deliveries = deliveriesByMatch[match.id].orEmpty()
            if (deliveries.isEmpty()) continue
            val computed = CricketEngine.computeMatch(match, deliveries)

            var batText: String? = null
            var bowlText: String? = null

            for (inn in listOf(computed.firstInnings, computed.secondInnings)) {
                inn.batters.firstOrNull { CricketFormat.normalizeKey(it.name) == normalizedKey }?.let { b ->
                    if (b.balls > 0 || b.runs > 0 || b.isOut) {
                        batText = "${b.runs}${if (b.isOut) "" else "*"} (${b.balls}b • ${b.fours}×4, ${b.sixes}×6)"
                    }
                }
                inn.bowlers.firstOrNull { CricketFormat.normalizeKey(it.name) == normalizedKey }?.let { bw ->
                    if (bw.legalBalls > 0 || bw.wides > 0 || bw.noBalls > 0 || bw.wickets > 0) {
                        bowlText = "${bw.wickets}/${bw.runsConceded} (${bw.oversText} ov)"
                    }
                }
            }

            if (batText != null || bowlText != null) {
                val isMvp = match.status == MatchStatus.COMPLETED &&
                    CricketFormat.normalizeKey(computed.mvpName) == normalizedKey
                log.add(
                    PlayerMatchLogItem(
                        matchId = match.id,
                        dateMillis = match.createdAt,
                        opponentText = "${match.teamAName} vs ${match.teamBName}",
                        resultSummary = match.resultSummary.ifBlank {
                            if (match.status == MatchStatus.COMPLETED) "Completed" else "In progress"
                        },
                        battingText = batText,
                        bowlingText = bowlText,
                        isMvp = isMvp
                    )
                )
            }
        }
        return log
    }

    private class MutableCareer(
        val key: String,
        val displayName: String,
        var matchesPlayed: Int = 0,
        var battingInnings: Int = 0,
        var notOuts: Int = 0,
        var runs: Int = 0,
        var ballsFaced: Int = 0,
        var highScore: Int = 0,
        var highScoreNotOut: Boolean = false,
        var fours: Int = 0,
        var sixes: Int = 0,
        var twentiesOrMore: Int = 0,
        var fiftiesOrMore: Int = 0,
        var ducks: Int = 0,
        var bowlingInnings: Int = 0,
        var legalBallsBowled: Int = 0,
        var runsConceded: Int = 0,
        var wickets: Int = 0,
        var bestWickets: Int = 0,
        var bestRuns: Int = Int.MAX_VALUE,
        var widesBowled: Int = 0,
        var noBallsBowled: Int = 0,
        var dotsBowled: Int = 0,
        var mvpCount: Int = 0
    ) {
        fun toImmutable() = PlayerCareerStats(
            normalizedKey = key,
            displayName = displayName,
            matchesPlayed = matchesPlayed,
            battingInnings = battingInnings,
            notOuts = notOuts,
            runs = runs,
            ballsFaced = ballsFaced,
            highScore = highScore,
            highScoreNotOut = highScoreNotOut,
            fours = fours,
            sixes = sixes,
            twentiesOrMore = twentiesOrMore,
            fiftiesOrMore = fiftiesOrMore,
            ducks = ducks,
            bowlingInnings = bowlingInnings,
            legalBallsBowled = legalBallsBowled,
            runsConceded = runsConceded,
            wickets = wickets,
            bestWickets = bestWickets,
            bestRuns = if (bestRuns == Int.MAX_VALUE) 0 else bestRuns,
            widesBowled = widesBowled,
            noBallsBowled = noBallsBowled,
            dotsBowled = dotsBowled,
            mvpCount = mvpCount
        )
    }
}
