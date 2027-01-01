package com.example.domain

import com.example.core.database.InvoiceStatus
import java.math.BigDecimal
import java.math.RoundingMode

data class InvoiceLineDraft(
    val productId: Long? = null,
    val productName: String,
    val unitLabel: String = "عدد",
    val quantity: BigDecimal = BigDecimal.ONE,
    val unitPrice: BigDecimal = BigDecimal.ZERO,
    val purchaseCost: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
) {
    val lineSubtotal: BigDecimal
        get() = unitPrice.multiply(quantity).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

    val lineTotal: BigDecimal
        get() = lineSubtotal.subtract(discountAmount.coerceAtLeast(BigDecimal.ZERO)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
}

data class InvoiceTotals(
    val subtotal: BigDecimal,
    val discountTotal: BigDecimal,
    val taxAmount: BigDecimal,
    val finalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val estimatedProfit: BigDecimal,
    val resolvedStatus: InvoiceStatus,
)

/**
 * Decimal-safe monetary calculator for all Factora invoices and financial reports.
 */
object InvoiceCalculator {
    private val HUNDRED = BigDecimal("100")

    fun calculate(
        lines: List<InvoiceLineDraft>,
        extraDiscount: BigDecimal = BigDecimal.ZERO,
        taxEnabled: Boolean = false,
        taxRatePercent: BigDecimal = BigDecimal("9"),
        paidAmount: BigDecimal = BigDecimal.ZERO,
        isDraft: Boolean = false,
        isCancelled: Boolean = false,
        dueAt: Long? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): InvoiceTotals {
        val subtotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.lineSubtotal }
            .setScale(2, RoundingMode.HALF_UP)

        val lineDiscounts = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.discountAmount.max(BigDecimal.ZERO) }
        val discountTotal = (lineDiscounts + extraDiscount.max(BigDecimal.ZERO))
            .min(subtotal)
            .setScale(2, RoundingMode.HALF_UP)

        val taxableBase = subtotal.subtract(discountTotal).max(BigDecimal.ZERO)
        val taxAmount = if (taxEnabled && taxRatePercent.signum() > 0) {
            taxableBase.multiply(taxRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val finalAmount = taxableBase.add(taxAmount).setScale(2, RoundingMode.HALF_UP)
        val safePaid = paidAmount.max(BigDecimal.ZERO).min(finalAmount).setScale(2, RoundingMode.HALF_UP)
        val remaining = finalAmount.subtract(safePaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        val totalCost = lines.fold(BigDecimal.ZERO) { acc, line ->
            acc + line.purchaseCost.multiply(line.quantity)
        }
        val estimatedProfit = taxableBase.subtract(totalCost).setScale(2, RoundingMode.HALF_UP)

        val status = when {
            isCancelled -> InvoiceStatus.CANCELLED
            isDraft -> InvoiceStatus.DRAFT
            remaining.signum() == 0 && finalAmount.signum() > 0 -> InvoiceStatus.PAID
            safePaid.signum() > 0 && remaining.signum() > 0 -> InvoiceStatus.PARTIALLY_PAID
            dueAt != null && dueAt < nowMillis && remaining.signum() > 0 -> InvoiceStatus.OVERDUE
            else -> InvoiceStatus.PENDING
        }

        return InvoiceTotals(
            subtotal = subtotal,
            discountTotal = discountTotal,
            taxAmount = taxAmount,
            finalAmount = finalAmount,
            paidAmount = safePaid,
            remainingAmount = remaining,
            estimatedProfit = estimatedProfit,
            resolvedStatus = status,
        )
    }

    fun calculateProfitMarginPercent(purchasePrice: BigDecimal, sellingPrice: BigDecimal): BigDecimal {
        if (sellingPrice.signum() <= 0) return BigDecimal.ZERO
        return sellingPrice.subtract(purchasePrice)
            .multiply(HUNDRED)
            .divide(sellingPrice, 1, RoundingMode.HALF_UP)
    }

    fun calculateInventoryValuation(quantitiesAndCosts: List<Pair<BigDecimal, BigDecimal>>): BigDecimal {
        return quantitiesAndCosts.fold(BigDecimal.ZERO) { acc, (qty, cost) ->
            acc + qty.max(BigDecimal.ZERO).multiply(cost.max(BigDecimal.ZERO))
        }.setScale(2, RoundingMode.HALF_UP)
    }
}
