package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.AdminPayoutMethod
import com.example.data.model.WalletCalculator
import com.example.ui.components.DetailInfoRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.SkyInfo
import com.example.ui.viewmodel.AdminUiState
import com.example.util.LocationHelper
import com.example.util.PaymentSplitCalculator

@Composable
fun AdminWalletTab(
    uiState: AdminUiState,
    onSaveAccount: (AdminPayoutAccount, () -> Unit) -> Unit,
    onWithdraw: (amountRaw: String, note: String?, onDone: () -> Unit) -> Unit,
    onMarkGaragePaid: (AdminPaymentResponse) -> Unit,
    onPayAllPendingGarages: () -> Unit,
    onRefresh: () -> Unit
) {
    val summary = remember(uiState.payments, uiState.withdrawals, uiState.garagePayouts) {
        WalletCalculator.computeWalletSummary(
            payments = uiState.payments,
            withdrawals = uiState.withdrawals,
            garagePayouts = uiState.garagePayouts
        )
    }
    val paidPayments = remember(uiState.payments) {
        uiState.payments.filter { PaymentSplitCalculator.isPaidStatus(it.status) }
    }
    val payoutByPaymentId = remember(uiState.garagePayouts) {
        uiState.garagePayouts.associateBy { it.paymentId }
    }
    val requestById = remember(uiState.serviceRequests) {
        uiState.serviceRequests.associateBy { it.id }
    }
    val providerById = remember(uiState.providers) {
        uiState.providers.associateBy { it.id }
    }

    var showAccountDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Admin Wallet (5% Platform Fee)", actionLabel = "Refresh", onAction = onRefresh)
        }

        // Hero Admin Wallet Balance & Withdraw Controls
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Available Balance",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        GenericStatusPill("5% Fee", isPositive = true)
                    }

                    Text(
                        PaymentSplitCalculator.formatAmount(summary.availableBalance, summary.currency),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("admin_wallet_balance")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Total 5% Earned",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalAdminEarned, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldGo
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Withdrawn",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalAdminWithdrawn, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(16.dp)
                        )
                        val destText = uiState.payoutAccount?.takeIf { it.isConfigured }?.let {
                            "${it.method.label}: ${it.maskedDestination}"
                        } ?: "No admin payout account saved yet"
                        Text(
                            destText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (uiState.payoutAccount?.isConfigured == true) {
                                    showWithdrawDialog = true
                                } else {
                                    showAccountDialog = true
                                }
                            },
                            enabled = summary.availableBalance.signum() > 0 || uiState.payoutAccount?.isConfigured != true,
                            modifier = Modifier.weight(1.4f).testTag("admin_withdraw_button")
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (uiState.payoutAccount?.isConfigured == true) "Withdraw" else "Set Account",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = { showAccountDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f).testTag("admin_account_button")
                        ) {
                            Text(
                                if (uiState.payoutAccount?.isConfigured == true) "Edit Account" else "Add Bank/UPI",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Rest of Amount (95%) -> Garage Owner Payout Summary Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Garage Owner Payouts (95%)", style = MaterialTheme.typography.titleMedium)
                        GenericStatusPill(
                            label = if (summary.pendingGaragePayoutCount == 0) "All Settled" else "${summary.pendingGaragePayoutCount} Pending",
                            isPositive = summary.pendingGaragePayoutCount == 0,
                            isWarning = summary.pendingGaragePayoutCount > 0
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("95% Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalGaragePayable, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Paid Out", style = MaterialTheme.typography.labelSmall, color = EmeraldGo)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalGaragePaidOut, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGo
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pending", style = MaterialTheme.typography.labelSmall, color = AmberPending)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.pendingGaragePayout, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberPending
                            )
                        }
                    }
                    if (summary.pendingGaragePayoutCount > 0) {
                        Button(
                            onClick = onPayAllPendingGarages,
                            modifier = Modifier.fillMaxWidth().testTag("pay_all_garages_button")
                        ) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Pay All Pending Garages (${PaymentSplitCalculator.formatAmount(summary.pendingGaragePayout, summary.currency)})",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Text(
                        "Note: Wallet withdrawals & garage payouts are tracked in the app ledger until connected to backend Razorpay Route/Payouts APIs.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Per-payment Garage Owner settlement queue (95% rest of amount)
        item {
            SectionHeader("Garage Settlements (${paidPayments.size})")
        }
        if (paidPayments.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No paid transactions yet",
                    subtitle = "Once customers complete Razorpay payments, 5% enters the Admin Wallet and 95% appears here for Garage Owner payout.",
                    icon = Icons.Outlined.Payments
                )
            }
        } else {
            items(paidPayments, key = { "payout_${it.id}" }) { pay ->
                val split = PaymentSplitCalculator.fromAdminPayment(pay)
                val settled = payoutByPaymentId[pay.id]
                val req = requestById[pay.serviceRequestId]
                val providerName = req?.providerId?.let { providerById[it]?.businessName }
                    ?: settled?.providerName
                    ?: "Garage (${LocationHelper.formatShortId(pay.serviceRequestId)})"

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(providerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val settledLabel = when {
                                settled == null -> "Pending 95%"
                                WalletCalculator.isAutoCreditedStatus(settled.status) -> "Auto-Credited"
                                else -> "Paid to Garage"
                            }
                            GenericStatusPill(
                                label = settledLabel,
                                isPositive = settled != null,
                                isWarning = settled == null
                            )
                        }
                        DetailInfoRow("Gross Paid", PaymentSplitCalculator.formatAmount(split.grossAmount, split.currency), mono = true)
                        DetailInfoRow("Platform Fee (5%)", PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency), mono = true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Garage Payout (95%)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SkyInfo
                            )
                            Text(
                                PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SkyInfo
                            )
                        }
                        if (settled != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = EmeraldGo, modifier = Modifier.size(16.dp))
                                val settleVerb = if (WalletCalculator.isAutoCreditedStatus(settled.status)) "Auto-credited" else "Settled"
                                Text(
                                    "$settleVerb · ${settled.referenceId} · ${LocationHelper.formatTimestamp(settled.paidAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldGo
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMarkGaragePaid(pay) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pay ${PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency)} to Garage Owner")
                            }
                        }
                    }
                }
            }
        }

        // Admin Withdrawal History
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader("Admin Withdrawal History (${uiState.withdrawals.size})")
        }
        if (uiState.withdrawals.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No withdrawals yet",
                    subtitle = "Your 5% commissions accumulate in the Admin Wallet. Withdraw anytime to your saved Bank Account or UPI ID.",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong
                )
            }
        } else {
            items(uiState.withdrawals, key = { it.id }) { wd ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(wd.amount), wd.currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            GenericStatusPill("Withdrawn", isPositive = true)
                        }
                        DetailInfoRow("Destination", "${wd.method} · ${wd.destination}")
                        DetailInfoRow("Reference", wd.referenceId, mono = true)
                        if (!wd.note.isNullOrBlank()) {
                            DetailInfoRow("Note", wd.note)
                        }
                        DetailInfoRow("Date", LocationHelper.formatTimestamp(wd.createdAt), mono = true)
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AdminPayoutAccountDialog(
            existing = uiState.payoutAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { account ->
                onSaveAccount(account) { showAccountDialog = false }
            }
        )
    }

    if (showWithdrawDialog) {
        AdminWithdrawDialog(
            availableBalance = summary.availableBalance,
            currency = summary.currency,
            destination = uiState.payoutAccount?.maskedDestination.orEmpty(),
            onDismiss = { showWithdrawDialog = false },
            onConfirm = { amountRaw, note ->
                onWithdraw(amountRaw, note) { showWithdrawDialog = false }
            }
        )
    }
}

@Composable
internal fun AdminPayoutAccountDialog(
    existing: AdminPayoutAccount?,
    title: String = "Admin Payout Account",
    onDismiss: () -> Unit,
    onSave: (AdminPayoutAccount) -> Unit
) {
    var method by remember { mutableStateOf(existing?.method ?: AdminPayoutMethod.BANK_ACCOUNT) }
    var holderName by remember { mutableStateOf(existing?.accountHolderName.orEmpty()) }
    var accountNumber by remember { mutableStateOf(existing?.accountNumber.orEmpty()) }
    var ifsc by remember { mutableStateOf(existing?.ifscCode.orEmpty()) }
    var upiId by remember { mutableStateOf(existing?.upiId.orEmpty()) }

    val draft = AdminPayoutAccount(method, holderName, accountNumber, ifsc, upiId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AdminPayoutMethod.entries.forEachIndexed { idx, item ->
                        SegmentedButton(
                            selected = method == item,
                            onClick = { method = item },
                            shape = SegmentedButtonDefaults.itemShape(idx, AdminPayoutMethod.entries.size)
                        ) { Text(item.label, maxLines = 1, softWrap = false) }
                    }
                }
                if (method == AdminPayoutMethod.BANK_ACCOUNT) {
                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("Account Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ifsc,
                        onValueChange = { ifsc = it.uppercase() },
                        label = { Text("IFSC Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (e.g. name@upi)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = draft.isConfigured,
                onClick = { onSave(draft) }
            ) { Text("Save Account") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun AdminWithdrawDialog(
    availableBalance: java.math.BigDecimal,
    currency: String,
    destination: String,
    title: String = "Withdraw to Admin Account",
    onDismiss: () -> Unit,
    onConfirm: (amountRaw: String, note: String?) -> Unit
) {
    var amountText by remember { mutableStateOf(availableBalance.toPlainString()) }
    var note by remember { mutableStateOf("") }
    val error = WalletCalculator.validateWithdrawal(
        amountRaw = amountText,
        availableBalance = availableBalance,
        account = AdminPayoutAccount(method = AdminPayoutMethod.UPI, upiId = destination.ifBlank { "a@b.c" })
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Available: ${PaymentSplitCalculator.formatAmount(availableBalance, currency)}\nTo: $destination",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Withdraw Amount (${PaymentSplitCalculator.currencySymbol(currency)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                )
                TextButton(
                    onClick = { amountText = availableBalance.toPlainString() },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Withdraw Full Balance")
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = error == null,
                onClick = { onConfirm(amountText, note) }
            ) { Text("Confirm Withdraw") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
