package com.example

import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.AdminPayoutMethod
import com.example.data.model.AdminWithdrawalRecord
import com.example.data.model.GaragePayoutRecord
import com.example.data.model.ProviderWithdrawalRecord
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.WalletCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class WalletCalculatorTest {

    private val samplePayments = listOf(
        AdminPaymentResponse("p1", "r1", "c1", "1000.00", "INR", "paid", "o1", "rp1", "2026-12-29", "2026-12-29"),
        AdminPaymentResponse("p2", "r2", "c2", "500.00", "INR", "captured", "o2", "rp2", "2026-12-29", "2026-12-29"),
        AdminPaymentResponse("p3", "r3", "c3", "400.00", "INR", "created", "o3", null, null, "2026-12-29")
    )

    @Test
    fun computeWalletSummary_tracksAdminWalletAndGaragePayoutsSeparately() {
        val withdrawals = listOf(
            AdminWithdrawalRecord("w1", "30.00", "INR", "UPI ID", "admin@upi", "WD-1", null, "withdrawn", "2026-12-29")
        )
        val garagePayouts = listOf(
            GaragePayoutRecord("p1", "r1", "prov1", "FastFix Garage", "1000.00", "50.00", "950.00", "INR", "GP-1", "paid", "2026-12-29")
        )

        val summary = WalletCalculator.computeWalletSummary(samplePayments, withdrawals, garagePayouts)

        assertEquals(BigDecimal("1500.00"), summary.totalGrossCollected)
        assertEquals(BigDecimal("75.00"), summary.totalAdminEarned)
        assertEquals(BigDecimal("30.00"), summary.totalAdminWithdrawn)
        assertEquals(BigDecimal("45.00"), summary.availableBalance)

        assertEquals(BigDecimal("1425.00"), summary.totalGaragePayable)
        assertEquals(BigDecimal("950.00"), summary.totalGaragePaidOut)
        assertEquals(BigDecimal("475.00"), summary.pendingGaragePayout)
        assertEquals(2, summary.paidTransactionsCount)
        assertEquals(1, summary.settledGaragePayoutCount)
        assertEquals(1, summary.pendingGaragePayoutCount)
    }

    @Test
    fun validateWithdrawal_enforcesAccountAndBalanceLimits() {
        val unconfigured = AdminPayoutAccount(method = AdminPayoutMethod.UPI, upiId = "")
        val configured = AdminPayoutAccount(method = AdminPayoutMethod.UPI, upiId = "admin@upi")
        val balance = BigDecimal("75.00")

        assertNotNull(WalletCalculator.validateWithdrawal("20.00", balance, unconfigured))
        assertNotNull(WalletCalculator.validateWithdrawal("0", balance, configured))
        assertNotNull(WalletCalculator.validateWithdrawal("100.00", balance, configured))
        assertNull(WalletCalculator.validateWithdrawal("75.00", balance, configured))
        assertNull(WalletCalculator.validateWithdrawal("25.50", balance, configured))
    }

    @Test
    fun computeProviderWalletSummary_filtersProviderAndDeduplicatesPayments() {
        val requests = listOf(
            ServiceRequestResponse(
                id = "r1", customerId = "c1", providerId = "prov1", vehicleId = "v1",
                status = "completed", problemDescription = "Flat tire",
                latitude = 19.0, longitude = 72.8, finalPrice = 1000.0,
                createdAt = "2026-12-29", updatedAt = "2026-12-29"
            ),
            ServiceRequestResponse(
                id = "r2", customerId = "c2", providerId = "prov1", vehicleId = "v2",
                status = "completed", problemDescription = "Battery jump",
                latitude = 19.0, longitude = 72.8, finalPrice = 600.0,
                createdAt = "2026-12-29", updatedAt = "2026-12-29"
            )
        )
        val payouts = listOf(
            GaragePayoutRecord("p1", "r1", "prov1", "FastFix", "1000.00", "50.00", "950.00", "INR", "AUTO-1", WalletCalculator.STATUS_AUTO_CREDITED, "2026-12-29"),
            // Duplicate paymentId should not double-credit
            GaragePayoutRecord("p1", "r1", "prov1", "FastFix", "1000.00", "50.00", "950.00", "INR", "AUTO-1", WalletCalculator.STATUS_AUTO_CREDITED, "2026-12-29"),
            // Different provider should be excluded
            GaragePayoutRecord("p9", "r9", "prov2", "Other Garage", "500.00", "25.00", "475.00", "INR", "AUTO-9", WalletCalculator.STATUS_AUTO_CREDITED, "2026-12-29")
        )
        val withdrawals = listOf(
            ProviderWithdrawalRecord("w1", "prov1", "300.00", "INR", "UPI ID", "garage@upi", "PWD-1", null, "withdrawn", "2026-12-29"),
            ProviderWithdrawalRecord("w2", "prov2", "200.00", "INR", "UPI ID", "other@upi", "PWD-2", null, "withdrawn", "2026-12-29")
        )

        val summary = WalletCalculator.computeProviderWalletSummary(
            providerId = "prov1",
            requests = requests,
            allGaragePayouts = payouts,
            withdrawals = withdrawals
        )

        assertEquals(1, summary.creditedCount)
        assertEquals(BigDecimal("1000.00"), summary.totalGrossPaid)
        assertEquals(BigDecimal("50.00"), summary.totalAdminCut)
        assertEquals(BigDecimal("950.00"), summary.totalCredited)
        assertEquals(BigDecimal("300.00"), summary.totalWithdrawn)
        assertEquals(BigDecimal("650.00"), summary.availableBalance)
        // r2 (600.00 * 95% = 570.00) awaits customer payment
        assertEquals(BigDecimal("570.00"), summary.pendingCustomerPayment)
    }
}
