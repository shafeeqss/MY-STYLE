package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM daily_ledgers ORDER BY dateKey DESC, updatedAt DESC")
    fun observeAllLedgers(): Flow<List<DailyLedgerEntity>>

    @Query("SELECT * FROM daily_ledgers WHERE entryKey = :entryKey LIMIT 1")
    suspend fun getLedgerByEntryKey(entryKey: String): DailyLedgerEntity?

    @Query("SELECT * FROM daily_ledgers WHERE dateKey = :dateKey")
    suspend fun getLedgersForDate(dateKey: String): List<DailyLedgerEntity>

    @Query("SELECT * FROM daily_ledgers WHERE pendingSync = 1")
    suspend fun getPendingSyncLedgers(): List<DailyLedgerEntity>

    @Query("UPDATE daily_ledgers SET pendingSync = :pendingSync WHERE entryKey = :entryKey")
    suspend fun updateSyncFlag(entryKey: String, pendingSync: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedger(entity: DailyLedgerEntity)

    @Query("DELETE FROM daily_ledgers WHERE entryKey = :entryKey")
    suspend fun deleteLedgerByEntryKey(entryKey: String)

    @Query("DELETE FROM daily_ledgers WHERE dateKey = :dateKey")
    suspend fun deleteLedgersByDate(dateKey: String)

    @Query("DELETE FROM daily_ledgers WHERE salesmanId = :salesmanId")
    suspend fun deleteLedgersBySalesman(salesmanId: String)
}

@Dao
interface SalesmanDao {
    @Query("SELECT * FROM salesmen ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllSalesmen(): Flow<List<SalesmanEntity>>

    @Query("SELECT * FROM salesmen ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllSalesmen(): List<SalesmanEntity>

    @Query("SELECT * FROM salesmen WHERE id = :id LIMIT 1")
    suspend fun getSalesmanById(id: String): SalesmanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSalesman(salesman: SalesmanEntity)

    @Query("DELETE FROM salesmen WHERE id = :id")
    suspend fun deleteSalesman(id: String)
}

@Dao
interface DailyReportDao {
    @Query("SELECT * FROM daily_reports ORDER BY dateKey DESC")
    fun observeAllReports(): Flow<List<DailyReportEntity>>

    @Query("SELECT * FROM daily_reports WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getReportByDate(dateKey: String): DailyReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: DailyReportEntity)

    @Query("DELETE FROM daily_reports WHERE dateKey = :dateKey")
    suspend fun deleteReport(dateKey: String)
}

@Dao
interface MyStyleBillDao {
    @Query("SELECT * FROM my_style_bills ORDER BY createdAt DESC")
    fun observeAllBills(): Flow<List<MyStyleBillEntity>>

    @Query("SELECT * FROM my_style_bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: String): MyStyleBillEntity?

    @Query("SELECT * FROM my_style_bills WHERE pendingSync = 1")
    suspend fun getPendingSyncBills(): List<MyStyleBillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(bill: MyStyleBillEntity)

    @Query("DELETE FROM my_style_bills WHERE id = :id")
    suspend fun deleteBill(id: String)
}
