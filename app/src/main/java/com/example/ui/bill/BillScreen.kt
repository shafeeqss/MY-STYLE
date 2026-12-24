package com.example.ui.bill

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.BillItem
import com.example.data.BillPaymentMethod
import com.example.data.MyStyleBillEntity
import com.example.data.formatMoney
import com.example.export.BillImageExporter
import com.example.ui.BillViewModel

private const val SECRET_PIN = "7088"

private val PaperWhite = Color(0xFFFFFFFF)
private val BillInk = Color(0xFF141414)
private val BillInkMuted = Color(0xFF5A5A5A)
private val BillBorder = Color(0xFFD0D0D0)
private val BillDivider = Color(0xFF222222)
private val BillBackdrop = Color(0xFFEBEBEB)

private sealed interface BillEditTarget {
    data object BNo : BillEditTarget
    data object Gstin : BillEditTarget
    data object Date : BillEditTarget
    data object Time : BillEditTarget
    data object Mobile : BillEditTarget
    data object Discount : BillEditTarget
    data object NetValue : BillEditTarget
    data object CardValue : BillEditTarget
    data class ItemParticulars(val item: BillItem) : BillEditTarget
    data class ItemSize(val item: BillItem) : BillEditTarget
    data class ItemQty(val item: BillItem) : BillEditTarget
    data class ItemMrp(val item: BillItem) : BillEditTarget
}

@Composable
fun SecretPinDialog(
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF141414),
            border = BorderStroke(1.2.dp, Color(0xFFD4AF37))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enter PIN",
                        color = Color(0xFFF3D078),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close PIN dialog",
                            tint = Color(0xFFB3AA99)
                        )
                    }
                }

                // 4-dot PIN indicator
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) Color(0xFFF3D078) else Color(0xFF282012))
                                .border(1.dp, Color(0xFFD4AF37), CircleShape)
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                Surface(
                                    onClick = {
                                        errorMsg = null
                                        when (key) {
                                            "C" -> enteredPin = ""
                                            "⌫" -> if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                            else -> {
                                                if (enteredPin.length < 4) {
                                                    val next = enteredPin + key
                                                    enteredPin = next
                                                    if (next.length == 4) {
                                                        if (next == SECRET_PIN) {
                                                            onSuccess()
                                                        } else {
                                                            errorMsg = "Incorrect PIN"
                                                            enteredPin = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF221D15),
                                    border = BorderStroke(1.dp, Color(0xFF6B5322)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key == "⌫") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Backspace",
                                                tint = Color(0xFFF3D078),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SecretBillScreen(
    onBackToOldApp: () -> Unit,
    billViewModel: BillViewModel = viewModel()
) {
    val uiState by billViewModel.uiState.collectAsStateWithLifecycle()
    val savedBills by billViewModel.savedBills.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var editTarget by remember { mutableStateOf<BillEditTarget?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var viewingBill by remember { mutableStateOf<MyStyleBillEntity?>(null) }

    BackHandler {
        when {
            viewingBill != null -> viewingBill = null
            showHistory -> showHistory = false
            else -> onBackToOldApp()
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            billViewModel.clearMessage()
        }
    }

    val bill = uiState.currentBill

    Scaffold(
        containerColor = BillBackdrop,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BillBackdrop)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Navigation Bar (App only - Back to old @bill app & History)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141414))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBackToOldApp,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF262626),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bill_back_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Back",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = "my style - Cash Memo",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    onClick = { showHistory = true },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF262626),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bill_history_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "History",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "History",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Scrollable White Cash Memo Sheet
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PaperWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, BillBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Stylized "my style" Wordmark + Footprint Dots
                        MyStyleCashMemoLogo()

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "MULTIBRAND FOOTWEAR",
                            fontFamily = FontFamily.Serif,
                            fontSize = 16.sp,
                            letterSpacing = 2.sp,
                            color = BillInk
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                thickness = 1.dp,
                                color = BillInkMuted
                            )
                            Text(
                                text = "  *** Cash Memo***  ",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = BillInk
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                thickness = 1.dp,
                                color = BillInkMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "No : 73, Udumalai Road, Pollachi-642001",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BillInk,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // BNo left, GSTIN right (both with Edit button)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "BNo : ${bill.bNo}",
                                    fontSize = 12.5.sp,
                                    color = BillInk,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.BNo },
                                    testTag = "edit_bill_bno"
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (bill.gstin.isBlank()) "GSTIN -" else "GSTIN - ${bill.gstin}",
                                    fontSize = 12.5.sp,
                                    color = BillInk,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.Gstin },
                                    testTag = "edit_bill_gstin"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Date left, Time right (both with Edit button)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Date : ${bill.date}",
                                    fontSize = 12.5.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.Date },
                                    testTag = "edit_bill_date"
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Time : ${bill.time}",
                                    fontSize = 12.5.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.Time },
                                    testTag = "edit_bill_time"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Mobile below with Edit button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (bill.mobile.isBlank()) "Mobile : —" else "Mobile : ${bill.mobile}",
                                fontSize = 12.5.sp,
                                color = BillInk
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            SmallEditButton(
                                onClick = { editTarget = BillEditTarget.Mobile },
                                testTag = "edit_bill_mobile"
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Item Table Header
                        HorizontalDivider(thickness = 1.2.dp, color = BillDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("S.No", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, modifier = Modifier.width(30.dp))
                            Text("Item Particulars", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, modifier = Modifier.weight(1.35f))
                            Text("Sm", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, textAlign = TextAlign.Center, modifier = Modifier.weight(0.55f))
                            Text("Qty", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, textAlign = TextAlign.Center, modifier = Modifier.weight(0.55f))
                            Text("Mrp", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                            Text("Disc", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, textAlign = TextAlign.End, modifier = Modifier.weight(0.75f))
                            Text("Amount", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BillInk, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                            Spacer(modifier = Modifier.width(28.dp))
                        }
                        HorizontalDivider(thickness = 1.2.dp, color = BillDivider)

                        // Item Rows (Every Item Particulars, Sm, Qty, Mrp has its own Edit button + Delete option)
                        bill.items.forEachIndexed { index, item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        fontSize = 11.5.sp,
                                        color = BillInk,
                                        modifier = Modifier.width(30.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1.35f),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = item.particulars,
                                            fontSize = 11.5.sp,
                                            color = BillInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        SmallEditButton(
                                            onClick = { editTarget = BillEditTarget.ItemParticulars(item) },
                                            testTag = "edit_item_name_${item.id}"
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(0.55f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = item.size,
                                            fontSize = 11.5.sp,
                                            color = BillInk
                                        )
                                        SmallEditButton(
                                            onClick = { editTarget = BillEditTarget.ItemSize(item) },
                                            testTag = "edit_item_size_${item.id}"
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(0.55f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = item.qty.toString(),
                                            fontSize = 11.5.sp,
                                            color = BillInk
                                        )
                                        SmallEditButton(
                                            onClick = { editTarget = BillEditTarget.ItemQty(item) },
                                            testTag = "edit_item_qty_${item.id}"
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(0.95f),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = formatMoney(item.mrp),
                                            fontSize = 11.5.sp,
                                            color = BillInk
                                        )
                                        SmallEditButton(
                                            onClick = { editTarget = BillEditTarget.ItemMrp(item) },
                                            testTag = "edit_item_mrp_${item.id}"
                                        )
                                    }
                                    Text(
                                        text = formatMoney(item.disc),
                                        fontSize = 11.5.sp,
                                        color = BillInk,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Text(
                                        text = formatMoney(item.amount),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = BillInk,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .minimumInteractiveComponentSize()
                                            .clickable { billViewModel.deleteItem(item.id) }
                                            .testTag("delete_item_${item.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete item",
                                            tint = Color(0xFFB3261E),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFEAEAEA))
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // + Add Item Dashed Pill
                        Surface(
                            onClick = { showAddItemDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFAFAFA),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("add_bill_item_button")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    drawRoundRect(
                                        color = Color(0xFF9E9E9E),
                                        style = Stroke(
                                            width = 2f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                        ),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = BillInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add Item",
                                        color = BillInk,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Total Qty & Total Amount Row
                        HorizontalDivider(thickness = 1.2.dp, color = BillDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total :",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = BillInk,
                                modifier = Modifier.weight(1.8f)
                            )
                            Text(
                                text = bill.totalQty.toString(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = BillInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.6f)
                            )
                            Text(
                                text = formatMoney(bill.payableAmount),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = BillInk,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.8f)
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = BillDivider)
                        Spacer(modifier = Modifier.height(2.dp))
                        HorizontalDivider(thickness = 1.dp, color = BillDivider)

                        Spacer(modifier = Modifier.height(10.dp))

                        // Centered Summary Values (Basic Value, Discount + Edit, Net Value + Edit, Card Value + Edit) + Payment Select
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Basic Value : ${formatMoney(bill.basicValue)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = BillInk,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Discount : ${formatMoney(bill.discount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.Discount },
                                    testTag = "edit_bill_discount"
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val isCash = bill.paymentMethod == BillPaymentMethod.CASH
                                Text(
                                    text = "Net Value : ${formatMoney(bill.netValue)}",
                                    fontWeight = if (isCash) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontSize = if (isCash) 17.sp else 14.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.NetValue },
                                    testTag = "edit_bill_net_value"
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                val isGPay = bill.paymentMethod == BillPaymentMethod.GPAY
                                Text(
                                    text = "Card Value : ${formatMoney(bill.cardValue)}",
                                    fontWeight = if (isGPay) FontWeight.ExtraBold else FontWeight.Bold,
                                    fontSize = if (isGPay) 17.sp else 14.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                SmallEditButton(
                                    onClick = { editTarget = BillEditTarget.CardValue },
                                    testTag = "edit_bill_card_value"
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Payment Selector (Cash / GPay)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Payment : ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = BillInk
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                BillPaymentMethod.entries.forEach { method ->
                                    val selected = bill.paymentMethod == method
                                    Surface(
                                        onClick = { billViewModel.selectPaymentMethod(method) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) Color(0xFF141414) else Color(0xFFF3F3F3),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color(0xFF141414) else Color(0xFFBDBDBD)
                                        ),
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("bill_payment_${method.label.lowercase()}")
                                    ) {
                                        Text(
                                            text = method.label,
                                            color = if (selected) Color.White else BillInk,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(thickness = 1.dp, color = BillInkMuted)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Barcode + BNo Label
                        BillBarcodeCanvas(
                            value = bill.bNo,
                            modifier = Modifier
                                .width(190.dp)
                                .height(56.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bill.bNo,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = BillInk
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Terms Footer
                        Text(
                            text = "*No Exchange on Discount Items *No Warranty for\nDiscount Items*\n*Warranty Must Be Claimed at the Shop with Bill\n* No Cash Refund",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = BillInk,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom Big Button: Generate Bill / Download (Not included in downloaded image)
                        Button(
                            onClick = { billViewModel.generateAndDownloadBill() },
                            enabled = !uiState.isGenerating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF141414),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("generate_bill_download_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (uiState.isGenerating) "Generating..." else "Generate Bill",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Download",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        BillHistoryScreen(
            bills = savedBills,
            loadThumbnail = { entity, cb ->
                billViewModel.loadBillBitmap(entity, sampleSize = 4, onLoaded = cb)
            },
            onBack = { showHistory = false },
            onSelectBill = { viewingBill = it },
            onDeleteBill = { billViewModel.deleteHistoryBill(it.id) }
        )
    }

    viewingBill?.let { selected ->
        FullBillImageDialog(
            bill = selected,
            loadBitmap = { entity, cb ->
                billViewModel.loadBillBitmap(entity, sampleSize = 1, onLoaded = cb)
            },
            onShare = { billViewModel.shareHistoryBill(it) },
            onDownload = { billViewModel.downloadHistoryBill(it) },
            onDismiss = { viewingBill = null }
        )
    }

    if (showAddItemDialog) {
        AddBillItemDialog(
            onDismiss = { showAddItemDialog = false },
            onAdd = { name, size, qty, mrp ->
                billViewModel.addItem(name, size, qty, mrp)
                showAddItemDialog = false
            }
        )
    }

    editTarget?.let { target ->
        BillSingleFieldEditDialog(
            target = target,
            currentBill = bill,
            onDismiss = { editTarget = null },
            onSave = { rawValue ->
                when (target) {
                    BillEditTarget.BNo -> billViewModel.updateBNo(rawValue)
                    BillEditTarget.Gstin -> billViewModel.updateGstin(rawValue)
                    BillEditTarget.Date -> billViewModel.updateDate(rawValue)
                    BillEditTarget.Time -> billViewModel.updateTime(rawValue)
                    BillEditTarget.Mobile -> billViewModel.updateMobile(rawValue)
                    BillEditTarget.Discount ->
                        billViewModel.updateDiscount(rawValue.toDoubleOrNull() ?: bill.discount)
                    BillEditTarget.NetValue ->
                        billViewModel.updateNetValue(rawValue.toDoubleOrNull() ?: bill.netValue)
                    BillEditTarget.CardValue ->
                        billViewModel.updateCardValue(rawValue.toDoubleOrNull() ?: bill.cardValue)
                    is BillEditTarget.ItemParticulars ->
                        billViewModel.updateItemParticulars(target.item.id, rawValue)
                    is BillEditTarget.ItemSize ->
                        billViewModel.updateItemSize(target.item.id, rawValue)
                    is BillEditTarget.ItemQty ->
                        billViewModel.updateItemQty(target.item.id, rawValue.toIntOrNull() ?: target.item.qty)
                    is BillEditTarget.ItemMrp ->
                        billViewModel.updateItemMrp(target.item.id, rawValue.toDoubleOrNull() ?: target.item.mrp)
                }
                editTarget = null
            }
        )
    }
}

@Composable
private fun SmallEditButton(
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFFF6F6F6))
                .border(0.8.dp, Color(0xFFBDBDBD), RoundedCornerShape(5.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = BillInk,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "Edit",
                color = BillInk,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MyStyleCashMemoLogo() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.my_style_bill_logo),
            contentDescription = "my style logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(210.dp)
                .height(74.dp)
        )
    }
}

@Composable
private fun BillBarcodeCanvas(
    value: String,
    modifier: Modifier = Modifier
) {
    val pattern = remember(value) { BillImageExporter.buildBarcodePattern(value) }
    Canvas(modifier = modifier) {
        val total = pattern.sum().coerceAtLeast(1)
        val unitWidth = size.width / total.toFloat()
        var x = 0f
        pattern.forEachIndexed { idx, units ->
            val w = units * unitWidth
            if (idx % 2 == 0) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height)
                )
            }
            x += w
        }
    }
}

@Composable
private fun BillSingleFieldEditDialog(
    target: BillEditTarget,
    currentBill: com.example.data.MyStyleBill,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val (title, initial, isNumeric) = when (target) {
        BillEditTarget.BNo -> Triple("Edit BNo", currentBill.bNo, false)
        BillEditTarget.Gstin -> Triple("Edit GSTIN", currentBill.gstin, false)
        BillEditTarget.Date -> Triple("Edit Date", currentBill.date, false)
        BillEditTarget.Time -> Triple("Edit Time", currentBill.time, false)
        BillEditTarget.Mobile -> Triple("Edit Mobile", currentBill.mobile, false)
        BillEditTarget.Discount -> Triple("Edit Discount", formatMoney(currentBill.discount), true)
        BillEditTarget.NetValue -> Triple("Edit Net Value", formatMoney(currentBill.netValue), true)
        BillEditTarget.CardValue -> Triple("Edit Card Value", formatMoney(currentBill.cardValue), true)
        is BillEditTarget.ItemParticulars -> Triple("Edit Item Particulars", target.item.particulars, false)
        is BillEditTarget.ItemSize -> Triple("Edit Size (Sm)", target.item.size, false)
        is BillEditTarget.ItemQty -> Triple("Edit Qty", target.item.qty.toString(), true)
        is BillEditTarget.ItemMrp -> Triple("Edit MRP", formatMoney(target.item.mrp), true)
    }

    var text by remember(target) { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isNumeric) KeyboardType.Decimal else KeyboardType.Text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddBillItemDialog(
    onDismiss: () -> Unit,
    onAdd: (particulars: String, size: String, qty: Int, mrp: Double) -> Unit
) {
    var particulars by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("2") }
    var qty by remember { mutableStateOf("1") }
    var mrp by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = particulars,
                    onValueChange = { particulars = it },
                    label = { Text("Item Particulars") },
                    placeholder = { Text("e.g. HAWAI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = size,
                        onValueChange = { size = it },
                        label = { Text("Sm (Size)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = mrp,
                    onValueChange = { mrp = it },
                    label = { Text("MRP") },
                    placeholder = { Text("e.g. 299.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        particulars.ifBlank { "HAWAI" },
                        size.ifBlank { "2" },
                        (qty.toIntOrNull() ?: 1).coerceAtLeast(1),
                        (mrp.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    )
                }
            ) {
                Text("Add", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
