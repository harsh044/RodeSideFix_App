package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.ServiceRequestStatus
import com.example.ui.components.DestructiveOutlinedButton
import com.example.ui.components.DetailInfoRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenericStatusPill
import com.example.ui.components.InlineBanner
import com.example.ui.components.InteractiveStarRating
import com.example.ui.components.LiveDispatchRadarCanvas
import com.example.ui.components.RequestTimelineStepper
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.CustomerUiState
import com.example.util.LocationHelper

@Composable
fun CustomerRequestsTab(
    requests: List<ServiceRequestResponse>,
    onOpenDetail: (ServiceRequestResponse) -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Dispatch History (${requests.size})",
                actionLabel = "Refresh",
                onAction = onRefresh
            )
        }
        if (requests.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = "No service requests yet",
                    subtitle = "Find a nearby mechanic on the Dispatch tab to request roadside assistance.",
                    icon = Icons.Outlined.ReceiptLong
                )
            }
        } else {
            items(requests, key = { it.id }) { req ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail(req) }
                        .testTag("request_card_${req.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = LocationHelper.formatShortId(req.id),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusPill(req.status)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = req.problemDescription,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!req.customerAddress.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = req.customerAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        RequestTimelineStepper(req.status)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = LocationHelper.formatTimestamp(req.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val price = req.finalPrice ?: req.estimatedPrice
                            Text(
                                text = if (price != null) LocationHelper.formatCurrency(price) else "Tap to track",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerRequestDetailScreen(
    request: ServiceRequestResponse,
    uiState: CustomerUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshGps: () -> Unit,
    onCancel: (String) -> Unit,
    onCreatePaymentOrder: () -> Unit,
    onVerifyPayment: (orderId: String, paymentId: String, signature: String) -> Unit,
    onCheckPaymentStatus: (paymentId: String) -> Unit,
    onSubmitReview: (rating: Int, comment: String) -> Unit,
    onDismissMessages: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val status = ServiceRequestStatus.fromApi(request.status)
    var showCancelDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showVerifyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Request ${LocationHelper.formatShortId(request.id)}", style = MaterialTheme.typography.titleLarge)
                        Text(status.displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.cd_refresh))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InlineBanner(uiState.errorMessage, isError = true, onDismiss = onDismissMessages)
            InlineBanner(uiState.successMessage, isError = false, onDismiss = onDismissMessages)

            // Status & Timeline card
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
                        Text("Live Status", style = MaterialTheme.typography.titleMedium)
                        StatusPill(request.status)
                    }
                    Spacer(Modifier.height(14.dp))
                    RequestTimelineStepper(request.status)
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(10.dp))
                    Text(request.problemDescription, style = MaterialTheme.typography.bodyLarge)
                    if (!request.providerNote.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Mechanic note: ${request.providerNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!request.cancellationReason.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Cancellation reason: ${request.cancellationReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    DetailInfoRow("Address", request.customerAddress ?: "Not specified")
                    DetailInfoRow("Estimated Price", LocationHelper.formatCurrency(request.estimatedPrice))
                    DetailInfoRow("Final Price", LocationHelper.formatCurrency(request.finalPrice))
                    DetailInfoRow("Created", LocationHelper.formatTimestamp(request.createdAt), mono = true)
                    if (request.completedAt != null) {
                        DetailInfoRow("Completed", LocationHelper.formatTimestamp(request.completedAt), mono = true)
                    }
                }
            }

            // Live GPS Tracking Radar
            LiveDispatchRadarCanvas(
                customerLat = request.latitude,
                customerLng = request.longitude,
                providerLat = uiState.trackedLocation?.latitude,
                providerLng = uiState.trackedLocation?.longitude
            )
            OutlinedButton(
                onClick = onRefreshGps,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("refresh_gps_button")
            ) {
                Icon(Icons.Outlined.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Refresh Live Provider GPS")
            }

            // Payment Section (Razorpay endpoints)
            if (status == ServiceRequestStatus.COMPLETED || uiState.activePaymentOrder != null || uiState.verifiedPayment != null) {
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Payment (Razorpay)", style = MaterialTheme.typography.titleMedium)
                            }
                            uiState.verifiedPayment?.let {
                                GenericStatusPill(it.status, isPositive = it.status.equals("paid", true) || it.status.equals("success", true), isWarning = true)
                            }
                        }

                        uiState.activePaymentOrder?.let { order ->
                            DetailInfoRow("Order ID", order.razorpayOrderId, mono = true)
                            DetailInfoRow("Amount", "${order.currency} ${order.amount}", mono = true)
                            DetailInfoRow("Status", order.status)
                        }
                        uiState.verifiedPayment?.let { pay ->
                            DetailInfoRow("Payment ID", pay.razorpayPaymentId ?: pay.id, mono = true)
                            DetailInfoRow("Paid At", LocationHelper.formatTimestamp(pay.paidAt), mono = true)
                        }

                        Button(
                            onClick = onCreatePaymentOrder,
                            enabled = !uiState.isActionLoading,
                            modifier = Modifier.fillMaxWidth().testTag("create_payment_order_button")
                        ) {
                            Text("Create Razorpay Order")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showVerifyDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Verify", maxLines = 1, softWrap = false)
                            }
                            val testUrl = uiState.lastPaymentTestUrl
                            if (!testUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(testUrl)))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Checkout", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        val paymentId = uiState.activePaymentOrder?.paymentId ?: uiState.verifiedPayment?.id
                        if (paymentId != null) {
                            TextButton(
                                onClick = { onCheckPaymentStatus(paymentId) },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Refresh Payment Status")
                            }
                        }
                    }
                }
            }

            // Review Button for completed requests
            if (status == ServiceRequestStatus.COMPLETED) {
                Button(
                    onClick = { showReviewDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("write_review_button")
                ) {
                    Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Rate & Review Mechanic")
                }
            }

            // Cancel Request Button
            if (status in listOf(
                    ServiceRequestStatus.PENDING,
                    ServiceRequestStatus.ACCEPTED,
                    ServiceRequestStatus.ON_THE_WAY
                )
            ) {
                DestructiveOutlinedButton(
                    label = "Cancel Service Request",
                    onClick = { showCancelDialog = true },
                    enabled = !uiState.isActionLoading,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_request_button")
                )
            }
        }
    }

    if (showCancelDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Service Request") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (min. 3 chars)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 3,
                    onClick = {
                        onCancel(reason)
                        showCancelDialog = false
                    }
                ) { Text("Confirm Cancel") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep Request") }
            }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate Service") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    InteractiveStarRating(rating = rating, onRatingSelected = { rating = it })
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Share your feedback (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("review_comment_input")
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(rating, comment)
                    showReviewDialog = false
                }) { Text("Submit Review") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showVerifyDialog) {
        var orderId by remember { mutableStateOf(uiState.activePaymentOrder?.razorpayOrderId.orEmpty()) }
        var paymentId by remember { mutableStateOf("") }
        var signature by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = { Text("Verify Razorpay Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = orderId, onValueChange = { orderId = it }, label = { Text("Order ID") }, singleLine = true)
                    OutlinedTextField(value = paymentId, onValueChange = { paymentId = it }, label = { Text("Payment ID") }, singleLine = true)
                    OutlinedTextField(value = signature, onValueChange = { signature = it }, label = { Text("Signature") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = orderId.length >= 5 && paymentId.length >= 5 && signature.length >= 5,
                    onClick = {
                        onVerifyPayment(orderId.trim(), paymentId.trim(), signature.trim())
                        showVerifyDialog = false
                    }
                ) { Text("Verify Payment") }
            },
            dismissButton = {
                TextButton(onClick = { showVerifyDialog = false }) { Text("Cancel") }
            }
        )
    }
}
