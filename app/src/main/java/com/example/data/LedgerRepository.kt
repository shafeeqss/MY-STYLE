package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.export.LedgerImageExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LedgerRepository(
    private val context: Context,
    private val dao: LedgerDao,
    private val salesmanDao: SalesmanDao,
    private val reportDao: DailyReportDao,
    private val firestoreDataSource: FirestoreLedgerDataSource
) {

    fun observeAllSalesmen(): Flow<List<SalesmanEntity>> =
        salesmanDao.observeAllSalesmen()

    fun observeAllLedgers(): Flow<List<DailyLedger>> =
        dao.observeAllLedgers().map { list -> list.map { it.toDomain() } }

    fun observeAllReports(): Flow<List<DailyReportEntity>> =
        reportDao.observeAllReports()

    fun observeRemoteSalesmen(): Flow<List<SalesmanEntity>> =
        firestoreDataSource.observeSalesmen()

    fun observeRemoteSalesmanLedgers(): Flow<List<DailyLedger>> =
        firestoreDataSource.observeAllSalesmanLedgers()

    fun observeRemoteReports(): Flow<List<DailyReportEntity>> =
        firestoreDataSource.observeAllReports()

    suspend fun ensureDefaultSalesman(): List<SalesmanEntity> {
        val local = salesmanDao.getAllSalesmen()
        if (local.isNotEmpty()) return local
        val defaultSalesman = DailyLedger.createDefaultSalesman(DailyLedger.todayKey())
        salesmanDao.upsertSalesman(defaultSalesman)
        firestoreDataSource.saveSalesman(defaultSalesman)
        return listOf(defaultSalesman)
    }

    suspend fun addSalesman(
        name: String,
        joinTime: String = "09:30 AM",
        dateKey: String = DailyLedger.todayKey()
    ): SalesmanEntity? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val existing = salesmanDao.getAllSalesmen()
        val nextSortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val salesman = SalesmanEntity(
            id = "salesman_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            defaultJoinTime = joinTime.ifBlank { "09:30 AM" },
            activeDateKey = dateKey,
            dayType = DayType.FULL.key,
            sortOrder = nextSortOrder,
            createdAt = System.currentTimeMillis()
        )
        salesmanDao.upsertSalesman(salesman)
        firestoreDataSource.saveSalesman(salesman)

        val initialLedger = DailyLedger.createEmptyLedger(
            dateKey = salesman.activeDateKey,
            salesmanId = salesman.id,
            salesmanName = salesman.name,
            joinTime = salesman.defaultJoinTime,
            dayType = DayType.FULL
        )
        saveSalesmanLedger(initialLedger)
        return salesman
    }

    suspend fun saveSalesman(salesman: SalesmanEntity): Boolean {
        salesmanDao.upsertSalesman(salesman)
        return firestoreDataSource.saveSalesman(salesman).isSuccess
    }

    suspend fun deleteSalesman(salesmanId: String) {
        salesmanDao.deleteSalesman(salesmanId)
        dao.deleteLedgersBySalesman(salesmanId)
        firestoreDataSource.deleteSalesman(salesmanId)
    }

    suspend fun getOrCreateSalesmanLedger(salesman: SalesmanEntity): Pair<DailyLedger, Boolean> {
        val entryKey = DailyLedger.makeEntryKey(salesman.activeDateKey, salesman.id)
        val local = dao.getLedgerByEntryKey(entryKey)
        val remote = firestoreDataSource.getSalesmanLedger(entryKey)

        if (remote != null && (local == null || remote.updatedAt > local.updatedAt)) {
            val synced = remote.copy(
                salesmanName = salesman.name,
                joinTime = salesman.defaultJoinTime,
                dayType = salesman.resolvedDayType
            )
            dao.upsertLedger(synced.toEntity(pendingSync = false))
            return synced to true
        }

        if (local != null) {
            val domain = local.toDomain()
            var cloudOk = remote != null
            if (local.pendingSync || remote == null) {
                if (firestoreDataSource.saveSalesmanLedger(domain).isSuccess) {
                    dao.updateSyncFlag(entryKey, false)
                    cloudOk = true
                }
            }
            return domain to cloudOk
        }

        val created = DailyLedger.createEmptyLedger(
            dateKey = salesman.activeDateKey,
            salesmanId = salesman.id,
            salesmanName = salesman.name,
            joinTime = salesman.defaultJoinTime,
            dayType = salesman.resolvedDayType
        )
        dao.upsertLedger(created.toEntity(pendingSync = true))
        val pushed = firestoreDataSource.saveSalesmanLedger(created).isSuccess
        if (pushed) {
            dao.updateSyncFlag(entryKey, false)
        }
        return created to pushed
    }

    suspend fun findExistingSalesmanLedger(dateKey: String, salesmanId: String): DailyLedger? {
        val entryKey = DailyLedger.makeEntryKey(dateKey, salesmanId)
        val local = dao.getLedgerByEntryKey(entryKey)
        val remote = firestoreDataSource.getSalesmanLedger(entryKey)
        if (remote != null && (local == null || remote.updatedAt > local.updatedAt)) {
            dao.upsertLedger(remote.toEntity(pendingSync = false))
            return remote
        }
        return local?.toDomain()
    }

    suspend fun saveSalesmanLedger(ledger: DailyLedger): Boolean {
        dao.upsertLedger(ledger.toEntity(pendingSync = true))
        val pushResult = firestoreDataSource.saveSalesmanLedger(ledger)
        if (pushResult.isSuccess) {
            dao.updateSyncFlag(ledger.entryKey, false)
            return true
        }
        return false
    }

    suspend fun saveCombinedReport(
        dateKey: String,
        salesmanLedgers: List<DailyLedger>,
        imageBase64: String = "",
        generateLocalSnapshot: Boolean = true
    ): Result<DailyReportEntity> {
        val existing = reportDao.getReportByDate(dateKey)
        val totalCash = salesmanLedgers.sumOf { it.totalCash }
        val totalKharcha = salesmanLedgers.sumOf { it.totalKharcha }
        val balance = totalCash - totalKharcha
        val summaryNames = salesmanLedgers.joinToString(", ") { it.salesmanName }.ifBlank {
            DailyLedger.DEFAULT_SALESMAN_NAME
        }

        val resolvedBase64 = imageBase64.ifBlank { existing?.imageBase64.orEmpty() }
        val snapshotPath = when {
            imageBase64.isNotBlank() -> {
                val bytes = LedgerImageExporter.decodeBase64Bytes(imageBase64)
                if (bytes != null) {
                    LedgerImageExporter.saveSnapshotBytes(context, dateKey, bytes)
                } else {
                    existing?.snapshotPath.orEmpty()
                }
            }
            generateLocalSnapshot && salesmanLedgers.isNotEmpty() -> {
                LedgerImageExporter.saveInternalMultiSnapshot(context, dateKey, salesmanLedgers)
            }
            else -> existing?.snapshotPath.orEmpty()
        }

        val report = DailyReportEntity(
            dateKey = dateKey,
            displayDate = DailyLedger.formatDisplayDate(dateKey),
            salesmanSummary = summaryNames,
            totalCash = totalCash,
            totalKharcha = totalKharcha,
            balance = balance,
            snapshotPath = snapshotPath,
            imageBase64 = resolvedBase64,
            updatedAt = System.currentTimeMillis(),
            pendingSync = true
        )
        reportDao.upsertReport(report)
        val cloudResult = firestoreDataSource.saveDailyReport(report)
        if (cloudResult.isSuccess) {
            reportDao.upsertReport(report.copy(pendingSync = false))
        }
        return cloudResult.map { report }
    }

    suspend fun getLedgersForDate(dateKey: String): List<DailyLedger> {
        val salesmen = salesmanDao.getAllSalesmen().ifEmpty { ensureDefaultSalesman() }
        val saved = dao.getLedgersForDate(dateKey).associateBy { it.salesmanId }
        return salesmen.map { salesman ->
            saved[salesman.id]?.toDomain()
                ?: DailyLedger.createEmptyLedger(
                    dateKey = dateKey,
                    salesmanId = salesman.id,
                    salesmanName = salesman.name,
                    joinTime = salesman.defaultJoinTime,
                    dayType = salesman.resolvedDayType
                )
        }
    }

    suspend fun loadHistoryBitmap(
        report: DailyReportEntity,
        thumbnailSampleSize: Int = 1
    ): Bitmap = withContext(Dispatchers.IO) {
        val base64Bytes = LedgerImageExporter.decodeBase64Bytes(report.imageBase64)
        if (base64Bytes != null) {
            val opts = BitmapFactory.Options().apply { inSampleSize = thumbnailSampleSize }
            BitmapFactory.decodeByteArray(base64Bytes, 0, base64Bytes.size, opts)?.let {
                return@withContext it
            }
        }

        val localFile = report.snapshotPath.takeIf { it.isNotBlank() }?.let { File(it) }
        if (localFile != null && localFile.exists()) {
            val opts = BitmapFactory.Options().apply { inSampleSize = thumbnailSampleSize }
            BitmapFactory.decodeFile(localFile.absolutePath, opts)?.let { return@withContext it }
        }

        val ledgers = getLedgersForDate(report.dateKey)
        val fallback = LedgerImageExporter.renderMultiSalesmanBitmap(context, report.dateKey, ledgers)
        if (thumbnailSampleSize > 1) {
            val scaled = Bitmap.createScaledBitmap(
                fallback,
                (fallback.width / thumbnailSampleSize).coerceAtLeast(1),
                (fallback.height / thumbnailSampleSize).coerceAtLeast(1),
                true
            )
            fallback.recycle()
            scaled
        } else {
            fallback
        }
    }

    suspend fun mergeRemoteSalesmen(remoteList: List<SalesmanEntity>) {
        for (salesman in remoteList) {
            salesmanDao.upsertSalesman(salesman)
        }
    }

    suspend fun mergeRemoteLedgers(remoteLedgers: List<DailyLedger>) {
        for (remote in remoteLedgers) {
            val local = dao.getLedgerByEntryKey(remote.entryKey)
            if (local == null || (!local.pendingSync && remote.updatedAt > local.updatedAt)) {
                dao.upsertLedger(remote.toEntity(pendingSync = false))
            }
        }
    }

    suspend fun mergeRemoteReports(remoteReports: List<DailyReportEntity>) {
        for (remote in remoteReports) {
            val local = reportDao.getReportByDate(remote.dateKey)
            val shouldUpdate = local == null ||
                (!local.pendingSync && remote.updatedAt > local.updatedAt) ||
                (remote.imageBase64.isNotBlank() && local.imageBase64 != remote.imageBase64)
            if (shouldUpdate) {
                val snapshotPath = if (remote.imageBase64.isNotBlank()) {
                    val bytes = LedgerImageExporter.decodeBase64Bytes(remote.imageBase64)
                    if (bytes != null) {
                        LedgerImageExporter.saveSnapshotBytes(context, remote.dateKey, bytes)
                    } else {
                        local?.snapshotPath.orEmpty()
                    }
                } else {
                    local?.snapshotPath.orEmpty()
                }
                reportDao.upsertReport(remote.copy(snapshotPath = snapshotPath, pendingSync = false))
            }
        }
    }

    suspend fun syncPendingLedgers(): Boolean {
        val pending = dao.getPendingSyncLedgers()
        if (pending.isEmpty()) return true
        var allSynced = true
        for (entity in pending) {
            val pushed = firestoreDataSource.saveSalesmanLedger(entity.toDomain()).isSuccess
            if (pushed) {
                dao.updateSyncFlag(entity.entryKey, false)
            } else {
                allSynced = false
            }
        }
        return allSynced
    }

    suspend fun deleteReportDate(dateKey: String) {
        reportDao.deleteReport(dateKey)
        dao.deleteLedgersByDate(dateKey)
        firestoreDataSource.deleteDailyReport(dateKey)
    }
}
