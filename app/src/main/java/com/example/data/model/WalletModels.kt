package com.example.data.model

import com.example.util.PaymentSplitCalculator
import java.math.BigDecimal
import java.math.RoundingMode

enum class AdminPayoutMethod(val key: String, val label: String) {
    BANK_ACCOUNT("bank", "Bank Account"),
    UPI("upi", "UPI ID");

    companion object {
        fun fromKey(key: String?): AdminPayoutMethod =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BANK_ACCOUNT
    }
}

data class AdminPayoutAccount(
    val method: AdminPayoutMethod = AdminPayoutMethod.BANK_ACCOUNT,
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val upiId: String = ""
) {
    val isConfigured: Boolean
        get() = when (method) {
            AdminPayoutMethod.BANK_ACCOUNT -> {
                accountHolderName.trim().length >= 2 &&
                    accountNumber.trim().length >= 6 &&
                    ifscCode.trim().length >= 6
            }
            AdminPayoutMethod.UPI -> {
                val trimmed = upiId.trim()
                trimmed.length >= 5 && trimmed.contains("@")
            }
        }

    val maskedDestination: String
        get() = when (method) {
            AdminPayoutMethod.BANK_ACCOUNT -> {
                val digits = accountNumber.trim()
                val last4 = if (digits.length > 4) digits.takeLast(4) else digits
                val ifsc = ifscCode.trim().uppercase()
                if (ifsc.isNotBlank()) "•••• $last4 ($ifsc)" else "•••• $last4"
            }
            AdminPayoutMethod.UPI -> upiId.trim()
        }
}

data class AdminWithdrawalRecord(
    val id: String,
    val amount: String,
    val currency: String = "INR",
    val method: String,
    val destination: String,
    val referenceId: String,
    val note: String? = null,
    val status: String = "withdrawn",
    val createdAt: String
)

data class GaragePayoutRecord(
    val paymentId: String,
    val serviceRequestId: String,
    val providerId: String? = null,
    val providerName: String? = null,
    val grossAmount: String,
    val adminCutAmount: String,
    val garagePayoutAmount: String,
    val currency: String = "INR",
    val referenceId: String,
    val status: String = "paid",
    val paidAt: String
)

data class ProviderWithdrawalRecord(
    val id: String,
    val providerId: String,
    val amount: String,
    val currency: String = "INR",
    val method: String,
    val destination: String,
    val referenceId: String,
    val note: String? = null,
    val status: String = "withdrawn",
    val createdAt: String
)

data class ProviderWalletSummary(
    val totalGrossPaid: BigDecimal,
    val totalAdminCut: BigDecimal,
    val totalCredited: BigDecimal,
    val totalWithdrawn: BigDecimal,
    val availableBalance: BigDecimal,
    val pendingCustomerPayment: BigDecimal,
    val creditedCount: Int,
    val currency: String = "INR"
)

data class AdminWalletSummary(
    val totalGrossCollected: BigDecimal,
    val totalAdminEarned: BigDecimal,
    val totalAdminWithdrawn: BigDecimal,
    val availableBalance: BigDecimal,
    val totalGaragePayable: BigDecimal,
    val totalGaragePaidOut: BigDecimal,
    val pendingGaragePayout: BigDecimal,
    val paidTransactionsCount: Int,
    val settledGaragePayoutCount: Int,
    val pendingGaragePayoutCount: Int,
    val currency: String = "INR"
)

object WalletCalculator {

    const val STATUS_AUTO_CREDITED = "auto_credited"

    private val ZERO: BigDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun isAutoCreditedStatus(status: String?): Boolean =
        status.equals(STATUS_AUTO_CREDITED, ignoreCase = true)

    fun computeWalletSummary(
        payments: List<AdminPaymentResponse>,
        withdrawals: List<AdminWithdrawalRecord>,
        garagePayouts: List<GaragePayoutRecord>
    ): AdminWalletSummary {
        val settledPaymentIds = garagePayouts.map { it.paymentId }.toSet()
        val currency = payments.firstOrNull()?.currency?.ifBlank { "INR" }
            ?: withdrawals.firstOrNull()?.currency?.ifBlank { "INR" }
            ?: "INR"

        var totalGross = ZERO
        var totalAdminEarned = ZERO
        var totalGaragePayable = ZERO
        var totalGaragePaidOut = ZERO
        var paidCount = 0
        var settledGarageCount = 0
        var pendingGarageCount = 0

        payments.forEach { pay ->
            if (PaymentSplitCalculator.isPaidStatus(pay.status)) {
                val split = PaymentSplitCalculator.fromAdminPayment(pay)
                totalGross = totalGross.add(split.grossAmount)
                totalAdminEarned = totalAdminEarned.add(split.adminCommission)
                totalGaragePayable = totalGaragePayable.add(split.providerPayout)
                paidCount++
                if (settledPaymentIds.contains(pay.id)) {
                    totalGaragePaidOut = totalGaragePaidOut.add(split.providerPayout)
                    settledGarageCount++
                } else {
                    pendingGarageCount++
                }
            }
        }

        val totalWithdrawn = withdrawals.fold(ZERO) { acc, item ->
            acc.add(PaymentSplitCalculator.parseAmount(item.amount))
        }

        val available = totalAdminEarned.subtract(totalWithdrawn).max(ZERO).setScale(2, RoundingMode.HALF_UP)
        val pendingGarage = totalGaragePayable.subtract(totalGaragePaidOut).max(ZERO).setScale(2, RoundingMode.HALF_UP)

        return AdminWalletSummary(
            totalGrossCollected = totalGross,
            totalAdminEarned = totalAdminEarned,
            totalAdminWithdrawn = totalWithdrawn,
            availableBalance = available,
            totalGaragePayable = totalGaragePayable,
            totalGaragePaidOut = totalGaragePaidOut,
            pendingGaragePayout = pendingGarage,
            paidTransactionsCount = paidCount,
            settledGaragePayoutCount = settledGarageCount,
            pendingGaragePayoutCount = pendingGarageCount,
            currency = currency
        )
    }

    fun computeProviderWalletSummary(
        providerId: String?,
        requests: List<ServiceRequestResponse>,
        allGaragePayouts: List<GaragePayoutRecord>,
        withdrawals: List<ProviderWithdrawalRecord>
    ): ProviderWalletSummary {
        val ownRequestIds = requests.map { it.id }.toSet()
        val matchedPayouts = allGaragePayouts
            .filter {
                (providerId != null && it.providerId == providerId) ||
                    ownRequestIds.contains(it.serviceRequestId)
            }
            .distinctBy { it.paymentId }

        val paidRequestIds = matchedPayouts.map { it.serviceRequestId }.toSet()
        val ownWithdrawals = withdrawals.filter { providerId == null || it.providerId == providerId }
        val currency = matchedPayouts.firstOrNull()?.currency?.ifBlank { "INR" }
            ?: ownWithdrawals.firstOrNull()?.currency?.ifBlank { "INR" }
            ?: "INR"

        var totalGross = ZERO
        var totalAdminCut = ZERO
        var totalCredited = ZERO

        matchedPayouts.forEach { rec ->
            totalGross = totalGross.add(PaymentSplitCalculator.parseAmount(rec.grossAmount))
            totalAdminCut = totalAdminCut.add(PaymentSplitCalculator.parseAmount(rec.adminCutAmount))
            totalCredited = totalCredited.add(PaymentSplitCalculator.parseAmount(rec.garagePayoutAmount))
        }

        val pendingFromUnpaidCompleted = requests.fold(ZERO) { acc, req ->
            if (ServiceRequestStatus.fromApi(req.status) == ServiceRequestStatus.COMPLETED &&
                !paidRequestIds.contains(req.id) &&
                req.finalPrice != null &&
                req.finalPrice > 0.0
            ) {
                val split = PaymentSplitCalculator.calculateSplit(req.finalPrice, currency)
                acc.add(split.providerPayout)
            } else {
                acc
            }
        }

        val totalWithdrawn = ownWithdrawals.fold(ZERO) { acc, item ->
            acc.add(PaymentSplitCalculator.parseAmount(item.amount))
        }
        val available = totalCredited.subtract(totalWithdrawn).max(ZERO).setScale(2, RoundingMode.HALF_UP)

        return ProviderWalletSummary(
            totalGrossPaid = totalGross,
            totalAdminCut = totalAdminCut,
            totalCredited = totalCredited,
            totalWithdrawn = totalWithdrawn,
            availableBalance = available,
            pendingCustomerPayment = pendingFromUnpaidCompleted,
            creditedCount = matchedPayouts.size,
            currency = currency
        )
    }

    fun isPaymentSettledToGarage(
        paymentId: String,
        garagePayouts: List<GaragePayoutRecord>
    ): Boolean = garagePayouts.any { it.paymentId == paymentId }

    fun validateWithdrawal(
        amountRaw: String,
        availableBalance: BigDecimal,
        account: AdminPayoutAccount?
    ): String? {
        if (account == null || !account.isConfigured) {
            return "Please set up your Bank Account or UPI ID before withdrawing."
        }
        val cleaned = amountRaw.trim().replace(",", "")
        val parsed = runCatching { BigDecimal(cleaned) }.getOrNull()
            ?: return "Enter a valid withdrawal amount."
        if (parsed <= BigDecimal.ZERO) {
            return "Withdrawal amount must be greater than zero."
        }
        val scaled = parsed.setScale(2, RoundingMode.HALF_UP)
        if (scaled > availableBalance.setScale(2, RoundingMode.HALF_UP)) {
            return "Amount exceeds available wallet balance (${PaymentSplitCalculator.formatAmount(availableBalance)})."
        }
        return null
    }
}
