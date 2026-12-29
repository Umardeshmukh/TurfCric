package com.scoree.app.domain

/**
 * Type of extra runs recorded on a delivery.
 */
enum class ExtraType {
    NONE,
    WIDE,
    NO_BALL,
    BYE,
    LEG_BYE
}

/**
 * Type of dismissal on a wicket delivery.
 */
enum class DismissalType(val label: String, val shortLabel: String, val creditsBowler: Boolean, val allowedOnFreeHit: Boolean) {
    NONE("", "", false, true),
    BOWLED("Bowled", "b", true, false),
    CAUGHT("Caught", "c", true, false),
    RUN_OUT("Run Out", "run out", false, true),
    STUMPED("Stumped", "st", true, false),
    LBW("LBW", "lbw", true, false),
    HIT_WICKET("Hit Wicket", "hit wkt", true, false),
    RETIRED("Retired Out", "ret", false, true)
}

/**
 * Lifecycle status of a match.
 */
enum class MatchStatus {
    IN_PROGRESS,
    INNINGS_BREAK,
    COMPLETED
}

/**
 * App theme mode chosen by the user.
 */
enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Configuration and metadata for a box cricket match.
 */
data class MatchConfig(
    val id: Long = 0L,
    val teamAName: String,
    val teamBName: String,
    val oversPerInnings: Int,
    val wicketsPerInnings: Int,
    val wideRuns: Int = 1,
    val noBallRuns: Int = 1,
    val freeHitOnNoBall: Boolean = true,
    val lastManStands: Boolean = false,
    val singleBatterMode: Boolean = false,
    val battingFirstTeam: Int = 1,
    val currentInnings: Int = 1,
    val status: MatchStatus = MatchStatus.IN_PROGRESS,
    val resultSummary: String = "",
    val winnerTeam: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val strikerName: String = "",
    val nonStrikerName: String = "",
    val bowlerName: String = "",
    val previousBowlerName: String = ""
) {
    val maxWickets: Int
        get() = wicketsPerInnings.coerceAtLeast(1)

    val maxLegalBalls: Int
        get() = oversPerInnings.coerceAtLeast(1) * 6

    fun battingTeamName(innings: Int): String =
        if (innings == 1) {
            if (battingFirstTeam == 1) teamAName else teamBName
        } else {
            if (battingFirstTeam == 1) teamBName else teamAName
        }

    fun bowlingTeamName(innings: Int): String =
        if (innings == 1) {
            if (battingFirstTeam == 1) teamBName else teamAName
        } else {
            if (battingFirstTeam == 1) teamAName else teamBName
        }

    fun teamNumberForInnings(innings: Int): Int =
        if (innings == 1) battingFirstTeam else if (battingFirstTeam == 1) 2 else 1
}

/**
 * Immutable event representing one recorded ball (legal or illegal).
 */
data class DeliveryRecord(
    val id: Long = 0L,
    val matchId: Long,
    val inningsNumber: Int,
    val sequenceNumber: Int,
    val overNumber: Int,
    val ballInOver: Int,
    val strikerName: String,
    val nonStrikerName: String,
    val bowlerName: String,
    val runsOffBat: Int,
    val extraType: ExtraType = ExtraType.NONE,
    val extraRuns: Int = 0,
    val isLegalDelivery: Boolean = true,
    val isWicket: Boolean = false,
    val dismissalType: DismissalType = DismissalType.NONE,
    val dismissedPlayerName: String = "",
    val nextBatterName: String = "",
    val isFreeHit: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    val totalRuns: Int
        get() = runsOffBat + extraRuns

    val shortBadge: String
        get() = when {
            isWicket && dismissalType == DismissalType.RUN_OUT && runsOffBat > 0 -> "${runsOffBat}W"
            isWicket && extraType == ExtraType.WIDE -> "WD+W"
            isWicket && extraType == ExtraType.NO_BALL -> "NB+W"
            isWicket -> "W"
            extraType == ExtraType.WIDE -> if (extraRuns > 1) "WD+${extraRuns - 1}" else "WD"
            extraType == ExtraType.NO_BALL -> if (runsOffBat > 0) "NB+$runsOffBat" else if (extraRuns > 1) "NB+${extraRuns - 1}" else "NB"
            extraType == ExtraType.BYE -> "${extraRuns}B"
            extraType == ExtraType.LEG_BYE -> "${extraRuns}LB"
            else -> runsOffBat.toString()
        }

    val undoLabel: String
        get() = when {
            isWicket -> "$dismissedPlayerName OUT (${dismissalType.label})"
            extraType != ExtraType.NONE -> "$shortBadge ($totalRuns run${if (totalRuns == 1) "" else "s"})"
            runsOffBat == 0 -> "Dot ball (0)"
            else -> "$runsOffBat run${if (runsOffBat == 1) "" else "s"} by $strikerName"
        }
}

/**
 * Batter stats within one innings.
 */
data class BatterInningsStats(
    val name: String,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val dots: Int = 0,
    val isOut: Boolean = false,
    val dismissalText: String = "not out",
    val battingOrder: Int = 0
) {
    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs.toDouble() * 100.0) / balls.toDouble()
}

/**
 * Bowler stats within one innings.
 */
data class BowlerInningsStats(
    val name: String,
    val legalBalls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val dots: Int = 0,
    val maidens: Int = 0
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else (runsConceded.toDouble() * 6.0) / legalBalls.toDouble()
}

/**
 * Fall of wicket entry for an innings scorecard.
 */
data class FallOfWicket(
    val wicketNumber: Int,
    val scoreAtWicket: Int,
    val overText: String,
    val batterName: String,
    val dismissalType: DismissalType
)

/**
 * Summary of one over inside an innings.
 */
data class OverSummary(
    val overNumber: Int,
    val bowlerName: String,
    val deliveries: List<DeliveryRecord>,
    val runsInOver: Int,
    val wicketsInOver: Int,
    val legalBallsInOver: Int,
    val isComplete: Boolean
)

/**
 * Fully computed innings state derived deterministically from deliveries.
 */
data class InningsState(
    val inningsNumber: Int,
    val battingTeamName: String,
    val bowlingTeamName: String,
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val batters: List<BatterInningsStats> = emptyList(),
    val bowlers: List<BowlerInningsStats> = emptyList(),
    val fallOfWickets: List<FallOfWicket> = emptyList(),
    val overs: List<OverSummary> = emptyList(),
    val currentOverDeliveries: List<DeliveryRecord> = emptyList(),
    val deliveries: List<DeliveryRecord> = emptyList(),
    val nextBallIsFreeHit: Boolean = false,
    val isOverJustCompleted: Boolean = false,
    val isInningsFinished: Boolean = false,
    val derivedStriker: String = "",
    val derivedNonStriker: String = "",
    val derivedBowler: String = "",
    val derivedPreviousBowler: String = "",
    val needsNewBatter: Boolean = false
) {
    val totalExtras: Int
        get() = wides + noBalls + byes + legByes

    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val runRate: Double
        get() = if (legalBalls == 0) 0.0 else (runs.toDouble() * 6.0) / legalBalls.toDouble()

    val lastDelivery: DeliveryRecord?
        get() = deliveries.lastOrNull()

    fun findBatter(name: String): BatterInningsStats? {
        val key = name.trim().lowercase()
        return if (key.isEmpty()) null else batters.firstOrNull { it.name.trim().lowercase() == key }
    }

    fun findBowler(name: String): BowlerInningsStats? {
        val key = name.trim().lowercase()
        return if (key.isEmpty()) null else bowlers.firstOrNull { it.name.trim().lowercase() == key }
    }
}

/**
 * Full computed match state combining config + both innings + chase math + MVP.
 */
data class ComputedMatch(
    val config: MatchConfig,
    val firstInnings: InningsState,
    val secondInnings: InningsState,
    val target: Int?,
    val runsNeeded: Int?,
    val ballsRemaining: Int?,
    val requiredRunRate: Double?,
    val mvpName: String,
    val mvpSummary: String,
    val activeInnings: InningsState
) {
    val activeStrikerName: String
        get() = config.strikerName.ifBlank { activeInnings.derivedStriker }

    val activeNonStrikerName: String
        get() = config.nonStrikerName.ifBlank { activeInnings.derivedNonStriker }

    val activeBowlerName: String
        get() = config.bowlerName.ifBlank { activeInnings.derivedBowler }

    val activePreviousBowlerName: String
        get() = config.previousBowlerName.ifBlank { activeInnings.derivedPreviousBowler }

    val isSoloBattingNow: Boolean
        get() = config.singleBatterMode ||
            (config.lastManStands && activeInnings.wickets >= config.maxWickets - 1 && activeNonStrikerName.isBlank())
}

/**
 * Aggregated career stats for a player across all stored matches.
 */
data class PlayerCareerStats(
    val normalizedKey: String,
    val displayName: String,
    val matchesPlayed: Int,
    // Batting
    val battingInnings: Int,
    val notOuts: Int,
    val runs: Int,
    val ballsFaced: Int,
    val highScore: Int,
    val highScoreNotOut: Boolean,
    val fours: Int,
    val sixes: Int,
    val twentiesOrMore: Int,
    val fiftiesOrMore: Int,
    val ducks: Int,
    // Bowling
    val bowlingInnings: Int,
    val legalBallsBowled: Int,
    val runsConceded: Int,
    val wickets: Int,
    val bestWickets: Int,
    val bestRuns: Int,
    val widesBowled: Int,
    val noBallsBowled: Int,
    val dotsBowled: Int,
    val mvpCount: Int
) {
    val dismissals: Int
        get() = (battingInnings - notOuts).coerceAtLeast(0)

    val battingAverage: Double
        get() = if (dismissals == 0) runs.toDouble() else runs.toDouble() / dismissals.toDouble()

    val strikeRate: Double
        get() = if (ballsFaced == 0) 0.0 else (runs.toDouble() * 100.0) / ballsFaced.toDouble()

    val oversBowledText: String
        get() = "${legalBallsBowled / 6}.${legalBallsBowled % 6}"

    val bowlingEconomy: Double
        get() = if (legalBallsBowled == 0) 0.0 else (runsConceded.toDouble() * 6.0) / legalBallsBowled.toDouble()

    val bestFiguresText: String
        get() = if (bowlingInnings == 0) "-" else "$bestWickets/$bestRuns"

    val highScoreText: String
        get() = if (battingInnings == 0) "-" else if (highScoreNotOut) "${highScore}*" else highScore.toString()
}

/**
 * One match appearance for a player's career detail log.
 */
data class PlayerMatchLogItem(
    val matchId: Long,
    val dateMillis: Long,
    val opponentText: String,
    val resultSummary: String,
    val battingText: String?,
    val bowlingText: String?,
    val isMvp: Boolean
)

/**
 * Lightweight summary for Home / History lists.
 */
data class MatchListItem(
    val id: Long,
    val teamAName: String,
    val teamBName: String,
    val firstInningsTeam: String,
    val firstInningsScore: String,
    val firstInningsOvers: String,
    val secondInningsTeam: String,
    val secondInningsScore: String,
    val secondInningsOvers: String,
    val oversPerInnings: Int,
    val status: MatchStatus,
    val resultSummary: String,
    val mvpName: String,
    val updatedAt: Long,
    val createdAt: Long,
    val searchablePlayers: String
)

/**
 * Player sort modes for the leaderboard.
 */
enum class PlayerSortOption(val label: String) {
    RUNS("Runs"),
    WICKETS("Wickets"),
    STRIKE_RATE("SR"),
    SIXES("6s"),
    MATCHES("Matches"),
    ECONOMY("Econ")
}

/**
 * Formatting helpers used consistently across UI and sharing.
 */
object CricketFormat {
    fun rate(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)
    fun compactRate(value: Double): String = String.format(java.util.Locale.US, "%.1f", value)
    fun overs(legalBalls: Int): String = "${legalBalls / 6}.${legalBalls % 6}"
    fun normalizeKey(name: String): String = name.trim().replace(Regex("\\s+"), " ").lowercase()
    fun cleanName(name: String): String = name.trim().replace(Regex("\\s+"), " ")
}
