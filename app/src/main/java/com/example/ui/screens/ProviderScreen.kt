package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.ProviderServiceResponse
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.ServiceRequestStatus
import com.example.data.model.UserResponse
import com.example.data.model.WalletCalculator
import com.example.ui.components.DestructiveOutlinedButton
import com.example.ui.components.DetailInfoRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.InlineBanner
import com.example.ui.components.KpiCard
import com.example.ui.components.RequestTimelineStepper
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldGo
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.ProviderUiState
import com.example.ui.viewmodel.ProviderViewModel
import com.example.util.LocationHelper
import com.example.util.PaymentSplitCalculator
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderShellScreen(
    user: UserResponse,
    authState: AuthUiState,
    viewModel: ProviderViewModel,
    uiState: ProviderUiState,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showServiceSheet by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ProviderServiceResponse?>(null) }
    var jobToComplete by remember { mutableStateOf<ServiceRequestResponse?>(null) }
    var jobToCancel by remember { mutableStateOf<ServiceRequestResponse?>(null) }
    var showManualGpsDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val coords = LocationHelper.getCurrentLocation(context)
                if (coords != null) viewModel.pushLocation(coords.first, coords.second)
                else showManualGpsDialog = true
            }
        } else {
            showManualGpsDialog = true
        }
    }

    fun triggerLocationPush() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine) {
            scope.launch {
                val coords = LocationHelper.getCurrentLocation(context)
                if (coords != null) viewModel.pushLocation(coords.first, coords.second)
                else showManualGpsDialog = true
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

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
                                0 -> "Provider Console"
                                1 -> "Service Catalog"
                                2 -> "Garage Wallet"
                                3 -> "Workshop Profile"
                                else -> "Notifications"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1
                        )
                        Text(
                            text = uiState.profile?.businessName ?: "Mechanic · ${user.name}",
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
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingService = null
                        showServiceSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_service_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_service))
                }
            }
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; viewModel.loadRequests() },
                    icon = {
                        Icon(
                            if (selectedTab == 0) Icons.Rounded.Build else Icons.Outlined.Build,
                            contentDescription = "Jobs"
                        )
                    },
                    label = { Text("Jobs", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_provider_jobs")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; viewModel.loadServices() },
                    icon = {
                        Icon(
                            if (selectedTab == 1) Icons.Rounded.Handyman else Icons.Outlined.Handyman,
                            contentDescription = "Services"
                        )
                    },
                    label = { Text("Services", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_provider_services")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2; viewModel.loadRequests() },
                    icon = {
                        Icon(
                            if (selectedTab == 2) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                            contentDescription = "Wallet"
                        )
                    },
                    label = { Text("Wallet", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_provider_wallet")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3; viewModel.loadProfile() },
                    icon = {
                        Icon(
                            if (selectedTab == 3) Icons.Rounded.Storefront else Icons.Outlined.Storefront,
                            contentDescription = "Profile"
                        )
                    },
                    label = { Text("Profile", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_provider_profile")
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4; viewModel.loadNotifications() },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.unreadCount > 0) {
                                    Badge { Text("${uiState.unreadCount}") }
                                }
                            }
                        ) {
                            Icon(
                                if (selectedTab == 4) Icons.Rounded.Notifications else Icons.Outlined.Notifications,
                                contentDescription = "Alerts"
                            )
                        }
                    },
                    label = { Text("Alerts", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_provider_alerts")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column {
                    InlineBanner(uiState.errorMessage, isError = true, onDismiss = viewModel::clearMessages)
                    InlineBanner(uiState.successMessage, isError = false, onDismiss = viewModel::clearMessages)
                }
            }

            when (selectedTab) {
                0 -> ProviderJobsTab(
                    uiState = uiState,
                    onToggleAvailability = viewModel::toggleAvailability,
                    onPushGps = ::triggerLocationPush,
                    onManualGps = { showManualGpsDialog = true },
                    onSetupProfile = { selectedTab = 3 },
                    onOpenWallet = { selectedTab = 2; viewModel.loadRequests() },
                    onAccept = viewModel::acceptJob,
                    onReject = viewModel::rejectJob,
                    onOnTheWay = viewModel::markOnTheWay,
                    onArrived = viewModel::markArrived,
                    onStartRepair = viewModel::startRepair,
                    onComplete = { req -> jobToComplete = req },
                    onCancel = { req -> jobToCancel = req },
                    onRefresh = viewModel::loadAll
                )
                1 -> ProviderServicesTab(
                    services = uiState.services,
                    onAdd = {
                        editingService = null
                        showServiceSheet = true
                    },
                    onEdit = { s ->
                        editingService = s
                        showServiceSheet = true
                    },
                    onToggleActive = { s ->
                        viewModel.updateService(s.id, null, null, null, !s.isActive)
                    },
                    onDelete = { s -> viewModel.deleteService(s.id) },
                    onRefresh = viewModel::loadServices
                )
                2 -> ProviderWalletTab(
                    uiState = uiState,
                    onSaveAccount = viewModel::savePayoutAccount,
                    onWithdraw = viewModel::withdrawToProviderAccount,
                    onRefresh = viewModel::loadRequests
                )
                3 -> ProviderProfileTab(
                    uiState = uiState,
                    userPhone = user.phone,
                    onSaveProfile = { name, desc, phone, addr, city, state, pin, lat, lng, radius ->
                        viewModel.saveProfile(name, desc, phone, addr, city, state, pin, lat, lng, radius)
                    }
                )
                4 -> NotificationsTabContent(
                    notifications = uiState.notifications,
                    unreadOnly = uiState.unreadOnly,
                    unreadCount = uiState.unreadCount,
                    onToggleUnread = { viewModel.loadNotifications(it) },
                    onMarkRead = viewModel::markNotificationRead,
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onRefresh = { viewModel.loadNotifications() }
                )
            }
        }
    }

    if (showServiceSheet) {
        ProviderServiceFormSheet(
            existing = editingService,
            isLoading = uiState.isActionLoading,
            onDismiss = { showServiceSheet = false },
            onSave = { name, desc, price ->
                val target = editingService
                if (target == null) {
                    viewModel.createService(name, desc, price) { showServiceSheet = false }
                } else {
                    viewModel.updateService(target.id, name, desc, price, target.isActive) {
                        showServiceSheet = false
                    }
                }
            }
        )
    }

    jobToComplete?.let { req ->
        var finalPrice by remember { mutableStateOf((req.estimatedPrice ?: 0.0).toString()) }
        var note by remember { mutableStateOf("") }
        val previewPrice = finalPrice.toDoubleOrNull()?.takeIf { it >= 0.0 }
        val previewSplit = previewPrice?.let { PaymentSplitCalculator.calculateSplit(it) }
        AlertDialog(
            onDismissRequest = { jobToComplete = null },
            title = { Text("Complete Repair Job") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = finalPrice,
                        onValueChange = { finalPrice = it },
                        label = { Text("Final Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("complete_price_input")
                    )
                    if (previewSplit != null && previewSplit.grossAmount.signum() > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DetailInfoRow(
                                    "Platform Fee (${PaymentSplitCalculator.formatPercent(previewSplit.commissionPercent)})",
                                    "-${PaymentSplitCalculator.formatAmount(previewSplit.adminCommission, previewSplit.currency)}",
                                    mono = true
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Your Payout (${PaymentSplitCalculator.formatPercent(previewSplit.providerPercent)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldGo
                                    )
                                    Text(
                                        PaymentSplitCalculator.formatAmount(previewSplit.providerPayout, previewSplit.currency),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGo
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Provider Note (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val price = finalPrice.toDoubleOrNull()
                Button(
                    enabled = price != null && price >= 0.0,
                    onClick = {
                        viewModel.completeJob(req.id, price!!, note)
                        jobToComplete = null
                    }
                ) { Text("Mark Completed") }
            },
            dismissButton = {
                TextButton(onClick = { jobToComplete = null }) { Text("Cancel") }
            }
        )
    }

    jobToCancel?.let { req ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { jobToCancel = null },
            title = { Text("Cancel Job") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Cancellation reason (min. 3 chars)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        viewModel.cancelJob(req.id, reason)
                        jobToCancel = null
                    }
                ) { Text("Confirm Cancel") }
            },
            dismissButton = {
                TextButton(onClick = { jobToCancel = null }) { Text("Back") }
            }
        )
    }

    if (showManualGpsDialog) {
        var latText by remember { mutableStateOf((uiState.profile?.latitude ?: 19.0760).toString()) }
        var lngText by remember { mutableStateOf((uiState.profile?.longitude ?: 72.8777).toString()) }
        val lat = latText.toDoubleOrNull()
        val lng = lngText.toDoubleOrNull()
        AlertDialog(
            onDismissRequest = { showManualGpsDialog = false },
            title = { Text("Push GPS Coordinates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude") }, singleLine = true)
                    OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Longitude") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = lat != null && lat in -90.0..90.0 && lng != null && lng in -180.0..180.0,
                    onClick = {
                        viewModel.pushLocation(lat!!, lng!!)
                        showManualGpsDialog = false
                    }
                ) { Text("Update GPS") }
            },
            dismissButton = {
                TextButton(onClick = { showManualGpsDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProviderJobsTab(
    uiState: ProviderUiState,
    onToggleAvailability: (Boolean) -> Unit,
    onPushGps: () -> Unit,
    onManualGps: () -> Unit,
    onSetupProfile: () -> Unit,
    onOpenWallet: () -> Unit,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
    onOnTheWay: (String) -> Unit,
    onArrived: (String) -> Unit,
    onStartRepair: (String) -> Unit,
    onComplete: (ServiceRequestResponse) -> Unit,
    onCancel: (ServiceRequestResponse) -> Unit,
    onRefresh: () -> Unit
) {
    val activeCount = uiState.requests.count {
        val s = ServiceRequestStatus.fromApi(it.status)
        s == ServiceRequestStatus.ACCEPTED || s == ServiceRequestStatus.ON_THE_WAY ||
            s == ServiceRequestStatus.ARRIVED || s == ServiceRequestStatus.IN_PROGRESS
    }
    val pendingCount = uiState.requests.count {
        ServiceRequestStatus.fromApi(it.status) == ServiceRequestStatus.PENDING
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.profileNotCreated) {
            item {
                EmptyStatePanel(
                    title = "Complete your workshop profile",
                    subtitle = "Create your business profile so nearby drivers can find and dispatch you.",
                    icon = Icons.Outlined.Storefront,
                    actionLabel = "Set Up Profile",
                    onAction = onSetupProfile
                )
            }
        } else {
            // Online / Offline control banner
            item {
                val isOnline = uiState.profile?.isAvailable == true
                Surface(
                    color = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isOnline) "Accepting Dispatches" else "Currently Offline",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isOnline) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.profile?.let {
                                        if (it.latitude != null && it.longitude != null) {
                                            "GPS: ${LocationHelper.formatCoord(it.latitude)}, ${LocationHelper.formatCoord(it.longitude)}"
                                        } else "No GPS coordinates set"
                                    } ?: "Loading workshop status...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOnline) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isOnline,
                                onCheckedChange = onToggleAvailability,
                                modifier = Modifier.testTag("provider_availability_switch")
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPushGps,
                                modifier = Modifier.weight(1f).testTag("provider_push_gps_button")
                            ) {
                                Icon(Icons.Outlined.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Push Live GPS", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onManualGps,
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    contentColor = if (isOnline) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("Set Pin", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "Pending",
                    value = "$pendingCount",
                    icon = Icons.Outlined.Notifications,
                    accent = AmberPending,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Active",
                    value = "$activeCount",
                    icon = Icons.Outlined.Build,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Rating",
                    value = uiState.ratingSummary?.let {
                        if (it.totalReviews > 0) String.format("%.1f", it.averageRating) else "—"
                    } ?: "—",
                    icon = Icons.Rounded.Star,
                    accent = EmeraldGo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Wallet & Auto-Split Quick Card
        item {
            val walletSummary = remember(
                uiState.profile?.id,
                uiState.requests,
                uiState.garagePayouts,
                uiState.providerWithdrawals
            ) {
                WalletCalculator.computeProviderWalletSummary(
                    providerId = uiState.profile?.id,
                    requests = uiState.requests,
                    allGaragePayouts = uiState.garagePayouts,
                    withdrawals = uiState.providerWithdrawals
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onOpenWallet,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Garage Wallet (95% Auto-Credit)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onOpenWallet) { Text("Open Wallet") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Available", style = MaterialTheme.typography.labelSmall, color = EmeraldGo)
                            Text(
                                PaymentSplitCalculator.formatAmount(walletSummary.availableBalance, walletSummary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGo
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Platform Fee (5%)", style = MaterialTheme.typography.labelSmall, color = AmberPending)
                            Text(
                                PaymentSplitCalculator.formatAmount(walletSummary.totalAdminCut, walletSummary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberPending
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Awaiting Pay", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PaymentSplitCalculator.formatAmount(walletSummary.pendingCustomerPayment, walletSummary.currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Assigned Requests (${uiState.requests.size})",
                actionLabel = "Refresh",
                onAction = onRefresh
            )
        }

        if (uiState.requests.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No dispatch jobs yet",
                    subtitle = "Stay online and push your live GPS pin so nearby drivers can send requests.",
                    icon = Icons.Outlined.Build
                )
            }
        } else {
            items(uiState.requests, key = { it.id }) { req ->
                ProviderJobCard(
                    request = req,
                    isActionLoading = uiState.isActionLoading,
                    onAccept = { onAccept(req.id) },
                    onReject = { onReject(req.id) },
                    onOnTheWay = { onOnTheWay(req.id) },
                    onArrived = { onArrived(req.id) },
                    onStartRepair = { onStartRepair(req.id) },
                    onComplete = { onComplete(req) },
                    onCancel = { onCancel(req) }
                )
            }
        }
    }
}

@Composable
private fun ProviderJobCard(
    request: ServiceRequestResponse,
    isActionLoading: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onOnTheWay: () -> Unit,
    onArrived: () -> Unit,
    onStartRepair: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit
) {
    val status = ServiceRequestStatus.fromApi(request.status)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_job_card_${request.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    LocationHelper.formatShortId(request.id),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(request.status)
            }
            Text(request.problemDescription, style = MaterialTheme.typography.titleMedium)
            if (!request.customerAddress.isNullOrBlank()) {
                Text(
                    request.customerAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "GPS: ${LocationHelper.formatCoord(request.latitude)}, ${LocationHelper.formatCoord(request.longitude)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RequestTimelineStepper(request.status)

            // Lifecycle action controls
            when (status) {
                ServiceRequestStatus.PENDING -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DestructiveOutlinedButton(
                            label = "Reject",
                            onClick = onReject,
                            enabled = !isActionLoading,
                            modifier = Modifier.weight(0.4f)
                        )
                        Button(
                            onClick = onAccept,
                            enabled = !isActionLoading,
                            modifier = Modifier.weight(0.6f).testTag("accept_job_${request.id}")
                        ) { Text("Accept Job") }
                    }
                }
                ServiceRequestStatus.ACCEPTED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DestructiveOutlinedButton("Cancel", onCancel, Modifier.weight(0.35f), !isActionLoading)
                        Button(onClick = onOnTheWay, enabled = !isActionLoading, modifier = Modifier.weight(0.65f)) {
                            Text("I'm On The Way")
                        }
                    }
                }
                ServiceRequestStatus.ON_THE_WAY -> {
                    Button(onClick = onArrived, enabled = !isActionLoading, modifier = Modifier.fillMaxWidth()) {
                        Text("Mark Arrived")
                    }
                }
                ServiceRequestStatus.ARRIVED -> {
                    Button(onClick = onStartRepair, enabled = !isActionLoading, modifier = Modifier.fillMaxWidth()) {
                        Text("Start Repair")
                    }
                }
                ServiceRequestStatus.IN_PROGRESS -> {
                    Button(onClick = onComplete, enabled = !isActionLoading, modifier = Modifier.fillMaxWidth()) {
                        Text("Complete & Set Final Price")
                    }
                }
                else -> {
                    if (request.finalPrice != null) {
                        val split = PaymentSplitCalculator.calculateSplit(request.finalPrice)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DetailInfoRow(
                                    "Final Price",
                                    PaymentSplitCalculator.formatAmount(split.grossAmount, split.currency),
                                    mono = true
                                )
                                DetailInfoRow(
                                    "Platform Fee (${PaymentSplitCalculator.formatPercent(split.commissionPercent)})",
                                    "-${PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency)}",
                                    mono = true
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Your Payout (${PaymentSplitCalculator.formatPercent(split.providerPercent)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldGo
                                    )
                                    Text(
                                        PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGo
                                    )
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
private fun ProviderServicesTab(
    services: List<ProviderServiceResponse>,
    onAdd: () -> Unit,
    onEdit: (ProviderServiceResponse) -> Unit,
    onToggleActive: (ProviderServiceResponse) -> Unit,
    onDelete: (ProviderServiceResponse) -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Offered Services (${services.size})",
                actionLabel = "Refresh",
                onAction = onRefresh
            )
        }
        if (services.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No services listed yet",
                    subtitle = "Publish jump-starts, tire swaps, towing, or engine diagnostics with base pricing.",
                    icon = Icons.Outlined.Handyman,
                    actionLabel = "Add Service",
                    onAction = onAdd
                )
            }
        } else {
            items(services, key = { it.id }) { svc ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(svc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    LocationHelper.formatCurrency(svc.basePrice),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(checked = svc.isActive, onCheckedChange = { onToggleActive(svc) })
                        }
                        if (!svc.description.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(svc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { onEdit(svc) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_edit_service))
                            }
                            IconButton(onClick = { onDelete(svc) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.cd_delete_service), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
    }
}

@Composable
private fun ProviderProfileTab(
    uiState: ProviderUiState,
    userPhone: String,
    onSaveProfile: (
        name: String,
        desc: String,
        phone: String,
        addr: String,
        city: String,
        state: String,
        pin: String,
        lat: Double?,
        lng: Double?,
        radius: Double
    ) -> Unit
) {
    val existing = uiState.profile
    var businessName by remember(existing) { mutableStateOf(existing?.businessName.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: userPhone) }
    var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
    var city by remember(existing) { mutableStateOf(existing?.city.orEmpty()) }
    var state by remember(existing) { mutableStateOf(existing?.state.orEmpty()) }
    var pincode by remember(existing) { mutableStateOf(existing?.pincode.orEmpty()) }
    var radiusText by remember(existing) { mutableStateOf((existing?.serviceRadiusKm ?: 10.0).toString()) }
    var latText by remember(existing) { mutableStateOf(existing?.latitude?.toString().orEmpty()) }
    var lngText by remember(existing) { mutableStateOf(existing?.longitude?.toString().orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
//        if (existing != null) {
//            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
//                GenericStatusPill(
//                    label = if (existing.isVerified) "Verified" else "Pending Verification",
//                    isPositive = existing.isVerified,
//                    isWarning = !existing.isVerified
//                )
//                if (existing.isVerified) {
//                    Icon(Icons.Outlined.Verified, contentDescription = null, tint = EmeraldGo, modifier = Modifier.size(18.dp))
//                }
//            }
//        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (existing == null) "Create Workshop Profile" else "Edit Workshop Profile",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Workshop Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Street Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("Pincode") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = radiusText,
                        onValueChange = { radiusText = it },
                        label = { Text("Radius (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Latitude") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Longitude") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onSaveProfile(
                            businessName,
                            description,
                            phone,
                            address,
                            city,
                            state,
                            pincode,
                            latText.toDoubleOrNull(),
                            lngText.toDoubleOrNull(),
                            (radiusText.toDoubleOrNull() ?: 10.0).coerceIn(1.0, 100.0)
                        )
                    },
                    enabled = !uiState.isActionLoading && businessName.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_provider_profile_button")
                ) {
                    Text(if (existing == null) "Create Profile" else "Save Changes")
                }
            }
        }

        // Own customer reviews
        if (uiState.reviews.isNotEmpty()) {
            SectionHeader("Customer Reviews (${uiState.reviews.size})")
            uiState.reviews.forEach { rev ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("★".repeat(rev.rating.coerceIn(1, 5)), color = AmberPending)
                            Text(LocationHelper.formatTimestamp(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!rev.comment.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderServiceFormSheet(
    existing: ProviderServiceResponse?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, basePrice: Double) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var priceText by remember { mutableStateOf((existing?.basePrice ?: 0.0).toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (existing == null) "Add Service Offering" else "Edit Service Offering",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Service Name") },
                placeholder = { Text("Battery Jump Start") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("service_name_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Base Price") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("service_price_input")
            )
            val price = priceText.toDoubleOrNull()
            Button(
                onClick = { onSave(name, description, price ?: 0.0) },
                enabled = !isLoading && name.trim().length >= 2 && price != null && price >= 0.0,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_service_button")
            ) {
                Text(if (existing == null) "Add Service" else "Update Service")
            }
        }
    }
}
