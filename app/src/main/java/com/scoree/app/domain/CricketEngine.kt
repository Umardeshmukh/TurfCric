package com.scoree.app.domain

/**
 * Deterministic, event-sourced scoring engine for box cricket.
 * Replays delivery records to guarantee lossless undo and 100% consistent stats.
 */
object CricketEngine {

    /**
     * Computes full match state (both innings, chase targets, MVP) from config + deliveries.
     */
    fun computeMatch(config: MatchConfig, allDeliveries: List<DeliveryRecord>): ComputedMatch {
        val sorted = allDeliveries.sortedWith(compareBy({ it.inningsNumber }, { it.sequenceNumber }, { it.id }))
        val inn1Deliveries = sorted.filter { it.inningsNumber == 1 }
        val inn2Deliveries = sorted.filter { it.inningsNumber == 2 }

        val firstInnings = computeInnings(
            config = config,
            inningsNumber = 1,
            deliveries = inn1Deliveries,
            target = null
        )

        val target = if (config.currentInnings == 2 || inn2Deliveries.isNotEmpty() || firstInnings.isInningsFinished || config.status != MatchStatus.IN_PROGRESS) {
            firstInnings.runs + 1
        } else {
            null
        }

        val secondInnings = computeInnings(
            config = config,
            inningsNumber = 2,
            deliveries = inn2Deliveries,
            target = if (config.currentInnings == 2 || inn2Deliveries.isNotEmpty() || config.status == MatchStatus.COMPLETED) firstInnings.runs + 1 else null
        )

        val activeInnings = if (config.currentInnings == 2) secondInnings else firstInnings

        val runsNeeded = if (target != null && config.currentInnings == 2) {
            (target - secondInnings.runs).coerceAtLeast(0)
        } else {
            null
        }

        val ballsRemaining = if (target != null && config.currentInnings == 2) {
            (config.maxLegalBalls - secondInnings.legalBalls).coerceAtLeast(0)
        } else {
            null
        }

        val requiredRunRate = if (runsNeeded != null && ballsRemaining != null && ballsRemaining > 0) {
            (runsNeeded.toDouble() * 6.0) / ballsRemaining.toDouble()
        } else {
            null
        }

        val (mvpName, mvpSummary) = CareerStatsCalculator.computeMatchMvp(firstInnings, secondInnings)

        return ComputedMatch(
            config = config,
            firstInnings = firstInnings,
            secondInnings = secondInnings,
            target = target,
            runsNeeded = runsNeeded,
            ballsRemaining = ballsRemaining,
            requiredRunRate = requiredRunRate,
            mvpName = mvpName,
            mvpSummary = mvpSummary,
            activeInnings = activeInnings
        )
    }

    /**
     * Replays a single innings' deliveries and produces live stats, overs, and derived crease state.
     */
    fun computeInnings(
        config: MatchConfig,
        inningsNumber: Int,
        deliveries: List<DeliveryRecord>,
        target: Int?
    ): InningsState {
        val battingTeam = config.battingTeamName(inningsNumber)
        val bowlingTeam = config.bowlingTeamName(inningsNumber)

        var totalRuns = 0
        var totalWickets = 0
        var legalBalls = 0
        var wides = 0
        var noBalls = 0
        var byes = 0
        var legByes = 0
        var fours = 0
        var sixes = 0

        val batterOrder = mutableListOf<String>()
        val batterMap = linkedMapOf<String, MutableBatter>()
        val bowlerMap = linkedMapOf<String, MutableBowler>()
        val fallOfWickets = mutableListOf<FallOfWicket>()

        fun getOrCreateBatter(rawName: String): MutableBatter? {
            val clean = CricketFormat.cleanName(rawName)
            if (clean.isEmpty()) return null
            val key = CricketFormat.normalizeKey(clean)
            return batterMap.getOrPut(key) {
                batterOrder.add(key)
                MutableBatter(name = clean, battingOrder = batterOrder.size)
            }
        }

        fun getOrCreateBowler(rawName: String): MutableBowler? {
            val clean = CricketFormat.cleanName(rawName)
            if (clean.isEmpty()) return null
            val key = CricketFormat.normalizeKey(clean)
            return bowlerMap.getOrPut(key) { MutableBowler(name = clean) }
        }

        // Grouping overs: track deliveries by over index
        val overBuckets = linkedMapOf<Int, MutableList<DeliveryRecord>>()
        var currentOverIndex = 0
        var currentOverLegalBalls = 0

        var striker = ""
        var nonStriker = ""
        var bowler = ""
        var previousBowler = ""
        var nextBallIsFreeHit = false
        var isOverJustCompleted = false
        var isInningsFinished = false
        var needsNewBatter = false

        val sorted = deliveries.sortedWith(compareBy({ it.sequenceNumber }, { it.id }))

        for (d in sorted) {
            val cleanStriker = CricketFormat.cleanName(d.strikerName)
            val cleanNonStriker = CricketFormat.cleanName(d.nonStrikerName)
            val cleanBowler = CricketFormat.cleanName(d.bowlerName)

            val bStriker = getOrCreateBatter(cleanStriker)
            getOrCreateBatter(cleanNonStriker)
            val bBowler = getOrCreateBowler(cleanBowler)

            striker = cleanStriker
            nonStriker = cleanNonStriker
            bowler = cleanBowler

            // Place ball into current over bucket
            overBuckets.getOrPut(currentOverIndex) { mutableListOf() }.add(d)

            totalRuns += d.totalRuns

            // Batter & bowler accounting
            when (d.extraType) {
                ExtraType.NONE -> {
                    bStriker?.let {
                        it.runs += d.runsOffBat
                        it.balls += 1
                        if (d.runsOffBat == 4) it.fours += 1
                        if (d.runsOffBat == 6) it.sixes += 1
                        if (d.runsOffBat == 0) it.dots += 1
                    }
                    if (d.runsOffBat == 4) fours += 1
                    if (d.runsOffBat == 6) sixes += 1
                    bBowler?.let {
                        it.runsConceded += d.runsOffBat
                        it.legalBalls += 1
                        if (d.runsOffBat == 0) it.dots += 1
                    }
                }

                ExtraType.WIDE -> {
                    wides += d.extraRuns
                    bBowler?.let {
                        it.runsConceded += d.extraRuns
                        it.wides += 1
                    }
                }

                ExtraType.NO_BALL -> {
                    noBalls += d.extraRuns
                    bStriker?.let {
                        it.runs += d.runsOffBat
                        it.balls += 1
                        if (d.runsOffBat == 4) it.fours += 1
                        if (d.runsOffBat == 6) it.sixes += 1
                    }
                    if (d.runsOffBat == 4) fours += 1
                    if (d.runsOffBat == 6) sixes += 1
                    bBowler?.let {
                        it.runsConceded += d.runsOffBat + d.extraRuns
                        it.noBalls += 1
                    }
                }

                ExtraType.BYE -> {
                    byes += d.extraRuns
                    bStriker?.let {
                        it.balls += 1
                        it.dots += 1
                    }
                    bBowler?.let {
                        it.legalBalls += 1
                        it.dots += 1
                    }
                }

                ExtraType.LEG_BYE -> {
                    legByes += d.extraRuns
                    bStriker?.let {
                        it.balls += 1
                        it.dots += 1
                    }
                    bBowler?.let {
                        it.legalBalls += 1
                        it.dots += 1
                    }
                }
            }

            if (d.isLegalDelivery) {
                legalBalls += 1
                currentOverLegalBalls += 1
            }

            // Free hit status for the NEXT delivery
            nextBallIsFreeHit = config.freeHitOnNoBall && d.extraType == ExtraType.NO_BALL

            // Wicket handling
            if (d.isWicket) {
                totalWickets += 1
                val dismissedName = CricketFormat.cleanName(d.dismissedPlayerName).ifEmpty { cleanStriker }
                val dismissedBatter = getOrCreateBatter(dismissedName)
                dismissedBatter?.let {
                    it.isOut = true
                    it.dismissalText = when (d.dismissalType) {
                        DismissalType.BOWLED -> "b $cleanBowler"
                        DismissalType.CAUGHT -> "c & b / caught ($cleanBowler)"
                        DismissalType.LBW -> "lbw b $cleanBowler"
                        DismissalType.STUMPED -> "st b $cleanBowler"
                        DismissalType.HIT_WICKET -> "hit wkt b $cleanBowler"
                        DismissalType.RUN_OUT -> "run out"
                        DismissalType.RETIRED -> "retired out"
                        DismissalType.NONE -> "out"
                    }
                }
                if (d.dismissalType.creditsBowler) {
                    bBowler?.let { it.wickets += 1 }
                }
                fallOfWickets.add(
                    FallOfWicket(
                        wicketNumber = totalWickets,
                        scoreAtWicket = totalRuns,
                        overText = CricketFormat.overs(legalBalls),
                        batterName = dismissedName,
                        dismissalType = d.dismissalType
                    )
                )
            }

            // Determine strike rotation from runs on this ball
            val runsForRotation = when (d.extraType) {
                ExtraType.NONE -> d.runsOffBat
                ExtraType.WIDE -> (d.extraRuns - config.wideRuns).coerceAtLeast(0)
                ExtraType.NO_BALL -> if (d.runsOffBat > 0) d.runsOffBat else (d.extraRuns - config.noBallRuns).coerceAtLeast(0)
                ExtraType.BYE, ExtraType.LEG_BYE -> d.extraRuns
            }

            val soloBatting = config.singleBatterMode || nonStriker.isBlank()
            if (!soloBatting && runsForRotation % 2 == 1) {
                val tmp = striker
                striker = nonStriker
                nonStriker = tmp
            }

            // Replace dismissed batter with nextBatterName if supplied
            if (d.isWicket) {
                val dismissedKey = CricketFormat.normalizeKey(
                    CricketFormat.cleanName(d.dismissedPlayerName).ifEmpty { cleanStriker }
                )
                val nextBatter = CricketFormat.cleanName(d.nextBatterName)
                val strikerKey = CricketFormat.normalizeKey(striker)
                val nonStrikerKey = CricketFormat.normalizeKey(nonStriker)

                if (strikerKey == dismissedKey) {
                    striker = nextBatter
                } else if (nonStrikerKey == dismissedKey) {
                    nonStriker = nextBatter
                }
                if (nextBatter.isNotEmpty()) {
                    getOrCreateBatter(nextBatter)
                    needsNewBatter = false
                } else {
                    needsNewBatter = totalWickets < config.maxWickets
                }
                // Handle last man stands when second-to-last wicket falls
                if (config.lastManStands && nextBatter.isEmpty() && totalWickets == config.maxWickets - 1) {
                    if (striker.isBlank() && nonStriker.isNotBlank()) {
                        striker = nonStriker
                        nonStriker = ""
                    }
                    needsNewBatter = false
                }
            } else {
                needsNewBatter = false
            }

            // Over complete check
            val isTargetReached = target != null && totalRuns >= target
            val isAllOut = totalWickets >= config.maxWickets
            val isOversComplete = legalBalls >= config.maxLegalBalls

            isInningsFinished = isTargetReached || isAllOut || isOversComplete

            if (d.isLegalDelivery && currentOverLegalBalls == 6) {
                if (!soloBatting && !isInningsFinished) {
                    val tmp = striker
                    striker = nonStriker
                    nonStriker = tmp
                }
                previousBowler = bowler
                currentOverIndex += 1
                currentOverLegalBalls = 0
                isOverJustCompleted = !isInningsFinished
            } else {
                isOverJustCompleted = false
            }
        }

        // Compute maidens per bowler from completed overs
        val overs = overBuckets.entries.map { (overIdx, balls) ->
            val legalInOver = balls.count { it.isLegalDelivery }
            val runsInOver = balls.sumOf { it.totalRuns }
            val bowlerChargedRuns = balls.sumOf {
                when (it.extraType) {
                    ExtraType.NONE -> it.runsOffBat
                    ExtraType.WIDE -> it.extraRuns
                    ExtraType.NO_BALL -> it.runsOffBat + it.extraRuns
                    ExtraType.BYE, ExtraType.LEG_BYE -> 0
                }
            }
            val wicketsInOver = balls.count { it.isWicket }
            val overBowlerName = balls.lastOrNull()?.bowlerName.orEmpty()
            val isComplete = legalInOver >= 6
            if (isComplete && bowlerChargedRuns == 0 && overBowlerName.isNotBlank()) {
                bowlerMap[CricketFormat.normalizeKey(overBowlerName)]?.let { it.maidens += 1 }
            }
            OverSummary(
                overNumber = overIdx + 1,
                bowlerName = overBowlerName,
                deliveries = balls,
                runsInOver = runsInOver,
                wicketsInOver = wicketsInOver,
                legalBallsInOver = legalInOver,
                isComplete = isComplete
            )
        }

        val currentOverDeliveries = if (isOverJustCompleted) {
            emptyList()
        } else {
            overBuckets[currentOverIndex].orEmpty()
        }

        // Keep crease consistent if last batter was dismissed and solo batter remains
        if (striker.isBlank() && nonStriker.isNotBlank()) {
            striker = nonStriker
            nonStriker = ""
        }

        return InningsState(
            inningsNumber = inningsNumber,
            battingTeamName = battingTeam,
            bowlingTeamName = bowlingTeam,
            runs = totalRuns,
            wickets = totalWickets,
            legalBalls = legalBalls,
            wides = wides,
            noBalls = noBalls,
            byes = byes,
            legByes = legByes,
            fours = fours,
            sixes = sixes,
            batters = batterMap.values.map { it.toImmutable() },
            bowlers = bowlerMap.values.map { it.toImmutable() },
            fallOfWickets = fallOfWickets,
            overs = overs,
            currentOverDeliveries = currentOverDeliveries,
            deliveries = sorted,
            nextBallIsFreeHit = nextBallIsFreeHit,
            isOverJustCompleted = isOverJustCompleted,
            isInningsFinished = isInningsFinished,
            derivedStriker = striker,
            derivedNonStriker = nonStriker,
            derivedBowler = bowler,
            derivedPreviousBowler = previousBowler,
            needsNewBatter = needsNewBatter
        )
    }

    /**
     * Generates the human-readable match result string & winning team number (0 = tie, 1 = A, 2 = B).
     */
    fun computeMatchResult(
        config: MatchConfig,
        firstInnings: InningsState,
        secondInnings: InningsState
    ): Pair<Int, String> {
        val team1 = config.teamNumberForInnings(1)
        val team2 = config.teamNumberForInnings(2)
        val firstTeamName = firstInnings.battingTeamName
        val secondTeamName = secondInnings.battingTeamName

        return when {
            secondInnings.runs > firstInnings.runs -> {
                val wicketsLeft = (config.maxWickets - secondInnings.wickets).coerceAtLeast(1)
                val suffix = if (wicketsLeft == 1) "wicket" else "wickets"
                team2 to "$secondTeamName won by $wicketsLeft $suffix"
            }

            firstInnings.runs > secondInnings.runs -> {
                val margin = firstInnings.runs - secondInnings.runs
                val suffix = if (margin == 1) "run" else "runs"
                team1 to "$firstTeamName won by $margin $suffix"
            }

            else -> 0 to "Match Tied (${firstInnings.runs} all)"
        }
    }

    /**
     * Computes a compact MatchListItem from stored entities without loading UI layers.
     */
    fun toMatchListItem(config: MatchConfig, deliveries: List<DeliveryRecord>): MatchListItem {
        val computed = computeMatch(config, deliveries)
        val players = buildSet {
            add(config.strikerName)
            add(config.nonStrikerName)
            add(config.bowlerName)
            deliveries.forEach {
                add(it.strikerName)
                add(it.nonStrikerName)
                add(it.bowlerName)
                add(it.nextBatterName)
            }
        }.filter { it.isNotBlank() }.joinToString(" ")

        return MatchListItem(
            id = config.id,
            teamAName = config.teamAName,
            teamBName = config.teamBName,
            firstInningsTeam = computed.firstInnings.battingTeamName,
            firstInningsScore = "${computed.firstInnings.runs}/${computed.firstInnings.wickets}",
            firstInningsOvers = computed.firstInnings.oversText,
            secondInningsTeam = computed.secondInnings.battingTeamName,
            secondInningsScore = if (config.currentInnings == 2 || computed.secondInnings.deliveries.isNotEmpty() || config.status == MatchStatus.COMPLETED) {
                "${computed.secondInnings.runs}/${computed.secondInnings.wickets}"
            } else {
                "-"
            },
            secondInningsOvers = computed.secondInnings.oversText,
            oversPerInnings = config.oversPerInnings,
            status = config.status,
            resultSummary = config.resultSummary,
            mvpName = computed.mvpName,
            updatedAt = config.updatedAt,
            createdAt = config.createdAt,
            searchablePlayers = players
        )
    }

    private class MutableBatter(
        val name: String,
        val battingOrder: Int,
        var runs: Int = 0,
        var balls: Int = 0,
        var fours: Int = 0,
        var sixes: Int = 0,
        var dots: Int = 0,
        var isOut: Boolean = false,
        var dismissalText: String = "not out"
    ) {
        fun toImmutable() = BatterInningsStats(
            name = name,
            runs = runs,
            balls = balls,
            fours = fours,
            sixes = sixes,
            dots = dots,
            isOut = isOut,
            dismissalText = dismissalText,
            battingOrder = battingOrder
        )
    }

    private class MutableBowler(
        val name: String,
        var legalBalls: Int = 0,
        var runsConceded: Int = 0,
        var wickets: Int = 0,
        var wides: Int = 0,
        var noBalls: Int = 0,
        var dots: Int = 0,
        var maidens: Int = 0
    ) {
        fun toImmutable() = BowlerInningsStats(
            name = name,
            legalBalls = legalBalls,
            runsConceded = runsConceded,
            wickets = wickets,
            wides = wides,
            noBalls = noBalls,
            dots = dots,
            maidens = maidens
        )
    }
}
