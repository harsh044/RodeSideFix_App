package com.example

import com.example.data.model.AdminPaymentResponse
import com.example.data.model.PaymentOrderResponse
import com.example.util.PaymentSplitCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class PaymentSplitCalculatorTest {

    @Test
    fun calculateSplit_fivePercentAdminCut_exactForWholeAmount() {
        val split = PaymentSplitCalculator.calculateSplit(1000.0)
        assertEquals(BigDecimal("1000.00"), split.grossAmount)
        assertEquals(BigDecimal("50.00"), split.adminCommission)
        assertEquals(BigDecimal("950.00"), split.providerPayout)
        assertEquals(split.grossAmount, split.adminCommission.add(split.providerPayout))
    }

    @Test
    fun calculateSplit_roundsHalfUp_andPreservesSum() {
        val split = PaymentSplitCalculator.calculateSplit(199.99)
        assertEquals(BigDecimal("199.99"), split.grossAmount)
        assertEquals(BigDecimal("10.00"), split.adminCommission)
        assertEquals(BigDecimal("189.99"), split.providerPayout)
        assertEquals(split.grossAmount, split.adminCommission.add(split.providerPayout))
    }

    @Test
    fun calculateSplit_zeroAndNegativeAmounts_clampedToZero() {
        val split = PaymentSplitCalculator.calculateSplit(-50.0)
        assertEquals(BigDecimal("0.00"), split.grossAmount)
        assertEquals(BigDecimal("0.00"), split.adminCommission)
        assertEquals(BigDecimal("0.00"), split.providerPayout)
    }

    @Test
    fun fromOrder_prefersServerCommissionWhenProvided() {
        val order = PaymentOrderResponse(
            paymentId = "pay_1",
            serviceRequestId = "req_1",
            razorpayOrderId = "order_1",
            razorpayKeyId = "rzp_test_123",
            amount = "500.00",
            currency = "INR",
            status = "created",
            commissionPercent = 5.0,
            adminCommissionAmount = "25.00",
            providerPayoutAmount = "475.00"
        )
        val split = PaymentSplitCalculator.fromOrder(order)
        assertEquals(BigDecimal("25.00"), split.adminCommission)
        assertEquals(BigDecimal("475.00"), split.providerPayout)
    }

    @Test
    fun toRazorpayAmountPaise_handlesMajorDecimalAndPaiseInteger() {
        assertEquals(50000L, PaymentSplitCalculator.toRazorpayAmountPaise("500.00", 500.0))
        assertEquals(19950L, PaymentSplitCalculator.toRazorpayAmountPaise("199.5", 199.5))
        assertEquals(50000L, PaymentSplitCalculator.toRazorpayAmountPaise("500", 500.0))
        assertEquals(50000L, PaymentSplitCalculator.toRazorpayAmountPaise("50000", 500.0))
    }

    @Test
    fun summarizePayments_countsOnlyPaidIntoRevenue() {
        val payments = listOf(
            AdminPaymentResponse("1", "r1", "c1", "1000.00", "INR", "paid", "o1", "p1", "2026-12-29", "2026-12-29"),
            AdminPaymentResponse("2", "r2", "c2", "500.00", "INR", "created", "o2", null, null, "2026-12-29"),
            AdminPaymentResponse("3", "r3", "c3", "200.00", "INR", "failed", "o3", null, null, "2026-12-29"),
            AdminPaymentResponse("4", "r4", "c4", "400.00", "INR", "captured", "o4", "p4", "2026-12-29", "2026-12-29")
        )
        val summary = PaymentSplitCalculator.summarizePayments(payments)
        assertEquals(2, summary.paidCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(1, summary.failedCount)
        assertEquals(BigDecimal("1400.00"), summary.totalGrossCollected)
        assertEquals(BigDecimal("70.00"), summary.totalAdminCommission)
        assertEquals(BigDecimal("1330.00"), summary.totalProviderPayout)
    }
}
