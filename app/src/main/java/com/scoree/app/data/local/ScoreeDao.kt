package com.scoree.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for matches, deliveries, and player name history.
 */
@Dao
interface ScoreeDao {

    @Query("SELECT * FROM matches ORDER BY updatedAt DESC")
    fun observeAllMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE id = :matchId LIMIT 1")
    fun observeMatch(matchId: Long): Flow<MatchEntity?>

    @Query("SELECT * FROM matches WHERE id = :matchId LIMIT 1")
    suspend fun getMatchById(matchId: Long): MatchEntity?

    @Query("SELECT * FROM matches ORDER BY updatedAt DESC")
    suspend fun getAllMatches(): List<MatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchEntity): Long

    @Update
    suspend fun updateMatch(match: MatchEntity)

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteMatchById(matchId: Long)

    @Query("SELECT * FROM deliveries ORDER BY matchId, inningsNumber, sequenceNumber, id")
    fun observeAllDeliveries(): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM deliveries WHERE matchId = :matchId ORDER BY inningsNumber, sequenceNumber, id")
    fun observeDeliveriesForMatch(matchId: Long): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM deliveries WHERE matchId = :matchId ORDER BY inningsNumber, sequenceNumber, id")
    suspend fun getDeliveriesForMatch(matchId: Long): List<DeliveryEntity>

    @Query("SELECT * FROM deliveries WHERE matchId = :matchId AND inningsNumber = :inningsNumber ORDER BY sequenceNumber DESC, id DESC LIMIT 1")
    suspend fun getLastDeliveryForInnings(matchId: Long, inningsNumber: Int): DeliveryEntity?

    @Insert
    suspend fun insertDelivery(delivery: DeliveryEntity): Long

    @Query("DELETE FROM deliveries WHERE id = :deliveryId")
    suspend fun deleteDeliveryById(deliveryId: Long)

    @Query("SELECT * FROM player_names ORDER BY lastUsedAt DESC, useCount DESC")
    fun observePlayerNames(): Flow<List<PlayerNameEntity>>

    @Query("SELECT * FROM player_names WHERE normalizedKey = :key LIMIT 1")
    suspend fun getPlayerName(key: String): PlayerNameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerName(entity: PlayerNameEntity)

    @Query("DELETE FROM player_names WHERE normalizedKey = :key")
    suspend fun deletePlayerName(key: String)

    // Case-insensitive rename / merge queries across all recorded matches & deliveries
    @Query("UPDATE deliveries SET strikerName = :newName WHERE LOWER(TRIM(strikerName)) = :oldKey")
    suspend fun renameStriker(oldKey: String, newName: String)

    @Query("UPDATE deliveries SET nonStrikerName = :newName WHERE LOWER(TRIM(nonStrikerName)) = :oldKey")
    suspend fun renameNonStriker(oldKey: String, newName: String)

    @Query("UPDATE deliveries SET bowlerName = :newName WHERE LOWER(TRIM(bowlerName)) = :oldKey")
    suspend fun renameBowler(oldKey: String, newName: String)

    @Query("UPDATE deliveries SET dismissedPlayerName = :newName WHERE LOWER(TRIM(dismissedPlayerName)) = :oldKey")
    suspend fun renameDismissed(oldKey: String, newName: String)

    @Query("UPDATE deliveries SET nextBatterName = :newName WHERE LOWER(TRIM(nextBatterName)) = :oldKey")
    suspend fun renameNextBatter(oldKey: String, newName: String)

    @Query("UPDATE matches SET strikerName = :newName WHERE LOWER(TRIM(strikerName)) = :oldKey")
    suspend fun renameMatchStriker(oldKey: String, newName: String)

    @Query("UPDATE matches SET nonStrikerName = :newName WHERE LOWER(TRIM(nonStrikerName)) = :oldKey")
    suspend fun renameMatchNonStriker(oldKey: String, newName: String)

    @Query("UPDATE matches SET bowlerName = :newName WHERE LOWER(TRIM(bowlerName)) = :oldKey")
    suspend fun renameMatchBowler(oldKey: String, newName: String)

    @Query("UPDATE matches SET previousBowlerName = :newName WHERE LOWER(TRIM(previousBowlerName)) = :oldKey")
    suspend fun renameMatchPrevBowler(oldKey: String, newName: String)

    @Transaction
    suspend fun renameOrMergePlayer(oldKey: String, newName: String, newKey: String, now: Long) {
        renameStriker(oldKey, newName)
        renameNonStriker(oldKey, newName)
        renameBowler(oldKey, newName)
        renameDismissed(oldKey, newName)
        renameNextBatter(oldKey, newName)
        renameMatchStriker(oldKey, newName)
        renameMatchNonStriker(oldKey, newName)
        renameMatchBowler(oldKey, newName)
        renameMatchPrevBowler(oldKey, newName)

        val oldEntry = getPlayerName(oldKey)
        val newEntry = getPlayerName(newKey)
        if (oldKey != newKey) {
            deletePlayerName(oldKey)
        }
        upsertPlayerName(
            PlayerNameEntity(
                normalizedKey = newKey,
                displayName = newName,
                lastUsedAt = maxOf(oldEntry?.lastUsedAt ?: 0L, newEntry?.lastUsedAt ?: 0L, now),
                useCount = (oldEntry?.useCount ?: 0) + (newEntry?.useCount ?: 0)
            )
        )
    }
}
