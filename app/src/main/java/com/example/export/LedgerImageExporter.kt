package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.DailyLedger
import com.example.data.DayType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LedgerImageExporter {

    private const val CANVAS_WIDTH = 1080

    fun renderMultiSalesmanBitmap(
        context: Context,
        dateKey: String,
        salesmanLedgers: List<DailyLedger>
    ): Bitmap {
        val entries = if (salesmanLedgers.isNotEmpty()) {
            salesmanLedgers
        } else {
            listOf(DailyLedger.createEmptyLedger(dateKey = dateKey))
        }

        val combinedCashLedger = DailyLedger(
            entryKey = "combined_$dateKey",
            dateKey = dateKey,
            displayDate = entries.first().displayDate,
            salesmanId = "combined",
            salesmanName = "",
            joinTime = "",
            dayType = DayType.FULL,
            count500 = entries.sumOf { it.count500 },
            count200 = entries.sumOf { it.count200 },
            count100 = entries.sumOf { it.count100 },
            count50 = entries.sumOf { it.count50 },
            count20 = entries.sumOf { it.count20 },
            count10 = entries.sumOf { it.count10 },
            coinAmount = entries.sumOf { it.coinAmount },
            otherAmount = entries.sumOf { it.otherAmount },
            kharchaItems = entries.flatMap { it.kharchaItems }
        )

        val serifTypeface = ResourcesCompat.getFont(context, R.font.playfair_display)
            ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            ?: Typeface.SANS_SERIF

        // Calculate dynamic height cleanly before creating bitmap
        val headerAndTitleHeight = 376f
        val salesmanPairs = entries.chunked(2)
        val salesmanRowHeight = 204f
        val salesmanRowGap = 18f
        val allSalesmenHeight =
            salesmanPairs.size * salesmanRowHeight + (salesmanPairs.size - 1).coerceAtLeast(0) * salesmanRowGap

        val cashHeight = 660f
        val kharchaContentHeight = 220f + combinedCashLedger.kharchaItems.size.coerceAtLeast(4) * 58f
        val mainGridHeight = maxOf(cashHeight, kharchaContentHeight)
        val footerHeight = 136f

        val totalHeight = (
            headerAndTitleHeight +
                allSalesmenHeight +
                24f +
                mainGridHeight +
                footerHeight
            ).toInt().coerceAtLeast(1380)

        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Background + Ambient Gold Glow
        canvas.drawColor(AndroidColor.parseColor("#050505"))
        paint.shader = RadialGradient(
            CANVAS_WIDTH * 0.5f, 220f, 760f,
            intArrayOf(
                AndroidColor.parseColor("#33B68B33"),
                AndroidColor.parseColor("#00050505")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, CANVAS_WIDTH.toFloat(), totalHeight.toFloat(), paint)
        paint.shader = null

        // Outer luxury gold frame
        val frameRect = RectF(28f, 28f, CANVAS_WIDTH - 28f, totalHeight - 28f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3.5f
        paint.shader = LinearGradient(
            0f, 0f, CANVAS_WIDTH.toFloat(), totalHeight.toFloat(),
            intArrayOf(
                AndroidColor.parseColor("#7D5F24"),
                AndroidColor.parseColor("#F3D078"),
                AndroidColor.parseColor("#A68438"),
                AndroidColor.parseColor("#F3D078"),
                AndroidColor.parseColor("#7D5F24")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(frameRect, 42f, 42f, paint)
        paint.shader = null

        // 2. Top Header
        drawHeader(canvas, serifTypeface, sansTypeface)
        drawGlowDivider(canvas, 226f, 64f, CANVAS_WIDTH - 64f)

        // 3. Title: Hisaab Kitaab + DAILY SALES & EXPENSE LEDGER
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        paint.textSize = 68f
        paint.textAlign = Paint.Align.CENTER
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Hisaab Kitaab", CANVAS_WIDTH / 2f, 300f, paint)

        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 23f
        paint.letterSpacing = 0.14f
        paint.color = AndroidColor.parseColor("#B3AA99")
        canvas.drawText("DAILY SALES & EXPENSE LEDGER", CANVAS_WIDTH / 2f, 346f, paint)
        paint.letterSpacing = 0f

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#8E6E2E")
        canvas.drawLine(82f, 338f, 240f, 338f, paint)
        canvas.drawLine(CANVAS_WIDTH - 240f, 338f, CANVAS_WIDTH - 82f, 338f, paint)

        // 4. All Salesman Boxes at Top (Paired 2 per row or full-width if 1; NO Edit, NO Add Salesman)
        var yCursor = headerAndTitleHeight
        salesmanPairs.forEach { pair ->
            if (pair.size == 1) {
                val boxRect = RectF(64f, yCursor, CANVAS_WIDTH - 64f, yCursor + salesmanRowHeight)
                drawSalesmanSummaryBox(canvas, boxRect, pair[0], sansTypeface, compact = false)
            } else {
                val leftRect = RectF(64f, yCursor, 528f, yCursor + salesmanRowHeight)
                val rightRect = RectF(552f, yCursor, CANVAS_WIDTH - 64f, yCursor + salesmanRowHeight)
                drawSalesmanSummaryBox(canvas, leftRect, pair[0], sansTypeface, compact = true)
                drawSalesmanSummaryBox(canvas, rightRect, pair[1], sansTypeface, compact = true)
            }
            yCursor += salesmanRowHeight + salesmanRowGap
        }
        yCursor += 6f

        // 5. Only ONE Cash Count Card on Left & ONE Aaj Ka Kharcha (செலவு) Card on Right
        // NO salesman names inside Cash Count or Kharcha, NO Grand Total, NO Summary
        val cashRect = RectF(64f, yCursor, 528f, yCursor + mainGridHeight)
        val kharchaRect = RectF(552f, yCursor, CANVAS_WIDTH - 64f, yCursor + mainGridHeight)
        drawCashCountCard(canvas, cashRect, combinedCashLedger, serifTypeface, sansTypeface)
        drawKharchaCard(canvas, kharchaRect, combinedCashLedger, serifTypeface, sansTypeface)

        // 6. Footer
        val footerDividerY = cashRect.bottom + 42f
        drawGlowDivider(canvas, footerDividerY, 160f, CANVAS_WIDTH - 160f)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 27f
        paint.letterSpacing = 0.08f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("www.shafeeqss.fun", CANVAS_WIDTH / 2f, footerDividerY + 52f, paint)

        return bitmap
    }

    private fun drawSalesmanSummaryBox(
        canvas: Canvas,
        rect: RectF,
        ledger: DailyLedger,
        sans: Typeface,
        compact: Boolean
    ) {
        drawLuxuryCard(canvas, rect, 24f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Avatar circle
        val avatarCx = rect.left + (if (compact) 52f else 68f)
        val avatarCy = rect.top + 68f
        val avatarRadius = if (compact) 34f else 40f
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#1D160B")
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius, paint)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawCircle(avatarCx, avatarCy - 9f, if (compact) 10f else 12f, paint)
        val bodyW = if (compact) 18f else 22f
        val bodyPath = Path().apply {
            addArc(RectF(avatarCx - bodyW, avatarCy + 3f, avatarCx + bodyW, avatarCy + 30f), 180f, 180f)
        }
        canvas.drawPath(bodyPath, paint)

        // Salesman label + Name
        val nameX = avatarCx + avatarRadius + 16f
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sans, Typeface.NORMAL)
        paint.textSize = if (compact) 18f else 21f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawText("Salesman", nameX, rect.top + 48f, paint)

        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = if (compact) 28f else 34f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        val displayName = ledger.salesmanName.ifBlank { "HALEED" }
        val maxNameLen = if (compact) 10 else 18
        val truncatedName = if (displayName.length > maxNameLen) {
            displayName.take(maxNameLen - 1) + "…"
        } else {
            displayName
        }
        canvas.drawText(truncatedName, nameX, rect.top + 88f, paint)

        // Join Time & Date
        val metaX = if (compact) rect.left + 286f else rect.left + 510f
        paint.typeface = Typeface.create(sans, Typeface.NORMAL)
        paint.textSize = 17f
        paint.color = AndroidColor.parseColor("#9C8F78")
        canvas.drawText("Join Time", metaX, rect.top + 40f, paint)
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = if (compact) 21f else 24f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText(ledger.joinTime, metaX, rect.top + 66f, paint)

        paint.typeface = Typeface.create(sans, Typeface.NORMAL)
        paint.textSize = 17f
        paint.color = AndroidColor.parseColor("#9C8F78")
        canvas.drawText("Date", metaX, rect.top + 96f, paint)
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = if (compact) 20f else 24f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText(ledger.displayDate, metaX, rect.top + 122f, paint)

        // Half Day / Full Day Toggle Pill centered at bottom inside the box
        val toggleW = 248f
        val toggleH = 44f
        val toggleLeft = rect.centerX() - toggleW / 2f
        val toggleRight = rect.centerX() + toggleW / 2f
        val toggleTop = rect.bottom - toggleH - 18f
        val toggleRect = RectF(toggleLeft, toggleTop, toggleRight, toggleTop + toggleH)

        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#18130B")
        canvas.drawRoundRect(toggleRect, 22f, 22f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f
        paint.color = AndroidColor.parseColor("#8E6E2E")
        canvas.drawRoundRect(toggleRect, 22f, 22f, paint)

        val isHalf = ledger.dayType == DayType.HALF
        val activeHalfRect = RectF(
            if (isHalf) toggleLeft + 3f else toggleLeft + toggleW / 2f,
            toggleTop + 3f,
            if (isHalf) toggleLeft + toggleW / 2f else toggleRight - 3f,
            toggleTop + toggleH - 3f
        )
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            activeHalfRect.left, activeHalfRect.top, activeHalfRect.right, activeHalfRect.top,
            intArrayOf(AndroidColor.parseColor("#C89D3C"), AndroidColor.parseColor("#F3D078")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(activeHalfRect, 19f, 19f, paint)
        paint.shader = null

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = 19f
        paint.color = if (isHalf) AndroidColor.parseColor("#050505") else AndroidColor.parseColor("#B3AA99")
        canvas.drawText("Half Day", toggleLeft + toggleW * 0.25f, toggleTop + 29f, paint)

        paint.color = if (!isHalf) AndroidColor.parseColor("#050505") else AndroidColor.parseColor("#B3AA99")
        canvas.drawText("Full Day", toggleLeft + toggleW * 0.75f, toggleTop + 29f, paint)
    }

    private fun drawCashCountCard(
        canvas: Canvas,
        rect: RectF,
        ledger: DailyLedger,
        serif: Typeface,
        sans: Typeface
    ) {
        drawLuxuryCard(canvas, rect, 24f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        drawCoinStackBadge(canvas, rect.left + 44f, rect.top + 48f)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(serif, Typeface.BOLD)
        paint.textSize = 33f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Cash Count", rect.left + 82f, rect.top + 56f, paint)

        val cashRows = listOf(
            Triple("500", "x ${ledger.count500}", ledger.value500.toString()),
            Triple("200", "x ${ledger.count200}", ledger.value200.toString()),
            Triple("100", "x ${ledger.count100}", ledger.value100.toString()),
            Triple("50", "x ${ledger.count50}", ledger.value50.toString()),
            Triple("20", "x ${ledger.count20}", ledger.value20.toString()),
            Triple("10", "x ${ledger.count10}", ledger.value10.toString()),
            Triple("Coin", "●", ledger.coinAmount.toString()),
            Triple("Other", "+", ledger.otherAmount.toString())
        )

        var yCursor = rect.top + 116f
        val lineStart = rect.left + 178f
        val lineEnd = rect.right - 115f

        cashRows.forEach { (denom, mult, value) ->
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create(sans, Typeface.BOLD)
            paint.textSize = 24f
            paint.color = AndroidColor.parseColor("#F6F2EA")
            canvas.drawText(denom, rect.left + 26f, yCursor, paint)

            paint.typeface = Typeface.create(sans, Typeface.NORMAL)
            paint.textSize = 22f
            paint.color = if (denom == "Coin" || denom == "Other") {
                AndroidColor.parseColor("#D4AF37")
            } else {
                AndroidColor.parseColor("#B3AA99")
            }
            canvas.drawText(mult, rect.left + 108f, yCursor, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.8f
            paint.color = AndroidColor.parseColor("#4D422E")
            paint.pathEffect = DashPathEffect(floatArrayOf(4f, 8f), 0f)
            canvas.drawLine(lineStart, yCursor - 6f, lineEnd, yCursor - 6f, paint)
            paint.pathEffect = null

            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(sans, Typeface.BOLD)
            paint.textSize = 25f
            paint.color = AndroidColor.parseColor("#F3D078")
            canvas.drawText(value, rect.right - 26f, yCursor, paint)

            yCursor += 56f
        }

        // Total Cash Bar
        val totalRect = RectF(rect.left + 18f, rect.bottom - 86f, rect.right - 18f, rect.bottom - 18f)
        drawTintedTotalBar(
            canvas,
            totalRect,
            AndroidColor.parseColor("#231C0F"),
            AndroidColor.parseColor("#352812"),
            AndroidColor.parseColor("#9C7B32")
        )
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Total Cash", totalRect.left + 20f, totalRect.bottom - 23f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 34f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("₹ ${ledger.totalCash}", totalRect.right - 20f, totalRect.bottom - 21f, paint)
    }

    private fun drawKharchaCard(
        canvas: Canvas,
        rect: RectF,
        ledger: DailyLedger,
        serif: Typeface,
        sans: Typeface
    ) {
        drawLuxuryCard(canvas, rect, 24f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        drawReceiptBadge(canvas, rect.left + 40f, rect.top + 48f)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(serif, Typeface.BOLD)
        paint.textSize = 24f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Aaj Ka Kharcha", rect.left + 74f, rect.top + 55f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 22f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("(செலவு)", rect.right - 20f, rect.top + 55f, paint)

        var kCursor = rect.top + 122f
        if (ledger.kharchaItems.isEmpty()) {
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(sans, Typeface.NORMAL)
            paint.textSize = 23f
            paint.color = AndroidColor.parseColor("#7D7465")
            canvas.drawText("No expenses", rect.centerX(), rect.centerY() - 10f, paint)
        } else {
            ledger.kharchaItems.forEach { item ->
                paint.style = Paint.Style.FILL
                paint.textAlign = Paint.Align.LEFT
                paint.typeface = Typeface.create(sans, Typeface.NORMAL)
                paint.textSize = 25f
                paint.color = AndroidColor.parseColor("#F6F2EA")
                canvas.drawText("• ${item.title}", rect.left + 26f, kCursor, paint)

                paint.textAlign = Paint.Align.RIGHT
                paint.typeface = Typeface.create(sans, Typeface.BOLD)
                paint.textSize = 27f
                paint.color = AndroidColor.parseColor("#FF5252")
                canvas.drawText("- ${item.amount}", rect.right - 24f, kCursor, paint)

                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.3f
                paint.color = AndroidColor.parseColor("#33FFFFFF")
                canvas.drawLine(rect.left + 26f, kCursor + 15f, rect.right - 24f, kCursor + 15f, paint)
                kCursor += 58f
            }
        }

        // Total Kharcha Bar
        val totalRect = RectF(rect.left + 18f, rect.bottom - 86f, rect.right - 18f, rect.bottom - 18f)
        drawTintedTotalBar(
            canvas,
            totalRect,
            AndroidColor.parseColor("#241010"),
            AndroidColor.parseColor("#351616"),
            AndroidColor.parseColor("#8A3A3A")
        )
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Total Kharcha", totalRect.left + 20f, totalRect.bottom - 23f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 34f
        paint.color = AndroidColor.parseColor("#FF5252")
        canvas.drawText("₹ ${ledger.totalKharcha}", totalRect.right - 20f, totalRect.bottom - 21f, paint)
    }

    private fun drawHeader(canvas: Canvas, serif: Typeface, sans: Typeface) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val logoCx = 148f
        val logoCy = 128f

        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#110E09")
        canvas.drawCircle(logoCx, logoCy, 64f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4.5f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawCircle(logoCx, logoCy, 64f, paint)

        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#D82E26")
        canvas.drawCircle(logoCx, logoCy, 52f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = AndroidColor.WHITE
        canvas.drawCircle(logoCx, logoCy, 52f, paint)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = 23f
        paint.color = AndroidColor.WHITE
        canvas.drawText("my style", logoCx, logoCy + 4f, paint)
        paint.textSize = 8.5f
        paint.color = AndroidColor.parseColor("#FDECEC")
        canvas.drawText("FOOTWEAR", logoCx, logoCy + 22f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(serif, Typeface.BOLD)
        paint.textSize = 72f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("My", 438f, 128f, paint)
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Style", 596f, 128f, paint)

        paint.typeface = Typeface.create(sans, Typeface.NORMAL)
        paint.textSize = 24f
        paint.letterSpacing = 0.35f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawText("FOOTWEAR", 522f, 168f, paint)
        paint.letterSpacing = 0f

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#8E6E2E")
        canvas.drawLine(320f, 160f, 395f, 160f, paint)
        canvas.drawLine(645f, 160f, 725f, 160f, paint)
    }

    private fun drawGlowDivider(canvas: Canvas, y: Float, startX: Float, endX: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            shader = LinearGradient(
                startX, y, endX, y,
                intArrayOf(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.parseColor("#A68438"),
                    AndroidColor.parseColor("#F3D078"),
                    AndroidColor.parseColor("#A68438"),
                    AndroidColor.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(startX, y, endX, y, paint)
    }

    private fun drawLuxuryCard(canvas: Canvas, rect: RectF, radius: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            intArrayOf(
                AndroidColor.parseColor("#16120D"),
                AndroidColor.parseColor("#0B0907")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        paint.color = AndroidColor.parseColor("#8E6E2E")
        canvas.drawRoundRect(rect, radius, radius, paint)
    }

    private fun drawTintedTotalBar(
        canvas: Canvas,
        rect: RectF,
        startColor: Int,
        endColor: Int,
        strokeColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(startColor, endColor),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 16f, 16f, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        paint.color = strokeColor
        canvas.drawRoundRect(rect, 16f, 16f, paint)
    }

    private fun drawCoinStackBadge(canvas: Canvas, cx: Float, cy: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#2A2111")
        canvas.drawCircle(cx, cy, 22f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(cx, cy, 22f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 22f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("₹", cx, cy + 7f, paint)
    }

    private fun drawReceiptBadge(canvas: Canvas, cx: Float, cy: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#2A2111")
        canvas.drawCircle(cx, cy, 22f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(cx, cy, 22f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 20f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("≡", cx, cy + 7f, paint)
    }

    suspend fun renderFirestoreSafeBase64(
        context: Context,
        dateKey: String,
        salesmanLedgers: List<DailyLedger>
    ): String = withContext(Dispatchers.IO) {
        val fullBitmap = renderMultiSalesmanBitmap(context, dateKey, salesmanLedgers)
        try {
            val widths = listOf(720, 560, 440)
            for (targetWidth in widths) {
                val targetHeight = (fullBitmap.height * (targetWidth.toFloat() / fullBitmap.width)).toInt()
                    .coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(fullBitmap, targetWidth, targetHeight, true)
                val pngBytes = try {
                    java.io.ByteArrayOutputStream().use { stream ->
                        scaled.compress(Bitmap.CompressFormat.PNG, 100, stream)
                        stream.toByteArray()
                    }
                } finally {
                    scaled.recycle()
                }
                val base64 = android.util.Base64.encodeToString(pngBytes, android.util.Base64.NO_WRAP)
                if (base64.length <= 680_000) {
                    return@withContext base64
                }
            }
            val compact = Bitmap.createScaledBitmap(
                fullBitmap,
                640,
                (fullBitmap.height * (640f / fullBitmap.width)).toInt().coerceAtLeast(1),
                true
            )
            val jpgBytes = try {
                java.io.ByteArrayOutputStream().use { stream ->
                    compact.compress(Bitmap.CompressFormat.JPEG, 86, stream)
                    stream.toByteArray()
                }
            } finally {
                compact.recycle()
            }
            android.util.Base64.encodeToString(jpgBytes, android.util.Base64.NO_WRAP)
        } finally {
            fullBitmap.recycle()
        }
    }

    fun decodeBase64Bytes(base64: String): ByteArray? {
        if (base64.isBlank()) return null
        return try {
            android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveSnapshotBytes(context: Context, dateKey: String, pngBytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "hisaab_snapshots").apply { mkdirs() }
            val file = File(dir, "hisaab_$dateKey.png")
            FileOutputStream(file).use { out ->
                out.write(pngBytes)
            }
            file.absolutePath
        }

    suspend fun saveInternalMultiSnapshot(
        context: Context,
        dateKey: String,
        salesmanLedgers: List<DailyLedger>
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "hisaab_snapshots").apply { mkdirs() }
        val file = File(dir, "hisaab_$dateKey.png")
        val bitmap = renderMultiSalesmanBitmap(context, dateKey, salesmanLedgers)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        file.absolutePath
    }

    suspend fun createMultiShareUri(
        context: Context,
        dateKey: String,
        salesmanLedgers: List<DailyLedger>
    ): Uri = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val file = File(shareDir, "MyStyle_Hisaab_$dateKey.png")
        val bitmap = renderMultiSalesmanBitmap(context, dateKey, salesmanLedgers)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun saveMultiToGallery(
        context: Context,
        dateKey: String,
        salesmanLedgers: List<DailyLedger>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderMultiSalesmanBitmap(context, dateKey, salesmanLedgers)
            val filename = "MyStyle_Hisaab_${dateKey}_${System.currentTimeMillis() % 10000}.png"
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/MyStyleHisaab"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Failed to create MediaStore entry")
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: error("Failed to open MediaStore stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    filename
                } else {
                    @Suppress("DEPRECATION")
                    val pictures = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                        "MyStyleHisaab"
                    ).apply { mkdirs() }
                    val dest = File(pictures, filename)
                    FileOutputStream(dest).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    dest.absolutePath
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun launchShareIntent(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Hisaab Image")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
