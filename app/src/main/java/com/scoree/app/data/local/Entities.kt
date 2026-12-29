package com.scoree.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.scoree.app.domain.DeliveryRecord
import com.scoree.app.domain.DismissalType
import com.scoree.app.domain.ExtraType
import com.scoree.app.domain.MatchConfig
import com.scoree.app.domain.MatchStatus

/**
 * Room table holding metadata and active crease state for a match.
 * Designed to comfortably store hundreds/thousands of matches locally offline.
 */
@Entity(
    tableName = "matches",
    indices = [Index(value = ["updatedAt"]), Index(value = ["status"])]
)
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val teamAName: String,
    val teamBName: String,
    val oversPerInnings: Int,
    val wicketsPerInnings: Int,
    val wideRuns: Int,
    val noBallRuns: Int,
    val freeHitOnNoBall: Boolean,
    val lastManStands: Boolean,
    val singleBatterMode: Boolean,
    val battingFirstTeam: Int,
    val currentInnings: Int,
    val status: String,
    val resultSummary: String,
    val winnerTeam: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val strikerName: String,
    val nonStrikerName: String,
    val bowlerName: String,
    val previousBowlerName: String
) {
    fun toDomain(): MatchConfig = MatchConfig(
        id = id,
        teamAName = teamAName,
        teamBName = teamBName,
        oversPerInnings = oversPerInnings,
        wicketsPerInnings = wicketsPerInnings,
        wideRuns = wideRuns,
        noBallRuns = noBallRuns,
        freeHitOnNoBall = freeHitOnNoBall,
        lastManStands = lastManStands,
        singleBatterMode = singleBatterMode,
        battingFirstTeam = battingFirstTeam,
        currentInnings = currentInnings,
        status = runCatching { MatchStatus.valueOf(status) }.getOrDefault(MatchStatus.IN_PROGRESS),
        resultSummary = resultSummary,
        winnerTeam = winnerTeam,
        createdAt = createdAt,
        updatedAt = updatedAt,
        completedAt = completedAt,
        strikerName = strikerName,
        nonStrikerName = nonStrikerName,
        bowlerName = bowlerName,
        previousBowlerName = previousBowlerName
    )

    companion object {
        fun fromDomain(config: MatchConfig): MatchEntity = MatchEntity(
            id = config.id,
            teamAName = config.teamAName,
            teamBName = config.teamBName,
            oversPerInnings = config.oversPerInnings,
            wicketsPerInnings = config.wicketsPerInnings,
            wideRuns = config.wideRuns,
            noBallRuns = config.noBallRuns,
            freeHitOnNoBall = config.freeHitOnNoBall,
            lastManStands = config.lastManStands,
            singleBatterMode = config.singleBatterMode,
            battingFirstTeam = config.battingFirstTeam,
            currentInnings = config.currentInnings,
            status = config.status.name,
            resultSummary = config.resultSummary,
            winnerTeam = config.winnerTeam,
            createdAt = config.createdAt,
            updatedAt = config.updatedAt,
            completedAt = config.completedAt,
            strikerName = config.strikerName,
            nonStrikerName = config.nonStrikerName,
            bowlerName = config.bowlerName,
            previousBowlerName = config.previousBowlerName
        )
    }
}

/**
 * Room table storing every single delivery event (source of truth for scorecards & undo).
 */
@Entity(
    tableName = "deliveries",
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["matchId", "inningsNumber", "sequenceNumber"]),
        Index(value = ["strikerName"]),
        Index(value = ["bowlerName"])
    ]
)
data class DeliveryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val inningsNumber: Int,
    val sequenceNumber: Int,
    val overNumber: Int,
    val ballInOver: Int,
    val strikerName: String,
    val nonStrikerName: String,
    val bowlerName: String,
    val runsOffBat: Int,
    val extraType: String,
    val extraRuns: Int,
    val isLegalDelivery: Boolean,
    val isWicket: Boolean,
    val dismissalType: String,
    val dismissedPlayerName: String,
    val nextBatterName: String,
    val isFreeHit: Boolean,
    val timestamp: Long
) {
    fun toDomain(): DeliveryRecord = DeliveryRecord(
        id = id,
        matchId = matchId,
        inningsNumber = inningsNumber,
        sequenceNumber = sequenceNumber,
        overNumber = overNumber,
        ballInOver = ballInOver,
        strikerName = strikerName,
        nonStrikerName = nonStrikerName,
        bowlerName = bowlerName,
        runsOffBat = runsOffBat,
        extraType = runCatching { ExtraType.valueOf(extraType) }.getOrDefault(ExtraType.NONE),
        extraRuns = extraRuns,
        isLegalDelivery = isLegalDelivery,
        isWicket = isWicket,
        dismissalType = runCatching { DismissalType.valueOf(dismissalType) }.getOrDefault(DismissalType.NONE),
        dismissedPlayerName = dismissedPlayerName,
        nextBatterName = nextBatterName,
        isFreeHit = isFreeHit,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(record: DeliveryRecord): DeliveryEntity = DeliveryEntity(
            id = record.id,
            matchId = record.matchId,
            inningsNumber = record.inningsNumber,
            sequenceNumber = record.sequenceNumber,
            overNumber = record.overNumber,
            ballInOver = record.ballInOver,
            strikerName = record.strikerName,
            nonStrikerName = record.nonStrikerName,
            bowlerName = record.bowlerName,
            runsOffBat = record.runsOffBat,
            extraType = record.extraType.name,
            extraRuns = record.extraRuns,
            isLegalDelivery = record.isLegalDelivery,
            isWicket = record.isWicket,
            dismissalType = record.dismissalType.name,
            dismissedPlayerName = record.dismissedPlayerName,
            nextBatterName = record.nextBatterName,
            isFreeHit = record.isFreeHit,
            timestamp = record.timestamp
        )
    }
}

/**
 * Room table keeping previously typed player names for instant autocomplete suggestions.
 */
@Entity(tableName = "player_names")
data class PlayerNameEntity(
    @PrimaryKey val normalizedKey: String,
    val displayName: String,
    val lastUsedAt: Long,
    val useCount: Int
)
