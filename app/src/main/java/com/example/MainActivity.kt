package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DailyLedger
import com.example.data.DailyReportEntity
import com.example.data.KharchaItem
import com.example.data.SalesmanEntity
import com.example.ui.CashRowType
import com.example.ui.FullHisaabImageDialog
import com.example.ui.HistoryScreen
import com.example.ui.LedgerViewModel
import com.example.ui.bill.SecretBillScreen
import com.example.ui.bill.SecretPinDialog
import com.example.ui.components.AddSalesmanButtonRow
import com.example.ui.components.BottomActionsAndFooter
import com.example.ui.components.GoldGlowDivider
import com.example.ui.components.LedgerMainGrid
import com.example.ui.components.LuxuryTitleSection
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.SalesmanBoxCard
import com.example.ui.components.SummaryCard
import com.example.ui.dialogs.AddSalesmanDialog
import com.example.ui.dialogs.EditCashRowDialog
import com.example.ui.dialogs.EditKharchaDialog
import com.example.ui.dialogs.EditSalesmanDialog
import com.example.ui.dialogs.NotificationsStatusDialog
import com.example.ui.theme.GoldBadgeBg
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldFrameBrush
import com.example.ui.theme.GoldRich
import com.example.ui.theme.MyStyleHisaabTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MyStyleHisaabTheme {
                HisaabKitaabApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisaabKitaabApp(viewModel: LedgerViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyReports by viewModel.historyReports.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var editingSalesman by remember { mutableStateOf<SalesmanEntity?>(null) }
    var datePickerTargetSalesmanId by remember { mutableStateOf<String?>(null) }
    var showAddSalesman by remember { mutableStateOf(false) }
    var editingCashRow by remember { mutableStateOf<CashRowType?>(null) }
    var editingKharchaItem by remember { mutableStateOf<KharchaItem?>(null) }
    var showAddKharcha by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showGlobalDateSwitcher by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }
    var viewingHistoryReport by remember { mutableStateOf<DailyReportEntity?>(null) }
    var showSecretPinDialog by remember { mutableStateOf(false) }
    var showSecretBillPage by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val activeLedger = uiState.currentLedger

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            GoldRich.copy(alpha = 0.16f),
                            ObsidianBlack
                        ),
                        center = Offset(500f, 180f),
                        radius = 750f
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Outer Luxury Gold Border Container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.2.dp, GoldFrameBrush, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 14.dp)
                ) {
                    LuxuryTopHeader(
                        onNotificationClick = { showNotifications = true },
                        onJumpToday = { viewModel.loadAllSalesmenForDate(DailyLedger.todayKey()) },
                        onPickDate = { showGlobalDateSwitcher = true },
                        onResetToday = { viewModel.resetCurrentSalesmanCounts() },
                        onOpenHistory = { showHistoryScreen = true },
                        onSecretLogoLongPress = { showSecretPinDialog = true }
                    )

                    GoldGlowDivider(modifier = Modifier.padding(horizontal = 12.dp))

                    LuxuryTitleSection()

                    Spacer(modifier = Modifier.height(6.dp))

                    // Stacked Salesman Boxes at top, one below another
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.salesmen.forEach { salesman ->
                            SalesmanBoxCard(
                                salesman = salesman,
                                isSelected = salesman.id == uiState.selectedSalesmanId,
                                onSelect = { viewModel.selectSalesman(salesman.id) },
                                onEditClick = { editingSalesman = salesman },
                                onDateClick = { datePickerTargetSalesmanId = salesman.id },
                                onDayTypeChange = { dayType ->
                                    viewModel.updateSalesmanDayType(salesman.id, dayType)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // + Add Salesman button below all salesman boxes
                    AddSalesmanButtonRow(
                        onClick = { showAddSalesman = true }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selected Salesman's Cash Count (left) and Aaj Ka Kharcha (right)
                    LedgerMainGrid(
                        ledger = activeLedger,
                        onCashRowClick = { rowType -> editingCashRow = rowType },
                        onKharchaItemClick = { item -> editingKharchaItem = item },
                        onAddKharchaClick = { showAddKharcha = true }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    SummaryCard(
                        totalCash = activeLedger.totalCash,
                        totalKharcha = activeLedger.totalKharcha,
                        balance = activeLedger.balance,
                        isSummaryVisible = uiState.isSummaryVisible,
                        onToggleVisibility = { viewModel.toggleSummaryVisibility() }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    BottomActionsAndFooter(
                        isExporting = uiState.isExporting,
                        onShareClick = { viewModel.shareCurrentReport() },
                        onDownloadClick = { viewModel.downloadCurrentReport() },
                        onWebsiteClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.shafeeqss.fun")
                            )
                            context.startActivity(intent)
                        }
                    )
                }
            }

            // Floating Gold Clock / History Button on Right Edge
            Surface(
                onClick = { showHistoryScreen = true },
                shape = CircleShape,
                color = GoldBadgeBg,
                border = BorderStroke(1.5.dp, GoldBright),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("floating_history_button")
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.cd_history_button),
                        tint = GoldBright,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }

    if (showHistoryScreen) {
        HistoryScreen(
            reports = historyReports,
            currentDateKey = activeLedger.dateKey,
            loadThumbnail = { item, cb ->
                viewModel.loadSnapshotBitmap(item, thumbnailSampleSize = 4, onLoaded = cb)
            },
            onClose = { showHistoryScreen = false },
            onSelectReportToView = { selected -> viewingHistoryReport = selected },
            onLoadReportInEditor = { selected ->
                viewModel.loadAllSalesmenForDate(selected.dateKey)
                showHistoryScreen = false
            },
            onDeleteReport = { dateKey -> viewModel.deleteHistoryReport(dateKey) }
        )
    }

    viewingHistoryReport?.let { selected ->
        FullHisaabImageDialog(
            report = selected,
            loadBitmap = { item, cb ->
                viewModel.loadSnapshotBitmap(item, thumbnailSampleSize = 1, onLoaded = cb)
            },
            onShare = { item -> viewModel.shareReportForDate(item.dateKey) },
            onDownload = { item -> viewModel.downloadReportForDate(item.dateKey) },
            onOpenInEditor = { item ->
                viewModel.loadAllSalesmenForDate(item.dateKey)
                viewingHistoryReport = null
                showHistoryScreen = false
            },
            onDismiss = { viewingHistoryReport = null }
        )
    }

    if (showAddSalesman) {
        AddSalesmanDialog(
            onDismiss = { showAddSalesman = false },
            onSave = { name ->
                viewModel.addSalesman(name)
                showAddSalesman = false
            }
        )
    }

    editingSalesman?.let { salesmanToEdit ->
        EditSalesmanDialog(
            salesman = salesmanToEdit,
            canDelete = uiState.salesmen.size > 1,
            onDeleteSalesman = {
                viewModel.deleteSalesman(salesmanToEdit.id)
                editingSalesman = null
            },
            onDismiss = { editingSalesman = null },
            onSave = { name, joinTime, newDateKey ->
                viewModel.updateSingleSalesman(
                    salesmanId = salesmanToEdit.id,
                    newName = name,
                    newJoinTime = joinTime,
                    newDateKey = newDateKey
                )
                editingSalesman = null
            }
        )
    }

    editingCashRow?.let { rowType ->
        val currentVal = when (rowType) {
            CashRowType.NOTE_500 -> activeLedger.count500
            CashRowType.NOTE_200 -> activeLedger.count200
            CashRowType.NOTE_100 -> activeLedger.count100
            CashRowType.NOTE_50 -> activeLedger.count50
            CashRowType.NOTE_20 -> activeLedger.count20
            CashRowType.NOTE_10 -> activeLedger.count10
            CashRowType.COIN -> activeLedger.coinAmount
            CashRowType.OTHER -> activeLedger.otherAmount
        }
        EditCashRowDialog(
            rowType = rowType,
            initialValue = currentVal,
            onDismiss = { editingCashRow = null },
            onSave = { newVal ->
                viewModel.updateCashRow(rowType, newVal)
                editingCashRow = null
            }
        )
    }

    if (showAddKharcha) {
        EditKharchaDialog(
            existingItem = null,
            onDismiss = { showAddKharcha = false },
            onSave = { title, amount, iconType ->
                viewModel.upsertKharchaItem(null, title, amount, iconType)
                showAddKharcha = false
            },
            onDelete = null
        )
    }

    editingKharchaItem?.let { item ->
        EditKharchaDialog(
            existingItem = item,
            onDismiss = { editingKharchaItem = null },
            onSave = { title, amount, iconType ->
                viewModel.upsertKharchaItem(item.id, title, amount, iconType)
                editingKharchaItem = null
            },
            onDelete = {
                viewModel.deleteKharchaItem(item.id)
                editingKharchaItem = null
            }
        )
    }

    if (showNotifications) {
        NotificationsStatusDialog(
            ledger = activeLedger,
            isFirebaseSynced = uiState.isFirebaseSynced,
            lastSavedTimestamp = uiState.lastSavedTimestamp,
            onRetrySync = { viewModel.syncPendingNow() },
            onDismiss = { showNotifications = false }
        )
    }

    val activePickerDateKey = datePickerTargetSalesmanId?.let { id ->
        uiState.salesmen.firstOrNull { it.id == id }?.activeDateKey
    } ?: activeLedger.dateKey

    if (showGlobalDateSwitcher || datePickerTargetSalesmanId != null) {
        val initialMillis = remember(activePickerDateKey) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(activePickerDateKey)?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = {
                showGlobalDateSwitcher = false
                datePickerTargetSalesmanId = null
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val pickedKey = sdf.format(Date(millis))
                            val targetId = datePickerTargetSalesmanId
                            if (targetId != null) {
                                viewModel.selectCustomDateForSalesman(targetId, pickedKey)
                            } else {
                                viewModel.loadAllSalesmenForDate(pickedKey)
                            }
                        }
                        showGlobalDateSwitcher = false
                        datePickerTargetSalesmanId = null
                    }
                ) {
                    Text("Open Date", color = GoldBright)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showGlobalDateSwitcher = false
                        datePickerTargetSalesmanId = null
                    }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showSecretPinDialog) {
        SecretPinDialog(
            onSuccess = {
                showSecretPinDialog = false
                showSecretBillPage = true
            },
            onDismiss = { showSecretPinDialog = false }
        )
    }

    if (showSecretBillPage) {
        SecretBillScreen(
            onBackToOldApp = { showSecretBillPage = false }
        )
    }
}
