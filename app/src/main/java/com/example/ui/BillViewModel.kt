package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillItem
import com.example.data.BillPaymentMethod
import com.example.data.BillRepository
import com.example.data.FirestoreLedgerDataSource
import com.example.data.LedgerDatabase
import com.example.data.MyStyleBill
import com.example.data.MyStyleBillEntity
import com.example.data.recalculateBillItems
import com.example.data.round2
import com.example.export.BillImageExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class BillUiState(
    val currentBill: MyStyleBill = MyStyleBill.createDefaultBill(),
    val isGenerating: Boolean = false,
    val toastMessage: String? = null
)

class BillViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LedgerDatabase.getInstance(application)
    private val repository = BillRepository(
        context = application,
        billDao = database.myStyleBillDao(),
        firestoreDataSource = FirestoreLedgerDataSource(application)
    )

    private val _uiState = MutableStateFlow(BillUiState())
    val uiState: StateFlow<BillUiState> = _uiState.asStateFlow()

    val savedBills: StateFlow<List<MyStyleBillEntity>> = repository.observeAllBills()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.observeRemoteBills()
                .catch { /* Keep offline cache active */ }
                .collect { remoteBills ->
                    repository.mergeRemoteBills(remoteBills)
                }
        }
        viewModelScope.launch {
            repository.syncPendingBills()
        }
    }

    fun updateBNo(bNo: String) {
        _uiState.update { state ->
            state.copy(currentBill = state.currentBill.copy(bNo = bNo.trim()))
        }
    }

    fun updateGstin(gstin: String) {
        _uiState.update { state ->
            state.copy(currentBill = state.currentBill.copy(gstin = gstin.trim()))
        }
    }

    fun updateDate(date: String) {
        _uiState.update { state ->
            state.copy(currentBill = state.currentBill.copy(date = date.trim()))
        }
    }

    fun updateTime(time: String) {
        _uiState.update { state ->
            state.copy(currentBill = state.currentBill.copy(time = time.trim()))
        }
    }

    fun updateMobile(mobile: String) {
        _uiState.update { state ->
            state.copy(currentBill = state.currentBill.copy(mobile = mobile.trim()))
        }
    }

    fun selectPaymentMethod(method: BillPaymentMethod) {
        _uiState.update { state ->
            val bill = state.currentBill
            val targetAmount = if (method == BillPaymentMethod.GPAY) bill.cardValue else bill.netValue
            val recalc = recalculateBillItems(
                items = bill.items,
                targetPayableAmount = targetAmount
            )
            state.copy(
                currentBill = bill.copy(
                    paymentMethod = method,
                    items = recalc.items,
                    basicValue = recalc.basicValue,
                    discount = recalc.discount,
                    netValue = if (method == BillPaymentMethod.CASH) recalc.payableAmount else bill.netValue,
                    cardValue = if (method == BillPaymentMethod.GPAY) recalc.payableAmount else bill.cardValue
                )
            )
        }
    }

    fun updateCardValue(newCardValue: Double) {
        _uiState.update { state ->
            val bill = state.currentBill
            val recalc = recalculateBillItems(
                items = bill.items,
                targetPayableAmount = newCardValue.coerceAtLeast(0.0)
            )
            state.copy(
                currentBill = bill.copy(
                    paymentMethod = BillPaymentMethod.GPAY,
                    items = recalc.items,
                    basicValue = recalc.basicValue,
                    discount = recalc.discount,
                    cardValue = recalc.payableAmount
                )
            )
        }
    }

    fun updateDiscount(newDiscount: Double) {
        _uiState.update { state ->
            val bill = state.currentBill
            val recalc = recalculateBillItems(
                items = bill.items,
                targetDiscount = newDiscount.coerceAtLeast(0.0)
            )
            state.copy(
                currentBill = bill.copy(
                    items = recalc.items,
                    basicValue = recalc.basicValue,
                    discount = recalc.discount,
                    netValue = if (bill.paymentMethod == BillPaymentMethod.CASH) recalc.payableAmount else bill.netValue,
                    cardValue = if (bill.paymentMethod == BillPaymentMethod.GPAY) recalc.payableAmount else bill.cardValue
                )
            )
        }
    }

    fun updateNetValue(newNetValue: Double) {
        _uiState.update { state ->
            val bill = state.currentBill
            val recalc = recalculateBillItems(
                items = bill.items,
                targetPayableAmount = newNetValue.coerceAtLeast(0.0)
            )
            state.copy(
                currentBill = bill.copy(
                    paymentMethod = BillPaymentMethod.CASH,
                    items = recalc.items,
                    basicValue = recalc.basicValue,
                    discount = recalc.discount,
                    netValue = recalc.payableAmount
                )
            )
        }
    }

    fun updateItemParticulars(itemId: String, newParticulars: String) {
        _uiState.update { state ->
            val updated = state.currentBill.items.map {
                if (it.id == itemId) it.copy(particulars = newParticulars.trim().ifEmpty { "ITEM" }) else it
            }
            state.copy(currentBill = state.currentBill.copy(items = updated))
        }
    }

    fun updateItemSize(itemId: String, newSize: String) {
        _uiState.update { state ->
            val updated = state.currentBill.items.map {
                if (it.id == itemId) it.copy(size = newSize.trim()) else it
            }
            state.copy(currentBill = state.currentBill.copy(items = updated))
        }
    }

    fun updateItemQty(itemId: String, newQty: Int) {
        _uiState.update { state ->
            val bill = state.currentBill
            val updatedList = bill.items.map {
                if (it.id == itemId) it.copy(qty = newQty.coerceAtLeast(1)) else it
            }
            state.copy(currentBill = applyItemsChange(bill, updatedList))
        }
    }

    fun updateItemMrp(itemId: String, newMrp: Double) {
        _uiState.update { state ->
            val bill = state.currentBill
            val updatedList = bill.items.map {
                if (it.id == itemId) it.copy(mrp = round2(newMrp.coerceAtLeast(0.0))) else it
            }
            state.copy(currentBill = applyItemsChange(bill, updatedList))
        }
    }

    fun addItem(particulars: String, size: String, qty: Int, mrp: Double) {
        _uiState.update { state ->
            val bill = state.currentBill
            val newItem = BillItem(
                id = UUID.randomUUID().toString(),
                particulars = particulars.trim().ifEmpty { "HAWAI" },
                size = size.trim().ifEmpty { "2" },
                qty = qty.coerceAtLeast(1),
                mrp = round2(mrp.coerceAtLeast(0.0))
            )
            state.copy(currentBill = applyItemsChange(bill, bill.items + newItem))
        }
    }

    fun deleteItem(itemId: String) {
        _uiState.update { state ->
            val bill = state.currentBill
            val updatedList = bill.items.filterNot { it.id == itemId }
            state.copy(currentBill = applyItemsChange(bill, updatedList))
        }
    }

    private fun applyItemsChange(bill: MyStyleBill, updatedList: List<BillItem>): MyStyleBill {
        val recalc = recalculateBillItems(
            items = updatedList,
            targetDiscount = bill.discount
        )
        return bill.copy(
            items = recalc.items,
            basicValue = recalc.basicValue,
            discount = recalc.discount,
            netValue = if (bill.paymentMethod == BillPaymentMethod.CASH) {
                recalc.payableAmount
            } else {
                bill.netValue.coerceAtMost(recalc.basicValue)
            },
            cardValue = if (bill.paymentMethod == BillPaymentMethod.GPAY) {
                recalc.payableAmount
            } else {
                bill.cardValue.coerceAtMost(recalc.basicValue)
            }
        )
    }

    fun generateAndDownloadBill() {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            val context = getApplication<Application>()
            val billToSave = _uiState.value.currentBill.copy(
                id = UUID.randomUUID().toString(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val galleryResult = BillImageExporter.saveToGallery(context, billToSave)
            val base64 = BillImageExporter.renderFirestoreSafeBase64(context, billToSave)
            val savedBill = billToSave.copy(imageBase64 = base64)
            repository.saveGeneratedBill(savedBill)

            _uiState.update {
                it.copy(
                    isGenerating = false,
                    toastMessage = if (galleryResult.isSuccess) {
                        "Bill downloaded & saved to myStyleBills"
                    } else {
                        "Bill saved to myStyleBills"
                    }
                )
            }
        }
    }

    fun downloadHistoryBill(entity: MyStyleBillEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val res = BillImageExporter.saveToGallery(context, entity.toDomain())
            _uiState.update {
                it.copy(
                    toastMessage = if (res.isSuccess) {
                        "Bill downloaded to Pictures/MyStyleBills"
                    } else {
                        "Could not download bill image"
                    }
                )
            }
        }
    }

    fun shareHistoryBill(entity: MyStyleBillEntity) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            runCatching {
                val uri = BillImageExporter.createShareUri(context, entity.toDomain())
                BillImageExporter.launchShareImageIntent(context, uri)
            }.onFailure {
                _uiState.update { it.copy(toastMessage = "Could not share bill image") }
            }
        }
    }

    fun deleteHistoryBill(billId: String) {
        viewModelScope.launch {
            repository.deleteBill(billId)
            _uiState.update { it.copy(toastMessage = "Bill deleted") }
        }
    }

    fun loadBillBitmap(
        entity: MyStyleBillEntity,
        sampleSize: Int = 1,
        onLoaded: (Bitmap) -> Unit
    ) {
        viewModelScope.launch {
            val bmp = repository.loadBillBitmap(entity, sampleSize)
            onLoaded(bmp)
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
