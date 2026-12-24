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

    private val reportsRef
        get() = firestore.collection(REPORTS_COLLECTION)

    private val salesmanLedgersRef
        get() = firestore.collection(SALESMAN_LEDGERS_COLLECTION)

    private val salesmenRef
        get() = firestore.collection(SALESMEN_COLLECTION)

    private val billsRef
        get() = firestore.collection(MY_STYLE_BILLS_COLLECTION)

    // Combined daily reports for History & Base64 PNG backup
    fun observeAllReports(): Flow<List<DailyReportEntity>> = callbackFlow {
        val registration = reportsRef
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore reports listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val reports = snapshot.documents.mapNotNull { doc ->
                        doc.data?.let { data -> mapToReport(doc.id, data) }
                    }
                    trySend(reports)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveDailyReport(report: DailyReportEntity): Result<Unit> = runCatching {
        val payload = mutableMapOf<String, Any>(
            "dateKey" to report.dateKey,
            "displayDate" to report.displayDate,
            "salesmanName" to report.salesmanSummary,
            "totalCash" to report.totalCash,
            "totalKharcha" to report.totalKharcha,
            "balance" to report.balance,
            "updatedAt" to report.updatedAt
        )
        if (report.imageBase64.isNotBlank()) {
            payload["imageBase64"] = report.imageBase64
        }
        reportsRef.document(report.dateKey).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteDailyReport(dateKey: String): Result<Unit> = runCatching {
        reportsRef.document(dateKey).delete().awaitTask()
        Unit
    }

    // Per-salesman, per-date ledger entries
    fun observeAllSalesmanLedgers(): Flow<List<DailyLedger>> = callbackFlow {
        val registration = salesmanLedgersRef
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore salesman ledgers listener error: ${error.message}")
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

    suspend fun getSalesmanLedger(entryKey: String): DailyLedger? {
        return try {
            val doc = salesmanLedgersRef.document(entryKey).get().awaitTask()
            val data = doc.data ?: return null
            mapToLedger(doc.id, data)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch salesman ledger $entryKey: ${e.message}")
            null
        }
    }

    suspend fun saveSalesmanLedger(ledger: DailyLedger): Result<Unit> = runCatching {
        val payload = ledgerToMap(ledger)
        salesmanLedgersRef.document(ledger.entryKey).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteSalesmanLedger(entryKey: String): Result<Unit> = runCatching {
        salesmanLedgersRef.document(entryKey).delete().awaitTask()
        Unit
    }

    // Salesmen list
    fun observeSalesmen(): Flow<List<SalesmanEntity>> = callbackFlow {
        val registration = salesmenRef
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore salesmen listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        val id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
                        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: doc.id
                        SalesmanEntity(
                            id = id,
                            name = name,
                            defaultJoinTime = (data["defaultJoinTime"] as? String)?.takeIf { it.isNotBlank() }
                                ?: "09:30 AM",
                            activeDateKey = (data["activeDateKey"] as? String)?.takeIf { it.isNotBlank() }
                                ?: DailyLedger.todayKey(),
                            dayType = DayType.fromKey(data["dayType"] as? String).key,
                            sortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0,
                            createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        )
                    }
                    trySend(items)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveSalesman(salesman: SalesmanEntity): Result<Unit> = runCatching {
        val payload = mapOf(
            "id" to salesman.id,
            "name" to salesman.name,
            "defaultJoinTime" to salesman.defaultJoinTime,
            "activeDateKey" to salesman.activeDateKey,
            "dayType" to salesman.dayType,
            "sortOrder" to salesman.sortOrder,
            "createdAt" to salesman.createdAt
        )
        salesmenRef.document(salesman.id).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteSalesman(id: String): Result<Unit> = runCatching {
        salesmenRef.document(id).delete().awaitTask()
        Unit
    }

    // Secret Bill Cash Memo persistence in collection `myStyleBills`
    fun observeMyStyleBills(): Flow<List<MyStyleBill>> = callbackFlow {
        val registration = billsRef
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore myStyleBills listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val bills = snapshot.documents.mapNotNull { doc ->
                        doc.data?.let { data -> mapToBill(doc.id, data) }
                    }
                    trySend(bills)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveMyStyleBill(bill: MyStyleBill): Result<Unit> = runCatching {
        val itemMaps = bill.items.map { item ->
            mapOf(
                "id" to item.id,
                "particulars" to item.particulars,
                "size" to item.size,
                "qty" to item.qty,
                "mrp" to item.mrp,
                "disc" to item.disc,
                "amount" to item.amount
            )
        }
        val payload = mutableMapOf<String, Any>(
            "id" to bill.id,
            "bNo" to bill.bNo,
            "gstin" to bill.gstin,
            "date" to bill.date,
            "time" to bill.time,
            "mobile" to bill.mobile,
            "items" to itemMaps,
            "totalQty" to bill.totalQty,
            "basicValue" to bill.basicValue,
            "discount" to bill.discount,
            "netValue" to bill.netValue,
            "cardValue" to bill.cardValue,
            "paymentMethod" to bill.paymentMethod.label,
            "createdAt" to bill.createdAt,
            "updatedAt" to bill.updatedAt
        )
        if (bill.imageBase64.isNotBlank()) {
            payload["imageBase64"] = bill.imageBase64
        }
        billsRef.document(bill.id).set(payload, SetOptions.merge()).awaitTask()
        Unit
    }

    suspend fun deleteMyStyleBill(id: String): Result<Unit> = runCatching {
        billsRef.document(id).delete().awaitTask()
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
        return mutableMapOf<String, Any>(
            "entryKey" to ledger.entryKey,
            "dateKey" to ledger.dateKey,
            "salesmanId" to ledger.salesmanId,
            "displayDate" to ledger.displayDate,
            "salesmanName" to ledger.salesmanName,
            "joinTime" to ledger.joinTime,
            "dayType" to ledger.dayType.key,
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
    }

    private fun mapToLedger(docId: String, data: Map<String, Any>): DailyLedger {
        val entryKey = (data["entryKey"] as? String)?.takeIf { it.isNotBlank() } ?: docId
        val dateKey = (data["dateKey"] as? String)?.takeIf { it.isNotBlank() }
            ?: entryKey.substringBefore("__", DailyLedger.todayKey())
        val salesmanId = (data["salesmanId"] as? String)?.takeIf { it.isNotBlank() }
            ?: entryKey.substringAfter("__", DailyLedger.DEFAULT_SALESMAN_ID)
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
            entryKey = entryKey,
            dateKey = dateKey,
            salesmanId = salesmanId,
            displayDate = (data["displayDate"] as? String)?.takeIf { it.isNotBlank() }
                ?: DailyLedger.formatDisplayDate(dateKey),
            salesmanName = (data["salesmanName"] as? String) ?: DailyLedger.DEFAULT_SALESMAN_NAME,
            joinTime = (data["joinTime"] as? String) ?: DailyLedger.DEFAULT_JOIN_TIME,
            dayType = DayType.fromKey(data["dayType"] as? String),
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

    private fun mapToReport(docId: String, data: Map<String, Any>): DailyReportEntity {
        val dateKey = (data["dateKey"] as? String)?.takeIf { it.isNotBlank() } ?: docId
        return DailyReportEntity(
            dateKey = dateKey,
            displayDate = (data["displayDate"] as? String)?.takeIf { it.isNotBlank() }
                ?: DailyLedger.formatDisplayDate(dateKey),
            salesmanSummary = (data["salesmanName"] as? String) ?: DailyLedger.DEFAULT_SALESMAN_NAME,
            totalCash = (data["totalCash"] as? Number)?.toInt() ?: 0,
            totalKharcha = (data["totalKharcha"] as? Number)?.toInt() ?: 0,
            balance = (data["balance"] as? Number)?.toInt() ?: 0,
            imageBase64 = (data["imageBase64"] as? String) ?: "",
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            pendingSync = false
        )
    }

    private fun mapToBill(docId: String, data: Map<String, Any>): MyStyleBill {
        val rawItems = data["items"] as? List<*> ?: emptyList<Any>()
        val items = rawItems.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            BillItem(
                id = map["id"] as? String ?: "",
                particulars = map["particulars"] as? String ?: "HAWAI",
                size = map["size"] as? String ?: "2",
                qty = (map["qty"] as? Number)?.toInt() ?: 1,
                mrp = (map["mrp"] as? Number)?.toDouble() ?: 0.0,
                disc = (map["disc"] as? Number)?.toDouble() ?: 0.0,
                amount = (map["amount"] as? Number)?.toDouble() ?: 0.0
            )
        }
        return MyStyleBill(
            id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: docId,
            bNo = (data["bNo"] as? String) ?: "/CM5396",
            gstin = (data["gstin"] as? String) ?: "",
            date = (data["date"] as? String) ?: MyStyleBill.todayBillDate(),
            time = (data["time"] as? String) ?: MyStyleBill.nowBillTime(),
            mobile = (data["mobile"] as? String) ?: "",
            items = items,
            basicValue = (data["basicValue"] as? Number)?.toDouble() ?: 0.0,
            discount = (data["discount"] as? Number)?.toDouble() ?: 0.0,
            netValue = (data["netValue"] as? Number)?.toDouble() ?: 0.0,
            cardValue = (data["cardValue"] as? Number)?.toDouble() ?: 0.0,
            paymentMethod = BillPaymentMethod.fromString(data["paymentMethod"] as? String),
            imageBase64 = (data["imageBase64"] as? String) ?: "",
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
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
        private const val REPORTS_COLLECTION = "hisaab_ledgers"
        private const val SALESMAN_LEDGERS_COLLECTION = "salesman_ledgers"
        private const val SALESMEN_COLLECTION = "salesmen"
        private const val MY_STYLE_BILLS_COLLECTION = "myStyleBills"
    }
}
