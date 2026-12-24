package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DailyReportEntity
import com.example.ui.theme.AmberBalance
import com.example.ui.theme.CardBackgroundBrush
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldCash
import com.example.ui.theme.GoldBadgeBg
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDim
import com.example.ui.theme.GoldFrameBrush
import com.example.ui.theme.GoldRich
import com.example.ui.theme.LuxurySansFont
import com.example.ui.theme.LuxurySerifFont
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextWhite

@Composable
fun HistoryScreen(
    reports: List<DailyReportEntity>,
    currentDateKey: String,
    loadThumbnail: (DailyReportEntity, (Bitmap) -> Unit) -> Unit,
    onClose: () -> Unit,
    onSelectReportToView: (DailyReportEntity) -> Unit,
    onLoadReportInEditor: (DailyReportEntity) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("history_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = GoldBright
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.title_history),
                        fontFamily = LuxurySerifFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        color = GoldBright
                    )
                    Text(
                        text = stringResource(R.string.subtitle_history),
                        fontFamily = LuxurySansFont,
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            if (reports.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = GoldDim,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_history),
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reports, key = { it.dateKey }) { item ->
                        HistoryReportCard(
                            report = item,
                            isCurrent = item.dateKey == currentDateKey,
                            loadThumbnail = loadThumbnail,
                            onViewImage = { onSelectReportToView(item) },
                            onEditInLedger = { onLoadReportInEditor(item) },
                            onDelete = { onDeleteReport(item.dateKey) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryReportCard(
    report: DailyReportEntity,
    isCurrent: Boolean,
    loadThumbnail: (DailyReportEntity, (Bitmap) -> Unit) -> Unit,
    onViewImage: () -> Unit,
    onEditInLedger: () -> Unit,
    onDelete: () -> Unit
) {
    var thumbnailBitmap by remember(report.snapshotPath, report.imageBase64, report.updatedAt) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(report.snapshotPath, report.imageBase64, report.updatedAt) {
        loadThumbnail(report) { bmp ->
            thumbnailBitmap = bmp
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackgroundBrush)
            .border(
                width = if (isCurrent) 1.5.dp else 1.dp,
                brush = GoldFrameBrush,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onViewImage)
            .padding(12.dp)
            .testTag("history_item_${report.dateKey}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(106.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianBlack)
                .border(1.dp, GoldBorderSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumbnailBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Hisaab preview for ${report.displayDate}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = GoldRich,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = report.displayDate,
                    fontFamily = LuxurySerifFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = GoldBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (report.imageBase64.isNotBlank()) {
                        Text(
                            text = "SAVED PNG",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldCash,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldCash.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    if (isCurrent) {
                        Text(
                            text = "ACTIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianBlack,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(GoldBright)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = report.salesmanSummary,
                fontSize = 13.sp,
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text("Cash", fontSize = 10.sp, color = TextMuted)
                    Text(
                        "₹${report.totalCash}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldCash
                    )
                }
                Column {
                    Text("Kharcha", fontSize = 10.sp, color = TextMuted)
                    Text(
                        "${report.totalKharcha}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonBright
                    )
                }
                Column {
                    Text("Balance", fontSize = 10.sp, color = TextMuted)
                    Text(
                        "${report.balance}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (report.balance >= 0) GoldBright else AmberBalance
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onEditInLedger,
                    shape = RoundedCornerShape(8.dp),
                    color = GoldBadgeBg,
                    border = BorderStroke(1.dp, GoldBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Load", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete saved ledger",
                        tint = CrimsonSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FullHisaabImageDialog(
    report: DailyReportEntity,
    loadBitmap: (DailyReportEntity, (Bitmap) -> Unit) -> Unit,
    onShare: (DailyReportEntity) -> Unit,
    onDownload: (DailyReportEntity) -> Unit,
    onOpenInEditor: (DailyReportEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var previewBitmap by remember(report.dateKey, report.updatedAt) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(report.dateKey, report.updatedAt) {
        loadBitmap(report) { bmp ->
            previewBitmap = bmp
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = report.displayDate,
                            fontFamily = LuxurySerifFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = GoldBright
                        )
                        Text(
                            text = report.salesmanSummary,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close preview",
                            tint = GoldBright
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Full Hisaab image for ${report.displayDate}",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, GoldBorderSubtle, RoundedCornerShape(14.dp))
                        )
                    } else {
                        Text("Rendering Hisaab image...", color = GoldRich, fontSize = 14.sp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardElevated)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onShare(report) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { onDownload(report) },
                        border = BorderStroke(1.dp, GoldBright),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Download", color = GoldBright, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { onOpenInEditor(report) },
                        border = BorderStroke(1.dp, GoldBorderSubtle),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            tint = TextWhite,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", color = TextWhite, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
