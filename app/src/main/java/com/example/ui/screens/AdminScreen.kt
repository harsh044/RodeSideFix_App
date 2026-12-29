package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdminDashboardResponse
import com.example.data.model.ServiceRequestStatus
import com.example.data.model.UserResponse
import com.example.data.model.UserRole
import com.example.data.model.WalletCalculator
import com.example.ui.components.DetailInfoRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.InlineBanner
import com.example.ui.components.KpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.SkyInfo
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.AdminViewModel
import com.example.util.AdminPaymentSummary
import com.example.util.LocationHelper
import com.example.util.PaymentSplitCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShellScreen(
    user: UserResponse,
    authState: com.example.ui.viewmodel.AuthUiState,
    viewModel: AdminViewModel,
    uiState: AdminUiState,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.loadAll()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                0 -> "Admin Overview"
                                1 -> "Admin Wallet"
                                2 -> "Directory"
                                3 -> "All Requests"
                                else -> "Payments Ledger"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "Admin · ${user.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    SettingsActionRow(
                        onOpenSettings = onOpenSettings,
                        healthStatus = authState.healthStatus,
                        isCheckingHealth = authState.isCheckingHealth
                    )
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.cd_sign_out))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; viewModel.loadDashboard(); viewModel.loadPayments() },
                    icon = { Icon(if (selectedTab == 0) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard, contentDescription = "Overview") },
                    label = { Text("Overview", maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; viewModel.loadPayments(); viewModel.loadServiceRequests(); viewModel.loadProviders() },
                    icon = { Icon(if (selectedTab == 1) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet, contentDescription = "Wallet") },
                    label = { Text("Wallet", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_admin_wallet")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2; viewModel.loadUsers(); viewModel.loadProviders() },
                    icon = { Icon(if (selectedTab == 2) Icons.Rounded.Groups else Icons.Outlined.Groups, contentDescription = "Directory") },
                    label = { Text("Directory", maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3; viewModel.loadServiceRequests() },
                    icon = { Icon(if (selectedTab == 3) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong, contentDescription = "Requests") },
                    label = { Text("Requests", maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4; viewModel.loadPayments() },
                    icon = { Icon(if (selectedTab == 4) Icons.Rounded.Payments else Icons.Outlined.Payments, contentDescription = "Payments") },
                    label = { Text("Payments", maxLines = 1, softWrap = false) }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column {
                    InlineBanner(uiState.errorMessage, isError = true, onDismiss = viewModel::clearMessages)
                    InlineBanner(uiState.successMessage, isError = false, onDismiss = viewModel::clearMessages)
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    dashboard = uiState.dashboard,
                    uiState = uiState,
                    onOpenWallet = {
                        selectedTab = 1
                        viewModel.loadPayments()
                        viewModel.loadServiceRequests()
                        viewModel.loadProviders()
                    },
                    onRefresh = {
                        viewModel.loadDashboard()
                        viewModel.loadPayments()
                    }
                )
                1 -> AdminWalletTab(
                    uiState = uiState,
                    onSaveAccount = viewModel::savePayoutAccount,
                    onWithdraw = viewModel::withdrawToAdminAccount,
                    onMarkGaragePaid = viewModel::markGaragePayoutPaid,
                    onPayAllPendingGarages = viewModel::payAllPendingGarages,
                    onRefresh = {
                        viewModel.loadPayments()
                        viewModel.loadServiceRequests()
                        viewModel.loadProviders()
                    }
                )
                2 -> AdminDirectoryTab(
                    uiState = uiState,
                    onSearchUsers = { viewModel.loadUsers(search = it) },
                    onFilterRole = { viewModel.loadUsers(role = it) },
                    onInspectUser = viewModel::inspectUser,
                    onSearchProviders = { viewModel.loadProviders(search = it) },
                    onInspectProviderReviews = viewModel::inspectProviderReviews
                )
                3 -> AdminRequestsTab(
                    uiState = uiState,
                    onFilterStatus = { viewModel.loadServiceRequests(status = it) },
                    onInspectRequest = viewModel::inspectServiceRequest,
                    onRefresh = { viewModel.loadServiceRequests() }
                )
                4 -> AdminPaymentsTab(
                    uiState = uiState,
                    onFilterStatus = { viewModel.loadPayments(status = it) },
                    onRefresh = { viewModel.loadPayments() }
                )
            }
        }
    }

    uiState.selectedUser?.let { u ->
        AlertDialog(
            onDismissRequest = viewModel::clearSelectedUser,
            title = { Text(u.name) },
            text = {
                Column {
                    DetailInfoRow("Email", u.email)
                    DetailInfoRow("Phone", u.phone ?: "—")
                    DetailInfoRow("Role", u.role)
                    DetailInfoRow("Status", if (u.isActive) "Active" else "Inactive")
                    DetailInfoRow("User ID", LocationHelper.formatShortId(u.id), mono = true)
                    DetailInfoRow("Created", LocationHelper.formatTimestamp(u.createdAt), mono = true)
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::clearSelectedUser) { Text("Close") }
            }
        )
    }

    uiState.selectedServiceRequest?.let { sr ->
        AlertDialog(
            onDismissRequest = viewModel::clearSelectedServiceRequest,
            title = { Text("Request ${LocationHelper.formatShortId(sr.id)}") },
            text = {
                Column {
                    DetailInfoRow("Status", sr.status)
                    DetailInfoRow("Customer", LocationHelper.formatShortId(sr.customerId), mono = true)
                    DetailInfoRow("Provider", sr.providerId?.let { LocationHelper.formatShortId(it) } ?: "Unassigned", mono = true)
                    DetailInfoRow("Created", LocationHelper.formatTimestamp(sr.createdAt), mono = true)
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::clearSelectedServiceRequest) { Text("Close") }
            }
        )
    }

    uiState.selectedProviderForReviews?.let { prov ->
        ModalBottomSheet(onDismissRequest = viewModel::closeProviderReviews) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Moderate Reviews · ${prov.businessName}", style = MaterialTheme.typography.titleLarge)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                if (uiState.isReviewsLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.selectedProviderReviews.isEmpty()) {
                    Text("No reviews found for this provider.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    uiState.selectedProviderReviews.forEach { rev ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("★".repeat(rev.rating.coerceIn(1, 5)), color = AmberPending)
                                    Text(rev.comment ?: "No comment", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { viewModel.deleteReview(rev.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete_review), tint = CrimsonAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    dashboard: AdminDashboardResponse?,
    uiState: AdminUiState,
    onOpenWallet: () -> Unit,
    onRefresh: () -> Unit
) {
    val paymentSummary = remember(uiState.payments) { PaymentSplitCalculator.summarizePayments(uiState.payments) }
    val walletSummary = remember(uiState.payments, uiState.withdrawals, uiState.garagePayouts) {
        WalletCalculator.computeWalletSummary(
            payments = uiState.payments,
            withdrawals = uiState.withdrawals,
            garagePayouts = uiState.garagePayouts
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Platform Health", actionLabel = "Refresh", onAction = onRefresh)
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenWallet)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Admin Wallet Balance (5%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                        )
                        Text(
                            PaymentSplitCalculator.formatAmount(walletSummary.availableBalance, walletSummary.currency),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                        Text(
                            "Garage 95% pending: ${PaymentSplitCalculator.formatAmount(walletSummary.pendingGaragePayout, walletSummary.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGo
                        )
                    }
                    TextButton(onClick = onOpenWallet) {
                        Text("Open Wallet")
                    }
                }
            }
        }
        item {
            AdminCommissionSummaryCard(paymentSummary)
        }
        if (dashboard == null) {
            item {
                EmptyStatePanel(
                    title = "Loading metrics",
                    subtitle = "Fetching real-time counters from /api/v1/admin/dashboard.",
                    icon = Icons.Outlined.Dashboard
                )
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Total Users", "${dashboard.totalUsers}", Icons.Outlined.Groups, SkyInfo, Modifier.weight(1f))
                    KpiCard("Active", "${dashboard.activeUsers}", Icons.Outlined.Groups, EmeraldGo, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Customers", "${dashboard.totalCustomers}", Icons.Outlined.Groups, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    KpiCard("Providers", "${dashboard.totalProviders}", Icons.Outlined.Groups, AmberPending, Modifier.weight(1f))
                }
            }
            item {
                RequestDistributionCard(dashboard)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Payments", "${dashboard.totalPayments}", Icons.Outlined.Payments, SkyInfo, Modifier.weight(1f))
                    KpiCard("Successful", "${dashboard.successfulPayments}", Icons.Outlined.Payments, EmeraldGo, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Failed Pay", "${dashboard.failedPayments}", Icons.Outlined.Payments, CrimsonAlert, Modifier.weight(1f))
                    KpiCard("Reviews", "${dashboard.totalReviews}", Icons.Outlined.StarOutline, AmberPending, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AdminCommissionSummaryCard(summary: AdminPaymentSummary) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Commission & Payouts (5% Split)", style = MaterialTheme.typography.titleMedium)
                GenericStatusPill("5% Admin", isPositive = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gross Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        PaymentSplitCalculator.formatAmount(summary.totalGrossCollected, summary.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Platform Fee (5%)", style = MaterialTheme.typography.labelSmall, color = EmeraldGo)
                    Text(
                        PaymentSplitCalculator.formatAmount(summary.totalAdminCommission, summary.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGo
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Garage (95%)", style = MaterialTheme.typography.labelSmall, color = SkyInfo)
                    Text(
                        PaymentSplitCalculator.formatAmount(summary.totalProviderPayout, summary.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SkyInfo
                    )
                }
            }
            Text(
                "Based on ${summary.paidCount} paid · ${summary.pendingCount} pending · ${summary.failedCount} failed transactions loaded.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RequestDistributionCard(dashboard: AdminDashboardResponse) {
    val total = dashboard.totalServiceRequests.coerceAtLeast(1).toFloat()
    val pendingFrac = dashboard.pendingRequests / total
    val acceptedFrac = dashboard.acceptedRequests / total
    val completedFrac = dashboard.completedRequests / total
    val cancelledFrac = dashboard.cancelledRequests / total
    val barBg = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Service Request Breakdown", style = MaterialTheme.typography.titleMedium)
                Text("${dashboard.totalServiceRequests} total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                drawRoundRect(color = barBg, size = size, cornerRadius = CornerRadius(12f, 12f))
                var cursor = 0f
                val segments = listOf(
                    pendingFrac to AmberPending,
                    acceptedFrac to SkyInfo,
                    completedFrac to EmeraldGo,
                    cancelledFrac to CrimsonAlert
                )
                segments.forEach { (frac, color) ->
                    val w = size.width * frac
                    if (w > 0f) {
                        drawRect(color = color, topLeft = Offset(cursor, 0f), size = Size(w, size.height))
                        cursor += w
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pending ${dashboard.pendingRequests}", style = MaterialTheme.typography.labelSmall, color = AmberPending)
                Text("Active ${dashboard.acceptedRequests}", style = MaterialTheme.typography.labelSmall, color = SkyInfo)
                Text("Done ${dashboard.completedRequests}", style = MaterialTheme.typography.labelSmall, color = EmeraldGo)
                Text("Cancel ${dashboard.cancelledRequests}", style = MaterialTheme.typography.labelSmall, color = CrimsonAlert)
            }
        }
    }
}

@Composable
private fun AdminDirectoryTab(
    uiState: AdminUiState,
    onSearchUsers: (String) -> Unit,
    onFilterRole: (String?) -> Unit,
    onInspectUser: (String) -> Unit,
    onSearchProviders: (String) -> Unit,
    onInspectProviderReviews: (com.example.data.model.AdminProviderResponse) -> Unit
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0; search = uiState.userSearch },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Users (${uiState.users.size})") }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1; search = uiState.providerSearch },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Providers (${uiState.providers.size})") }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it
                    if (mode == 0) onSearchUsers(it) else onSearchProviders(it)
                },
                label = { Text(if (mode == 0) "Search users..." else "Search providers...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (mode == 0) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.userRoleFilter == null,
                            onClick = { onFilterRole(null) },
                            label = { Text("All") }
                        )
                    }
                    items(UserRole.entries) { role ->
                        FilterChip(
                            selected = uiState.userRoleFilter == role.apiValue,
                            onClick = { onFilterRole(role.apiValue) },
                            label = { Text(role.displayLabel) }
                        )
                    }
                }
            }
            items(uiState.users, key = { it.id }) { u ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onInspectUser(u.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${u.role} · ${u.phone ?: "No phone"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        GenericStatusPill(if (u.isActive) "Active" else "Inactive", isPositive = u.isActive)
                    }
                }
            }
        } else {
            items(uiState.providers, key = { it.id }) { p ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onInspectProviderReviews(p) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(p.businessName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (!p.address.isNullOrBlank()) {
                            Text(p.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Tap to inspect & moderate reviews", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRequestsTab(
    uiState: AdminUiState,
    onFilterStatus: (String?) -> Unit,
    onInspectRequest: (String) -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeader("Service Requests (${uiState.serviceRequests.size})", actionLabel = "Refresh", onAction = onRefresh) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = uiState.requestStatusFilter == null, onClick = { onFilterStatus(null) }, label = { Text("All") })
                }
                items(ServiceRequestStatus.entries) { st ->
                    FilterChip(selected = uiState.requestStatusFilter == st.apiValue, onClick = { onFilterStatus(st.apiValue) }, label = { Text(st.displayLabel) })
                }
            }
        }
        items(uiState.serviceRequests, key = { it.id }) { sr ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().clickable { onInspectRequest(sr.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(LocationHelper.formatShortId(sr.id), style = MaterialTheme.typography.titleSmall)
                        Text(LocationHelper.formatTimestamp(sr.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(sr.status)
                }
            }
        }
    }
}

@Composable
private fun AdminPaymentsTab(
    uiState: AdminUiState,
    onFilterStatus: (String?) -> Unit,
    onRefresh: () -> Unit
) {
    val summary = remember(uiState.payments) { PaymentSplitCalculator.summarizePayments(uiState.payments) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeader("Payments (${uiState.payments.size})", actionLabel = "Refresh", onAction = onRefresh) }
        item {
            AdminCommissionSummaryCard(summary)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(null to "All", "paid" to "Paid", "created" to "Created", "failed" to "Failed")) { (valKey, label) ->
                    FilterChip(selected = uiState.paymentStatusFilter == valKey, onClick = { onFilterStatus(valKey) }, label = { Text(label) })
                }
            }
        }
        items(uiState.payments, key = { it.id }) { pay ->
            val split = PaymentSplitCalculator.fromAdminPayment(pay)
            val isPaid = PaymentSplitCalculator.isPaidStatus(pay.status)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            PaymentSplitCalculator.formatAmount(split.grossAmount, split.currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        GenericStatusPill(
                            pay.status,
                            isPositive = isPaid,
                            isWarning = PaymentSplitCalculator.isPendingStatus(pay.status)
                        )
                    }
                    DetailInfoRow(
                        "Platform Fee (${PaymentSplitCalculator.formatPercent(split.commissionPercent)})",
                        PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency),
                        mono = true
                    )
                    DetailInfoRow(
                        "Garage Payout (${PaymentSplitCalculator.formatPercent(split.providerPercent)})",
                        PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency),
                        mono = true
                    )
                    if (isPaid) {
                        val payoutRec = uiState.garagePayouts.firstOrNull { it.paymentId == pay.id }
                        val garagePillLabel = when {
                            payoutRec == null -> "95% Pending Garage"
                            WalletCalculator.isAutoCreditedStatus(payoutRec.status) -> "95% Auto-Credited"
                            else -> "95% Paid to Garage"
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GenericStatusPill("5% in Admin Wallet", isPositive = true)
                            GenericStatusPill(
                                garagePillLabel,
                                isPositive = payoutRec != null,
                                isWarning = payoutRec == null
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    DetailInfoRow("Order ID", pay.razorpayOrderId ?: "—", mono = true)
                    DetailInfoRow("Payment ID", pay.razorpayPaymentId ?: "—", mono = true)
                    if (!pay.paidAt.isNullOrBlank()) {
                        DetailInfoRow("Paid At", LocationHelper.formatTimestamp(pay.paidAt), mono = true)
                    }
                    DetailInfoRow("Created", LocationHelper.formatTimestamp(pay.createdAt), mono = true)
                }
            }
        }
    }
}
