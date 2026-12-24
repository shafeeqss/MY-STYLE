package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DailyLedger
import com.example.data.KharchaIconType
import com.example.data.KharchaItem
import com.example.data.SalesmanEntity
import com.example.ui.CashRowType
import com.example.ui.theme.CardBlackBottom
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldBadgeBg
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.LuxurySerifFont
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
private fun luxuryTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedBorderColor = GoldBright,
    unfocusedBorderColor = GoldBorderSubtle,
    focusedLabelColor = GoldBright,
    unfocusedLabelColor = TextSecondary,
    cursorColor = GoldBright
)

@Composable
fun AddSalesmanDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardElevated,
            border = BorderStroke(1.2.dp, GoldRich)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Salesman",
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = GoldBright
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Enter Salesman Name") },
                    singleLine = true,
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_salesman_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            if (name.trim().isNotEmpty()) {
                                onSave(name.trim())
                            }
                        },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_new_salesman_button")
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSalesmanDialog(
    initialName: String,
    initialJoinTime: String,
    initialDateKey: String,
    salesmen: List<SalesmanEntity> = emptyList(),
    onDeleteSalesman: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (name: String, joinTime: String, dateKey: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var joinTime by remember { mutableStateOf(initialJoinTime) }
    var selectedDateKey by remember { mutableStateOf(initialDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }

    val timePresets = listOf("09:00 AM", "09:30 AM", "10:00 AM", "10:30 AM", "11:00 AM")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardElevated,
            border = BorderStroke(1.2.dp, GoldRich)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Salesman & Date",
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = GoldBright
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                if (salesmen.isNotEmpty()) {
                    Text(
                        text = "Saved Salesmen",
                        fontSize = 11.5.sp,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        salesmen.forEach { item ->
                            val selected = name.equals(item.name, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GoldBright else GoldBadgeBg)
                                    .border(1.dp, GoldBorderSubtle, RoundedCornerShape(10.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { name = item.name }
                                        .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = item.name,
                                        color = if (selected) ObsidianBlack else GoldBright,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { onDeleteSalesman(item.name) }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Delete salesman",
                                        tint = if (selected) ObsidianBlack else CrimsonSoft,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Salesman Name") },
                    singleLine = true,
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salesman_name_input")
                )

                OutlinedTextField(
                    value = joinTime,
                    onValueChange = { joinTime = it },
                    label = { Text("Join Time (e.g. 09:30 AM)") },
                    singleLine = true,
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_time_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    timePresets.forEach { preset ->
                        val selected = joinTime == preset
                        Surface(
                            onClick = { joinTime = preset },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldBright else GoldBadgeBg,
                            border = BorderStroke(1.dp, GoldBorderSubtle),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = preset,
                                color = if (selected) ObsidianBlack else GoldBright,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = CardBlackBottom,
                    border = BorderStroke(1.dp, GoldBorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("pick_date_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Ledger Date",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                            Text(
                                text = DailyLedger.formatDisplayDate(selectedDateKey),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextWhite
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Choose Date",
                            tint = GoldBright
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = { onSave(name, joinTime, selectedDateKey) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_salesman_button")
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(selectedDateKey) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(selectedDateKey)?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            selectedDateKey = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = GoldBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun EditCashRowDialog(
    rowType: CashRowType,
    initialValue: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var textValue by remember { mutableStateOf(initialValue.toString()) }
    val numericValue = textValue.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val calculatedTotal = numericValue * rowType.unitValue

    val quickValues = if (rowType.isCountBased) {
        listOf(0, 1, 2, 5, 10, 20)
    } else {
        listOf(0, 10, 50, 100, 200, 500)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardElevated,
            border = BorderStroke(1.2.dp, GoldRich)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (rowType.isCountBased) {
                            "Edit ₹${rowType.label} Notes"
                        } else {
                            "Edit ${rowType.label} Amount"
                        },
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = GoldBright
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            val step = if (rowType.isCountBased) 1 else 10
                            textValue = (numericValue - step).coerceAtLeast(0).toString()
                        },
                        shape = CircleShape,
                        color = GoldBadgeBg,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease",
                                tint = GoldBright
                            )
                        }
                    }

                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { input ->
                            textValue = input.filter { it.isDigit() }.take(6)
                        },
                        label = {
                            Text(if (rowType.isCountBased) "Note Count" else "Amount (₹)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cash_count_input")
                    )

                    Surface(
                        onClick = {
                            val step = if (rowType.isCountBased) 1 else 10
                            textValue = (numericValue + step).toString()
                        },
                        shape = CircleShape,
                        color = GoldBadgeBg,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase",
                                tint = GoldBright
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickValues.forEach { q ->
                        Surface(
                            onClick = { textValue = q.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (numericValue == q) GoldBright else GoldBadgeBg,
                            border = BorderStroke(1.dp, GoldBorderSubtle),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = q.toString(),
                                color = if (numericValue == q) ObsidianBlack else GoldBright,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Calculated Total: ₹ $calculatedTotal",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = { onSave(numericValue) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_cash_row_button")
                    ) {
                        Text("Update", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditKharchaDialog(
    existingItem: KharchaItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Int, iconType: KharchaIconType) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(existingItem?.title ?: "") }
    var amountText by remember { mutableStateOf(existingItem?.amount?.toString() ?: "") }
    var selectedIcon by remember { mutableStateOf(existingItem?.iconType ?: KharchaIconType.OTHER) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardElevated,
            border = BorderStroke(1.2.dp, GoldRich)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existingItem == null) "Add Kharcha" else "Edit Kharcha",
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = GoldBright
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Text(
                    text = "Category Icon",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KharchaIconType.entries.forEach { type ->
                        val selected = selectedIcon == type
                        val icon = when (type) {
                            KharchaIconType.LOAD -> Icons.Default.LocalShipping
                            KharchaIconType.OFFER -> Icons.Default.LocalOffer
                            KharchaIconType.TEA -> Icons.Default.Coffee
                            KharchaIconType.ID -> Icons.Default.Badge
                            KharchaIconType.OTHER -> Icons.Default.ReceiptLong
                        }
                        Surface(
                            onClick = {
                                selectedIcon = type
                                if (title.isBlank()) {
                                    title = type.label
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldBright else GoldBadgeBg,
                            border = BorderStroke(1.dp, GoldBorderSubtle),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = type.label,
                                    tint = if (selected) ObsidianBlack else GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = type.label,
                                    color = if (selected) ObsidianBlack else TextWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expense Name (e.g. Load, Tea)") },
                    singleLine = true,
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kharcha_title_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() }.take(7)
                    },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kharcha_amount_input")
                )

                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, CrimsonSoft),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_kharcha_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = CrimsonBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Expense", color = CrimsonBright)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            onSave(
                                title,
                                amountText.toIntOrNull() ?: 0,
                                selectedIcon
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_kharcha_button")
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsStatusDialog(
    ledger: DailyLedger,
    isFirebaseSynced: Boolean,
    lastSavedTimestamp: Long,
    onRetrySync: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeStr = remember(lastSavedTimestamp) {
        SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(lastSavedTimestamp))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardElevated,
            border = BorderStroke(1.2.dp, GoldRich)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Firebase Auto-Save & Alerts",
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = GoldBright
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldBadgeBg)
                        .border(1.dp, GoldBorderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isFirebaseSynced) EmeraldCash else GoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFirebaseSynced) {
                                "Firebase Firestore Auto-Saved"
                            } else {
                                "Saved Locally (Pending Cloud Sync)"
                            },
                            color = TextWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Date Key: ${ledger.dateKey} • $timeStr",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (!isFirebaseSynced) {
                    OutlinedButton(
                        onClick = onRetrySync,
                        border = BorderStroke(1.dp, GoldBright),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sync Now to Firebase", color = GoldBright, fontWeight = FontWeight.SemiBold)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardBlackBottom)
                        .border(1.dp, GoldBorderSubtle.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Daily Breakdown (${ledger.displayDate})",
                        color = GoldRich,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "• Cash Collected: ₹ ${ledger.totalCash}",
                        color = EmeraldCash,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "• Total Kharcha (${ledger.kharchaItems.size} items): ₹ ${ledger.totalKharcha}",
                        color = CrimsonSoft,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "• Net Balance: ₹ ${ledger.balance}",
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = ObsidianBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
