package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM daily_ledgers ORDER BY dateKey DESC")
    fun observeAllLedgers(): Flow<List<DailyLedgerEntity>>

    @Query("SELECT * FROM daily_ledgers WHERE dateKey = :dateKey LIMIT 1")
    fun observeLedgerByDate(dateKey: String): Flow<DailyLedgerEntity?>

    @Query("SELECT * FROM daily_ledgers WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getLedgerByDate(dateKey: String): DailyLedgerEntity?

    @Query("SELECT * FROM daily_ledgers WHERE pendingSync = 1")
    suspend fun getPendingSyncLedgers(): List<DailyLedgerEntity>

    @Query("UPDATE daily_ledgers SET pendingSync = :pendingSync WHERE dateKey = :dateKey")
    suspend fun updateSyncFlag(dateKey: String, pendingSync: Boolean)

    @Query("SELECT * FROM daily_ledgers ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getMostRecentLedger(): DailyLedgerEntity?

    @Query("SELECT COUNT(*) FROM daily_ledgers")
    suspend fun getLedgerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedger(entity: DailyLedgerEntity)

    @Query("DELETE FROM daily_ledgers WHERE dateKey = :dateKey")
    suspend fun deleteLedger(dateKey: String)
}

@Dao
interface SalesmanDao {
    @Query("SELECT * FROM salesmen ORDER BY createdAt ASC")
    fun observeAllSalesmen(): Flow<List<SalesmanEntity>>

    @Query("SELECT COUNT(*) FROM salesmen")
    suspend fun getSalesmanCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSalesman(salesman: SalesmanEntity)

    @Query("DELETE FROM salesmen WHERE name = :name")
    suspend fun deleteSalesman(name: String)
}
