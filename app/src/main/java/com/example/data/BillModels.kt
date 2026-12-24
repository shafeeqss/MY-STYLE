package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class BillItem(
    val id: String = UUID.randomUUID().toString(),
    val particulars: String = "HAWAI",
    val size: String = "2",
    val qty: Int = 1,
    val mrp: Double = 0.0,
    val disc: Double = 0.0,
    val amount: Double = 0.0
) {
    val lineBasic: Double
        get() = round2(mrp * qty.coerceAtLeast(0))
}

enum class BillPaymentMethod(val label: String) {
    CASH("Cash"),
    GPAY("GPay");

    companion object {
        fun fromString(value: String?): BillPaymentMethod =
            if (value.equals("GPay", ignoreCase = true)) GPAY else CASH
    }
}

data class MyStyleBill(
    val id: String = UUID.randomUUID().toString(),
    val bNo: String = "/CM5396",
    val gstin: String = "",
    val date: String = todayBillDate(),
    val time: String = nowBillTime(),
    val mobile: String = "",
    val items: List<BillItem> = defaultItems(),
    val basicValue: Double = 629.0,
    val discount: Double = 49.0,
    val netValue: Double = 580.0,
    val cardValue: Double = 560.0,
    val paymentMethod: BillPaymentMethod = BillPaymentMethod.CASH,
    val imageBase64: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalQty: Int
        get() = items.sumOf { it.qty.coerceAtLeast(0) }

    val payableAmount: Double
        get() = if (paymentMethod == BillPaymentMethod.GPAY) cardValue else netValue

    companion object {
        fun todayBillDate(): String =
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

        fun nowBillTime(): String =
            SimpleDateFormat("HH:mm", Locale.US).format(Date())

        fun defaultItems(): List<BillItem> = recalculateBillItems(
            items = listOf(
                BillItem(id = "bill_item_1", particulars = "HAWAI", size = "2", qty = 1, mrp = 429.0),
                BillItem(id = "bill_item_2", particulars = "HAWAI", size = "2", qty = 1, mrp = 200.0)
            ),
            targetDiscount = 49.0
        ).items

        fun createDefaultBill(): MyStyleBill {
            val (recalcItems, basic, disc, net) = recalculateBillItems(
                items = defaultItems(),
                targetDiscount = 49.0
            )
            return MyStyleBill(
                id = UUID.randomUUID().toString(),
                bNo = "/CM5396",
                gstin = "",
                date = todayBillDate(),
                time = nowBillTime(),
                mobile = "",
                items = recalcItems,
                basicValue = basic,
                discount = disc,
                netValue = net,
                cardValue = 560.0,
                paymentMethod = BillPaymentMethod.CASH
            )
        }
    }
}

data class BillRecalculationResult(
    val items: List<BillItem>,
    val basicValue: Double,
    val discount: Double,
    val payableAmount: Double
)

fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f", round2(value))

fun recalculateBillItems(
    items: List<BillItem>,
    targetDiscount: Double? = null,
    targetPayableAmount: Double? = null
): BillRecalculationResult {
    if (items.isEmpty()) {
        val disc = round2((targetDiscount ?: 0.0).coerceAtLeast(0.0))
        val payable = round2((targetPayableAmount ?: 0.0).coerceAtLeast(0.0))
        return BillRecalculationResult(emptyList(), 0.0, disc, payable)
    }

    val basic = round2(items.sumOf { it.lineBasic })
    val rawDiscount = when {
        targetPayableAmount != null -> round2(basic - targetPayableAmount.coerceAtLeast(0.0))
        targetDiscount != null -> round2(targetDiscount.coerceAtLeast(0.0))
        else -> round2(items.sumOf { it.disc })
    }
    val safeDiscount = if (basic > 0.0) rawDiscount.coerceIn(0.0, basic) else 0.0
    val safePayable = round2((basic - safeDiscount).coerceAtLeast(0.0))

    if (basic <= 0.0) {
        val zeroed = items.map { it.copy(disc = 0.0, amount = 0.0) }
        return BillRecalculationResult(zeroed, 0.0, 0.0, 0.0)
    }

    var allocatedDisc = 0.0
    val lastNonZeroIndex = items.indexOfLast { it.lineBasic > 0.0 }.let {
        if (it >= 0) it else items.lastIndex
    }

    val updated = items.mapIndexed { idx, item ->
        val lineBasic = item.lineBasic
        val itemDisc = if (idx == lastNonZeroIndex) {
            round2(safeDiscount - allocatedDisc)
        } else {
            val proportional = round2(safeDiscount * (lineBasic / basic))
            allocatedDisc = round2(allocatedDisc + proportional)
            proportional
        }
        val itemAmount = round2(lineBasic - itemDisc)
        item.copy(disc = itemDisc, amount = itemAmount)
    }

    return BillRecalculationResult(
        items = updated,
        basicValue = basic,
        discount = safeDiscount,
        payableAmount = safePayable
    )
}

@Entity(tableName = "my_style_bills")
data class MyStyleBillEntity(
    @PrimaryKey val id: String,
    val bNo: String,
    val gstin: String,
    val date: String,
    val time: String,
    val mobile: String,
    val itemsJson: String,
    val basicValue: Double,
    val discount: Double,
    val netValue: Double,
    val cardValue: Double,
    val paymentMethod: String = BillPaymentMethod.CASH.label,
    val imageBase64: String = "",
    val snapshotPath: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
) {
    fun toDomain(): MyStyleBill = MyStyleBill(
        id = id,
        bNo = bNo,
        gstin = gstin,
        date = date,
        time = time,
        mobile = mobile,
        items = decodeItemsJson(itemsJson),
        basicValue = basicValue,
        discount = discount,
        netValue = netValue,
        cardValue = cardValue,
        paymentMethod = BillPaymentMethod.fromString(paymentMethod),
        imageBase64 = imageBase64,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(
            bill: MyStyleBill,
            snapshotPath: String = "",
            pendingSync: Boolean = true
        ): MyStyleBillEntity = MyStyleBillEntity(
            id = bill.id,
            bNo = bill.bNo,
            gstin = bill.gstin,
            date = bill.date,
            time = bill.time,
            mobile = bill.mobile,
            itemsJson = encodeItemsJson(bill.items),
            basicValue = bill.basicValue,
            discount = bill.discount,
            netValue = bill.netValue,
            cardValue = bill.cardValue,
            paymentMethod = bill.paymentMethod.label,
            imageBase64 = bill.imageBase64,
            snapshotPath = snapshotPath,
            createdAt = bill.createdAt,
            updatedAt = bill.updatedAt,
            pendingSync = pendingSync
        )

        fun encodeItemsJson(items: List<BillItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("particulars", item.particulars)
                        put("size", item.size)
                        put("qty", item.qty)
                        put("mrp", item.mrp)
                        put("disc", item.disc)
                        put("amount", item.amount)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeItemsJson(json: String): List<BillItem> {
            if (json.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    BillItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        particulars = obj.optString("particulars", "HAWAI"),
                        size = obj.optString("size", "2"),
                        qty = obj.optInt("qty", 1),
                        mrp = obj.optDouble("mrp", 0.0),
                        disc = obj.optDouble("disc", 0.0),
                        amount = obj.optDouble("amount", 0.0)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
