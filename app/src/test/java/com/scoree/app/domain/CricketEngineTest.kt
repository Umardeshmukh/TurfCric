package com.scoree.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketEngineTest {

    private fun baseConfig(
        overs: Int = 2,
        wickets: Int = 6,
        freeHit: Boolean = true,
        lastManStands: Boolean = false
    ) = MatchConfig(
        id = 1L,
        teamAName = "Turf Kings",
        teamBName = "Net Strikers",
        oversPerInnings = overs,
        wicketsPerInnings = wickets,
        freeHitOnNoBall = freeHit,
        lastManStands = lastManStands,
        strikerName = "Rohan",
        nonStrikerName = "Aryan",
        bowlerName = "Kabir"
    )

    private fun ball(
        seq: Int,
        striker: String = "Rohan",
        nonStriker: String = "Aryan",
        bowler: String = "Kabir",
        runs: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isLegal: Boolean = true,
        isWicket: Boolean = false,
        dismissalType: DismissalType = DismissalType.NONE,
        dismissed: String = "",
        nextBatter: String = "",
        innings: Int = 1,
        matchId: Long = 1L
    ) = DeliveryRecord(
        id = seq.toLong(),
        matchId = matchId,
        inningsNumber = innings,
        sequenceNumber = seq,
        overNumber = 0,
        ballInOver = seq,
        strikerName = striker,
        nonStrikerName = nonStriker,
        bowlerName = bowler,
        runsOffBat = runs,
        extraType = extraType,
        extraRuns = extraRuns,
        isLegalDelivery = isLegal,
        isWicket = isWicket,
        dismissalType = dismissalType,
        dismissedPlayerName = dismissed,
        nextBatterName = nextBatter
    )

    @Test
    fun `strike rotates on odd runs and again at over end`() {
        val cfg = baseConfig(overs = 2)
        val balls = listOf(
            ball(1, striker = "Rohan", nonStriker = "Aryan", runs = 1), // -> Aryan
            ball(2, striker = "Aryan", nonStriker = "Rohan", runs = 4), // -> Aryan
            ball(3, striker = "Aryan", nonStriker = "Rohan", runs = 0), // -> Aryan
            ball(4, striker = "Aryan", nonStriker = "Rohan", runs = 2), // -> Aryan
            ball(5, striker = "Aryan", nonStriker = "Rohan", runs = 6), // -> Aryan
            ball(6, striker = "Aryan", nonStriker = "Rohan", runs = 1)  // -> Rohan then over-end -> Aryan
        )
        val inn = CricketEngine.computeInnings(cfg, 1, balls, null)

        assertEquals(14, inn.runs)
        assertEquals(6, inn.legalBalls)
        assertEquals("1.0", inn.oversText)
        assertTrue(inn.isOverJustCompleted)
        assertEquals("Aryan", inn.derivedStriker)
        assertEquals("Rohan", inn.derivedNonStriker)
        assertEquals("Kabir", inn.derivedPreviousBowler)
    }

    @Test
    fun `wide and no-ball do not count as legal balls and no-ball triggers free hit`() {
        val cfg = baseConfig(overs = 2, freeHit = true)
        val balls = listOf(
            ball(1, extraType = ExtraType.WIDE, extraRuns = 1, isLegal = false),
            ball(2, runs = 4, extraType = ExtraType.NO_BALL, extraRuns = 1, isLegal = false)
        )
        val inn = CricketEngine.computeInnings(cfg, 1, balls, null)

        assertEquals(6, inn.runs)
        assertEquals(0, inn.legalBalls)
        assertEquals(1, inn.wides)
        assertEquals(1, inn.noBalls)
        assertTrue(inn.nextBallIsFreeHit)

        val rohan = inn.findBatter("Rohan")!!
        assertEquals(4, rohan.runs)
        assertEquals(1, rohan.balls)
        assertEquals(1, rohan.fours)

        val kabir = inn.findBowler("Kabir")!!
        assertEquals(6, kabir.runsConceded)
        assertEquals(0, kabir.legalBalls)
    }

    @Test
    fun `run out does not credit bowler and replaces dismissed non-striker`() {
        val cfg = baseConfig()
        val balls = listOf(
            ball(
                seq = 1,
                striker = "Rohan",
                nonStriker = "Aryan",
                runs = 0,
                isWicket = true,
                dismissalType = DismissalType.RUN_OUT,
                dismissed = "Aryan",
                nextBatter = "Vikram"
            )
        )
        val inn = CricketEngine.computeInnings(cfg, 1, balls, null)
        assertEquals(1, inn.wickets)
        assertEquals(0, inn.findBowler("Kabir")!!.wickets)
        assertEquals("Rohan", inn.derivedStriker)
        assertEquals("Vikram", inn.derivedNonStriker)
        assertTrue(inn.findBatter("Aryan")!!.isOut)
        assertFalse(inn.findBatter("Rohan")!!.isOut)
    }

    @Test
    fun `second innings chase completes as soon as target is crossed`() {
        val cfg = baseConfig(overs = 2, wickets = 5).copy(currentInnings = 2)
        val inn1 = listOf(
            ball(1, runs = 6, innings = 1),
            ball(2, runs = 6, innings = 1)
        )
        val inn2 = listOf(
            ball(1, striker = "Kabir", nonStriker = "Dev", bowler = "Rohan", runs = 6, innings = 2),
            ball(2, striker = "Kabir", nonStriker = "Dev", bowler = "Rohan", runs = 6, innings = 2),
            ball(3, striker = "Kabir", nonStriker = "Dev", bowler = "Rohan", runs = 1, innings = 2)
        )
        val computed = CricketEngine.computeMatch(cfg, inn1 + inn2)
        assertEquals(13, computed.target)
        assertTrue(computed.secondInnings.isInningsFinished)
        val (winner, summary) = CricketEngine.computeMatchResult(cfg, computed.firstInnings, computed.secondInnings)
        assertEquals(2, winner)
        assertEquals("Net Strikers won by 5 wickets", summary)
    }

    @Test
    fun `aggregates career stats accurately across 120 stored matches`() {
        val matches = (1L..120L).map { id ->
            MatchConfig(
                id = id,
                teamAName = "Team A",
                teamBName = "Team B",
                oversPerInnings = 2,
                wicketsPerInnings = 6,
                status = MatchStatus.COMPLETED,
                resultSummary = "Team A won by 6 runs",
                currentInnings = 2
            )
        }
        val deliveriesMap = matches.associate { m ->
            m.id to listOf(
                ball(1, striker = "Rohan", nonStriker = "Aryan", bowler = "Kabir", runs = 4, innings = 1, matchId = m.id),
                ball(2, striker = "rohan ", nonStriker = "Aryan", bowler = "kabir", runs = 6, innings = 1, matchId = m.id),
                ball(
                    3,
                    striker = "Kabir",
                    nonStriker = "Dev",
                    bowler = "Rohan",
                    runs = 0,
                    isWicket = true,
                    dismissalType = DismissalType.BOWLED,
                    dismissed = "Kabir",
                    innings = 2,
                    matchId = m.id
                )
            )
        }

        val careers = CareerStatsCalculator.computeAllPlayers(matches, deliveriesMap)
        val rohan = careers.first { it.normalizedKey == "rohan" }
        assertEquals(120, rohan.matchesPlayed)
        assertEquals(1200, rohan.runs)
        assertEquals(120, rohan.fours)
        assertEquals(120, rohan.sixes)
        assertEquals(120, rohan.wickets)
        assertEquals(120, rohan.mvpCount)

        val kabir = careers.first { it.normalizedKey == "kabir" }
        assertEquals(120, kabir.ducks)
        assertEquals(1200, kabir.runsConceded)
    }
}
