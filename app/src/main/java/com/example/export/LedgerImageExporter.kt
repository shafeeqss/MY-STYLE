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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object LedgerImageExporter {

    private const val CANVAS_WIDTH = 1080
    private const val BASE_HEIGHT = 1580

    fun renderLedgerBitmap(context: Context, ledger: DailyLedger): Bitmap {
        val extraRows = (ledger.kharchaItems.size - 4).coerceAtLeast(0)
        val canvasHeight = BASE_HEIGHT + extraRows * 74
        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val serifTypeface = ResourcesCompat.getFont(context, R.font.playfair_display)
            ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            ?: Typeface.SANS_SERIF

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Background + Ambient Gold Glow
        canvas.drawColor(AndroidColor.parseColor("#050505"))
        paint.shader = RadialGradient(
            CANVAS_WIDTH * 0.5f, 220f, 700f,
            intArrayOf(
                AndroidColor.parseColor("#33B68B33"),
                AndroidColor.parseColor("#00050505")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, CANVAS_WIDTH.toFloat(), canvasHeight.toFloat(), paint)
        paint.shader = null

        // Outer luxury gold frame
        val frameRect = RectF(28f, 28f, CANVAS_WIDTH - 28f, canvasHeight - 28f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3.5f
        paint.shader = LinearGradient(
            0f, 0f, CANVAS_WIDTH.toFloat(), canvasHeight.toFloat(),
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

        // Gold divider line under header
        drawGlowDivider(canvas, 226f, 64f, CANVAS_WIDTH - 64f)

        // 3. Title: Hisaab Kitaab + DAILY SALES & EXPENSE LEDGER
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        paint.textSize = 68f
        paint.textAlign = Paint.Align.CENTER
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Hisaab Kitaab", CANVAS_WIDTH / 2f, 304f, paint)

        // Subtitle lines + diamond
        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 23f
        paint.letterSpacing = 0.14f
        paint.color = AndroidColor.parseColor("#B3AA99")
        canvas.drawText("DAILY SALES & EXPENSE LEDGER", CANVAS_WIDTH / 2f, 352f, paint)
        paint.letterSpacing = 0f

        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#8E6E2E")
        canvas.drawLine(82f, 344f, 240f, 344f, paint)
        canvas.drawLine(CANVAS_WIDTH - 240f, 344f, CANVAS_WIDTH - 82f, 344f, paint)

        // 4. Salesman Card
        val salesmanRect = RectF(64f, 384f, CANVAS_WIDTH - 64f, 540f)
        drawLuxuryCard(canvas, salesmanRect, 26f)

        // Avatar Circle
        val avatarCx = 132f
        val avatarCy = 462f
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#1D160B")
        canvas.drawCircle(avatarCx, avatarCy, 44f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(avatarCx, avatarCy, 44f, paint)
        // Simple person glyph inside avatar
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawCircle(avatarCx, avatarCy - 12f, 13f, paint)
        val bodyPath = Path().apply {
            addArc(RectF(avatarCx - 24f, avatarCy + 4f, avatarCx + 24f, avatarCy + 38f), 180f, 180f)
        }
        canvas.drawPath(bodyPath, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 24f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawText("Salesman", 200f, 442f, paint)

        paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        paint.textSize = 36f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText(ledger.salesmanName.ifBlank { "Salesman Name" }, 200f, 492f, paint)

        // Join Time & Date on right side of Salesman Card
        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 21f
        paint.color = AndroidColor.parseColor("#9C8F78")
        canvas.drawText("Join Time", 680f, 428f, paint)
        paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText(ledger.joinTime, 680f, 458f, paint)

        paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
        paint.textSize = 21f
        paint.color = AndroidColor.parseColor("#9C8F78")
        canvas.drawText("Date", 680f, 492f, paint)
        paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText(ledger.displayDate, 680f, 522f, paint)

        // 5. Middle Two-Column Cards
        val middleTop = 568f
        val rowCount = maxOf(8, ledger.kharchaItems.size + 1)
        val middleHeight = 190f + rowCount * 62f
        val middleBottom = middleTop + middleHeight
        val leftCardRect = RectF(64f, middleTop, 528f, middleBottom)
        val rightCardRect = RectF(552f, middleTop, CANVAS_WIDTH - 64f, middleBottom)

        drawLuxuryCard(canvas, leftCardRect, 24f)
        drawLuxuryCard(canvas, rightCardRect, 24f)

        // Cash Count Header
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        paint.textSize = 36f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Cash Count", 148f, middleTop + 62f, paint)
        drawCoinStackBadge(canvas, 108f, middleTop + 50f)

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

        var yCursor = middleTop + 122f
        cashRows.forEach { (denom, mult, value) ->
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            paint.textSize = 27f
            paint.color = AndroidColor.parseColor("#F6F2EA")
            canvas.drawText(denom, 92f, yCursor, paint)

            paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            paint.textSize = 24f
            paint.color = if (denom == "Coin" || denom == "Other") {
                AndroidColor.parseColor("#D4AF37")
            } else {
                AndroidColor.parseColor("#B3AA99")
            }
            canvas.drawText(mult, 178f, yCursor, paint)

            // Dotted line
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = AndroidColor.parseColor("#4D422E")
            paint.pathEffect = DashPathEffect(floatArrayOf(4f, 8f), 0f)
            canvas.drawLine(250f, yCursor - 6f, 405f, yCursor - 6f, paint)
            paint.pathEffect = null

            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            paint.textSize = 28f
            paint.color = AndroidColor.parseColor("#F3D078")
            canvas.drawText(value, 500f, yCursor, paint)

            yCursor += 60f
        }

        // Cash Total Bar
        val cashTotalRect = RectF(82f, middleBottom - 86f, 510f, middleBottom - 18f)
        drawTintedTotalBar(
            canvas,
            cashTotalRect,
            AndroidColor.parseColor("#231C0F"),
            AndroidColor.parseColor("#352812"),
            AndroidColor.parseColor("#9C7B32")
        )
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        paint.textSize = 30f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Total", 104f, middleBottom - 41f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 38f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("₹ ${ledger.totalCash}", 490f, middleBottom - 39f, paint)

        // Aaj Ka Kharcha Header
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        paint.textSize = 32f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Aaj Ka", 648f, middleTop + 48f, paint)
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Kharcha", 648f, middleTop + 82f, paint)
        drawReceiptBadge(canvas, 600f, middleTop + 54f)

        var kCursor = middleTop + 132f
        if (ledger.kharchaItems.isEmpty()) {
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            paint.textSize = 25f
            paint.color = AndroidColor.parseColor("#7D7465")
            canvas.drawText("No expenses added", (rightCardRect.left + rightCardRect.right) / 2f, kCursor + 60f, paint)
        } else {
            ledger.kharchaItems.forEach { item ->
                paint.style = Paint.Style.FILL
                paint.textAlign = Paint.Align.LEFT
                paint.typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
                paint.textSize = 27f
                paint.color = AndroidColor.parseColor("#F6F2EA")
                canvas.drawText("• ${item.title}", 580f, kCursor, paint)

                paint.textAlign = Paint.Align.RIGHT
                paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
                paint.textSize = 30f
                paint.color = AndroidColor.parseColor("#FF5252")
                canvas.drawText("- ${item.amount}", rightCardRect.right - 26f, kCursor, paint)

                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                paint.color = AndroidColor.parseColor("#33FFFFFF")
                canvas.drawLine(580f, kCursor + 18f, rightCardRect.right - 26f, kCursor + 18f, paint)
                kCursor += 68f
            }
        }

        // Kharcha Total Bar
        val kharchaTotalRect = RectF(570f, middleBottom - 86f, rightCardRect.right - 18f, middleBottom - 18f)
        drawTintedTotalBar(
            canvas,
            kharchaTotalRect,
            AndroidColor.parseColor("#241010"),
            AndroidColor.parseColor("#351616"),
            AndroidColor.parseColor("#8A3A3A")
        )
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        paint.textSize = 30f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("Total", 592f, middleBottom - 41f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 38f
        paint.color = AndroidColor.parseColor("#FF5252")
        canvas.drawText("₹ ${ledger.totalKharcha}", rightCardRect.right - 36f, middleBottom - 39f, paint)

        // 6. Summary Card
        val summaryTop = middleBottom + 28f
        val summaryBottom = summaryTop + 216f
        val summaryRect = RectF(64f, summaryTop, CANVAS_WIDTH - 64f, summaryBottom)
        drawLuxuryCard(canvas, summaryRect, 26f)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        paint.textSize = 36f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Summary", CANVAS_WIDTH / 2f, summaryTop + 50f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = AndroidColor.parseColor("#7D5F24")
        canvas.drawLine(140f, summaryTop + 39f, 410f, summaryTop + 39f, paint)
        canvas.drawLine(CANVAS_WIDTH - 410f, summaryTop + 39f, CANVAS_WIDTH - 140f, summaryTop + 39f, paint)

        // Vertical separators
        canvas.drawLine(378f, summaryTop + 76f, 378f, summaryBottom - 28f, paint)
        canvas.drawLine(702f, summaryTop + 76f, 702f, summaryBottom - 28f, paint)

        // Summary 3 columns
        drawSummaryCol(
            canvas = canvas,
            centerX = 220f,
            labelY = summaryTop + 116f,
            valueY = summaryTop + 174f,
            label = "Cash",
            value = "₹ ${ledger.totalCash}",
            valueColor = AndroidColor.parseColor("#5AD068"),
            sans = sansTypeface
        )
        drawSummaryCol(
            canvas = canvas,
            centerX = 540f,
            labelY = summaryTop + 116f,
            valueY = summaryTop + 174f,
            label = "Kharcha",
            value = "${ledger.totalKharcha}",
            valueColor = AndroidColor.parseColor("#FF5252"),
            sans = sansTypeface
        )
        drawSummaryCol(
            canvas = canvas,
            centerX = 860f,
            labelY = summaryTop + 116f,
            valueY = summaryTop + 174f,
            label = "Balance",
            value = "${ledger.balance}",
            valueColor = if (ledger.balance >= 0) AndroidColor.parseColor("#F3D078") else AndroidColor.parseColor("#E68A3E"),
            sans = sansTypeface
        )

        // 7. Footer
        val footerDividerY = summaryBottom + 42f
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

    private fun drawHeader(canvas: Canvas, serif: Typeface, sans: Typeface) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val logoCx = 148f
        val logoCy = 128f

        // Gold outer ring
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#110E09")
        canvas.drawCircle(logoCx, logoCy, 64f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4.5f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawCircle(logoCx, logoCy, 64f, paint)

        // Inner white border ring + red badge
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
        canvas.drawText("MULTI BRAND FOOTWEAR", logoCx, logoCy + 22f, paint)

        // Center "My Style"
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(serif, Typeface.BOLD)
        paint.textSize = 72f
        paint.color = AndroidColor.parseColor("#F6F2EA")
        canvas.drawText("My", 438f, 128f, paint)
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("Style", 596f, 128f, paint)

        // Below "Footwear"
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
        canvas.drawCircle(cx, cy, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(cx, cy, 24f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 24f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("₹", cx, cy + 8f, paint)
    }

    private fun drawReceiptBadge(canvas: Canvas, cx: Float, cy: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.FILL
        paint.color = AndroidColor.parseColor("#2A2111")
        canvas.drawCircle(cx, cy, 24f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#D4AF37")
        canvas.drawCircle(cx, cy, 24f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 22f
        paint.color = AndroidColor.parseColor("#F3D078")
        canvas.drawText("≡", cx, cy + 8f, paint)
    }

    private fun drawSummaryCol(
        canvas: Canvas,
        centerX: Float,
        labelY: Float,
        valueY: Float,
        label: String,
        value: String,
        valueColor: Int,
        sans: Typeface
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(sans, Typeface.NORMAL)
        paint.textSize = 24f
        paint.color = AndroidColor.parseColor("#B3AA99")
        canvas.drawText(label, centerX, labelY, paint)

        paint.typeface = Typeface.create(sans, Typeface.BOLD)
        paint.textSize = 42f
        paint.color = valueColor
        canvas.drawText(value, centerX, valueY, paint)
    }

    suspend fun renderLedgerPngBytes(context: Context, ledger: DailyLedger): ByteArray =
        withContext(Dispatchers.IO) {
            val bitmap = renderLedgerBitmap(context, ledger)
            try {
                java.io.ByteArrayOutputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    stream.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }

    suspend fun renderFirestoreSafeBase64(context: Context, ledger: DailyLedger): String =
        withContext(Dispatchers.IO) {
            val fullBitmap = renderLedgerBitmap(context, ledger)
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
                // Compact JPEG fallback only if PNG still exceeds Firestore safety threshold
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

    suspend fun saveInternalSnapshot(context: Context, ledger: DailyLedger): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "hisaab_snapshots").apply { mkdirs() }
            val file = File(dir, "hisaab_${ledger.dateKey}.png")
            val bitmap = renderLedgerBitmap(context, ledger)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            file.absolutePath
        }

    suspend fun createShareUri(context: Context, ledger: DailyLedger): Uri =
        withContext(Dispatchers.IO) {
            val shareDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val file = File(shareDir, "MyStyle_Hisaab_${ledger.dateKey}.png")
            val bitmap = renderLedgerBitmap(context, ledger)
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

    suspend fun saveToGallery(context: Context, ledger: DailyLedger): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderLedgerBitmap(context, ledger)
                val filename = "MyStyle_Hisaab_${ledger.dateKey}_${System.currentTimeMillis() % 10000}.png"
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

    fun launchShareIntent(context: Context, uri: Uri, ledger: DailyLedger) {
        val shareText = "My Style Footwear - Hisaab Kitaab (${ledger.displayDate})\n" +
            "Salesman: ${ledger.salesmanName}\n" +
            "Cash: ₹${ledger.totalCash} | Kharcha: ₹${ledger.totalKharcha} | Balance: ₹${ledger.balance}"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Hisaab Image")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
