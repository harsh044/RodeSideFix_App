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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.WalletCalculator
import com.example.ui.components.DetailInfoRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldGo
import com.example.ui.viewmodel.ProviderUiState
import com.example.util.LocationHelper
import com.example.util.PaymentSplitCalculator

@Composable
fun ProviderWalletTab(
    uiState: ProviderUiState,
    onSaveAccount: (AdminPayoutAccount, () -> Unit) -> Unit,
    onWithdraw: (amountRaw: String, note: String?, onDone: () -> Unit) -> Unit,
    onRefresh: () -> Unit
) {
    val providerId = uiState.profile?.id
    val summary = remember(providerId, uiState.requests, uiState.garagePayouts, uiState.providerWithdrawals) {
        WalletCalculator.computeProviderWalletSummary(
            providerId = providerId,
            requests = uiState.requests,
            allGaragePayouts = uiState.garagePayouts,
            withdrawals = uiState.providerWithdrawals
        )
    }
    val ownRequestIds = remember(uiState.requests) { uiState.requests.map { it.id }.toSet() }
    val matchedCredits = remember(providerId, ownRequestIds, uiState.garagePayouts) {
        uiState.garagePayouts
            .filter {
                (providerId != null && it.providerId == providerId) ||
                    ownRequestIds.contains(it.serviceRequestId)
            }
            .distinctBy { it.paymentId }
    }
    val ownWithdrawals = remember(providerId, uiState.providerWithdrawals) {
        uiState.providerWithdrawals.filter { providerId == null || it.providerId == providerId }
    }

    var showAccountDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Garage Wallet (95% Payout)", actionLabel = "Refresh", onAction = onRefresh)
        }

        // Hero Wallet Balance Card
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
                        GenericStatusPill("95% Auto-Credit", isPositive = true)
                    }

                    Text(
                        PaymentSplitCalculator.formatAmount(summary.availableBalance, summary.currency),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("provider_wallet_balance")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Total 95% Credited",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalCredited, summary.currency),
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
                                PaymentSplitCalculator.formatAmount(summary.totalWithdrawn, summary.currency),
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
                        } ?: "No payout Bank Account / UPI saved yet"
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
                            enabled = (summary.availableBalance.signum() > 0) || (uiState.payoutAccount?.isConfigured != true),
                            modifier = Modifier.weight(1.4f).testTag("provider_withdraw_button")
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
                            modifier = Modifier.weight(1f).testTag("provider_account_button")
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

        // Auto-Split Summary Card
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
                    Text("Automatic Payment Split", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Customer Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalGrossPaid, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Platform Fee (5%)", style = MaterialTheme.typography.labelSmall, color = AmberPending)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.totalAdminCut, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberPending
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Awaiting Pay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PaymentSplitCalculator.formatAmount(summary.pendingCustomerPayment, summary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        "When a customer pays via Razorpay, 95% is automatically credited to your Wallet and 5% goes to the Platform Fee. Local ledger tracks balances until connected to backend Razorpay Route/Payouts.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Received Credits Ledger
        item {
            SectionHeader("Auto-Credited Payments (${matchedCredits.size})")
        }
        if (matchedCredits.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No wallet credits yet",
                    subtitle = "Once a customer pays via Razorpay, 95% will appear here automatically after the 5% Platform Fee.",
                    icon = Icons.Outlined.Payments
                )
            }
        } else {
            items(matchedCredits, key = { "credit_${it.paymentId}" }) { rec ->
                val isAuto = WalletCalculator.isAutoCreditedStatus(rec.status)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "+${PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(rec.garagePayoutAmount), rec.currency)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGo
                            )
                            GenericStatusPill(
                                label = if (isAuto) "Auto-Credited" else "Paid by Admin",
                                isPositive = true
                            )
                        }
                        DetailInfoRow("Customer Paid", PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(rec.grossAmount), rec.currency), mono = true)
                        DetailInfoRow("Platform Fee (5%)", "-${PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(rec.adminCutAmount), rec.currency)}", mono = true)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = EmeraldGo, modifier = Modifier.size(16.dp))
                            Text(
                                "${rec.referenceId} · ${LocationHelper.formatTimestamp(rec.paidAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldGo
                            )
                        }
                    }
                }
            }
        }

        // Provider Withdrawal History
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader("Withdrawal History (${ownWithdrawals.size})")
        }
        if (ownWithdrawals.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No withdrawals yet",
                    subtitle = "Save your Bank Account or UPI ID above to withdraw your available wallet balance anytime.",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong
                )
            }
        } else {
            items(ownWithdrawals, key = { it.id }) { wd ->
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
            title = "Service Provider Payout Account",
            onDismiss = { showAccountDialog = false },
            onSave = { account -> onSaveAccount(account) { showAccountDialog = false } }
        )
    }

    if (showWithdrawDialog) {
        AdminWithdrawDialog(
            availableBalance = summary.availableBalance,
            currency = summary.currency,
            destination = uiState.payoutAccount?.maskedDestination.orEmpty(),
            title = "Withdraw from Garage Wallet",
            onDismiss = { showWithdrawDialog = false },
            onConfirm = { amountRaw, note -> onWithdraw(amountRaw, note) { showWithdrawDialog = false } }
        )
    }
}
