package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirestoreLedgerDataSource(context: Context) {

    private val firestore: FirebaseFirestore

    init {
        val appContext = context.applicationContext
        val firebaseApp = FirebaseApp.getApps(appContext)
            .firstOrNull { it.name == APP_NAME }
            ?: run {
                val options = FirebaseOptions.Builder()
                    .setApiKey(appContext.getString(R.string.firebase_api_key))
                    .setApplicationId(appContext.getString(R.string.firebase_app_id))
                    .setProjectId(appContext.getString(R.string.firebase_project_id))
                    .setStorageBucket(appContext.getString(R.string.firebase_storage_bucket))
                    .setGcmSenderId(appContext.getString(R.string.firebase_messaging_sender_id))
                    .setDatabaseUrl(appContext.getString(R.string.firebase_database_url))
                    .build()
                FirebaseApp.initializeApp(appContext, options, APP_NAME)
            }

        firestore = FirebaseFirestore.getInstance(firebaseApp).apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
    }

    private val collectionRef
        get() = firestore.collection(COLLECTION_NAME)

    fun observeAllLedgers(): Flow<List<DailyLedger>> = callbackFlow {
        val registration = collectionRef
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val ledgers = snapshot.documents.mapNotNull { doc ->
                        doc.data?.let { data -> mapToLedger(doc.id, data) }
                    }
                    trySend(ledgers)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun getLedgerByDate(dateKey: String): DailyLedger? {
        return try {
            val doc = collectionRef.document(dateKey).get().awaitTask()
            val data = doc.data ?: return null
            mapToLedger(doc.id, data)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch ledger $dateKey from Firestore: ${e.message}")
            null
        }
    }

    suspend fun saveLedger(ledger: DailyLedger): Result<Unit> = runCatching {
        val payload = ledgerToMap(ledger)
        collectionRef.document(ledger.dateKey).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun saveLedgerImageBase64(ledger: DailyLedger, base64: String): Result<Unit> = runCatching {
        val payload = ledgerToMap(ledger.copy(imageBase64 = base64)).toMutableMap()
        payload["imageBase64"] = base64
        collectionRef.document(ledger.dateKey).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteLedger(dateKey: String): Result<Unit> = runCatching {
        collectionRef.document(dateKey).delete().awaitTask()
        Unit
    }

    private fun ledgerToMap(ledger: DailyLedger): Map<String, Any> {
        val kharchaMaps = ledger.kharchaItems.map { item ->
            mapOf(
                "id" to item.id,
                "title" to item.title,
                "amount" to item.amount,
                "iconType" to item.iconType.key
            )
        }
        val base = mutableMapOf<String, Any>(
            "dateKey" to ledger.dateKey,
            "displayDate" to ledger.displayDate,
            "salesmanName" to ledger.salesmanName,
            "joinTime" to ledger.joinTime,
            "count500" to ledger.count500,
            "count200" to ledger.count200,
            "count100" to ledger.count100,
            "count50" to ledger.count50,
            "count20" to ledger.count20,
            "count10" to ledger.count10,
            "coinAmount" to ledger.coinAmount,
            "otherAmount" to ledger.otherAmount,
            "kharchaItems" to kharchaMaps,
            "totalCash" to ledger.totalCash,
            "totalKharcha" to ledger.totalKharcha,
            "balance" to ledger.balance,
            "updatedAt" to ledger.updatedAt
        )
        if (ledger.imageBase64.isNotBlank()) {
            base["imageBase64"] = ledger.imageBase64
        }
        return base
    }

    private fun mapToLedger(docId: String, data: Map<String, Any>): DailyLedger {
        val dateKey = (data["dateKey"] as? String)?.takeIf { it.isNotBlank() } ?: docId
        val rawItems = data["kharchaItems"] as? List<*> ?: emptyList<Any>()
        val items = rawItems.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            KharchaItem(
                id = map["id"] as? String ?: "",
                title = map["title"] as? String ?: "Expense",
                amount = (map["amount"] as? Number)?.toInt() ?: 0,
                iconType = KharchaIconType.fromKey(map["iconType"] as? String ?: "other")
            )
        }
        return DailyLedger(
            dateKey = dateKey,
            displayDate = (data["displayDate"] as? String)?.takeIf { it.isNotBlank() }
                ?: DailyLedger.formatDisplayDate(dateKey),
            salesmanName = (data["salesmanName"] as? String) ?: "Salesman Name",
            joinTime = (data["joinTime"] as? String) ?: "09:30 AM",
            count500 = (data["count500"] as? Number)?.toInt() ?: 0,
            count200 = (data["count200"] as? Number)?.toInt() ?: 0,
            count100 = (data["count100"] as? Number)?.toInt() ?: 0,
            count50 = (data["count50"] as? Number)?.toInt() ?: 0,
            count20 = (data["count20"] as? Number)?.toInt() ?: 0,
            count10 = (data["count10"] as? Number)?.toInt() ?: 0,
            coinAmount = (data["coinAmount"] as? Number)?.toInt() ?: 0,
            otherAmount = (data["otherAmount"] as? Number)?.toInt() ?: 0,
            kharchaItems = items,
            imageBase64 = (data["imageBase64"] as? String) ?: "",
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    private val salesmenRef
        get() = firestore.collection(SALESMEN_COLLECTION)

    fun observeSalesmen(): Flow<List<SalesmanEntity>> = callbackFlow {
        val registration = salesmenRef
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore salesmen listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        val name = (doc.getString("name") ?: doc.id).trim()
                        if (name.isEmpty()) return@mapNotNull null
                        SalesmanEntity(
                            name = name,
                            createdAt = (doc.getLong("createdAt")) ?: System.currentTimeMillis()
                        )
                    }
                    trySend(items)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveSalesman(salesman: SalesmanEntity): Result<Unit> = runCatching {
        val payload = mapOf(
            "name" to salesman.name,
            "createdAt" to salesman.createdAt
        )
        salesmenRef.document(salesman.name).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteSalesman(name: String): Result<Unit> = runCatching {
        salesmenRef.document(name).delete().awaitTask()
        Unit
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }

    companion object {
        private const val TAG = "FirestoreLedgerDS"
        private const val APP_NAME = "MyStyleHisaabApp"
        private const val COLLECTION_NAME = "hisaab_ledgers"
        private const val SALESMEN_COLLECTION = "salesmen"
    }
}
