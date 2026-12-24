package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyLedger
import com.example.data.FirestoreLedgerDataSource
import com.example.data.KharchaIconType
import com.example.data.KharchaItem
import com.example.data.LedgerDatabase
import com.example.data.LedgerRepository
import com.example.data.SalesmanEntity
import com.example.export.LedgerImageExporter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class CashRowType(val label: String, val unitValue: Int, val isCountBased: Boolean) {
    NOTE_500("500", 500, true),
    NOTE_200("200", 200, true),
    NOTE_100("100", 100, true),
    NOTE_50("50", 50, true),
    NOTE_20("20", 20, true),
    NOTE_10("10", 10, true),
    COIN("Coin", 1, false),
    OTHER("Other", 1, false)
}

data class LedgerUiState(
    val currentLedger: DailyLedger = DailyLedger.createInitialSampleLedger(),
    val isSummaryVisible: Boolean = true,
    val isLoaded: Boolean = false,
    val isExporting: Boolean = false,
    val isFirebaseSynced: Boolean = true,
    val lastSavedTimestamp: Long = System.currentTimeMillis(),
    val toastMessage: String? = null
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LedgerDatabase.getInstance(application)

    private val repository = LedgerRepository(
        context = application,
        dao = database.ledgerDao(),
        salesmanDao = database.salesmanDao(),
        firestoreDataSource = FirestoreLedgerDataSource(application)
    )

    private val _uiState = MutableStateFlow(LedgerUiState())
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()

    val historyLedgers: StateFlow<List<DailyLedger>> = repository.observeAllLedgers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val salesmen: StateFlow<List<SalesmanEntity>> = repository.observeAllSalesmen()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var saveJob: Job? = null

    init {
        loadLedgerForDate(DailyLedger.todayKey())
        observeRemoteChanges()
        observeRemoteSalesmen()
        syncPendingNow()
    }

    private fun observeRemoteSalesmen() {
        viewModelScope.launch {
            repository.observeRemoteSalesmen()
                .catch { /* Keep local salesmen working offline */ }
                .collect { remoteList ->
                    repository.mergeRemoteSalesmen(remoteList)
                }
        }
    }

    private fun observeRemoteChanges() {
        viewModelScope.launch {
            repository.observeRemoteLedgers()
                .catch { /* Keep local cache working seamlessly */ }
                .collect { remoteList ->
                    repository.mergeRemoteLedgers(remoteList)
                    val activeKey = _uiState.value.currentLedger.dateKey
                    val matching = remoteList.firstOrNull { it.dateKey == activeKey }
                    if (matching != null && matching.updatedAt > _uiState.value.currentLedger.updatedAt) {
                        val snapshotPath = ensureSnapshotExists(matching)
                        _uiState.update {
                            it.copy(
                                currentLedger = matching.copy(snapshotPath = snapshotPath),
                                isFirebaseSynced = true,
                                lastSavedTimestamp = matching.updatedAt
                            )
                        }
                    }
                }
        }
    }

    fun syncPendingNow() {
        viewModelScope.launch {
            val allSynced = repository.syncPendingLedgers()
            _uiState.update { it.copy(isFirebaseSynced = allSynced) }
        }
    }

    fun loadLedgerForDate(dateKey: String) {
        viewModelScope.launch {
            val (ledger, synced) = repository.getOrCreateLedger(dateKey)
            val snapshotPath = ensureSnapshotExists(ledger)
            val ready = if (snapshotPath != ledger.snapshotPath) {
                ledger.copy(snapshotPath = snapshotPath).also {
                    repository.saveLedger(it, snapshotPath)
                }
            } else {
                ledger
            }
            _uiState.update {
                it.copy(
                    currentLedger = ready,
                    isLoaded = true,
                    isFirebaseSynced = synced,
                    lastSavedTimestamp = ready.updatedAt
                )
            }
        }
    }

    fun toggleSummaryVisibility() {
        _uiState.update { it.copy(isSummaryVisible = !it.isSummaryVisible) }
    }

    fun addSalesman(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addSalesman(clean)
            val current = _uiState.value.currentLedger
            persistImmediately(current.copy(salesmanName = clean))
            showMessage("Added salesman: $clean")
        }
    }

    fun selectSalesman(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val current = _uiState.value.currentLedger
        if (current.salesmanName != clean) {
            persistImmediately(current.copy(salesmanName = clean))
        }
    }

    fun deleteSalesman(name: String) {
        viewModelScope.launch {
            repository.deleteSalesman(name)
            showMessage("Removed salesman: $name")
        }
    }

    fun selectCustomDate(newDateKey: String) {
        val current = _uiState.value.currentLedger
        if (newDateKey == current.dateKey) return
        viewModelScope.launch {
            val existing = repository.findExistingLedger(newDateKey)
            val target = if (existing != null) {
                existing
            } else {
                current.copy(
                    dateKey = newDateKey,
                    displayDate = DailyLedger.formatDisplayDate(newDateKey),
                    snapshotPath = "",
                    imageBase64 = ""
                )
            }
            persistImmediately(target)
        }
    }

    fun updateSalesmanDetails(
        salesmanName: String,
        joinTime: String,
        newDateKey: String
    ) {
        val current = _uiState.value.currentLedger
        val cleanName = salesmanName.trim().ifEmpty { "Salesman Name" }
        val cleanTime = joinTime.trim().ifEmpty { "09:30 AM" }

        if (newDateKey != current.dateKey) {
            viewModelScope.launch {
                val existing = repository.findExistingLedger(newDateKey)
                val base = existing ?: current.copy(
                    dateKey = newDateKey,
                    snapshotPath = "",
                    imageBase64 = ""
                )
                val target = base.copy(
                    salesmanName = cleanName,
                    joinTime = cleanTime,
                    displayDate = DailyLedger.formatDisplayDate(newDateKey)
                )
                persistImmediately(target)
            }
        } else {
            val updated = current.copy(
                salesmanName = cleanName,
                joinTime = cleanTime
            )
            persistImmediately(updated)
        }
    }

    fun updateCashRow(rowType: CashRowType, value: Int) {
        val safeValue = value.coerceAtLeast(0)
        val current = _uiState.value.currentLedger
        val updated = when (rowType) {
            CashRowType.NOTE_500 -> current.copy(count500 = safeValue)
            CashRowType.NOTE_200 -> current.copy(count200 = safeValue)
            CashRowType.NOTE_100 -> current.copy(count100 = safeValue)
            CashRowType.NOTE_50 -> current.copy(count50 = safeValue)
            CashRowType.NOTE_20 -> current.copy(count20 = safeValue)
            CashRowType.NOTE_10 -> current.copy(count10 = safeValue)
            CashRowType.COIN -> current.copy(coinAmount = safeValue)
            CashRowType.OTHER -> current.copy(otherAmount = safeValue)
        }
        persistImmediately(updated)
    }

    fun upsertKharchaItem(
        existingId: String?,
        title: String,
        amount: Int,
        iconType: KharchaIconType
    ) {
        val cleanTitle = title.trim().ifEmpty { iconType.label }
        val safeAmount = amount.coerceAtLeast(0)
        val current = _uiState.value.currentLedger
        val updatedList = if (existingId == null) {
            current.kharchaItems + KharchaItem(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                amount = safeAmount,
                iconType = iconType
            )
        } else {
            current.kharchaItems.map { item ->
                if (item.id == existingId) {
                    item.copy(title = cleanTitle, amount = safeAmount, iconType = iconType)
                } else {
                    item
                }
            }
        }
        persistImmediately(current.copy(kharchaItems = updatedList))
    }

    fun deleteKharchaItem(id: String) {
        val current = _uiState.value.currentLedger
        val updatedList = current.kharchaItems.filterNot { it.id == id }
        persistImmediately(current.copy(kharchaItems = updatedList))
    }

    fun resetCurrentDayCounts() {
        val current = _uiState.value.currentLedger
        val cleared = DailyLedger.createEmptyLedger(
            dateKey = current.dateKey,
            salesmanName = current.salesmanName,
            joinTime = current.joinTime
        )
        persistImmediately(cleared)
        showMessage("Ledger reset for ${cleared.displayDate}")
    }

    fun shareCurrentLedger(ledger: DailyLedger = _uiState.value.currentLedger) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            runCatching {
                val uri = LedgerImageExporter.createShareUri(context, ledger)
                LedgerImageExporter.launchShareIntent(context, uri)
            }.onFailure {
                showMessage("Could not share image. Please try again.")
            }

            // Encode PNG as Base64 and save date-wise in Firestore hisaab_ledgers
            launch {
                val base64 = LedgerImageExporter.renderFirestoreSafeBase64(context, ledger)
                val uploadResult = repository.saveLedgerImageBase64(ledger, base64)
                uploadResult.onSuccess {
                    updateActiveImageBase64(ledger.dateKey, base64)
                }
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun downloadCurrentLedger(ledger: DailyLedger = _uiState.value.currentLedger) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            val galleryResult = LedgerImageExporter.saveToGallery(context, ledger)
            val base64 = LedgerImageExporter.renderFirestoreSafeBase64(context, ledger)
            val cloudResult = repository.saveLedgerImageBase64(ledger, base64)

            cloudResult.onSuccess {
                updateActiveImageBase64(ledger.dateKey, base64)
            }

            if (galleryResult.isSuccess && cloudResult.isSuccess) {
                showMessage("Saved PNG to Gallery & Firestore")
            } else if (galleryResult.isSuccess) {
                showMessage("Saved PNG to Gallery (Firestore sync queued)")
            } else if (cloudResult.isSuccess) {
                showMessage("Saved Base64 Image to Firestore")
            } else {
                showMessage("Could not save image. Please try again.")
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun loadSnapshotBitmap(
        ledger: DailyLedger,
        thumbnailSampleSize: Int = 1,
        onLoaded: (Bitmap) -> Unit
    ) {
        viewModelScope.launch {
            val bitmap = repository.loadHistoryBitmap(ledger, thumbnailSampleSize)
            onLoaded(bitmap)
        }
    }

    fun deleteHistoryLedger(dateKey: String) {
        viewModelScope.launch {
            repository.deleteLedger(dateKey)
            if (_uiState.value.currentLedger.dateKey == dateKey) {
                loadLedgerForDate(DailyLedger.todayKey())
            }
            showMessage("Removed saved ledger for $dateKey")
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    private fun updateActiveImageBase64(dateKey: String, imageBase64: String) {
        _uiState.update { state ->
            if (state.currentLedger.dateKey == dateKey) {
                state.copy(currentLedger = state.currentLedger.copy(imageBase64 = imageBase64))
            } else {
                state
            }
        }
    }

    private fun persistImmediately(updated: DailyLedger) {
        val now = System.currentTimeMillis()
        val immediate = updated.copy(updatedAt = now)
        _uiState.update {
            it.copy(
                currentLedger = immediate,
                lastSavedTimestamp = now
            )
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            val snapshotPath = LedgerImageExporter.saveInternalSnapshot(getApplication(), immediate)
            val withSnapshot = immediate.copy(snapshotPath = snapshotPath)
            val cloudSynced = repository.saveLedger(withSnapshot, snapshotPath)
            _uiState.update { state ->
                if (state.currentLedger.dateKey == withSnapshot.dateKey) {
                    state.copy(
                        currentLedger = withSnapshot,
                        isFirebaseSynced = cloudSynced
                    )
                } else {
                    state.copy(isFirebaseSynced = cloudSynced)
                }
            }
        }
    }

    private suspend fun ensureSnapshotExists(ledger: DailyLedger): String {
        val path = ledger.snapshotPath
        if (path.isNotBlank() && File(path).exists()) {
            return path
        }
        return LedgerImageExporter.saveInternalSnapshot(getApplication(), ledger)
    }
}
