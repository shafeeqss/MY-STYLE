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

class LedgerRepository(
    private val context: Context,
    private val dao: LedgerDao,
    private val salesmanDao: SalesmanDao,
    private val firestoreDataSource: FirestoreLedgerDataSource
) {

    fun observeAllLedgers(): Flow<List<DailyLedger>> =
        dao.observeAllLedgers().map { list -> list.map { it.toDomain() } }

    fun observeLedger(dateKey: String): Flow<DailyLedger?> =
        dao.observeLedgerByDate(dateKey).map { it?.toDomain() }

    fun observeRemoteLedgers(): Flow<List<DailyLedger>> =
        firestoreDataSource.observeAllLedgers()

    fun observeAllSalesmen(): Flow<List<SalesmanEntity>> =
        salesmanDao.observeAllSalesmen()

    fun observeRemoteSalesmen(): Flow<List<SalesmanEntity>> =
        firestoreDataSource.observeSalesmen()

    suspend fun addSalesman(name: String): SalesmanEntity? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val entity = SalesmanEntity(name = clean, createdAt = System.currentTimeMillis())
        salesmanDao.upsertSalesman(entity)
        firestoreDataSource.saveSalesman(entity)
        return entity
    }

    suspend fun deleteSalesman(name: String) {
        salesmanDao.deleteSalesman(name)
        firestoreDataSource.deleteSalesman(name)
    }

    suspend fun mergeRemoteSalesmen(remoteList: List<SalesmanEntity>) {
        for (salesman in remoteList) {
            salesmanDao.upsertSalesman(salesman)
        }
    }

    suspend fun findExistingLedger(dateKey: String): DailyLedger? {
        val existingLocal = dao.getLedgerByDate(dateKey)
        val remote = firestoreDataSource.getLedgerByDate(dateKey)
        if (remote != null && (existingLocal == null || remote.updatedAt > existingLocal.updatedAt)) {
            val snapshotPath = resolveSnapshotFromBase64OrRender(remote, existingLocal?.snapshotPath.orEmpty())
            val synced = remote.copy(snapshotPath = snapshotPath)
            dao.upsertLedger(
                synced.toEntity(
                    overrideSnapshotPath = snapshotPath,
                    overrideImageBase64 = remote.imageBase64,
                    pendingSync = false
                )
            )
            return synced
        }
        return existingLocal?.toDomain()
    }

    suspend fun getOrCreateLedger(dateKey: String): Pair<DailyLedger, Boolean> {
        val existingLocal = dao.getLedgerByDate(dateKey)
        val remote = firestoreDataSource.getLedgerByDate(dateKey)

        if (remote != null && (existingLocal == null || remote.updatedAt > existingLocal.updatedAt)) {
            val snapshotPath = resolveSnapshotFromBase64OrRender(remote, existingLocal?.snapshotPath.orEmpty())
            val synced = remote.copy(snapshotPath = snapshotPath)
            dao.upsertLedger(
                synced.toEntity(
                    overrideSnapshotPath = snapshotPath,
                    overrideImageBase64 = remote.imageBase64,
                    pendingSync = false
                )
            )
            return synced to true
        }

        if (existingLocal != null) {
            val domain = existingLocal.toDomain()
            var cloudOk = remote != null
            if (existingLocal.pendingSync || remote == null) {
                val pushResult = firestoreDataSource.saveLedger(domain)
                if (pushResult.isSuccess) {
                    dao.updateSyncFlag(dateKey, false)
                    cloudOk = true
                }
            }
            return domain to cloudOk
        }

        val totalCount = dao.getLedgerCount()
        val recent = dao.getMostRecentLedger()
        val created = if (totalCount == 0) {
            DailyLedger.createInitialSampleLedger(dateKey = dateKey)
        } else {
            DailyLedger.createEmptyLedger(
                dateKey = dateKey,
                salesmanName = recent?.salesmanName ?: "Salesman Name",
                joinTime = recent?.joinTime ?: "09:30 AM"
            )
        }
        val snapshotPath = LedgerImageExporter.saveInternalSnapshot(context, created)
        val withSnapshot = created.copy(snapshotPath = snapshotPath)
        dao.upsertLedger(withSnapshot.toEntity(overrideSnapshotPath = snapshotPath, pendingSync = true))
        val pushResult = firestoreDataSource.saveLedger(withSnapshot)
        if (pushResult.isSuccess) {
            dao.updateSyncFlag(dateKey, false)
        }
        return withSnapshot to pushResult.isSuccess
    }

    suspend fun saveLedger(ledger: DailyLedger, snapshotPath: String = ledger.snapshotPath): Boolean {
        dao.upsertLedger(
            ledger.toEntity(
                overrideSnapshotPath = snapshotPath,
                overrideImageBase64 = ledger.imageBase64,
                pendingSync = true
            )
        )
        val pushResult = firestoreDataSource.saveLedger(ledger)
        if (pushResult.isSuccess) {
            dao.updateSyncFlag(ledger.dateKey, false)
            return true
        }
        return false
    }

    suspend fun saveLedgerImageBase64(ledger: DailyLedger, base64: String): Result<Unit> {
        val updated = ledger.copy(imageBase64 = base64)
        val decodedBytes = LedgerImageExporter.decodeBase64Bytes(base64)
        val snapshotPath = if (decodedBytes != null) {
            LedgerImageExporter.saveSnapshotBytes(context, ledger.dateKey, decodedBytes)
        } else {
            ledger.snapshotPath
        }
        dao.upsertLedger(
            updated.toEntity(
                overrideSnapshotPath = snapshotPath,
                overrideImageBase64 = base64,
                pendingSync = true
            )
        )
        val result = firestoreDataSource.saveLedgerImageBase64(updated, base64)
        if (result.isSuccess) {
            dao.updateSyncFlag(ledger.dateKey, false)
        }
        return result
    }

    suspend fun loadHistoryBitmap(ledger: DailyLedger, thumbnailSampleSize: Int = 1): Bitmap =
        withContext(Dispatchers.IO) {
            // Prefer Base64 saved in Firestore when available
            val base64Bytes = LedgerImageExporter.decodeBase64Bytes(ledger.imageBase64)
            if (base64Bytes != null) {
                val opts = BitmapFactory.Options().apply { inSampleSize = thumbnailSampleSize }
                BitmapFactory.decodeByteArray(base64Bytes, 0, base64Bytes.size, opts)?.let {
                    return@withContext it
                }
            }

            // Fallback to local cached snapshot
            val localFile = ledger.snapshotPath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (localFile != null && localFile.exists()) {
                val opts = BitmapFactory.Options().apply { inSampleSize = thumbnailSampleSize }
                BitmapFactory.decodeFile(localFile.absolutePath, opts)?.let { return@withContext it }
            }

            // Fallback to rendering locally
            val fallback = LedgerImageExporter.renderLedgerBitmap(context, ledger)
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

    suspend fun mergeRemoteLedgers(remoteLedgers: List<DailyLedger>): Boolean {
        var anyUpdated = false
        for (remote in remoteLedgers) {
            val local = dao.getLedgerByDate(remote.dateKey)
            val shouldUpdate = local == null ||
                (!local.pendingSync && remote.updatedAt > local.updatedAt) ||
                (remote.imageBase64.isNotBlank() && local.imageBase64 != remote.imageBase64)
            if (shouldUpdate) {
                val snapshotPath = resolveSnapshotFromBase64OrRender(
                    remote = remote,
                    existingLocalPath = local?.snapshotPath.orEmpty(),
                    forceRefreshRemote = local == null || remote.updatedAt > local.updatedAt || remote.imageBase64.isNotBlank()
                )
                val synced = remote.copy(snapshotPath = snapshotPath)
                dao.upsertLedger(
                    synced.toEntity(
                        overrideSnapshotPath = snapshotPath,
                        overrideImageBase64 = remote.imageBase64,
                        pendingSync = false
                    )
                )
                anyUpdated = true
            }
        }
        return anyUpdated
    }

    private suspend fun resolveSnapshotFromBase64OrRender(
        remote: DailyLedger,
        existingLocalPath: String,
        forceRefreshRemote: Boolean = false
    ): String {
        if (!forceRefreshRemote && existingLocalPath.isNotBlank() && File(existingLocalPath).exists()) {
            return existingLocalPath
        }
        val base64Bytes = LedgerImageExporter.decodeBase64Bytes(remote.imageBase64)
        if (base64Bytes != null) {
            return LedgerImageExporter.saveSnapshotBytes(context, remote.dateKey, base64Bytes)
        }
        return LedgerImageExporter.saveInternalSnapshot(context, remote)
    }

    suspend fun syncPendingLedgers(): Boolean {
        val pending = dao.getPendingSyncLedgers()
        if (pending.isEmpty()) return true
        var allSynced = true
        for (entity in pending) {
            val pushResult = firestoreDataSource.saveLedger(entity.toDomain())
            if (pushResult.isSuccess) {
                dao.updateSyncFlag(entity.dateKey, false)
            } else {
                allSynced = false
            }
        }
        return allSynced
    }

    suspend fun deleteLedger(dateKey: String) {
        dao.deleteLedger(dateKey)
        firestoreDataSource.deleteLedger(dateKey)
    }
}
