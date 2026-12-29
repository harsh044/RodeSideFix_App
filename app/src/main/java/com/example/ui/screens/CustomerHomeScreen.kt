package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ElectricRickshaw
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FuelType
import com.example.data.model.NearbyProvider
import com.example.data.model.NearbyServiceItem
import com.example.data.model.ServiceRequestStatus
import com.example.data.model.UserResponse
import com.example.data.model.VehicleCreate
import com.example.data.model.VehicleResponse
import com.example.data.model.VehicleType
import com.example.data.model.VehicleUpdate
import com.example.ui.components.DestructiveOutlinedButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.InlineBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsActionRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldGo
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.CustomerUiState
import com.example.ui.viewmodel.CustomerViewModel
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShellScreen(
    user: UserResponse,
    authState: AuthUiState,
    viewModel: CustomerViewModel,
    uiState: CustomerUiState,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDetailRequestId by rememberSaveable { mutableStateOf<String?>(null) }

    var showVehicleSheet by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleResponse?>(null) }
    var vehiclePendingDelete by remember { mutableStateOf<VehicleResponse?>(null) }

    var providerForDispatch by remember { mutableStateOf<NearbyProvider?>(null) }
    var providerForReviews by remember { mutableStateOf<NearbyProvider?>(null) }
    var showManualLocationDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val coords = LocationHelper.getCurrentLocation(context)
                if (coords != null) {
                    viewModel.setCoordinatesAndSearch(coords.first, coords.second)
                } else {
                    showManualLocationDialog = true
                }
            }
        } else {
            showManualLocationDialog = true
        }
    }

    fun triggerGpsSearch() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            scope.launch {
                val coords = LocationHelper.getCurrentLocation(context)
                if (coords != null) {
                    viewModel.setCoordinatesAndSearch(coords.first, coords.second)
                } else {
                    showManualLocationDialog = true
                }
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadInitialData()
    }

    if (showDetailRequestId != null && uiState.selectedRequest != null) {
        CustomerRequestDetailScreen(
            request = uiState.selectedRequest,
            user = user,
            uiState = uiState,
            onBack = { showDetailRequestId = null },
            onRefresh = { viewModel.refreshRequestDetail(uiState.selectedRequest.id) },
            onRefreshGps = { viewModel.fetchProviderTrackingLocation(uiState.selectedRequest.id) },
            onCancel = { reason -> viewModel.cancelRequest(uiState.selectedRequest.id, reason) },
            onCreatePaymentOrder = { onOrderReady ->
                viewModel.createPaymentOrder(uiState.selectedRequest.id, onOrderReady)
            },
            onVerifyPayment = { orderId, payId, sig -> viewModel.verifyPayment(orderId, payId, sig) },
            onCheckPaymentStatus = { payId -> viewModel.checkPaymentStatus(payId) },
            onPaymentError = viewModel::reportPaymentError,
            onPaymentInfo = viewModel::reportPaymentInfo,
            onSubmitReview = { rating, comment ->
                viewModel.submitReview(uiState.selectedRequest.id, rating, comment)
            },
            onDismissMessages = viewModel::clearMessages
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                0 -> "RoadSide Fix"
                                1 -> "My Garage"
                                2 -> "Service Requests"
                                else -> "Notifications"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "Driver · ${user.name}",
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
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = stringResource(R.string.cd_sign_out)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingVehicle = null
                        showVehicleSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_vehicle_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_vehicle))
                }
            }
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            if (selectedTab == 0) Icons.Rounded.Build else Icons.Outlined.Build,
                            contentDescription = "Dispatch"
                        )
                    },
                    label = { Text("Dispatch", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_customer_dispatch")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            if (selectedTab == 1) Icons.Rounded.DirectionsCar else Icons.Outlined.DirectionsCar,
                            contentDescription = "Vehicles"
                        )
                    },
                    label = { Text("Vehicles", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_customer_vehicles")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = {
                        selectedTab = 2
                        viewModel.loadRequests()
                    },
                    icon = {
                        Icon(
                            if (selectedTab == 2) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Requests"
                        )
                    },
                    label = { Text("Requests", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_customer_requests")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = {
                        selectedTab = 3
                        viewModel.loadNotifications()
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.unreadCount > 0) {
                                    Badge { Text("${uiState.unreadCount}") }
                                }
                            }
                        ) {
                            Icon(
                                if (selectedTab == 3) Icons.Rounded.Notifications else Icons.Outlined.Notifications,
                                contentDescription = "Alerts"
                            )
                        }
                    },
                    label = { Text("Alerts", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("nav_customer_alerts")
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
                0 -> CustomerDispatchTab(
                    uiState = uiState,
                    onUseGps = ::triggerGpsSearch,
                    onEnterManualLocation = { showManualLocationDialog = true },
                    onRadiusChange = { viewModel.updateRadius(it) },
                    onSearchNearby = {
                        val lat = uiState.latitude
                        val lng = uiState.longitude
                        if (lat != null && lng != null) {
                            viewModel.searchNearbyProviders(lat, lng, uiState.radiusKm.toDouble())
                        } else {
                            triggerGpsSearch()
                        }
                    },
                    onSelectVehicle = viewModel::selectVehicle,
                    onAddVehicleClick = {
                        selectedTab = 1
                        editingVehicle = null
                        showVehicleSheet = true
                    },
                    onRequestProvider = { provider -> providerForDispatch = provider },
                    onViewReviews = { provider ->
                        providerForReviews = provider
                        viewModel.loadProviderReviews(provider.id)
                    },
                    onOpenActiveRequest = { req ->
                        viewModel.openRequestDetail(req)
                        showDetailRequestId = req.id
                    },
                    onRefreshAll = viewModel::refreshAll
                )
                1 -> CustomerVehiclesTab(
                    vehicles = uiState.vehicles,
                    selectedVehicleId = uiState.selectedVehicleId,
                    onSelect = viewModel::selectVehicle,
                    onAdd = {
                        editingVehicle = null
                        showVehicleSheet = true
                    },
                    onEdit = { v ->
                        editingVehicle = v
                        showVehicleSheet = true
                    },
                    onDelete = { v -> vehiclePendingDelete = v },
                    onRefresh = viewModel::loadVehicles
                )
                2 -> CustomerRequestsTab(
                    requests = uiState.requests,
                    onOpenDetail = { req ->
                        viewModel.openRequestDetail(req)
                        showDetailRequestId = req.id
                    },
                    onRefresh = viewModel::loadRequests
                )
                3 -> NotificationsTabContent(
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

    if (showVehicleSheet) {
        VehicleFormSheet(
            existing = editingVehicle,
            isLoading = uiState.isActionLoading,
            onDismiss = { showVehicleSheet = false },
            onSave = { createReq, updateReq ->
                val target = editingVehicle
                if (target == null && createReq != null) {
                    viewModel.createVehicle(createReq) { showVehicleSheet = false }
                } else if (target != null && updateReq != null) {
                    viewModel.updateVehicle(target.id, updateReq) { showVehicleSheet = false }
                }
            }
        )
    }

    vehiclePendingDelete?.let { vehicle ->
        AlertDialog(
            onDismissRequest = { vehiclePendingDelete = null },
            title = { Text("Remove Vehicle?") },
            text = { Text("Delete ${vehicle.brand} ${vehicle.model} (${vehicle.registrationNumber}) from your garage?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteVehicle(vehicle.id)
                    vehiclePendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { vehiclePendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showManualLocationDialog) {
        ManualLocationDialog(
            initialLat = uiState.latitude,
            initialLng = uiState.longitude,
            onDismiss = { showManualLocationDialog = false },
            onConfirm = { lat, lng ->
                showManualLocationDialog = false
                viewModel.setCoordinatesAndSearch(lat, lng)
            }
        )
    }

    providerForDispatch?.let { provider ->
        CreateServiceRequestSheet(
            provider = provider,
            vehicles = uiState.vehicles,
            preselectedVehicleId = uiState.selectedVehicleId,
            latitude = uiState.latitude ?: 0.0,
            longitude = uiState.longitude ?: 0.0,
            isDispatching = uiState.isDispatching,
            onDismiss = { providerForDispatch = null },
            onAddVehicleFirst = {
                providerForDispatch = null
                selectedTab = 1
                editingVehicle = null
                showVehicleSheet = true
            },
            onSubmit = { vehicleId, serviceId, desc, addr, lat, lng ->
                viewModel.createServiceRequest(
                    providerId = provider.id,
                    vehicleId = vehicleId,
                    serviceId = serviceId,
                    problemDescription = desc,
                    address = addr,
                    latitude = lat,
                    longitude = lng
                ) { created ->
                    providerForDispatch = null
                    selectedTab = 2
                    showDetailRequestId = created.id
                }
            }
        )
    }

    providerForReviews?.let { provider ->
        ProviderReviewsSheet(
            provider = provider,
            ratingSummary = uiState.providerRatings[provider.id],
            reviews = uiState.selectedProviderReviews,
            isLoading = uiState.isReviewsLoading,
            onDismiss = { providerForReviews = null }
        )
    }
}

@Composable
private fun CustomerDispatchTab(
    uiState: CustomerUiState,
    onUseGps: () -> Unit,
    onEnterManualLocation: () -> Unit,
    onRadiusChange: (Float) -> Unit,
    onSearchNearby: () -> Unit,
    onSelectVehicle: (String) -> Unit,
    onAddVehicleClick: () -> Unit,
    onRequestProvider: (NearbyProvider) -> Unit,
    onViewReviews: (NearbyProvider) -> Unit,
    onOpenActiveRequest: (com.example.data.model.ServiceRequestResponse) -> Unit,
    onRefreshAll: () -> Unit
) {
    val activeRequest = remember(uiState.requests) {
        uiState.requests.firstOrNull {
            val st = ServiceRequestStatus.fromApi(it.status)
            st != ServiceRequestStatus.COMPLETED &&
                st != ServiceRequestStatus.CANCELLED &&
                st != ServiceRequestStatus.REJECTED
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero twilight roadside assistance banner
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_hero_roadside)
            } else null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_roadside,
                    contentDescription = stringResource(R.string.cd_hero_roadside),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE80B0F14),
                                    Color(0xAA0B0F14),
                                    Color(0x220B0F14)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text(
                            text = "24/7 EMERGENCY DISPATCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Mobile mechanics\non demand",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Battery jump, flat tire, fuel & towing near your GPS pin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Active Request tracker banner
        if (activeRequest != null) {
            item {
                Surface(
                    onClick = { onOpenActiveRequest(activeRequest) },
                    color = MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_request_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE DISPATCH ${LocationHelper.formatShortId(activeRequest.id)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeRequest.problemDescription,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        StatusPill(activeRequest.status)
                    }
                }
            }
        }

        // Vehicle Selector Strip
        item {
            SectionHeader(
                title = "Active Vehicle",
                actionLabel = "+ Add",
                onAction = onAddVehicleClick
            )
            Spacer(Modifier.height(8.dp))
            if (uiState.vehicles.isEmpty()) {
                OutlinedButton(
                    onClick = onAddVehicleClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add your first vehicle to request repair")
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.vehicles, key = { it.id }) { vehicle ->
                        val isSelected = vehicle.id == uiState.selectedVehicleId
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectVehicle(vehicle.id) },
                            leadingIcon = {
                                Icon(
                                    imageVector = vehicleIcon(vehicle.vehicleType),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    "${vehicle.brand} ${vehicle.model} · ${vehicle.registrationNumber}",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }
        }

        // Search Controls Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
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
                                text = "Search Location",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (uiState.latitude != null && uiState.longitude != null) {
                                    "${LocationHelper.formatCoord(uiState.latitude)}, ${LocationHelper.formatCoord(uiState.longitude)}"
                                } else {
                                    "Tap GPS or enter coordinates"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onUseGps,
                                modifier = Modifier.testTag("use_gps_button")
                            ) {
                                Icon(
                                    Icons.Outlined.GpsFixed,
                                    contentDescription = stringResource(R.string.cd_use_gps),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onEnterManualLocation,
                                modifier = Modifier.testTag("manual_location_button")
                            ) {
                                Icon(
                                    Icons.Outlined.LocationOn,
                                    contentDescription = "Set coordinates manually"
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Search radius",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${uiState.radiusKm.toInt()} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = uiState.radiusKm,
                        onValueChange = onRadiusChange,
                        valueRange = 1f..50f
                    )
                    Button(
                        onClick = onSearchNearby,
                        enabled = !uiState.isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_providers_button")
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Find Nearby Mechanics")
                    }
                }
            }
        }

        // Dashboard metrics strip if returned by API
//        if (uiState.dashboardMetrics.isNotEmpty()) {
//            item {
//                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
//                    items(uiState.dashboardMetrics.entries.toList()) { (k, v) ->
//                        Surface(
//                            color = MaterialTheme.colorScheme.surface,
//                            shape = RoundedCornerShape(12.dp),
//                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
//                        ) {
//                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
//                                Text(
//                                    text = k.replace("_", " ").uppercase(),
//                                    style = MaterialTheme.typography.labelSmall,
//                                    color = MaterialTheme.colorScheme.onSurfaceVariant
//                                )
//                                Text(
//                                    text = v,
//                                    style = MaterialTheme.typography.titleMedium,
//                                    fontWeight = FontWeight.Bold
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }

        // Nearby Providers List
        item {
            SectionHeader(
                title = "Nearby Providers (${uiState.nearbyProviders.size})",
                actionLabel = "Refresh",
                onAction = onRefreshAll
            )
        }

        if (uiState.nearbyProviders.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (uiState.latitude == null) "Locate mechanics near you" else "No mechanics in range",
                    subtitle = if (uiState.latitude == null) {
                        "Share your GPS position or enter coordinates to discover available roadside technicians."
                    } else {
                        "Try expanding your search radius above or checking another location."
                    },
                    icon = Icons.Outlined.LocalShipping,
                    actionLabel = "Use GPS Location",
                    onAction = onUseGps
                )
            }
        } else {
            items(uiState.nearbyProviders, key = { it.id }) { provider ->
                val rating = uiState.providerRatings[provider.id]
                NearbyProviderCard(
                    provider = provider,
                    ratingAverage = rating?.averageRating ?: provider.averageRating,
                    ratingCount = rating?.totalReviews ?: provider.totalReviews,
                    onRequestClick = { onRequestProvider(provider) },
                    onReviewsClick = { onViewReviews(provider) }
                )
            }
        }
    }
}

@Composable
private fun NearbyProviderCard(
    provider: NearbyProvider,
    ratingAverage: Double?,
    ratingCount: Int?,
    onRequestClick: () -> Unit,
    onReviewsClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("provider_card_${provider.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = provider.businessName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (provider.isVerified) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = "Verified provider",
                                tint = EmeraldGo,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val locationLine = listOfNotNull(provider.address, provider.city, provider.state)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    if (locationLine.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = locationLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                GenericStatusPill(
                    label = if (provider.isAvailable) "Online" else "Busy",
                    isPositive = provider.isAvailable,
                    isWarning = !provider.isAvailable
                )
            }

            if (!provider.description.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = provider.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onReviewsClick,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AmberPending,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (ratingAverage != null && ratingAverage > 0) {
                                "${String.format("%.1f", ratingAverage)}${ratingCount?.let { " ($it)" } ?: ""}"
                            } else {
                                "Reviews"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (provider.distanceKm != null) {
                    Text(
                        text = LocationHelper.formatDistance(provider.distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!provider.phone.isNullOrBlank()) {
                    Text(
                        text = provider.phone,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (provider.services.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(provider.services) { svc ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${svc.name}${svc.basePrice?.let { " · ${LocationHelper.formatCurrency(it)}" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onReviewsClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Text("Reviews", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onRequestClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("dispatch_provider_${provider.id}")
                ) {
                    Text("Request Help", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun CustomerVehiclesTab(
    vehicles: List<VehicleResponse>,
    selectedVehicleId: String?,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (VehicleResponse) -> Unit,
    onDelete: (VehicleResponse) -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Registered Vehicles (${vehicles.size})",
                actionLabel = "Refresh",
                onAction = onRefresh
            )
        }
        if (vehicles.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "Your garage is empty",
                    subtitle = "Save your car, bike, or auto details once for instant one-tap roadside dispatch.",
                    imageRes = R.drawable.img_empty_garage,
                    actionLabel = "Add Vehicle",
                    onAction = onAdd
                )
            }
        } else {
            items(vehicles, key = { it.id }) { vehicle ->
                val isSelected = vehicle.id == selectedVehicleId
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(vehicle.id) }
                        .testTag("vehicle_card_${vehicle.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = vehicleIcon(vehicle.vehicleType),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${vehicle.brand} ${vehicle.model}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = vehicle.registrationNumber.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val meta = listOfNotNull(
                                VehicleType.fromApi(vehicle.vehicleType).displayLabel,
                                vehicle.fuelType?.let { FuelType.fromApi(it).displayLabel },
                                vehicle.year?.toString(),
                                vehicle.color
                            ).joinToString(" · ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onEdit(vehicle) },
                            modifier = Modifier.testTag("edit_vehicle_${vehicle.id}")
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_edit_vehicle)
                            )
                        }
                        IconButton(
                            onClick = { onDelete(vehicle) },
                            modifier = Modifier.testTag("delete_vehicle_${vehicle.id}")
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.cd_delete_vehicle),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleFormSheet(
    existing: VehicleResponse?,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (VehicleCreate?, VehicleUpdate?) -> Unit
) {
    var vehicleType by remember { mutableStateOf(VehicleType.fromApi(existing?.vehicleType)) }
    var fuelType by remember { mutableStateOf(existing?.fuelType?.let { FuelType.fromApi(it) } ?: FuelType.PETROL) }
    var brand by remember { mutableStateOf(existing?.brand.orEmpty()) }
    var model by remember { mutableStateOf(existing?.model.orEmpty()) }
    var regNumber by remember { mutableStateOf(existing?.registrationNumber.orEmpty()) }
    var yearText by remember { mutableStateOf(existing?.year?.toString().orEmpty()) }
    var color by remember { mutableStateOf(existing?.color.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (existing == null) "Add Vehicle" else "Edit Vehicle",
                style = MaterialTheme.typography.headlineMedium
            )
            Text("Vehicle Type", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleType.entries.forEach { vt ->
                    FilterChip(
                        selected = vehicleType == vt,
                        onClick = { vehicleType = vt },
                        label = { Text(vt.displayLabel, maxLines = 1, softWrap = false) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
                    placeholder = { Text("Toyota") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("vehicle_brand_input")
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    placeholder = { Text("Corolla") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("vehicle_model_input")
                )
            }
            OutlinedTextField(
                value = regNumber,
                onValueChange = { regNumber = it.uppercase() },
                label = { Text("Registration Number") },
                placeholder = { Text("MH12AB1234") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vehicle_reg_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text("Color") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Fuel Type", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FuelType.entries) { ft ->
                    FilterChip(
                        selected = fuelType == ft,
                        onClick = { fuelType = ft },
                        label = { Text(ft.displayLabel, maxLines = 1, softWrap = false) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val year = yearText.toIntOrNull()
                    if (existing == null) {
                        onSave(
                            VehicleCreate(
                                vehicleType = vehicleType.apiValue,
                                brand = brand.trim(),
                                model = model.trim(),
                                registrationNumber = regNumber.trim(),
                                year = year,
                                fuelType = fuelType.apiValue,
                                color = color.trim().ifBlank { null }
                            ),
                            null
                        )
                    } else {
                        onSave(
                            null,
                            VehicleUpdate(
                                vehicleType = vehicleType.apiValue,
                                brand = brand.trim(),
                                model = model.trim(),
                                registrationNumber = regNumber.trim(),
                                year = year,
                                fuelType = fuelType.apiValue,
                                color = color.trim().ifBlank { null }
                            )
                        )
                    }
                },
                enabled = !isLoading && brand.trim().length >= 2 && model.trim().isNotEmpty() && regNumber.trim().length >= 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_vehicle_button")
            ) {
                Text(if (existing == null) "Save to Garage" else "Update Vehicle")
            }
        }
    }
}

@Composable
private fun ManualLocationDialog(
    initialLat: Double?,
    initialLng: Double?,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double) -> Unit
) {
    var latStr by remember { mutableStateOf(initialLat?.toString() ?: "19.0760") }
    var lngStr by remember { mutableStateOf(initialLng?.toString() ?: "72.8777") }
    val lat = latStr.toDoubleOrNull()
    val lng = lngStr.toDoubleOrNull()
    val valid = lat != null && lat in -90.0..90.0 && lng != null && lng in -180.0..180.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Search Coordinates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter latitude and longitude to search nearby service providers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = latStr,
                    onValueChange = { latStr = it },
                    label = { Text("Latitude (-90 to 90)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = lngStr,
                    onValueChange = { lngStr = it },
                    label = { Text("Longitude (-180 to 180)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = { onConfirm(lat!!, lng!!) }
            ) { Text("Search") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateServiceRequestSheet(
    provider: NearbyProvider,
    vehicles: List<VehicleResponse>,
    preselectedVehicleId: String?,
    latitude: Double,
    longitude: Double,
    isDispatching: Boolean,
    onDismiss: () -> Unit,
    onAddVehicleFirst: () -> Unit,
    onSubmit: (
        vehicleId: String,
        serviceId: String?,
        description: String,
        address: String,
        lat: Double,
        lng: Double
    ) -> Unit
) {
    var selectedVehicleId by remember {
        mutableStateOf(preselectedVehicleId ?: vehicles.firstOrNull()?.id.orEmpty())
    }
    var selectedService by remember { mutableStateOf<NearbyServiceItem?>(provider.services.firstOrNull()) }
    var problem by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf(latitude.toString()) }
    var lngText by remember { mutableStateOf(longitude.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Dispatch ${provider.businessName}", style = MaterialTheme.typography.headlineMedium)

            if (vehicles.isEmpty()) {
                EmptyStatePanel(
                    title = "Add a vehicle first",
                    subtitle = "The dispatch API requires a registered vehicle ID for service requests.",
                    icon = Icons.Outlined.DirectionsCar,
                    actionLabel = "Add Vehicle",
                    onAction = onAddVehicleFirst
                )
            } else {
                Text("Select Vehicle", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vehicles, key = { it.id }) { v ->
                        FilterChip(
                            selected = v.id == selectedVehicleId,
                            onClick = { selectedVehicleId = v.id },
                            label = { Text("${v.brand} ${v.model} (${v.registrationNumber})", maxLines = 1) }
                        )
                    }
                }

                if (provider.services.isNotEmpty()) {
                    Text("Service Offering (optional)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(provider.services, key = { it.id }) { s ->
                            FilterChip(
                                selected = selectedService?.id == s.id,
                                onClick = {
                                    selectedService = if (selectedService?.id == s.id) null else s
                                },
                                label = {
                                    Text(
                                        "${s.name}${s.basePrice?.let { " · ${LocationHelper.formatCurrency(it)}" } ?: ""}",
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = problem,
                    onValueChange = { problem = it },
                    label = { Text("Describe the issue (min. 5 chars)") },
                    placeholder = { Text("Flat rear left tire on highway shoulder") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("dispatch_problem_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Landmark / Address (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val lat = latText.toDoubleOrNull()
                val lng = lngText.toDoubleOrNull()
                val canSubmit = selectedVehicleId.isNotBlank() &&
                    problem.trim().length >= 5 &&
                    lat != null && lng != null

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        onSubmit(selectedVehicleId, selectedService?.id, problem, address, lat!!, lng!!)
                    },
                    enabled = canSubmit && !isDispatching,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_dispatch_button")
                ) {
                    if (isDispatching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Send Dispatch Request")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderReviewsSheet(
    provider: NearbyProvider,
    ratingSummary: com.example.data.model.ProviderRatingSummary?,
    reviews: List<com.example.data.model.ReviewResponse>,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(provider.businessName, style = MaterialTheme.typography.headlineMedium)
            if (ratingSummary != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberPending)
                    Text(
                        "${String.format("%.1f", ratingSummary.averageRating)} average · ${ratingSummary.totalReviews} reviews",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (reviews.isEmpty()) {
                Text(
                    "No customer reviews yet for this provider.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                reviews.forEach { rev ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "★".repeat(rev.rating.coerceIn(1, 5)) +
                                        "☆".repeat((5 - rev.rating).coerceIn(0, 5)),
                                    color = AmberPending
                                )
                                Text(
                                    LocationHelper.formatTimestamp(rev.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
}

private fun vehicleIcon(typeRaw: String) = when (VehicleType.fromApi(typeRaw)) {
    VehicleType.BIKE -> Icons.Outlined.DirectionsBike
    VehicleType.CAR -> Icons.Outlined.DirectionsCar
    VehicleType.AUTO -> Icons.Outlined.ElectricRickshaw
    VehicleType.OTHER -> Icons.Outlined.LocalShipping
}
