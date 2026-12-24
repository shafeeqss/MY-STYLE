package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DailyLedger
import com.example.data.DayType
import com.example.data.KharchaIconType
import com.example.data.KharchaItem
import com.example.data.SalesmanEntity
import com.example.ui.CashRowType
import com.example.ui.theme.AmberBalance
import com.example.ui.theme.BrandRed
import com.example.ui.theme.CardBackgroundBrush
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CrimsonTotalBgBottom
import com.example.ui.theme.CrimsonTotalBgTop
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldBadgeBg
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldButtonBrush
import com.example.ui.theme.GoldDim
import com.example.ui.theme.GoldFrameBrush
import com.example.ui.theme.GoldMuted
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldTotalBgBottom
import com.example.ui.theme.GoldTotalBgTop
import com.example.ui.theme.LuxurySansFont
import com.example.ui.theme.LuxurySerifFont
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite

@Composable
fun MyStyleRoundLogo(
    modifier: Modifier = Modifier,
    onSecretLongPress: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(ObsidianBlack)
            .border(2.dp, GoldFrameBrush, CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .background(BrandRed)
            .border(1.5.dp, Color.White, CircleShape)
            .pointerInput(onSecretLongPress) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val releasedEarly = withTimeoutOrNull(3000L) {
                        waitForUpOrCancellation()
                        true
                    }
                    if (releasedEarly == null) {
                        onSecretLongPress()
                        waitForUpOrCancellation()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.brand_logo_short),
                color = Color.White,
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                letterSpacing = (-0.2).sp
            )
            Text(
                text = "FOOTWEAR",
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.Bold,
                fontSize = 4.5.sp,
                lineHeight = 5.sp,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun LuxuryTopHeader(
    onNotificationClick: () -> Unit,
    onJumpToday: () -> Unit,
    onPickDate: () -> Unit,
    onResetToday: () -> Unit,
    onOpenHistory: () -> Unit,
    onSecretLogoLongPress: () -> Unit = {}
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        MyStyleRoundLogo(onSecretLongPress = onSecretLogoLongPress)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextWhite)) {
                        append("My ")
                    }
                    withStyle(SpanStyle(color = GoldBright)) {
                        append("Style")
                    }
                },
                fontFamily = LuxurySerifFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 27.sp,
                lineHeight = 30.sp,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Color.Transparent, GoldRich))
                        )
                )
                Text(
                    text = "FOOTWEAR",
                    color = GoldRich,
                    fontFamily = LuxurySansFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 4.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(listOf(GoldRich, Color.Transparent))
                        )
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier.testTag("notifications_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GoldBadgeBg.copy(alpha = 0.7f))
                        .border(1.dp, GoldBorderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = stringResource(R.string.cd_notifications_button),
                        tint = GoldBright,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp, end = 8.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(GoldBright)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_menu_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GoldBadgeBg.copy(alpha = 0.7f))
                            .border(1.dp, GoldBorderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_menu),
                            tint = GoldBright,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = CardElevated,
                    border = BorderStroke(1.dp, GoldBorderSubtle)
                ) {
                    DropdownMenuItem(
                        text = { Text("Today's Ledger", color = TextWhite) },
                        onClick = {
                            menuExpanded = false
                            onJumpToday()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Switch Date", color = TextWhite) },
                        onClick = {
                            menuExpanded = false
                            onPickDate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Old Data History", color = GoldBright) },
                        onClick = {
                            menuExpanded = false
                            onOpenHistory()
                        }
                    )
                    HorizontalDivider(color = GoldDim.copy(alpha = 0.4f))
                    DropdownMenuItem(
                        text = { Text("Reset Selected Salesman", color = CrimsonSoft) },
                        onClick = {
                            menuExpanded = false
                            onResetToday()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun GoldGlowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        GoldMuted.copy(alpha = 0.6f),
                        GoldBright,
                        GoldMuted.copy(alpha = 0.6f),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
fun LuxuryTitleSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.title_hisaab_kitaab),
            fontFamily = LuxurySerifFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            color = GoldBright,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color.Transparent, GoldBorderSubtle))
                    )
            )
            Text(
                text = stringResource(R.string.subtitle_ledger),
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.Medium,
                fontSize = 9.5.sp,
                letterSpacing = 1.8.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp),
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(listOf(GoldBorderSubtle, Color.Transparent))
                    )
            )
        }
    }
}

@Composable
fun SalesmanBoxCard(
    salesman: SalesmanEntity,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEditClick: () -> Unit,
    onDateClick: () -> Unit,
    onDayTypeChange: (DayType) -> Unit
) {
    val activeDayType = salesman.resolvedDayType
    val borderBrush = if (isSelected) {
        Brush.linearGradient(listOf(GoldBright, GoldRich, GoldBright))
    } else {
        Brush.linearGradient(listOf(GoldBorderSubtle.copy(alpha = 0.55f), GoldDim.copy(alpha = 0.55f)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackgroundBrush)
            .then(
                if (isSelected) {
                    Modifier.background(GoldRich.copy(alpha = 0.06f))
                } else {
                    Modifier
                }
            )
            .border(if (isSelected) 1.5.dp else 0.9.dp, borderBrush, RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("salesman_box_${salesman.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(GoldBadgeBg)
                    .border(1.5.dp, if (isSelected) GoldBright else GoldRich, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1.05f)) {
                Text(
                    text = stringResource(R.string.label_salesman),
                    fontFamily = LuxurySansFont,
                    fontSize = 11.sp,
                    color = GoldRich,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = salesman.name,
                    fontFamily = LuxurySansFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = GoldRich,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.label_join_time),
                            fontSize = 9.sp,
                            color = TextMuted,
                            lineHeight = 10.sp
                        )
                        Text(
                            text = salesman.defaultJoinTime,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextWhite,
                            lineHeight = 13.sp,
                            maxLines = 1
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onDateClick)
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                        .testTag("salesman_date_button_${salesman.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Select Date for ${salesman.name}",
                        tint = GoldRich,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.label_date),
                            fontSize = 9.sp,
                            color = TextMuted,
                            lineHeight = 10.sp
                        )
                        Text(
                            text = DailyLedger.formatDisplayDate(salesman.activeDateKey),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextWhite,
                            lineHeight = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                onClick = onEditClick,
                shape = RoundedCornerShape(14.dp),
                color = GoldBadgeBg,
                border = BorderStroke(1.dp, GoldRich),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_salesman_button_${salesman.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_salesman),
                        tint = GoldBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_edit),
                        color = GoldBright,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Bottom-right Half Day / Full Day Toggle inside the box
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.75f))
                    .border(0.9.dp, GoldBorderSubtle.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DayTypeTogglePill(
                    label = stringResource(R.string.label_half_day),
                    selected = activeDayType == DayType.HALF,
                    onClick = { onDayTypeChange(DayType.HALF) },
                    modifier = Modifier.testTag("half_day_toggle_${salesman.id}")
                )
                DayTypeTogglePill(
                    label = stringResource(R.string.label_full_day),
                    selected = activeDayType == DayType.FULL,
                    onClick = { onDayTypeChange(DayType.FULL) },
                    modifier = Modifier.testTag("full_day_toggle_${salesman.id}")
                )
            }
        }
    }
}

@Composable
private fun DayTypeTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) GoldBright else Color.Transparent,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) ObsidianBlack else TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AddSalesmanButtonRow(
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = CardElevated.copy(alpha = 0.7f),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("add_salesman_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = GoldBorderSubtle.copy(alpha = 0.85f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.4.dp, GoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_add_salesman),
                        color = GoldBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun LedgerMainGrid(
    ledger: DailyLedger,
    onCashRowClick: (CashRowType) -> Unit,
    onKharchaItemClick: (KharchaItem) -> Unit,
    onAddKharchaClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CashCountCard(
            ledger = ledger,
            onRowClick = onCashRowClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        AajKaKharchaCard(
            ledger = ledger,
            onItemClick = onKharchaItemClick,
            onAddClick = onAddKharchaClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
fun CashCountCard(
    ledger: DailyLedger,
    onRowClick: (CashRowType) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        Triple(CashRowType.NOTE_500, "x ${ledger.count500}", ledger.value500),
        Triple(CashRowType.NOTE_200, "x ${ledger.count200}", ledger.value200),
        Triple(CashRowType.NOTE_100, "x ${ledger.count100}", ledger.value100),
        Triple(CashRowType.NOTE_50, "x ${ledger.count50}", ledger.value50),
        Triple(CashRowType.NOTE_20, "x ${ledger.count20}", ledger.value20),
        Triple(CashRowType.NOTE_10, "x ${ledger.count10}", ledger.value10),
        Triple(CashRowType.COIN, "", ledger.coinAmount),
        Triple(CashRowType.OTHER, "+", ledger.otherAmount)
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackgroundBrush)
            .border(1.dp, GoldFrameBrush, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(GoldBadgeBg)
                        .border(1.dp, GoldRich, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.title_cash_count),
                    fontFamily = LuxurySerifFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = TextWhite
                )
            }

            rows.forEach { (type, mult, totalVal) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onRowClick(type) }
                        .padding(vertical = 5.dp, horizontal = 4.dp)
                        .testTag("cash_row_${type.label.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = type.label,
                        fontFamily = LuxurySansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TextWhite,
                        modifier = Modifier.width(42.dp)
                    )
                    if (type == CashRowType.COIN) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = GoldRich,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    } else {
                        Text(
                            text = mult,
                            fontFamily = LuxurySansFont,
                            fontSize = 12.sp,
                            fontWeight = if (type == CashRowType.OTHER) FontWeight.Bold else FontWeight.Normal,
                            color = if (type == CashRowType.OTHER) GoldBright else TextSecondary,
                            modifier = Modifier.width(34.dp)
                        )
                    }
                    DottedLeaderLine(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    Text(
                        text = totalVal.toString(),
                        fontFamily = LuxurySansFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = GoldBright,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Gold Total Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(GoldTotalBgTop, GoldTotalBgBottom)))
                .border(1.dp, GoldRich.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.label_total),
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TextWhite
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = ledger.totalCash.toString(),
                    fontFamily = LuxurySansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = GoldBright,
                    modifier = Modifier.testTag("cash_total_text")
                )
            }
        }
    }
}

@Composable
fun AajKaKharchaCard(
    ledger: DailyLedger,
    onItemClick: (KharchaItem) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackgroundBrush)
            .border(1.dp, GoldFrameBrush, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(GoldBadgeBg)
                        .border(1.dp, GoldRich, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.title_aaj_ka),
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 14.sp,
                        color = TextWhite,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.title_kharcha),
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 15.sp,
                        color = GoldBright,
                        maxLines = 1
                    )
                }
                Text(
                    text = "(செலவு)",
                    color = GoldBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            if (ledger.kharchaItems.isEmpty()) {
                Text(
                    text = "Tap + Add Kharcha",
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 4.dp)
                )
            } else {
                ledger.kharchaItems.forEach { item ->
                    val icon = when (item.iconType) {
                        KharchaIconType.LOAD -> Icons.Default.LocalShipping
                        KharchaIconType.OFFER -> Icons.Default.LocalOffer
                        KharchaIconType.TEA -> Icons.Default.Coffee
                        KharchaIconType.ID -> Icons.Default.Badge
                        KharchaIconType.OTHER -> Icons.Default.ReceiptLong
                    }
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onItemClick(item) }
                                .padding(vertical = 7.dp, horizontal = 3.dp)
                                .testTag("kharcha_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = GoldRich,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.title,
                                fontFamily = LuxurySansFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "- ${item.amount}",
                                fontFamily = LuxurySansFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = CrimsonSoft
                            )
                        }
                        HorizontalDivider(
                            color = GoldDim.copy(alpha = 0.25f),
                            thickness = 0.6.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                onClick = onAddClick,
                shape = RoundedCornerShape(10.dp),
                color = GoldBadgeBg.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, GoldBorderSubtle.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("add_kharcha_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Kharcha",
                        color = GoldBright,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Red Total Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(CrimsonTotalBgTop, CrimsonTotalBgBottom)))
                .border(1.dp, CrimsonSoft.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.label_total),
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TextWhite
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                    contentDescription = null,
                    tint = CrimsonBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ledger.totalKharcha.toString(),
                    fontFamily = LuxurySansFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = CrimsonBright,
                    modifier = Modifier.testTag("kharcha_total_text")
                )
            }
        }
    }
}

@Composable
fun DottedLeaderLine(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(2.dp)) {
        drawLine(
            color = GoldDim.copy(alpha = 0.65f),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
        )
    }
}

@Composable
fun SummaryCard(
    totalCash: Int,
    totalKharcha: Int,
    balance: Int,
    isSummaryVisible: Boolean,
    onToggleVisibility: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardBackgroundBrush)
            .border(1.dp, GoldFrameBrush, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.58f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(GoldBorderSubtle.copy(alpha = 0.7f))
                    )
                    Text(
                        text = stringResource(R.string.title_summary),
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(GoldBorderSubtle.copy(alpha = 0.7f))
                    )
                }

                Surface(
                    onClick = onToggleVisibility,
                    shape = RoundedCornerShape(14.dp),
                    color = GoldBadgeBg,
                    border = BorderStroke(1.dp, GoldBorderSubtle),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_summary_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSummaryVisible) {
                                Icons.Default.Visibility
                            } else {
                                Icons.Default.VisibilityOff
                            },
                            contentDescription = stringResource(R.string.cd_toggle_summary),
                            tint = GoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.btn_show_hide),
                            color = TextWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SummaryStatColumn(
                    icon = Icons.Default.Payments,
                    iconTint = EmeraldCash,
                    badgeBg = EmeraldCash.copy(alpha = 0.16f),
                    label = stringResource(R.string.label_cash),
                    value = if (isSummaryVisible) "₹ $totalCash" else "••••",
                    valueColor = EmeraldCash,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.75f)
                        .background(GoldDim.copy(alpha = 0.45f))
                )

                SummaryStatColumn(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    iconTint = CrimsonBright,
                    badgeBg = CrimsonBright.copy(alpha = 0.16f),
                    label = stringResource(R.string.label_kharcha),
                    value = if (isSummaryVisible) totalKharcha.toString() else "••••",
                    valueColor = CrimsonBright,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.75f)
                        .background(GoldDim.copy(alpha = 0.45f))
                )

                SummaryStatColumn(
                    icon = Icons.Default.Balance,
                    iconTint = GoldBright,
                    badgeBg = GoldBright.copy(alpha = 0.15f),
                    label = stringResource(R.string.label_balance),
                    value = if (isSummaryVisible) balance.toString() else "••••",
                    valueColor = if (balance >= 0) GoldBright else AmberBalance,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryStatColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    badgeBg: Color,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(0.8.dp, iconTint.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = LuxurySansFont,
            fontSize = 11.5.sp,
            color = TextSecondary
        )
        Text(
            text = value,
            fontFamily = LuxurySansFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
fun BottomActionsAndFooter(
    isExporting: Boolean,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onWebsiteClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onShareClick,
                enabled = !isExporting,
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, GoldBright),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("share_image_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GoldButtonBrush)
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = ObsidianBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Image",
                        color = ObsidianBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }

            Surface(
                onClick = onDownloadClick,
                enabled = !isExporting,
                shape = RoundedCornerShape(14.dp),
                color = GoldBadgeBg,
                border = BorderStroke(1.2.dp, GoldBright),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("download_image_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Download PNG",
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        GoldGlowDivider(modifier = Modifier.fillMaxWidth(0.7f))
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .minimumInteractiveComponentSize()
                .clickable(onClick = onWebsiteClick)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("footer_website_link"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = GoldRich,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.footer_website),
                color = GoldBright,
                fontFamily = LuxurySansFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp
            )
        }
    }
}
