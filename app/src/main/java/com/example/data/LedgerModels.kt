package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class DayType(val key: String, val label: String) {
    FULL("FULL", "Full Day"),
    HALF("HALF", "Half Day");

    companion object {
        fun fromKey(key: String?): DayType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FULL
    }
}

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
    @PrimaryKey val id: String,
    val name: String,
    val defaultJoinTime: String = "09:30 AM",
    val activeDateKey: String = DailyLedger.todayKey(),
    val dayType: String = DayType.FULL.key,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val resolvedDayType: DayType
        get() = DayType.fromKey(dayType)
}

@Entity(tableName = "daily_ledgers")
data class DailyLedgerEntity(
    @PrimaryKey val entryKey: String,
    val dateKey: String,
    val salesmanId: String,
    val displayDate: String,
    val salesmanName: String,
    val joinTime: String,
    val dayType: String = DayType.FULL.key,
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

@Entity(tableName = "daily_reports")
data class DailyReportEntity(
    @PrimaryKey val dateKey: String,
    val displayDate: String,
    val salesmanSummary: String,
    val totalCash: Int,
    val totalKharcha: Int,
    val balance: Int,
    val snapshotPath: String = "",
    val imageBase64: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = false
)

data class DailyLedger(
    val entryKey: String,
    val dateKey: String,
    val salesmanId: String,
    val displayDate: String,
    val salesmanName: String,
    val joinTime: String,
    val dayType: DayType = DayType.FULL,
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
        entryKey = entryKey,
        dateKey = dateKey,
        salesmanId = salesmanId,
        displayDate = displayDate,
        salesmanName = salesmanName,
        joinTime = joinTime,
        dayType = dayType.key,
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
        const val DEFAULT_SALESMAN_ID = "salesman_haleed"
        const val DEFAULT_SALESMAN_NAME = "HALEED"
        const val DEFAULT_JOIN_TIME = "11:28 AM"

        fun makeEntryKey(dateKey: String, salesmanId: String): String = "${dateKey}__${salesmanId}"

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

        fun createDefaultSalesman(dateKey: String = todayKey()): SalesmanEntity = SalesmanEntity(
            id = DEFAULT_SALESMAN_ID,
            name = DEFAULT_SALESMAN_NAME,
            defaultJoinTime = DEFAULT_JOIN_TIME,
            activeDateKey = dateKey,
            dayType = DayType.FULL.key,
            sortOrder = 0,
            createdAt = 1L
        )

        fun createEmptyLedger(
            dateKey: String,
            salesmanId: String = DEFAULT_SALESMAN_ID,
            salesmanName: String = DEFAULT_SALESMAN_NAME,
            joinTime: String = DEFAULT_JOIN_TIME,
            dayType: DayType = DayType.FULL
        ): DailyLedger = DailyLedger(
            entryKey = makeEntryKey(dateKey, salesmanId),
            dateKey = dateKey,
            salesmanId = salesmanId,
            displayDate = formatDisplayDate(dateKey),
            salesmanName = salesmanName,
            joinTime = joinTime,
            dayType = dayType,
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
    entryKey = entryKey,
    dateKey = dateKey,
    salesmanId = salesmanId,
    displayDate = displayDate,
    salesmanName = salesmanName,
    joinTime = joinTime,
    dayType = DayType.fromKey(dayType),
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
