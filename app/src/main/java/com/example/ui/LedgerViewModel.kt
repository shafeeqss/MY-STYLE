package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyLedger
import com.example.data.DailyReportEntity
import com.example.data.DayType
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
    val salesmen: List<SalesmanEntity> = emptyList(),
    val selectedSalesmanId: String = DailyLedger.DEFAULT_SALESMAN_ID,
    val ledgersBySalesman: Map<String, DailyLedger> = emptyMap(),
    val isSummaryVisible: Boolean = true,
    val isLoaded: Boolean = false,
    val isExporting: Boolean = false,
    val isFirebaseSynced: Boolean = true,
    val lastSavedTimestamp: Long = System.currentTimeMillis(),
    val toastMessage: String? = null
) {
    val activeSalesman: SalesmanEntity?
        get() = salesmen.firstOrNull { it.id == selectedSalesmanId } ?: salesmen.firstOrNull()

    val currentLedger: DailyLedger
        get() {
            val active = activeSalesman
            if (active != null) {
                return ledgersBySalesman[active.id]
                    ?: DailyLedger.createEmptyLedger(
                        dateKey = active.activeDateKey,
                        salesmanId = active.id,
                        salesmanName = active.name,
                        joinTime = active.defaultJoinTime,
                        dayType = active.resolvedDayType
                    )
            }
            return DailyLedger.createEmptyLedger(DailyLedger.todayKey())
        }

    val orderedActiveLedgers: List<DailyLedger>
        get() = salesmen.map { salesman ->
            ledgersBySalesman[salesman.id]
                ?: DailyLedger.createEmptyLedger(
                    dateKey = salesman.activeDateKey,
                    salesmanId = salesman.id,
                    salesmanName = salesman.name,
                    joinTime = salesman.defaultJoinTime,
                    dayType = salesman.resolvedDayType
                )
        }
}

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = LedgerDatabase.getInstance(application)

    private val repository = LedgerRepository(
        context = application,
        dao = database.ledgerDao(),
        salesmanDao = database.salesmanDao(),
        reportDao = database.dailyReportDao(),
        firestoreDataSource = FirestoreLedgerDataSource(application)
    )

    private val _uiState = MutableStateFlow(LedgerUiState())
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()

    val historyReports: StateFlow<List<DailyReportEntity>> = repository.observeAllReports()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var saveJob: Job? = null

    init {
        initializeAllSalesmen()
        observeRemoteData()
        syncPendingNow()
    }

    private fun initializeAllSalesmen() {
        viewModelScope.launch {
            val list = repository.ensureDefaultSalesman()
            val map = linkedMapOf<String, DailyLedger>()
            var allSynced = true
            for (s in list) {
                val (ledger, synced) = repository.getOrCreateSalesmanLedger(s)
                map[s.id] = ledger
                if (!synced) allSynced = false
            }
            val firstId = list.first().id
            _uiState.update {
                it.copy(
                    salesmen = list,
                    selectedSalesmanId = firstId,
                    ledgersBySalesman = map,
                    isLoaded = true,
                    isFirebaseSynced = allSynced,
                    lastSavedTimestamp = System.currentTimeMillis()
                )
            }
            repository.saveCombinedReport(
                dateKey = list.first().activeDateKey,
                salesmanLedgers = list.mapNotNull { map[it.id] },
                generateLocalSnapshot = true
            )
        }
    }

    private fun observeRemoteData() {
        viewModelScope.launch {
            repository.observeRemoteSalesmen()
                .catch { /* Keep local cache working offline */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        repository.mergeRemoteSalesmen(remoteList)
                        refreshSalesmenFromLocal()
                    }
                }
        }
        viewModelScope.launch {
            repository.observeRemoteSalesmanLedgers()
                .catch { /* Keep local cache working offline */ }
                .collect { remoteLedgers ->
                    repository.mergeRemoteLedgers(remoteLedgers)
                    val currentSalesmen = _uiState.value.salesmen
                    if (currentSalesmen.isNotEmpty()) {
                        val updatedMap = _uiState.value.ledgersBySalesman.toMutableMap()
                        var changed = false
                        for (s in currentSalesmen) {
                            val expectedKey = DailyLedger.makeEntryKey(s.activeDateKey, s.id)
                            val remoteMatch = remoteLedgers.firstOrNull { it.entryKey == expectedKey }
                            val currentLocal = updatedMap[s.id]
                            if (remoteMatch != null && (currentLocal == null || remoteMatch.updatedAt > currentLocal.updatedAt)) {
                                updatedMap[s.id] = remoteMatch
                                changed = true
                            }
                        }
                        if (changed) {
                            _uiState.update {
                                it.copy(
                                    ledgersBySalesman = updatedMap,
                                    isFirebaseSynced = true
                                )
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            repository.observeRemoteReports()
                .catch { /* Keep local cache working offline */ }
                .collect { remoteReports ->
                    repository.mergeRemoteReports(remoteReports)
                }
        }
    }

    private suspend fun refreshSalesmenFromLocal() {
        val list = repository.ensureDefaultSalesman()
        val existingMap = _uiState.value.ledgersBySalesman
        val nextMap = linkedMapOf<String, DailyLedger>()
        for (s in list) {
            val existing = existingMap[s.id]
            if (existing != null && existing.dateKey == s.activeDateKey) {
                nextMap[s.id] = existing.copy(
                    salesmanName = s.name,
                    joinTime = s.defaultJoinTime,
                    dayType = s.resolvedDayType
                )
            } else {
                val (loaded, _) = repository.getOrCreateSalesmanLedger(s)
                nextMap[s.id] = loaded
            }
        }
        val activeId = _uiState.value.selectedSalesmanId
            .takeIf { id -> list.any { it.id == id } }
            ?: list.first().id
        _uiState.update {
            it.copy(
                salesmen = list,
                selectedSalesmanId = activeId,
                ledgersBySalesman = nextMap
            )
        }
    }

    fun syncPendingNow() {
        viewModelScope.launch {
            val allSynced = repository.syncPendingLedgers()
            _uiState.update { it.copy(isFirebaseSynced = allSynced) }
        }
    }

    fun selectSalesman(salesmanId: String) {
        val target = _uiState.value.salesmen.firstOrNull { it.id == salesmanId } ?: return
        _uiState.update { it.copy(selectedSalesmanId = target.id) }
        if (!_uiState.value.ledgersBySalesman.containsKey(target.id)) {
            viewModelScope.launch {
                val (ledger, _) = repository.getOrCreateSalesmanLedger(target)
                _uiState.update { state ->
                    state.copy(ledgersBySalesman = state.ledgersBySalesman + (target.id to ledger))
                }
            }
        }
    }

    fun addSalesman(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val activeDate = _uiState.value.activeSalesman?.activeDateKey ?: DailyLedger.todayKey()
            val added = repository.addSalesman(
                name = clean,
                joinTime = "09:00 AM",
                dateKey = activeDate
            ) ?: return@launch

            val emptyLedger = DailyLedger.createEmptyLedger(
                dateKey = added.activeDateKey,
                salesmanId = added.id,
                salesmanName = added.name,
                joinTime = added.defaultJoinTime,
                dayType = DayType.FULL
            )

            _uiState.update { state ->
                val updatedList = state.salesmen + added
                val updatedMap = state.ledgersBySalesman + (added.id to emptyLedger)
                state.copy(
                    salesmen = updatedList,
                    selectedSalesmanId = added.id,
                    ledgersBySalesman = updatedMap,
                    lastSavedTimestamp = System.currentTimeMillis()
                )
            }
            saveCombinedReportSnapshot()
            showMessage("Added salesman: ${added.name}")
        }
    }

    fun updateSalesmanDayType(salesmanId: String, dayType: DayType) {
        val salesman = _uiState.value.salesmen.firstOrNull { it.id == salesmanId } ?: return
        if (salesman.resolvedDayType == dayType) return

        val updatedSalesman = salesman.copy(dayType = dayType.key)
        val currentEntry = _uiState.value.ledgersBySalesman[salesmanId]
            ?: DailyLedger.createEmptyLedger(
                dateKey = updatedSalesman.activeDateKey,
                salesmanId = updatedSalesman.id,
                salesmanName = updatedSalesman.name,
                joinTime = updatedSalesman.defaultJoinTime,
                dayType = dayType
            )
        val updatedEntry = currentEntry.copy(
            dayType = dayType,
            updatedAt = System.currentTimeMillis()
        )

        _uiState.update { state ->
            state.copy(
                salesmen = state.salesmen.map { if (it.id == salesmanId) updatedSalesman else it },
                ledgersBySalesman = state.ledgersBySalesman + (salesmanId to updatedEntry),
                lastSavedTimestamp = updatedEntry.updatedAt
            )
        }

        viewModelScope.launch {
            val sOk = repository.saveSalesman(updatedSalesman)
            val lOk = repository.saveSalesmanLedger(updatedEntry)
            saveCombinedReportSnapshot()
            _uiState.update { it.copy(isFirebaseSynced = sOk && lOk) }
        }
    }

    fun updateSingleSalesman(
        salesmanId: String,
        newName: String,
        newJoinTime: String,
        newDateKey: String
    ) {
        val existingSalesman = _uiState.value.salesmen.firstOrNull { it.id == salesmanId } ?: return
        val cleanName = newName.trim().ifEmpty { existingSalesman.name }
        val cleanTime = newJoinTime.trim().ifEmpty { existingSalesman.defaultJoinTime }
        val updatedSalesman = existingSalesman.copy(
            name = cleanName,
            defaultJoinTime = cleanTime,
            activeDateKey = newDateKey
        )

        viewModelScope.launch {
            val existingEntryForNewDate = if (newDateKey != existingSalesman.activeDateKey) {
                repository.findExistingSalesmanLedger(newDateKey, salesmanId)
            } else {
                _uiState.value.ledgersBySalesman[salesmanId]
            }

            val baseEntry = existingEntryForNewDate ?: (_uiState.value.ledgersBySalesman[salesmanId]
                ?: DailyLedger.createEmptyLedger(
                    dateKey = newDateKey,
                    salesmanId = salesmanId,
                    salesmanName = cleanName,
                    joinTime = cleanTime,
                    dayType = existingSalesman.resolvedDayType
                ))

            val updatedEntry = baseEntry.copy(
                entryKey = DailyLedger.makeEntryKey(newDateKey, salesmanId),
                dateKey = newDateKey,
                displayDate = DailyLedger.formatDisplayDate(newDateKey),
                salesmanName = cleanName,
                joinTime = cleanTime,
                dayType = existingSalesman.resolvedDayType,
                updatedAt = System.currentTimeMillis()
            )

            _uiState.update { state ->
                state.copy(
                    salesmen = state.salesmen.map { if (it.id == salesmanId) updatedSalesman else it },
                    ledgersBySalesman = state.ledgersBySalesman + (salesmanId to updatedEntry),
                    lastSavedTimestamp = updatedEntry.updatedAt
                )
            }

            val sOk = repository.saveSalesman(updatedSalesman)
            val lOk = repository.saveSalesmanLedger(updatedEntry)
            saveCombinedReportSnapshot()
            _uiState.update { it.copy(isFirebaseSynced = sOk && lOk) }
        }
    }

    fun selectCustomDateForSalesman(salesmanId: String, newDateKey: String) {
        val salesman = _uiState.value.salesmen.firstOrNull { it.id == salesmanId } ?: return
        if (salesman.activeDateKey == newDateKey) return
        updateSingleSalesman(
            salesmanId = salesman.id,
            newName = salesman.name,
            newJoinTime = salesman.defaultJoinTime,
            newDateKey = newDateKey
        )
    }

    fun loadAllSalesmenForDate(dateKey: String) {
        viewModelScope.launch {
            val currentList = _uiState.value.salesmen
            val nextSalesmen = currentList.map { it.copy(activeDateKey = dateKey) }
            val nextMap = linkedMapOf<String, DailyLedger>()
            for (s in nextSalesmen) {
                repository.saveSalesman(s)
                val (loaded, _) = repository.getOrCreateSalesmanLedger(s)
                nextMap[s.id] = loaded
            }
            _uiState.update { state ->
                state.copy(
                    salesmen = nextSalesmen,
                    ledgersBySalesman = nextMap,
                    lastSavedTimestamp = System.currentTimeMillis()
                )
            }
            saveCombinedReportSnapshot()
        }
    }

    fun deleteSalesman(salesmanId: String) {
        val currentList = _uiState.value.salesmen
        if (currentList.size <= 1) {
            showMessage("At least 1 salesman box is required")
            return
        }
        viewModelScope.launch {
            repository.deleteSalesman(salesmanId)
            val remaining = currentList.filterNot { it.id == salesmanId }
            val nextSelected = if (_uiState.value.selectedSalesmanId == salesmanId) {
                remaining.first().id
            } else {
                _uiState.value.selectedSalesmanId
            }
            _uiState.update { state ->
                state.copy(
                    salesmen = remaining,
                    selectedSalesmanId = nextSelected,
                    ledgersBySalesman = state.ledgersBySalesman - salesmanId
                )
            }
            saveCombinedReportSnapshot()
            showMessage("Salesman removed")
        }
    }

    fun toggleSummaryVisibility() {
        _uiState.update { it.copy(isSummaryVisible = !it.isSummaryVisible) }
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
        persistActiveSalesmanLedger(updated)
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
        persistActiveSalesmanLedger(current.copy(kharchaItems = updatedList))
    }

    fun deleteKharchaItem(id: String) {
        val current = _uiState.value.currentLedger
        val updatedList = current.kharchaItems.filterNot { it.id == id }
        persistActiveSalesmanLedger(current.copy(kharchaItems = updatedList))
    }

    fun resetCurrentSalesmanCounts() {
        val current = _uiState.value.currentLedger
        val cleared = DailyLedger.createEmptyLedger(
            dateKey = current.dateKey,
            salesmanId = current.salesmanId,
            salesmanName = current.salesmanName,
            joinTime = current.joinTime,
            dayType = current.dayType
        )
        persistActiveSalesmanLedger(cleared)
        showMessage("Reset ${cleared.salesmanName} (${cleared.displayDate})")
    }

    fun shareCurrentReport() {
        val state = _uiState.value
        val orderedLedgers = state.orderedActiveLedgers
        val dateKey = state.activeSalesman?.activeDateKey ?: DailyLedger.todayKey()
        shareReportForDate(dateKey, orderedLedgers)
    }

    fun shareReportForDate(dateKey: String, customLedgers: List<DailyLedger>? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            val ledgers = customLedgers ?: repository.getLedgersForDate(dateKey)
            runCatching {
                val uri = LedgerImageExporter.createMultiShareUri(context, dateKey, ledgers)
                LedgerImageExporter.launchShareIntent(context, uri)
            }.onFailure {
                showMessage("Could not share image. Please try again.")
            }

            launch {
                val base64 = LedgerImageExporter.renderFirestoreSafeBase64(context, dateKey, ledgers)
                repository.saveCombinedReport(
                    dateKey = dateKey,
                    salesmanLedgers = ledgers,
                    imageBase64 = base64,
                    generateLocalSnapshot = true
                )
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun downloadCurrentReport() {
        val state = _uiState.value
        val orderedLedgers = state.orderedActiveLedgers
        val dateKey = state.activeSalesman?.activeDateKey ?: DailyLedger.todayKey()
        downloadReportForDate(dateKey, orderedLedgers)
    }

    fun downloadReportForDate(dateKey: String, customLedgers: List<DailyLedger>? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val context = getApplication<Application>()
            val ledgers = customLedgers ?: repository.getLedgersForDate(dateKey)
            val galleryResult = LedgerImageExporter.saveMultiToGallery(context, dateKey, ledgers)
            val base64 = LedgerImageExporter.renderFirestoreSafeBase64(context, dateKey, ledgers)
            val cloudResult = repository.saveCombinedReport(
                dateKey = dateKey,
                salesmanLedgers = ledgers,
                imageBase64 = base64,
                generateLocalSnapshot = true
            )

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
        report: DailyReportEntity,
        thumbnailSampleSize: Int = 1,
        onLoaded: (Bitmap) -> Unit
    ) {
        viewModelScope.launch {
            val bitmap = repository.loadHistoryBitmap(report, thumbnailSampleSize)
            onLoaded(bitmap)
        }
    }

    fun deleteHistoryReport(dateKey: String) {
        viewModelScope.launch {
            repository.deleteReportDate(dateKey)
            if (_uiState.value.activeSalesman?.activeDateKey == dateKey) {
                loadAllSalesmenForDate(DailyLedger.todayKey())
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

    private fun persistActiveSalesmanLedger(updated: DailyLedger) {
        val now = System.currentTimeMillis()
        val immediate = updated.copy(updatedAt = now)
        _uiState.update { state ->
            state.copy(
                ledgersBySalesman = state.ledgersBySalesman + (immediate.salesmanId to immediate),
                lastSavedTimestamp = now
            )
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            val synced = repository.saveSalesmanLedger(immediate)
            saveCombinedReportSnapshot()
            _uiState.update { it.copy(isFirebaseSynced = synced) }
        }
    }

    private suspend fun saveCombinedReportSnapshot() {
        val state = _uiState.value
        val orderedLedgers = state.orderedActiveLedgers
        val dateKey = state.activeSalesman?.activeDateKey ?: DailyLedger.todayKey()
        repository.saveCombinedReport(
            dateKey = dateKey,
            salesmanLedgers = orderedLedgers,
            generateLocalSnapshot = true
        )
    }
}
