package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.export.BillImageExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class BillRepository(
    private val context: Context,
    private val billDao: MyStyleBillDao,
    private val firestoreDataSource: FirestoreLedgerDataSource
) {

    fun observeAllBills(): Flow<List<MyStyleBillEntity>> = billDao.observeAllBills()

    fun observeRemoteBills(): Flow<List<MyStyleBill>> = firestoreDataSource.observeMyStyleBills()

    suspend fun mergeRemoteBills(remoteBills: List<MyStyleBill>) = withContext(Dispatchers.IO) {
        for (remote in remoteBills) {
            val local = billDao.getBillById(remote.id)
            var snapshotPath = local?.snapshotPath ?: ""
            if (remote.imageBase64.isNotBlank() && (local == null || remote.updatedAt >= local.updatedAt || snapshotPath.isBlank())) {
                val bytes = BillImageExporter.decodeBase64Bytes(remote.imageBase64)
                if (bytes != null) {
                    snapshotPath = BillImageExporter.saveSnapshotBytes(context, remote.id, bytes)
                }
            }
            if (local == null || remote.updatedAt >= local.updatedAt) {
                val resolvedBase64 = remote.imageBase64.ifBlank { local?.imageBase64 ?: "" }
                billDao.upsertBill(
                    MyStyleBillEntity.fromDomain(
                        bill = remote.copy(imageBase64 = resolvedBase64),
                        snapshotPath = snapshotPath,
                        pendingSync = false
                    )
                )
            }
        }
    }

    suspend fun saveGeneratedBill(bill: MyStyleBill): Result<MyStyleBillEntity> = withContext(Dispatchers.IO) {
        val base64 = bill.imageBase64.ifBlank {
            BillImageExporter.renderFirestoreSafeBase64(context, bill)
        }
        val stamped = bill.copy(
            imageBase64 = base64,
            updatedAt = System.currentTimeMillis()
        )
        val snapshotPath = BillImageExporter.saveInternalSnapshot(context, stamped)
        val entity = MyStyleBillEntity.fromDomain(
            bill = stamped,
            snapshotPath = snapshotPath,
            pendingSync = true
        )
        billDao.upsertBill(entity)

        val remoteResult = firestoreDataSource.saveMyStyleBill(stamped)
        if (remoteResult.isSuccess) {
            val synced = entity.copy(pendingSync = false)
            billDao.upsertBill(synced)
            Result.success(synced)
        } else {
            Result.success(entity)
        }
    }

    suspend fun syncPendingBills(): Boolean = withContext(Dispatchers.IO) {
        val pending = billDao.getPendingSyncBills()
        var allSynced = true
        for (entity in pending) {
            val result = firestoreDataSource.saveMyStyleBill(entity.toDomain())
            if (result.isSuccess) {
                billDao.upsertBill(entity.copy(pendingSync = false))
            } else {
                allSynced = false
            }
        }
        allSynced
    }

    suspend fun deleteBill(billId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = billDao.getBillById(billId)
        if (existing != null && existing.snapshotPath.isNotBlank()) {
            runCatching { File(existing.snapshotPath).delete() }
        }
        billDao.deleteBill(billId)
        firestoreDataSource.deleteMyStyleBill(billId)
    }

    suspend fun loadBillBitmap(
        entity: MyStyleBillEntity,
        sampleSize: Int = 1
    ): Bitmap = withContext(Dispatchers.IO) {
        if (entity.snapshotPath.isNotBlank() && File(entity.snapshotPath).exists()) {
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(entity.snapshotPath, opts)
            if (decoded != null) return@withContext decoded
        }
        if (entity.imageBase64.isNotBlank()) {
            val bytes = BillImageExporter.decodeBase64Bytes(entity.imageBase64)
            if (bytes != null) {
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (decoded != null) return@withContext decoded
            }
        }
        val rendered = BillImageExporter.renderBillBitmap(context, entity.toDomain())
        if (sampleSize > 1) {
            val scaled = Bitmap.createScaledBitmap(
                rendered,
                (rendered.width / sampleSize).coerceAtLeast(120),
                (rendered.height / sampleSize).coerceAtLeast(160),
                true
            )
            rendered.recycle()
            scaled
        } else {
            rendered
        }
    }
}
