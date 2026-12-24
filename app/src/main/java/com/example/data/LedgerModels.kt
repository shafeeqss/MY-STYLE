package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class KharchaIconType(val key: String, val label: String) {
    LOAD("load", "Load"),
    OFFER("offer", "Offer"),
    TEA("tea", "Tea"),
    ID("id", "I-D"),
    OTHER("other", "Expense");

    companion object {
        fun fromKey(key: String): KharchaIconType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OTHER
    }
}

data class KharchaItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Int,
    val iconType: KharchaIconType = KharchaIconType.OTHER
)

@Entity(tableName = "salesmen")
data class SalesmanEntity(
    @PrimaryKey val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_ledgers")
data class DailyLedgerEntity(
    @PrimaryKey val dateKey: String,
    val displayDate: String,
    val salesmanName: String,
    val joinTime: String,
    val count500: Int,
    val count200: Int,
    val count100: Int,
    val count50: Int,
    val count20: Int,
    val count10: Int,
    val coinAmount: Int,
    val otherAmount: Int,
    val kharchaItemsJson: String,
    val totalCash: Int,
    val totalKharcha: Int,
    val balance: Int,
    val snapshotPath: String = "",
    val imageBase64: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = false
)

data class DailyLedger(
    val dateKey: String,
    val displayDate: String,
    val salesmanName: String,
    val joinTime: String,
    val count500: Int,
    val count200: Int,
    val count100: Int,
    val count50: Int,
    val count20: Int,
    val count10: Int,
    val coinAmount: Int,
    val otherAmount: Int,
    val kharchaItems: List<KharchaItem>,
    val snapshotPath: String = "",
    val imageBase64: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val value500: Int get() = count500 * 500
    val value200: Int get() = count200 * 200
    val value100: Int get() = count100 * 100
    val value50: Int get() = count50 * 50
    val value20: Int get() = count20 * 20
    val value10: Int get() = count10 * 10

    val totalCash: Int
        get() = value500 + value200 + value100 + value50 + value20 + value10 + coinAmount + otherAmount

    val totalKharcha: Int
        get() = kharchaItems.sumOf { it.amount }

    val balance: Int
        get() = totalCash - totalKharcha

    fun toEntity(
        overrideSnapshotPath: String = snapshotPath,
        overrideImageBase64: String = imageBase64,
        pendingSync: Boolean = false
    ): DailyLedgerEntity = DailyLedgerEntity(
        dateKey = dateKey,
        displayDate = displayDate,
        salesmanName = salesmanName,
        joinTime = joinTime,
        count500 = count500,
        count200 = count200,
        count100 = count100,
        count50 = count50,
        count20 = count20,
        count10 = count10,
        coinAmount = coinAmount,
        otherAmount = otherAmount,
        kharchaItemsJson = encodeKharchaList(kharchaItems),
        totalCash = totalCash,
        totalKharcha = totalKharcha,
        balance = balance,
        snapshotPath = overrideSnapshotPath,
        imageBase64 = overrideImageBase64,
        updatedAt = updatedAt,
        pendingSync = pendingSync
    )

    companion object {
        fun todayKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun formatDisplayDate(dateKey: String): String {
            return try {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
                if (parsed != null) {
                    SimpleDateFormat("dd MMM yyyy", Locale.US).format(parsed)
                } else {
                    dateKey
                }
            } catch (_: Exception) {
                dateKey
            }
        }

        fun createInitialSampleLedger(
            dateKey: String = todayKey(),
            salesmanName: String = "Salesman Name",
            joinTime: String = "09:30 AM"
        ): DailyLedger = DailyLedger(
            dateKey = dateKey,
            displayDate = formatDisplayDate(dateKey),
            salesmanName = salesmanName,
            joinTime = joinTime,
            count500 = 1,
            count200 = 1,
            count100 = 1,
            count50 = 1,
            count20 = 1,
            count10 = 1,
            coinAmount = 10,
            otherAmount = 100,
            kharchaItems = listOf(
                KharchaItem(id = "load", title = "Load", amount = 50, iconType = KharchaIconType.LOAD),
                KharchaItem(id = "offer", title = "Offer", amount = 30, iconType = KharchaIconType.OFFER),
                KharchaItem(id = "tea", title = "Tea", amount = 20, iconType = KharchaIconType.TEA),
                KharchaItem(id = "id", title = "I-D", amount = 3400, iconType = KharchaIconType.ID)
            )
        )

        fun createEmptyLedger(
            dateKey: String,
            salesmanName: String = "Salesman Name",
            joinTime: String = "09:30 AM"
        ): DailyLedger = DailyLedger(
            dateKey = dateKey,
            displayDate = formatDisplayDate(dateKey),
            salesmanName = salesmanName,
            joinTime = joinTime,
            count500 = 0,
            count200 = 0,
            count100 = 0,
            count50 = 0,
            count20 = 0,
            count10 = 0,
            coinAmount = 0,
            otherAmount = 0,
            kharchaItems = emptyList()
        )
    }
}

fun DailyLedgerEntity.toDomain(): DailyLedger = DailyLedger(
    dateKey = dateKey,
    displayDate = displayDate,
    salesmanName = salesmanName,
    joinTime = joinTime,
    count500 = count500,
    count200 = count200,
    count100 = count100,
    count50 = count50,
    count20 = count20,
    count10 = count10,
    coinAmount = coinAmount,
    otherAmount = otherAmount,
    kharchaItems = decodeKharchaList(kharchaItemsJson),
    snapshotPath = snapshotPath,
    imageBase64 = imageBase64,
    updatedAt = updatedAt
)

fun encodeKharchaList(items: List<KharchaItem>): String {
    val array = JSONArray()
    items.forEach { item ->
        val obj = JSONObject()
        obj.put("id", item.id)
        obj.put("title", item.title)
        obj.put("amount", item.amount)
        obj.put("iconType", item.iconType.key)
        array.put(obj)
    }
    return array.toString()
}

fun decodeKharchaList(json: String): List<KharchaItem> {
    return try {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    KharchaItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "Expense"),
                        amount = obj.optInt("amount", 0),
                        iconType = KharchaIconType.fromKey(obj.optString("iconType", "other"))
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
