package com.example

import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.common.SecurityUtils
import com.example.core.database.InvoiceStatus
import com.example.domain.InvoiceCalculator
import com.example.domain.InvoiceLineDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FactoraUnitTest {

    @Test
    fun invoiceCalculator_computesExactSubtotalDiscountTaxAndRemaining() {
        val lines = listOf(
            InvoiceLineDraft(
                productId = 1,
                productName = "آب معدنی",
                quantity = BigDecimal("2"),
                unitPrice = BigDecimal("15000"),
                purchaseCost = BigDecimal("10000"),
            ),
            InvoiceLineDraft(
                productId = 2,
                productName = "چیپس",
                quantity = BigDecimal("1"),
                unitPrice = BigDecimal("25000"),
                purchaseCost = BigDecimal("18000"),
                discountAmount = BigDecimal("5000"),
            ),
        )
        val totals = InvoiceCalculator.calculate(
            lines = lines,
            extraDiscount = BigDecimal("0"),
            taxEnabled = true,
            taxRatePercent = BigDecimal("10"),
            paidAmount = BigDecimal("20000"),
        )
        // Subtotal = 30000 + 25000 = 55000
        assertEquals(0, totals.subtotal.compareTo(BigDecimal("55000")))
        // Discount = 5000 -> Taxable = 50000
        assertEquals(0, totals.discountTotal.compareTo(BigDecimal("5000")))
        // Tax 10% = 5000
        assertEquals(0, totals.taxAmount.compareTo(BigDecimal("5000")))
        // Final = 55000
        assertEquals(0, totals.finalAmount.compareTo(BigDecimal("55000")))
        // Remaining = 35000
        assertEquals(0, totals.remainingAmount.compareTo(BigDecimal("35000")))
        assertEquals(InvoiceStatus.PARTIALLY_PAID, totals.resolvedStatus)
        // Estimated profit = 50000 - (20000 + 18000) = 12000
        assertEquals(0, totals.estimatedProfit.compareTo(BigDecimal("12000")))
    }

    @Test
    fun invoiceCalculator_resolvesPaidDraftAndOverdueStatuses() {
        val lines = listOf(
            InvoiceLineDraft(productName = "خدمت", quantity = BigDecimal.ONE, unitPrice = BigDecimal("100000"))
        )
        val paid = InvoiceCalculator.calculate(lines = lines, paidAmount = BigDecimal("100000"))
        assertEquals(InvoiceStatus.PAID, paid.resolvedStatus)

        val draft = InvoiceCalculator.calculate(lines = lines, isDraft = true)
        assertEquals(InvoiceStatus.DRAFT, draft.resolvedStatus)

        val overdue = InvoiceCalculator.calculate(
            lines = lines,
            paidAmount = BigDecimal.ZERO,
            dueAt = 1000L,
            nowMillis = 5000L,
        )
        assertEquals(InvoiceStatus.OVERDUE, overdue.resolvedStatus)
    }

    @Test
    fun invoiceCalculator_marginAndInventoryValuation() {
        val margin = InvoiceCalculator.calculateProfitMarginPercent(BigDecimal("75000"), BigDecimal("100000"))
        assertEquals(0, margin.compareTo(BigDecimal("25.0")))

        val value = InvoiceCalculator.calculateInventoryValuation(
            listOf(BigDecimal("10") to BigDecimal("5000"), BigDecimal("4") to BigDecimal("25000"))
        )
        assertEquals(0, value.compareTo(BigDecimal("150000")))
    }

    @Test
    fun jalaliConverter_convertsKnownGregorianDate() {
        val j = JalaliDateUtils.gregorianToJalali(2025, 3, 21)
        assertEquals(1404, j.year)
        assertEquals(1, j.month)
        assertEquals(1, j.day)
    }

    @Test
    fun moneyFormatter_parsesPersianDigitsAndFormatsSafely() {
        val parsed = MoneyFormatter.parseDecimal("۱,۲۵۰,۰۰۰.۵۰")
        assertEquals(0, parsed!!.compareTo(BigDecimal("1250000.50")))
    }

    @Test
    fun securityUtils_hashesAndVerifiesSaltedPin() {
        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPin("2468", salt)
        assertTrue(SecurityUtils.verifyPin("2468", salt, hash))
        assertFalse(SecurityUtils.verifyPin("9999", salt, hash))
    }
}
