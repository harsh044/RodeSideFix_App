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
import com.example.data.model.PaymentOrderResponse
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.ServiceRequestStatus
import com.example.data.model.UserResponse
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
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldGo
import com.example.ui.viewmodel.CustomerUiState
import com.example.util.LocationHelper
import com.example.util.PaymentSplitCalculator
import com.example.util.RazorpayCheckoutManager
import com.example.util.RazorpayResult
import com.example.util.findActivity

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
    user: UserResponse,
    uiState: CustomerUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshGps: () -> Unit,
    onCancel: (String) -> Unit,
    onCreatePaymentOrder: (((PaymentOrderResponse) -> Unit)?) -> Unit,
    onVerifyPayment: (orderId: String, paymentId: String, signature: String) -> Unit,
    onCheckPaymentStatus: (paymentId: String) -> Unit,
    onPaymentError: (String) -> Unit,
    onPaymentInfo: (String) -> Unit,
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

            // Payment Section (Razorpay Checkout + 5% Admin / 95% Garage Split)
            if (status == ServiceRequestStatus.COMPLETED || uiState.activePaymentOrder != null || uiState.verifiedPayment != null) {
                val activeOrder = uiState.activePaymentOrder
                val verifiedPay = uiState.verifiedPayment
                val isPaid = PaymentSplitCalculator.isPaidStatus(verifiedPay?.status)
                val split = remember(verifiedPay, activeOrder, request.finalPrice) {
                    when {
                        verifiedPay != null -> PaymentSplitCalculator.fromPayment(verifiedPay)
                        activeOrder != null -> PaymentSplitCalculator.fromOrder(activeOrder)
                        else -> PaymentSplitCalculator.calculateSplit(request.finalPrice ?: 0.0)
                    }
                }

                fun launchRazorpay(order: PaymentOrderResponse) {
                    val activity = context.findActivity()
                    if (activity == null) {
                        onPaymentError("Unable to find active screen for Razorpay Checkout.")
                        return
                    }
                    val orderSplit = PaymentSplitCalculator.fromOrder(order)
                    RazorpayCheckoutManager.launchCheckout(
                        activity = activity,
                        order = order,
                        user = user,
                        request = request,
                        split = orderSplit
                    ) { result ->
                        when (result) {
                            is RazorpayResult.Success -> {
                                onVerifyPayment(result.orderId, result.paymentId, result.signature)
                            }
                            is RazorpayResult.Cancelled -> {
                                onPaymentInfo(result.message)
                            }
                            is RazorpayResult.Error -> {
                                onPaymentError(result.message)
                            }
                        }
                    }
                }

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
                            val statusLabel = verifiedPay?.status ?: activeOrder?.status
                            if (!statusLabel.isNullOrBlank()) {
                                GenericStatusPill(
                                    statusLabel,
                                    isPositive = PaymentSplitCalculator.isPaidStatus(statusLabel),
                                    isWarning = PaymentSplitCalculator.isPendingStatus(statusLabel)
                                )
                            }
                        }

                        // Breakdown showing 5% Admin cut and 95% Garage Owner payout
                        if (split.grossAmount.signum() > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Payment Breakdown",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    DetailInfoRow(
                                        "Service Total",
                                        PaymentSplitCalculator.formatAmount(split.grossAmount, split.currency),
                                        mono = true
                                    )
                                    DetailInfoRow(
                                        "Platform Fee (${PaymentSplitCalculator.formatPercent(split.commissionPercent)})",
                                        PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency),
                                        mono = true
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Garage Owner Payout (${PaymentSplitCalculator.formatPercent(split.providerPercent)})",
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

                        activeOrder?.let { order ->
                            DetailInfoRow("Order ID", order.razorpayOrderId, mono = true)
                            DetailInfoRow("Amount", PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(order.amount), order.currency), mono = true)
                            DetailInfoRow("Order Status", order.status)
                        }
                        verifiedPay?.let { pay ->
                            DetailInfoRow("Payment ID", pay.razorpayPaymentId ?: pay.id, mono = true)
                            DetailInfoRow("Paid At", LocationHelper.formatTimestamp(pay.paidAt), mono = true)
                        }

                        if (!isPaid) {
                            Button(
                                onClick = {
                                    val existing = activeOrder
                                    if (existing != null && !PaymentSplitCalculator.isPaidStatus(existing.status)) {
                                        launchRazorpay(existing)
                                    } else {
                                        onCreatePaymentOrder { newOrder -> launchRazorpay(newOrder) }
                                    }
                                },
                                enabled = !uiState.isActionLoading,
                                modifier = Modifier.fillMaxWidth().testTag("pay_with_razorpay_button")
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                val payLabel = if (split.grossAmount.signum() > 0) {
                                    "Pay ${PaymentSplitCalculator.formatAmount(split.grossAmount, split.currency)} with Razorpay"
                                } else {
                                    "Pay with Razorpay"
                                }
                                Text(payLabel, maxLines = 1, softWrap = false)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onCreatePaymentOrder(null) },
                                    enabled = !uiState.isActionLoading,
                                    modifier = Modifier.weight(1f).testTag("create_payment_order_button")
                                ) {
                                    Text(if (activeOrder == null) "Create Order" else "New Order", maxLines = 1, softWrap = false)
                                }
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
                                        Text("Web", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Payment received via Razorpay. ${PaymentSplitCalculator.formatPercent(split.commissionPercent)} (${PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency)}) Platform Fee and ${PaymentSplitCalculator.formatPercent(split.providerPercent)} (${PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency)}) to Garage Owner.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldGo
                            )
                        }

                        val paymentId = activeOrder?.paymentId ?: verifiedPay?.id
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
