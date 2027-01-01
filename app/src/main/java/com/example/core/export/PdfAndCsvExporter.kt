package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.BusinessEntity
import com.example.core.database.InvoiceEntity
import com.example.core.database.InvoiceItemEntity
import com.example.core.database.InvoiceStatus
import com.example.core.database.InvoiceType
import com.example.core.database.PaymentMethod
import com.example.core.database.ProductEntity
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal

class PdfAndCsvExporter(private val context: Context) {

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    private fun persianTypeface(bold: Boolean = false): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }

    /**
     * Generates a professional Persian RTL PDF invoice using Android PdfDocument.
     */
    fun generateInvoicePdf(
        business: BusinessEntity,
        invoice: InvoiceEntity,
        items: List<InvoiceItemEntity>,
        usePersianDigits: Boolean = true,
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 portrait
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val primaryColor = Color.parseColor("#155EEF")
        val navyColor = Color.parseColor("#102A56")
        val mutedColor = Color.parseColor("#536582")
        val softBgColor = Color.parseColor("#EAF1FF")
        val borderColor = Color.parseColor("#D6E0F5")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(bold = true)
            textSize = 20f
            color = Color.WHITE
            textAlign = Paint.Align.RIGHT
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(bold = false)
            textSize = 11f
            color = navyColor
            textAlign = Paint.Align.RIGHT
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(bold = true)
            textSize = 11f
            color = navyColor
            textAlign = Paint.Align.RIGHT
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(bold = false)
            textSize = 10f
            color = mutedColor
            textAlign = Paint.Align.RIGHT
        }

        // Header banner
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(24f, 24f, 571f, 118f), 16f, 16f, fillPaint)

        // Brand emblem on left side of header
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(42f, 44f, 94f, 96f), 12f, 12f, fillPaint)
        val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(bold = true)
            textSize = 30f
            color = primaryColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("F", 68f, 80f, emblemPaint)

        // Business title on right (RTL)
        canvas.drawText(business.name, 550f, 62f, titlePaint)
        val whiteSub = Paint(bodyPaint).apply { color = Color.parseColor("#E6EEFF") }
        val invTypeLabel = runCatching { InvoiceType.valueOf(invoice.type).labelFa }.getOrDefault("فاکتور")
        canvas.drawText("$invTypeLabel  |  شماره: ${invoice.invoiceNumber}", 550f, 86f, whiteSub)
        if (business.phone.isNotBlank()) {
            canvas.drawText("تلفن: ${business.phone}", 550f, 104f, whiteSub)
        }

        // Customer & Invoice meta card
        fillPaint.color = softBgColor
        canvas.drawRoundRect(RectF(24f, 134f, 571f, 210f), 12f, 12f, fillPaint)
        canvas.drawText("مشخصات مشتری:", 554f, 156f, boldBodyPaint)
        canvas.drawText(invoice.customerName, 554f, 176f, bodyPaint)
        val statusLabel = runCatching { InvoiceStatus.valueOf(invoice.status).labelFa }.getOrDefault(invoice.status)
        val methodLabel = runCatching { PaymentMethod.valueOf(invoice.paymentMethod).labelFa }.getOrDefault(invoice.paymentMethod)
        canvas.drawText("وضعیت: $statusLabel  |  روش پرداخت: $methodLabel", 554f, 196f, mutedPaint)

        val datePaint = Paint(bodyPaint).apply { textAlign = Paint.Align.LEFT }
        val jalaliDate = JalaliDateUtils.fromMillis(invoice.issuedAt).formatText(usePersianDigits)
        canvas.drawText("تاریخ صدور: $jalaliDate", 42f, 158f, datePaint)
        if (business.address.isNotBlank()) {
            canvas.drawText("نشانی: ${business.address.take(36)}", 42f, 180f, Paint(mutedPaint).apply { textAlign = Paint.Align.LEFT })
        }

        // Table Header
        var y = 232f
        fillPaint.color = navyColor
        canvas.drawRoundRect(RectF(24f, y, 571f, y + 32f), 8f, 8f, fillPaint)
        val thPaint = Paint(boldBodyPaint).apply { color = Color.WHITE; textSize = 10.5f }
        canvas.drawText("ردیف", 558f, y + 20f, thPaint)
        canvas.drawText("شرح کالا / خدمات", 510f, y + 20f, thPaint)
        canvas.drawText("تعداد", 300f, y + 20f, thPaint)
        canvas.drawText("قیمت واحد", 220f, y + 20f, thPaint)
        canvas.drawText("جمع کل", 105f, y + 20f, thPaint)
        y += 38f

        // Table Rows
        items.forEachIndexed { idx, item ->
            if (idx % 2 == 1) {
                fillPaint.color = Color.parseColor("#F5F7FC")
                canvas.drawRect(24f, y - 4f, 571f, y + 24f, fillPaint)
            }
            val rowNum = if (usePersianDigits) (idx + 1).toString().replace(Regex("[0-9]")) { "۰۱۲۳۴۵۶۷۸۹"[it.value.toInt()].toString() } else "${idx + 1}"
            canvas.drawText(rowNum, 554f, y + 14f, bodyPaint)
            canvas.drawText(item.productName.take(28), 510f, y + 14f, bodyPaint)
            canvas.drawText("${item.quantity.stripTrailingZeros().toPlainString()} ${item.unitLabel}", 300f, y + 14f, bodyPaint)
            canvas.drawText(MoneyFormatter.format(item.unitPrice, business.currency, usePersianDigits, false), 220f, y + 14f, bodyPaint)
            canvas.drawText(MoneyFormatter.format(item.lineTotal, business.currency, usePersianDigits, false), 105f, y + 14f, boldBodyPaint)
            canvas.drawLine(24f, y + 24f, 571f, y + 24f, strokePaint)
            y += 28f
        }

        // Totals Summary Box
        y = (y + 20f).coerceAtMost(620f)
        fillPaint.color = Color.parseColor("#F5F7FC")
        canvas.drawRoundRect(RectF(24f, y, 290f, y + 142f), 12f, 12f, fillPaint)
        canvas.drawRoundRect(RectF(24f, y, 290f, y + 142f), 12f, 12f, strokePaint)

        fun drawTotalRow(label: String, value: BigDecimal, topY: Float, bold: Boolean = false, accent: Int = navyColor) {
            val p = Paint(if (bold) boldBodyPaint else bodyPaint).apply { color = accent }
            val lp = Paint(if (bold) boldBodyPaint else mutedPaint).apply { textAlign = Paint.Align.RIGHT; color = accent }
            val vp = Paint(p).apply { textAlign = Paint.Align.LEFT }
            canvas.drawText(label, 276f, topY, lp)
            canvas.drawText(MoneyFormatter.format(value, business.currency, usePersianDigits), 38f, topY, vp)
        }

        drawTotalRow("جمع جزء:", invoice.subtotal, y + 26f)
        drawTotalRow("تخفیف:", invoice.discountAmount, y + 48f)
        drawTotalRow("مالیات:", invoice.taxAmount, y + 70f)
        canvas.drawLine(38f, y + 82f, 276f, y + 82f, strokePaint)
        drawTotalRow("مبلغ نهایی:", invoice.totalAmount, y + 102f, bold = true, accent = primaryColor)
        drawTotalRow("پرداخت‌شده:", invoice.paidAmount, y + 122f, accent = Color.parseColor("#0D9459"))

        // Remaining badge
        if (invoice.remainingAmount.signum() > 0) {
            fillPaint.color = Color.parseColor("#FEE4E2")
            canvas.drawRoundRect(RectF(316f, y, 571f, y + 46f), 10f, 10f, fillPaint)
            canvas.drawText("مانده قابل پرداخت:", 554f, y + 20f, Paint(mutedPaint).apply { color = Color.parseColor("#D92D20") })
            canvas.drawText(MoneyFormatter.format(invoice.remainingAmount, business.currency, usePersianDigits), 554f, y + 38f, Paint(boldBodyPaint).apply { color = Color.parseColor("#D92D20") })
        }

        if (invoice.notes.isNotBlank()) {
            canvas.drawText("توضیحات:", 554f, y + 74f, boldBodyPaint)
            canvas.drawText(invoice.notes.take(50), 554f, y + 94f, mutedPaint)
        }

        // Signature boxes at bottom
        val sigY = 740f
        canvas.drawRoundRect(RectF(320f, sigY, 571f, sigY + 64f), 10f, 10f, strokePaint)
        canvas.drawText("مهر و امضای فروشنده", 554f, sigY + 22f, mutedPaint)
        canvas.drawRoundRect(RectF(24f, sigY, 275f, sigY + 64f), 10f, 10f, strokePaint)
        canvas.drawText("امضای خریدار", 258f, sigY + 22f, mutedPaint)

        // Footer
        val footerPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f }
        canvas.drawText("صادر شده توسط اپلیکیشن مدیریت کسب‌وکار فاکتورا | Factora", 297f, 824f, footerPaint)

        document.finishPage(page)
        val file = File(exportsDir, "factora_invoice_${invoice.invoiceNumber.replace("/", "_")}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun generateReportPdf(
        businessName: String,
        title: String,
        rows: List<Pair<String, String>>,
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val primaryColor = Color.parseColor("#155EEF")
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor }
        canvas.drawRoundRect(RectF(24f, 24f, 571f, 92f), 14f, 14f, fillPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(true)
            textSize = 18f
            color = Color.WHITE
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("$title — $businessName", 550f, 64f, titlePaint)

        var y = 128f
        val rowLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = persianTypeface(true)
            textSize = 12f
            color = Color.parseColor("#102A56")
            textAlign = Paint.Align.RIGHT
        }
        val rowVal = Paint(rowLabel).apply {
            textAlign = Paint.Align.LEFT
            color = primaryColor
        }
        val line = Paint().apply { color = Color.parseColor("#E7EEF9"); strokeWidth = 1f }

        rows.forEach { (k, v) ->
            if (y < 780f) {
                canvas.drawText(k, 550f, y, rowLabel)
                canvas.drawText(v, 44f, y, rowVal)
                canvas.drawLine(36f, y + 10f, 558f, y + 10f, line)
                y += 32f
            }
        }
        document.finishPage(page)
        val file = File(exportsDir, "factora_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun exportProductsCsv(products: List<ProductEntity>): File {
        val file = File(exportsDir, "factora_products_${System.currentTimeMillis()}.csv")
        val header = "code,name,barcode,purchase_price,selling_price,quantity,min_stock,unit\n"
        val sb = StringBuilder("\uFEFF").append(header)
        products.forEach { p ->
            sb.append(
                listOf(
                    p.code,
                    "\"${p.name.replace("\"", "\"\"")}\"",
                    p.barcode,
                    p.purchasePrice.toPlainString(),
                    p.sellingPrice.toPlainString(),
                    p.quantity.toPlainString(),
                    p.minStock.toPlainString(),
                    p.unit
                ).joinToString(",")
            ).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun exportInvoicesCsv(invoices: List<InvoiceEntity>): File {
        val file = File(exportsDir, "factora_invoices_${System.currentTimeMillis()}.csv")
        val header = "invoice_number,type,status,customer,subtotal,discount,tax,total,paid,remaining,date\n"
        val sb = StringBuilder("\uFEFF").append(header)
        invoices.forEach { inv ->
            val date = JalaliDateUtils.fromMillis(inv.issuedAt).formatNumeric(false)
            sb.append(
                listOf(
                    inv.invoiceNumber,
                    inv.type,
                    inv.status,
                    "\"${inv.customerName.replace("\"", "\"\"")}\"",
                    inv.subtotal.toPlainString(),
                    inv.discountAmount.toPlainString(),
                    inv.taxAmount.toPlainString(),
                    inv.totalAmount.toPlainString(),
                    inv.paidAmount.toPlainString(),
                    inv.remainingAmount.toPlainString(),
                    date
                ).joinToString(",")
            ).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareFile(file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareText(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
