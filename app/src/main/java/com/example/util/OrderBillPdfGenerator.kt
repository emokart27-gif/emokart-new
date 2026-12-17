package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.example.model.Order
import java.io.OutputStream
import java.util.Locale

/**
 * Generates clean, printable A4 Tax Invoice / Order Bill PDFs for EmoKart customer orders
 * using Android's built-in PdfDocument API and saves them with zero storage permissions
 * (MediaStore.Downloads on Android 10+ and SAF CreateDocument fallback on Android 7-9).
 */
object OrderBillPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val RIGHT_X = PAGE_WIDTH - MARGIN

    fun formatPercent(value: Double): String {
        val clean = kotlin.math.round(value * 100.0) / 100.0
        return if (clean % 1.0 == 0.0) clean.toInt().toString()
        else String.format(Locale.US, "%.2f", clean).trimEnd('0').trimEnd('.')
    }

    fun invoiceNumber(order: Order): String {
        val suffix = order.id.takeLast(8).uppercase(Locale.US).ifBlank { "ORDER" }
        return "INV-$suffix"
    }

    fun suggestedFileName(order: Order): String {
        val suffix = order.id.takeLast(6).uppercase(Locale.US).ifBlank { "BILL" }
        return "EmoKart_Bill_$suffix.pdf"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    fun saveBillToDownloads(context: Context, order: Order): Result<String> = runCatching {
        val fileName = suggestedFileName(order)
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create PDF file in Downloads")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                writePdfToStream(order, out)
            } ?: error("Unable to open output stream for PDF bill")

            val done = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
            fileName
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }

    fun writePdfToStream(order: Order, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val headerBgPaint = Paint().apply {
                color = Color.rgb(198, 28, 34) // EmoKart Crimson
                style = Paint.Style.FILL
            }
            val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 232, 232)
                textSize = 11f
            }
            val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 30, 34)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(45, 45, 50)
                textSize = 10.5f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(105, 105, 112)
                textSize = 9.5f
            }
            val boldRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(25, 25, 28)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val bodyRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(45, 45, 50)
                textSize = 10.5f
                textAlign = Paint.Align.RIGHT
            }
            val grandTotalBgPaint = Paint().apply {
                color = Color.rgb(248, 240, 240)
                style = Paint.Style.FILL
            }
            val grandTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(176, 20, 26)
                textSize = 13.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val grandTotalRightPaint = Paint(grandTotalPaint).apply {
                textAlign = Paint.Align.RIGHT
            }
            val dividerPaint = Paint().apply {
                color = Color.rgb(215, 215, 220)
                strokeWidth = 1f
            }
            val tableHeaderBgPaint = Paint().apply {
                color = Color.rgb(242, 242, 246)
                style = Paint.Style.FILL
            }

            fun ensureSpace(neededHeight: Float, currentY: Float): Float {
                if (currentY + neededHeight <= PAGE_HEIGHT - 56f) return currentY
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                canvas.drawText("EmoKart — Tax Invoice (Page $pageNumber)", MARGIN, 36f, mutedPaint)
                canvas.drawLine(MARGIN, 44f, RIGHT_X, 44f, dividerPaint)
                return 64f
            }

            // Top Brand Header
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 86f, headerBgPaint)
            canvas.drawText("EmoKart", MARGIN, 38f, brandTitlePaint)
            canvas.drawText("TAX INVOICE / CUSTOMER ORDER BILL", MARGIN, 58f, headerSubPaint)
            val invoiceRightPaint = Paint(headerSubPaint).apply {
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.WHITE
            }
            canvas.drawText(invoiceNumber(order), RIGHT_X, 38f, invoiceRightPaint)
            val dateRightPaint = Paint(headerSubPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(FormatUtils.dateTime(order.createdAt), RIGHT_X, 58f, dateRightPaint)

            var y = 110f

            // Metadata columns: Billed To & Sold By
            canvas.drawText("BILLED TO (CUSTOMER)", MARGIN, y, sectionTitlePaint)
            canvas.drawText("SOLD & FULFILLED BY", 315f, y, sectionTitlePaint)
            y += 16f

            canvas.drawText(order.customerName.ifBlank { "EmoKart Customer" }, MARGIN, y, bodyPaint)
            canvas.drawText(order.vendorName.ifBlank { "EmoKart Partner Store" }, 315f, y, bodyPaint)
            y += 14f

            if (order.customerPhone.isNotBlank()) {
                canvas.drawText("Phone: ${order.customerPhone}", MARGIN, y, mutedPaint)
            }
            canvas.drawText("Order ID: #${order.id.takeLast(8).uppercase(Locale.US)}", 315f, y, mutedPaint)
            y += 14f

            val addrLines = wrapText(
                "${order.deliveryAddress.ifBlank { "Delivery Address" }} • PIN ${order.pinCode}",
                mutedPaint,
                255f
            )
            val rightMeta = buildList {
                add("Order Status: ${order.status.replace("_", " ")}")
                val methodLabel = order.paymentGateway?.takeIf { it.isNotBlank() } ?: order.paymentMethod
                add("Payment: $methodLabel (${order.paymentStatus.replace("_", " ")})")
                val ref = order.gatewayPaymentId?.takeIf { it.isNotBlank() }
                    ?: order.upiTransactionRef?.takeIf { it.isNotBlank() }
                if (!ref.isNullOrBlank()) add("Payment Ref: $ref")
            }

            val metaRows = maxOf(addrLines.size, rightMeta.size)
            for (i in 0 until metaRows) {
                if (i < addrLines.size) canvas.drawText(addrLines[i], MARGIN, y, mutedPaint)
                if (i < rightMeta.size) canvas.drawText(rightMeta[i], 315f, y, mutedPaint)
                y += 14f
            }

            y += 10f
            canvas.drawLine(MARGIN, y, RIGHT_X, y, dividerPaint)
            y += 16f

            // Itemized Table Header
            canvas.drawRect(MARGIN, y - 12f, RIGHT_X, y + 10f, tableHeaderBgPaint)
            canvas.drawText("#", MARGIN + 6f, y + 2f, sectionTitlePaint)
            canvas.drawText("Item", MARGIN + 30f, y + 2f, sectionTitlePaint)
            canvas.drawText("Qty", 365f, y + 2f, boldRightPaint)
            canvas.drawText("Rate", 455f, y + 2f, boldRightPaint)
            canvas.drawText("Amount", RIGHT_X - 6f, y + 2f, boldRightPaint)
            y += 22f

            val items = order.parsedItems()
            items.forEachIndexed { idx, item ->
                y = ensureSpace(24f, y)
                val lineTotal = item.price * item.qty
                val itemNameLines = wrapText(item.name.ifBlank { "Order Item" }, bodyPaint, 270f)
                canvas.drawText("${idx + 1}", MARGIN + 6f, y, bodyPaint)
                canvas.drawText(itemNameLines.firstOrNull().orEmpty(), MARGIN + 30f, y, bodyPaint)
                canvas.drawText("${item.qty}", 365f, y, bodyRightPaint)
                canvas.drawText(FormatUtils.inr(item.price), 455f, y, bodyRightPaint)
                canvas.drawText(FormatUtils.inr(lineTotal), RIGHT_X - 6f, y, bodyRightPaint)
                y += 14f
                for (extraLine in itemNameLines.drop(1)) {
                    canvas.drawText(extraLine, MARGIN + 30f, y, mutedPaint)
                    y += 13f
                }
                canvas.drawLine(MARGIN, y - 4f, RIGHT_X, y - 4f, dividerPaint)
                y += 8f
            }

            // Totals & GST Breakdown Section
            y = ensureSpace(210f, y)
            y += 8f
            canvas.drawText("BILL & TAX SUMMARY", MARGIN, y, sectionTitlePaint)
            y += 18f

            fun drawBillLine(label: String, amountText: String, bold: Boolean = false) {
                y = ensureSpace(20f, y)
                canvas.drawText(label, MARGIN, y, if (bold) sectionTitlePaint else bodyPaint)
                canvas.drawText(amountText, RIGHT_X - 6f, y, if (bold) boldRightPaint else bodyRightPaint)
                y += 16f
            }

            drawBillLine("Item Subtotal", FormatUtils.inr(order.subtotal))
            if (order.packagingFee > 0.0) {
                drawBillLine("Packaging Fee", FormatUtils.inr(order.packagingFee))
            }
            drawBillLine(
                "Delivery Fee",
                if (order.deliveryFee <= 0.0) "FREE" else FormatUtils.inr(order.deliveryFee)
            )
            if (order.platformFee > 0.0) {
                drawBillLine("Platform Fee", FormatUtils.inr(order.platformFee))
            }
            if (order.orderGstAmount > 0.0) {
                val pctStr = formatPercent(order.orderGstPercent)
                val halfPctStr = formatPercent(order.orderGstPercent / 2.0)
                val halfAmount = kotlin.math.round((order.orderGstAmount / 2.0) * 100.0) / 100.0
                val secondHalf = kotlin.math.round((order.orderGstAmount - halfAmount) * 100.0) / 100.0
                drawBillLine("Order GST ($pctStr%)", FormatUtils.inr(order.orderGstAmount), bold = true)
                canvas.drawText("   • CGST ($halfPctStr%)", MARGIN, y, mutedPaint)
                canvas.drawText(FormatUtils.inr(halfAmount), RIGHT_X - 6f, y, Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT })
                y += 13f
                canvas.drawText("   • SGST ($halfPctStr%)", MARGIN, y, mutedPaint)
                canvas.drawText(FormatUtils.inr(secondHalf), RIGHT_X - 6f, y, Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT })
                y += 15f
            } else {
                drawBillLine("Order GST (0%)", FormatUtils.inr(0.0))
            }
            if (order.tipAmount > 0.0) {
                drawBillLine("Delivery Partner Tip", FormatUtils.inr(order.tipAmount))
            }
            if (order.couponDiscountAmount > 0.0) {
                val codeLabel = order.appliedCouponCode?.let { " ($it)" } ?: ""
                drawBillLine("Coupon Discount$codeLabel", "-${FormatUtils.inr(order.couponDiscountAmount)}")
            }
            if (order.walletDiscountAmount > 0.0) {
                drawBillLine("Wallet Discount", "-${FormatUtils.inr(order.walletDiscountAmount)}")
            } else if (order.discountAmount > 0.0 && order.couponDiscountAmount <= 0.0) {
                drawBillLine("Discount", "-${FormatUtils.inr(order.discountAmount)}")
            }

            y += 6f
            canvas.drawRect(MARGIN, y - 14f, RIGHT_X, y + 14f, grandTotalBgPaint)
            canvas.drawText("GRAND TOTAL", MARGIN + 8f, y + 4f, grandTotalPaint)
            canvas.drawText(FormatUtils.inr(order.totalAmount), RIGHT_X - 8f, y + 4f, grandTotalRightPaint)
            y += 34f

            canvas.drawLine(MARGIN, y, RIGHT_X, y, dividerPaint)
            y += 16f
            canvas.drawText(
                "Thank you for ordering with EmoKart! This is a system-generated tax invoice and needs no signature.",
                MARGIN,
                y,
                mutedPaint
            )

            document.finishPage(page)
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.trim().split(Regex("\\s+"))
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
