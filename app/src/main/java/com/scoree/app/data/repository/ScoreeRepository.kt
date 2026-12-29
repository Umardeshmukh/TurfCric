package com.scoree.app.data.repository

import com.scoree.app.data.local.DeliveryEntity
import com.scoree.app.data.local.MatchEntity
import com.scoree.app.data.local.PlayerNameEntity
import com.scoree.app.data.local.ScoreeDao
import com.scoree.app.domain.CricketEngine
import com.scoree.app.domain.CricketFormat
import com.scoree.app.domain.DeliveryRecord
import com.scoree.app.domain.DismissalType
import com.scoree.app.domain.ExtraType
import com.scoree.app.domain.MatchConfig
import com.scoree.app.domain.MatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Single source of truth repository wrapping Room and the deterministic CricketEngine.
 */
class ScoreeRepository(private val dao: ScoreeDao) {

    val allMatches: Flow<List<MatchConfig>> = dao.observeAllMatches()
        .map { list -> list.map { it.toDomain() } }

    val allDeliveriesByMatch: Flow<Map<Long, List<DeliveryRecord>>> = dao.observeAllDeliveries()
        .map { list ->
            list.map { it.toDomain() }.groupBy { it.matchId }
        }

    val savedPlayerNames: Flow<List<String>> = dao.observePlayerNames()
        .map { list -> list.map { it.displayName } }

    fun observeComputedMatch(matchId: Long) = combine(
        dao.observeMatch(matchId),
        dao.observeDeliveriesForMatch(matchId)
    ) { matchEntity, deliveryEntities ->
        matchEntity?.let {
            CricketEngine.computeMatch(it.toDomain(), deliveryEntities.map { d -> d.toDomain() })
        }
    }

    suspend fun rememberPlayerName(rawName: String) {
        val clean = CricketFormat.cleanName(rawName)
        if (clean.isEmpty()) return
        val key = CricketFormat.normalizeKey(clean)
        val existing = dao.getPlayerName(key)
        dao.upsertPlayerName(
            PlayerNameEntity(
                normalizedKey = key,
                displayName = existing?.displayName ?: clean,
                lastUsedAt = System.currentTimeMillis(),
                useCount = (existing?.useCount ?: 0) + 1
            )
        )
    }

    suspend fun createMatch(config: MatchConfig): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertMatch(
            MatchEntity.fromDomain(
                config.copy(
                    teamAName = CricketFormat.cleanName(config.teamAName).ifBlank { "Team A" },
                    teamBName = CricketFormat.cleanName(config.teamBName).ifBlank { "Team B" },
                    strikerName = CricketFormat.cleanName(config.strikerName),
                    nonStrikerName = CricketFormat.cleanName(config.nonStrikerName),
                    bowlerName = CricketFormat.cleanName(config.bowlerName),
                    createdAt = now,
                    updatedAt = now
                )
            )
        )
        rememberPlayerName(config.strikerName)
        rememberPlayerName(config.nonStrikerName)
        rememberPlayerName(config.bowlerName)
        return id
    }

    /**
     * Records a ball atomically, updates active crease & match status (innings break / win / tie).
     */
    suspend fun recordDelivery(
        matchId: Long,
        runsOffBat: Int,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isWicket: Boolean = false,
        dismissalType: DismissalType = DismissalType.NONE,
        dismissedPlayerName: String = "",
        nextBatterName: String = ""
    ) {
        val entity = dao.getMatchById(matchId) ?: return
        val config = entity.toDomain()
        if (config.status != MatchStatus.IN_PROGRESS) return

        val existingDeliveries = dao.getDeliveriesForMatch(matchId).map { it.toDomain() }
        val beforeMatch = CricketEngine.computeMatch(config, existingDeliveries)
        val inn = beforeMatch.activeInnings

        val striker = beforeMatch.activeStrikerName.ifBlank { "Batter 1" }
        val nonStriker = if (config.singleBatterMode) "" else beforeMatch.activeNonStrikerName
        val bowler = beforeMatch.activeBowlerName.ifBlank { "Bowler" }

        val isLegal = extraType != ExtraType.WIDE && extraType != ExtraType.NO_BALL
        val nextSeq = (inn.deliveries.maxOfOrNull { it.sequenceNumber } ?: 0) + 1
        val overNum = inn.legalBalls / 6
        val ballInOver = (inn.legalBalls % 6) + if (isLegal) 1 else 0
        val cleanNextBatter = CricketFormat.cleanName(nextBatterName)
        val cleanDismissed = if (isWicket) {
            CricketFormat.cleanName(dismissedPlayerName).ifBlank { striker }
        } else {
            ""
        }
        val now = System.currentTimeMillis()

        val record = DeliveryRecord(
            matchId = matchId,
            inningsNumber = config.currentInnings,
            sequenceNumber = nextSeq,
            overNumber = overNum,
            ballInOver = ballInOver,
            strikerName = striker,
            nonStrikerName = nonStriker,
            bowlerName = bowler,
            runsOffBat = runsOffBat,
            extraType = extraType,
            extraRuns = extraRuns,
            isLegalDelivery = isLegal,
            isWicket = isWicket,
            dismissalType = if (isWicket) dismissalType else DismissalType.NONE,
            dismissedPlayerName = cleanDismissed,
            nextBatterName = cleanNextBatter,
            isFreeHit = inn.nextBallIsFreeHit,
            timestamp = now
        )

        dao.insertDelivery(DeliveryEntity.fromDomain(record))

        if (cleanNextBatter.isNotEmpty()) {
            rememberPlayerName(cleanNextBatter)
        }

        // Recompute to persist exact new crease + status
        val updatedDeliveries = existingDeliveries + record
        val afterMatch = CricketEngine.computeMatch(config, updatedDeliveries)
        val afterInn = afterMatch.activeInnings

        val newStatus: MatchStatus
        val winnerTeam: Int
        val resultSummary: String
        val completedAt: Long?

        if (afterInn.isInningsFinished) {
            if (config.currentInnings == 1) {
                newStatus = MatchStatus.INNINGS_BREAK
                winnerTeam = 0
                resultSummary = ""
                completedAt = null
            } else {
                newStatus = MatchStatus.COMPLETED
                val (winner, summary) = CricketEngine.computeMatchResult(
                    config,
                    afterMatch.firstInnings,
                    afterMatch.secondInnings
                )
                winnerTeam = winner
                resultSummary = summary
                completedAt = now
            }
        } else {
            newStatus = MatchStatus.IN_PROGRESS
            winnerTeam = 0
            resultSummary = ""
            completedAt = null
        }

        val updatedConfig = config.copy(
            status = newStatus,
            winnerTeam = winnerTeam,
            resultSummary = resultSummary,
            completedAt = completedAt,
            updatedAt = now,
            strikerName = afterInn.derivedStriker,
            nonStrikerName = afterInn.derivedNonStriker,
            bowlerName = if (afterInn.isOverJustCompleted) "" else afterInn.derivedBowler,
            previousBowlerName = afterInn.derivedPreviousBowler
        )
        dao.updateMatch(MatchEntity.fromDomain(updatedConfig))
    }

    /**
     * Losslessly undoes the most recent delivery (even across completed matches or innings breaks).
     */
    suspend fun undoLastDelivery(matchId: Long): Boolean {
        val entity = dao.getMatchById(matchId) ?: return false
        val config = entity.toDomain()
        val last = dao.getLastDeliveryForInnings(matchId, config.currentInnings)

        if (last == null) {
            // If 2nd innings has no balls yet, step back into 1st innings break
            if (config.currentInnings == 2 && config.status == MatchStatus.IN_PROGRESS) {
                dao.updateMatch(
                    MatchEntity.fromDomain(
                        config.copy(
                            currentInnings = 1,
                            status = MatchStatus.INNINGS_BREAK,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                )
                return true
            }
            return false
        }

        dao.deleteDeliveryById(last.id)
        val remaining = dao.getDeliveriesForMatch(matchId).map { it.toDomain() }
        val recomputed = CricketEngine.computeMatch(
            config.copy(status = MatchStatus.IN_PROGRESS, winnerTeam = 0, resultSummary = "", completedAt = null),
            remaining
        )
        val inn = recomputed.activeInnings

        // Restore crease exactly as it stood before the deleted ball
        val restoredStriker = if (remaining.none { it.inningsNumber == config.currentInnings }) {
            last.strikerName
        } else {
            inn.derivedStriker.ifBlank { last.strikerName }
        }
        val restoredNonStriker = if (config.singleBatterMode) {
            ""
        } else if (remaining.none { it.inningsNumber == config.currentInnings }) {
            last.nonStrikerName
        } else {
            inn.derivedNonStriker
        }
        val restoredBowler = last.bowlerName

        dao.updateMatch(
            MatchEntity.fromDomain(
                config.copy(
                    status = MatchStatus.IN_PROGRESS,
                    winnerTeam = 0,
                    resultSummary = "",
                    completedAt = null,
                    updatedAt = System.currentTimeMillis(),
                    strikerName = restoredStriker,
                    nonStrikerName = restoredNonStriker,
                    bowlerName = restoredBowler,
                    previousBowlerName = inn.derivedPreviousBowler
                )
            )
        )
        return true
    }

    suspend fun swapStrike(matchId: Long) {
        val entity = dao.getMatchById(matchId) ?: return
        val config = entity.toDomain()
        if (config.nonStrikerName.isBlank()) return
        dao.updateMatch(
            MatchEntity.fromDomain(
                config.copy(
                    strikerName = config.nonStrikerName,
                    nonStrikerName = config.strikerName,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
    }

    suspend fun updateActivePlayers(
        matchId: Long,
        striker: String? = null,
        nonStriker: String? = null,
        bowler: String? = null
    ) {
        val entity = dao.getMatchById(matchId) ?: return
        val config = entity.toDomain()
        val s = striker?.let { CricketFormat.cleanName(it) } ?: config.strikerName
        val ns = nonStriker?.let { CricketFormat.cleanName(it) } ?: config.nonStrikerName
        val b = bowler?.let { CricketFormat.cleanName(it) } ?: config.bowlerName

        if (striker != null) rememberPlayerName(s)
        if (nonStriker != null) rememberPlayerName(ns)
        if (bowler != null) rememberPlayerName(b)

        dao.updateMatch(
            MatchEntity.fromDomain(
                config.copy(
                    strikerName = s,
                    nonStrikerName = ns,
                    bowlerName = b,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
    }

    /**
     * Transitions from 1st innings break into the 2nd innings chase with opening players.
     */
    suspend fun startSecondInnings(
        matchId: Long,
        striker: String,
        nonStriker: String,
        bowler: String
    ) {
        val entity = dao.getMatchById(matchId) ?: return
        val config = entity.toDomain()
        val cleanS = CricketFormat.cleanName(striker)
        val cleanNS = if (config.singleBatterMode) "" else CricketFormat.cleanName(nonStriker)
        val cleanB = CricketFormat.cleanName(bowler)
        rememberPlayerName(cleanS)
        rememberPlayerName(cleanNS)
        rememberPlayerName(cleanB)

        dao.updateMatch(
            MatchEntity.fromDomain(
                config.copy(
                    currentInnings = 2,
                    status = MatchStatus.IN_PROGRESS,
                    strikerName = cleanS,
                    nonStrikerName = cleanNS,
                    bowlerName = cleanB,
                    previousBowlerName = "",
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
    }

    /**
     * Manually ends the current innings early (e.g., agreed early declaration or match ended early).
     */
    suspend fun endCurrentInningsEarly(matchId: Long) {
        val entity = dao.getMatchById(matchId) ?: return
        val config = entity.toDomain()
        val now = System.currentTimeMillis()

        if (config.currentInnings == 1) {
            dao.updateMatch(
                MatchEntity.fromDomain(
                    config.copy(
                        status = MatchStatus.INNINGS_BREAK,
                        updatedAt = now
                    )
                )
            )
        } else {
            val deliveries = dao.getDeliveriesForMatch(matchId).map { it.toDomain() }
            val computed = CricketEngine.computeMatch(config, deliveries)
            val (winner, summary) = CricketEngine.computeMatchResult(
                config,
                computed.firstInnings,
                computed.secondInnings
            )
            dao.updateMatch(
                MatchEntity.fromDomain(
                    config.copy(
                        status = MatchStatus.COMPLETED,
                        winnerTeam = winner,
                        resultSummary = summary,
                        completedAt = now,
                        updatedAt = now
                    )
                )
            )
        }
    }

    suspend fun deleteMatch(matchId: Long) {
        dao.deleteMatchById(matchId)
    }

    suspend fun renameOrMergePlayer(oldKey: String, newRawName: String) {
        val clean = CricketFormat.cleanName(newRawName)
        if (clean.isEmpty()) return
        val newKey = CricketFormat.normalizeKey(clean)
        dao.renameOrMergePlayer(oldKey, clean, newKey, System.currentTimeMillis())
    }
}
