package com.example

import com.example.data.BillItem
import com.example.data.BillPaymentMethod
import com.example.data.MyStyleBill
import com.example.data.recalculateBillItems
import org.junit.Assert.assertEquals
import org.junit.Test

class BillCalculationTest {

    @Test
    fun cashSelectionUsesNetValueAndProportionalDiscount() {
        val bill = MyStyleBill.createDefaultBill()
        assertEquals(BillPaymentMethod.CASH, bill.paymentMethod)
        assertEquals(629.0, bill.basicValue, 0.001)
        assertEquals(49.0, bill.discount, 0.001)
        assertEquals(580.0, bill.netValue, 0.001)
        assertEquals(560.0, bill.cardValue, 0.001)
        assertEquals(580.0, bill.payableAmount, 0.001)
        assertEquals(33.42, bill.items[0].disc, 0.001)
        assertEquals(395.58, bill.items[0].amount, 0.001)
        assertEquals(15.58, bill.items[1].disc, 0.001)
        assertEquals(184.42, bill.items[1].amount, 0.001)
    }

    @Test
    fun gpaySelectionUsesCardValueAndRecalculatesDiscountAndItems() {
        val defaultItems = listOf(
            BillItem(id = "1", particulars = "HAWAI", size = "2", qty = 1, mrp = 429.0),
            BillItem(id = "2", particulars = "HAWAI", size = "2", qty = 1, mrp = 200.0)
        )
        val recalc = recalculateBillItems(defaultItems, targetPayableAmount = 560.0)
        assertEquals(629.0, recalc.basicValue, 0.001)
        assertEquals(69.0, recalc.discount, 0.001)
        assertEquals(560.0, recalc.payableAmount, 0.001)
        assertEquals(recalc.discount, recalc.items.sumOf { it.disc }, 0.001)
        assertEquals(recalc.payableAmount, recalc.items.sumOf { it.amount }, 0.001)
    }
}
