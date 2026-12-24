package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.MyStyleBill
import com.example.data.formatMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object BillImageExporter {

    private const val CANVAS_WIDTH = 1080

    fun renderBillBitmap(context: Context, bill: MyStyleBill): Bitmap {
        val items = bill.items
        val headerHeight = 470f
        val metaHeight = 164f
        val tableHeaderHeight = 70f
        val rowHeight = 62f
        val itemsHeight = (items.size.coerceAtLeast(1)) * rowHeight + 24f
        val totalsHeight = 315f
        val barcodeAndFooterHeight = 440f

        val totalHeight = (
            headerHeight +
                metaHeight +
                tableHeaderHeight +
                itemsHeight +
                totalsHeight +
                barcodeAndFooterHeight
            ).toInt().coerceAtLeast(1480)

        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Pure crisp thermal receipt white background
        canvas.drawColor(AndroidColor.WHITE)

        // Subtle outer border for clean white paper framing
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#E5E5E5")
        canvas.drawRect(14f, 14f, CANVAS_WIDTH - 14f, totalHeight - 14f, paint)

        val leftPad = 56f
        val rightPad = CANVAS_WIDTH - 56f

        // 1. Attached B&W "my style" Logo centered at top + MULTIBRAND FOOTWEAR
        drawMyStyleBillLogo(context, canvas, CANVAS_WIDTH / 2f, 44f)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        paint.textSize = 33f
        paint.letterSpacing = 0.08f
        paint.color = AndroidColor.parseColor("#222222")
        canvas.drawText("MULTIBRAND FOOTWEAR", CANVAS_WIDTH / 2f, 294f, paint)
        paint.letterSpacing = 0f

        // *** Cash Memo*** flanked by horizontal hairlines
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#444444")
        canvas.drawLine(leftPad, 344f, CANVAS_WIDTH / 2f - 195f, 344f, paint)
        canvas.drawLine(CANVAS_WIDTH / 2f + 195f, 344f, rightPad, 344f, paint)

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 36f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawText("*** Cash Memo***", CANVAS_WIDTH / 2f, 356f, paint)

        // Store Address
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 31f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawText("No : 73, Udumalai Road, Pollachi-642001", CANVAS_WIDTH / 2f, 424f, paint)

        // 2. Metadata block (BNo left, GSTIN right | Date left, Time right | Mobile below)
        var y = 486f
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 29f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawText("BNo : ${bill.bNo}", leftPad, y, paint)

        paint.textAlign = Paint.Align.RIGHT
        val gstinDisplay = if (bill.gstin.isBlank()) "GSTIN -" else "GSTIN - ${bill.gstin}"
        canvas.drawText(gstinDisplay, rightPad, y, paint)

        y += 50f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Date : ${bill.date}", leftPad, y, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Time : ${bill.time}", rightPad, y, paint)

        y += 50f
        paint.textAlign = Paint.Align.LEFT
        val mobileText = if (bill.mobile.isBlank()) "Mobile :" else "Mobile : ${bill.mobile}"
        canvas.drawText(mobileText, leftPad, y, paint)

        // 3. Item Table Header
        y += 40f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawLine(leftPad, y, rightPad, y, paint)

        y += 44f
        val colSNo = leftPad + 6f
        val colItem = leftPad + 98f
        val colSm = leftPad + 430f
        val colQty = leftPad + 528f
        val colMrp = rightPad - 245f
        val colDisc = rightPad - 132f
        val colAmt = rightPad - 4f

        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#111111")

        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("S.No", colSNo, y, paint)
        canvas.drawText("Item Particulars", colItem, y, paint)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Sm", colSm, y, paint)
        canvas.drawText("Qty", colQty, y, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Mrp", colMrp, y, paint)
        canvas.drawText("Disc", colDisc, y, paint)
        canvas.drawText("Amount", colAmt, y, paint)

        y += 22f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        canvas.drawLine(leftPad, y, rightPad, y, paint)

        // 4. Item Rows
        y += 46f
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 27f
        paint.color = AndroidColor.parseColor("#111111")

        if (items.isEmpty()) {
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("No items", CANVAS_WIDTH / 2f, y, paint)
            y += rowHeight
        } else {
            items.forEachIndexed { idx, item ->
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("${idx + 1}", colSNo + 14f, y, paint)
                val nameText = if (item.particulars.length > 18) {
                    item.particulars.take(17) + "…"
                } else {
                    item.particulars
                }
                canvas.drawText(nameText, colItem, y, paint)

                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(item.size.ifBlank { "-" }, colSm, y, paint)
                canvas.drawText(item.qty.toString(), colQty, y, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(formatMoney(item.mrp), colMrp, y, paint)
                canvas.drawText(formatMoney(item.disc), colDisc, y, paint)
                canvas.drawText(formatMoney(item.amount), colAmt, y, paint)

                y += rowHeight
            }
        }

        // 5. Total Row + Double Line
        y += 6f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawLine(leftPad, y, rightPad, y, paint)

        y += 48f
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 35f
        paint.color = AndroidColor.parseColor("#111111")
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Total :", leftPad, y, paint)

        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(bill.totalQty.toString(), colQty, y, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(formatMoney(bill.payableAmount), colAmt, y, paint)

        y += 24f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        canvas.drawLine(leftPad, y, rightPad, y, paint)
        canvas.drawLine(leftPad, y + 6f, rightPad, y + 6f, paint)

        // 6. Centered Summary Values (Only active Cash->Net Value OR GPay->Card Value; no Payment line)
        val centerX = CANVAS_WIDTH / 2f
        val isGPay = bill.paymentMethod == com.example.data.BillPaymentMethod.GPAY

        y += 58f
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 31f
        canvas.drawText("Basic Value : ${formatMoney(bill.basicValue)}", centerX, y, paint)

        y += 50f
        canvas.drawText("Discount : ${formatMoney(bill.discount)}", centerX, y, paint)

        y += 60f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 42f
        if (isGPay) {
            canvas.drawText("Card Value : ${formatMoney(bill.cardValue)}", centerX, y, paint)
        } else {
            canvas.drawText("Net Value : ${formatMoney(bill.netValue)}", centerX, y, paint)
        }

        y += 34f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = AndroidColor.parseColor("#333333")
        canvas.drawLine(leftPad, y, rightPad, y, paint)

        // 7. Barcode + BNo label
        y += 28f
        drawDeterministicBarcode(
            canvas = canvas,
            value = bill.bNo.ifBlank { "/CM5396" },
            centerX = CANVAS_WIDTH / 2f,
            topY = y,
            width = 410f,
            height = 128f
        )

        y += 176f
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 42f
        paint.color = AndroidColor.parseColor("#111111")
        canvas.drawText(bill.bNo.ifBlank { "/CM5396" }, CANVAS_WIDTH / 2f, y, paint)

        // 8. Footer Warranty & Exchange Rules
        y += 54f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 25f
        paint.color = AndroidColor.parseColor("#1A1A1A")
        canvas.drawText("*No Exchange on Discount Items *No Warranty for", CANVAS_WIDTH / 2f, y, paint)
        y += 34f
        canvas.drawText("Discount Items*", CANVAS_WIDTH / 2f, y, paint)
        y += 36f
        canvas.drawText("*Warranty Must Be Claimed at the Shop with Bill", CANVAS_WIDTH / 2f, y, paint)
        y += 36f
        canvas.drawText("* No Cash Refund", CANVAS_WIDTH / 2f, y, paint)

        return bitmap
    }

    private fun drawMyStyleBillLogo(
        context: Context,
        canvas: Canvas,
        centerX: Float,
        topY: Float
    ) {
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.my_style_bill_logo)
        if (logoBitmap != null) {
            try {
                val targetW = 560f
                val aspect = logoBitmap.height.toFloat() / logoBitmap.width.coerceAtLeast(1).toFloat()
                val targetH = (targetW * aspect).coerceAtMost(210f)
                val left = centerX - targetW / 2f
                val destRect = RectF(left, topY, left + targetW, topY + targetH)
                val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(logoBitmap, null, destRect, logoPaint)
            } finally {
                logoBitmap.recycle()
            }
        }
    }

    private fun drawDeterministicBarcode(
        canvas: Canvas,
        value: String,
        centerX: Float,
        topY: Float,
        width: Float,
        height: Float
    ) {
        val bars = buildBarcodePattern(value)
        val totalModules = bars.sum().coerceAtLeast(1)
        val moduleWidth = width / totalModules.toFloat()
        var x = centerX - width / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = AndroidColor.parseColor("#0A0A0A")
        }
        bars.forEachIndexed { index, units ->
            val w = units * moduleWidth
            if (index % 2 == 0) {
                canvas.drawRect(x, topY, x + w, topY + height, paint)
            }
            x += w
        }
    }

    fun buildBarcodePattern(value: String): List<Int> {
        val seedText = value.ifBlank { "/CM5396" }
        val pattern = mutableListOf(2, 1, 1, 2, 1, 2) // Start guard
        seedText.forEach { ch ->
            val code = ch.code
            val b1 = (code % 3) + 1
            val s1 = ((code / 3) % 2) + 1
            val b2 = ((code / 7) % 3) + 1
            val s2 = ((code / 11) % 2) + 1
            val b3 = ((code / 17) % 2) + 1
            val s3 = 1
            pattern.addAll(listOf(b1, s1, b2, s2, b3, s3))
        }
        pattern.addAll(listOf(2, 1, 1, 1, 2)) // Stop guard
        return pattern
    }

    suspend fun renderFirestoreSafeBase64(context: Context, bill: MyStyleBill): String = withContext(Dispatchers.IO) {
        val fullBitmap = renderBillBitmap(context, bill)
        try {
            val widths = listOf(720, 560, 440)
            for (targetWidth in widths) {
                val targetHeight = (fullBitmap.height * (targetWidth.toFloat() / fullBitmap.width)).toInt()
                    .coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(fullBitmap, targetWidth, targetHeight, true)
                val pngBytes = try {
                    ByteArrayOutputStream().use { stream ->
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
                600,
                (fullBitmap.height * (600f / fullBitmap.width)).toInt().coerceAtLeast(1),
                true
            )
            val jpgBytes = try {
                ByteArrayOutputStream().use { stream ->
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

    suspend fun saveSnapshotBytes(context: Context, billId: String, bytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "bill_snapshots").apply { mkdirs() }
            val file = File(dir, "bill_$billId.png")
            FileOutputStream(file).use { out ->
                out.write(bytes)
            }
            file.absolutePath
        }

    suspend fun saveInternalSnapshot(context: Context, bill: MyStyleBill): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "bill_snapshots").apply { mkdirs() }
            val file = File(dir, "bill_${bill.id}.png")
            val bitmap = renderBillBitmap(context, bill)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            file.absolutePath
        }

    suspend fun createShareUri(context: Context, bill: MyStyleBill): Uri =
        withContext(Dispatchers.IO) {
            val shareDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val safeBNo = bill.bNo.replace("/", "_").replace(" ", "")
            val file = File(shareDir, "MyStyle_Bill_${safeBNo}_${bill.id.take(6)}.png")
            val bitmap = renderBillBitmap(context, bill)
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

    suspend fun saveToGallery(context: Context, bill: MyStyleBill): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderBillBitmap(context, bill)
                val safeBNo = bill.bNo.replace("/", "").replace(" ", "_")
                val filename = "MyStyle_Bill_${safeBNo}_${System.currentTimeMillis() % 10000}.png"
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                            put(
                                MediaStore.Images.Media.RELATIVE_PATH,
                                Environment.DIRECTORY_PICTURES + "/MyStyleBills"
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
                            "MyStyleBills"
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

    fun launchShareImageIntent(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Bill Image")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
