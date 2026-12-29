package com.example.util

import com.example.data.model.AdminPaymentResponse
import com.example.data.model.PaymentOrderResponse
import com.example.data.model.PaymentResponse
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.ServiceRequestStatus
import java.math.BigDecimal
import java.math.RoundingMode

data class PaymentSplit(
    val grossAmount: BigDecimal,
    val adminCommission: BigDecimal,
    val providerPayout: BigDecimal,
    val commissionPercent: BigDecimal = PaymentSplitCalculator.DEFAULT_COMMISSION_PERCENT,
    val currency: String = "INR"
) {
    val providerPercent: BigDecimal
        get() = BigDecimal("100").subtract(commissionPercent).stripTrailingZeros()
}

data class AdminPaymentSummary(
    val totalGrossCollected: BigDecimal,
    val totalAdminCommission: BigDecimal,
    val totalProviderPayout: BigDecimal,
    val paidCount: Int,
    val pendingCount: Int,
    val failedCount: Int,
    val currency: String = "INR"
)

data class ProviderEarningsSummary(
    val completedJobsCount: Int,
    val totalGrossBilled: BigDecimal,
    val totalAdminCommission: BigDecimal,
    val totalNetPayout: BigDecimal,
    val currency: String = "INR"
)

object PaymentSplitCalculator {
    const val ADMIN_COMMISSION_RATE_PERCENT: Double = 5.0
    val DEFAULT_COMMISSION_PERCENT: BigDecimal = BigDecimal("5")
    private val HUNDRED = BigDecimal("100")

    fun parseAmount(raw: String?): BigDecimal {
        if (raw.isNullOrBlank()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        val cleaned = raw.trim().replace(",", "")
        return runCatching { BigDecimal(cleaned).max(BigDecimal.ZERO) }
            .getOrElse { BigDecimal.ZERO }
            .setScale(2, RoundingMode.HALF_UP)
    }

    fun calculateSplit(
        grossAmount: Double,
        currency: String = "INR",
        commissionPercent: BigDecimal = DEFAULT_COMMISSION_PERCENT
    ): PaymentSplit {
        val gross = BigDecimal.valueOf(grossAmount.coerceAtLeast(0.0))
            .setScale(2, RoundingMode.HALF_UP)
        return calculateSplit(gross, currency, commissionPercent)
    }

    fun calculateSplit(
        grossAmount: BigDecimal,
        currency: String = "INR",
        commissionPercent: BigDecimal = DEFAULT_COMMISSION_PERCENT
    ): PaymentSplit {
        val safeGross = grossAmount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val safeRate = commissionPercent.max(BigDecimal.ZERO).min(HUNDRED)
        val adminFee = safeGross
            .multiply(safeRate)
            .divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val providerPayout = safeGross
            .subtract(adminFee)
            .setScale(2, RoundingMode.HALF_UP)
        return PaymentSplit(
            grossAmount = safeGross,
            adminCommission = adminFee,
            providerPayout = providerPayout,
            commissionPercent = safeRate,
            currency = currency.ifBlank { "INR" }
        )
    }

    fun calculateSplit(
        grossAmountRaw: String?,
        currency: String = "INR",
        commissionPercent: Double? = null,
        serverAdminFeeRaw: String? = null,
        serverProviderPayoutRaw: String? = null
    ): PaymentSplit {
        val gross = parseAmount(grossAmountRaw)
        val rate = if (commissionPercent != null && commissionPercent >= 0.0) {
            BigDecimal.valueOf(commissionPercent)
        } else {
            DEFAULT_COMMISSION_PERCENT
        }
        val safeCurrency = currency.ifBlank { "INR" }
        if (!serverAdminFeeRaw.isNullOrBlank() && !serverProviderPayoutRaw.isNullOrBlank()) {
            return PaymentSplit(
                grossAmount = gross,
                adminCommission = parseAmount(serverAdminFeeRaw),
                providerPayout = parseAmount(serverProviderPayoutRaw),
                commissionPercent = rate,
                currency = safeCurrency
            )
        }
        return calculateSplit(gross, safeCurrency, rate)
    }

    fun fromOrder(order: PaymentOrderResponse): PaymentSplit = calculateSplit(
        grossAmountRaw = order.amount,
        currency = order.currency,
        commissionPercent = order.commissionPercent,
        serverAdminFeeRaw = order.adminCommissionAmount,
        serverProviderPayoutRaw = order.providerPayoutAmount
    )

    fun fromPayment(payment: PaymentResponse): PaymentSplit = calculateSplit(
        grossAmountRaw = payment.amount,
        currency = payment.currency,
        commissionPercent = payment.commissionPercent,
        serverAdminFeeRaw = payment.adminCommissionAmount,
        serverProviderPayoutRaw = payment.providerPayoutAmount
    )

    fun fromAdminPayment(payment: AdminPaymentResponse): PaymentSplit = calculateSplit(
        grossAmountRaw = payment.amount,
        currency = payment.currency,
        commissionPercent = payment.commissionPercent,
        serverAdminFeeRaw = payment.adminCommissionAmount,
        serverProviderPayoutRaw = payment.providerPayoutAmount
    )

    fun isPaidStatus(status: String?): Boolean {
        return when (status?.trim()?.lowercase()) {
            "paid", "success", "captured", "completed" -> true
            else -> false
        }
    }

    fun isPendingStatus(status: String?): Boolean {
        return when (status?.trim()?.lowercase()) {
            "created", "pending", "authorized" -> true
            else -> false
        }
    }

    fun summarizePayments(payments: List<AdminPaymentResponse>): AdminPaymentSummary {
        var totalGross = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var totalAdmin = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var totalProvider = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var paid = 0
        var pending = 0
        var failed = 0
        val currency = payments.firstOrNull()?.currency?.ifBlank { "INR" } ?: "INR"

        payments.forEach { pay ->
            when {
                isPaidStatus(pay.status) -> {
                    val split = fromAdminPayment(pay)
                    totalGross = totalGross.add(split.grossAmount)
                    totalAdmin = totalAdmin.add(split.adminCommission)
                    totalProvider = totalProvider.add(split.providerPayout)
                    paid++
                }
                isPendingStatus(pay.status) -> pending++
                else -> failed++
            }
        }

        return AdminPaymentSummary(
            totalGrossCollected = totalGross,
            totalAdminCommission = totalAdmin,
            totalProviderPayout = totalProvider,
            paidCount = paid,
            pendingCount = pending,
            failedCount = failed,
            currency = currency
        )
    }

    fun summarizeCompletedRequests(requests: List<ServiceRequestResponse>): ProviderEarningsSummary {
        var gross = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var admin = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var net = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        var count = 0

        requests.forEach { req ->
            if (ServiceRequestStatus.fromApi(req.status) == ServiceRequestStatus.COMPLETED) {
                val price = req.finalPrice
                if (price != null && price > 0.0) {
                    val split = calculateSplit(price)
                    gross = gross.add(split.grossAmount)
                    admin = admin.add(split.adminCommission)
                    net = net.add(split.providerPayout)
                }
                count++
            }
        }

        return ProviderEarningsSummary(
            completedJobsCount = count,
            totalGrossBilled = gross,
            totalAdminCommission = admin,
            totalNetPayout = net
        )
    }

    /**
     * Converts an order amount string to Razorpay integer subunits (paise for INR).
     * Backend responses display `amount` as major units (e.g., "500.00"), but if an integer
     * string already matches `fallbackFinalPrice * 100`, it is kept as paise.
     */
    fun toRazorpayAmountPaise(amountStr: String, fallbackFinalPrice: Double? = null): Long {
        val cleaned = amountStr.trim().replace(",", "")
        val parsed = runCatching { BigDecimal(cleaned) }.getOrNull()
            ?: fallbackFinalPrice?.let { BigDecimal.valueOf(it.coerceAtLeast(0.0)) }
            ?: return 0L

        if (parsed <= BigDecimal.ZERO) return 0L

        val hasDecimalPoint = cleaned.contains(".")
        if (!hasDecimalPoint && fallbackFinalPrice != null && fallbackFinalPrice > 0.0) {
            val expectedMajor = BigDecimal.valueOf(fallbackFinalPrice).setScale(2, RoundingMode.HALF_UP)
            val expectedPaise = expectedMajor.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP)
            if (parsed.subtract(expectedPaise).abs() <= BigDecimal.ONE) {
                return parsed.setScale(0, RoundingMode.HALF_UP).toLong()
            }
            if (parsed.subtract(expectedMajor).abs() <= BigDecimal.ONE) {
                return parsed.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).toLong()
            }
        }

        return parsed.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    fun currencySymbol(currency: String): String = when (currency.uppercase()) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "${currency.uppercase()} "
    }

    fun formatAmount(amount: BigDecimal, currency: String = "INR"): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val symbol = currencySymbol(currency)
        return "$symbol${scaled.toPlainString()}"
    }

    fun formatPercent(percent: BigDecimal): String {
        return "${percent.stripTrailingZeros().toPlainString()}%"
    }
}
