package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApiResult
import com.example.data.model.GaragePayoutRecord
import com.example.data.model.NearbyProvider
import com.example.data.model.NotificationResponse
import com.example.data.model.PaymentOrderResponse
import com.example.data.model.PaymentResponse
import com.example.data.model.ProviderLocationResponse
import com.example.data.model.ProviderRatingSummary
import com.example.data.model.ReviewResponse
import com.example.data.model.ServiceRequestCreate
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.VehicleCreate
import com.example.data.model.VehicleResponse
import com.example.data.model.VehicleUpdate
import com.example.data.model.WalletCalculator
import com.example.data.repository.RoadSideRepository
import com.example.util.PaymentSplitCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CustomerUiState(
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val dashboardMetrics: Map<String, String> = emptyMap(),
    val vehicles: List<VehicleResponse> = emptyList(),
    val selectedVehicleId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusKm: Float = 10f,
    val nearbyProviders: List<NearbyProvider> = emptyList(),
    val providerRatings: Map<String, ProviderRatingSummary> = emptyMap(),
    val selectedProviderReviews: List<ReviewResponse> = emptyList(),
    val isReviewsLoading: Boolean = false,
    val requests: List<ServiceRequestResponse> = emptyList(),
    val selectedRequest: ServiceRequestResponse? = null,
    val trackedLocation: ProviderLocationResponse? = null,
    val activePaymentOrder: PaymentOrderResponse? = null,
    val verifiedPayment: PaymentResponse? = null,
    val notifications: List<NotificationResponse> = emptyList(),
    val unreadOnly: Boolean = false,
    val unreadCount: Int = 0,
    val isDispatching: Boolean = false,
    val lastPaymentTestUrl: String? = null
)

class CustomerViewModel(
    private val repository: RoadSideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerUiState())
    val uiState: StateFlow<CustomerUiState> = _uiState.asStateFlow()

    fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val savedCoords = repository.preferences.lastCoordinatesFlow
            launch { loadDashboard() }
            launch { loadVehicles() }
            launch { loadRequests() }
            launch { loadNotifications() }
            savedCoords.collect { pair ->
                if (pair != null && _uiState.value.latitude == null) {
                    _uiState.update { it.copy(latitude = pair.first, longitude = pair.second) }
                    searchNearbyProviders(pair.first, pair.second, _uiState.value.radiusKm.toDouble())
                }
                return@collect
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun refreshAll() {
        loadDashboard()
        loadVehicles()
        loadRequests()
        loadNotifications()
        val lat = _uiState.value.latitude
        val lng = _uiState.value.longitude
        if (lat != null && lng != null) {
            searchNearbyProviders(lat, lng, _uiState.value.radiusKm.toDouble())
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            when (val res = repository.getCustomerDashboardMetrics()) {
                is ApiResult.Success -> _uiState.update { it.copy(dashboardMetrics = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun loadVehicles() {
        viewModelScope.launch {
            when (val res = repository.getMyVehicles()) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val currentSelection = state.selectedVehicleId
                        val nextSelection = if (res.data.any { it.id == currentSelection }) {
                            currentSelection
                        } else {
                            res.data.firstOrNull()?.id
                        }
                        state.copy(
                            vehicles = res.data,
                            selectedVehicleId = nextSelection,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = res.message, isLoading = false) }
                }
            }
        }
    }

    fun selectVehicle(vehicleId: String) {
        _uiState.update { it.copy(selectedVehicleId = vehicleId) }
    }

    fun createVehicle(request: VehicleCreate, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.createVehicle(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            vehicles = listOf(res.data) + it.vehicles,
                            selectedVehicleId = res.data.id,
                            successMessage = "Added ${res.data.brand} ${res.data.model} to garage."
                        )
                    }
                    onDone()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun updateVehicle(id: String, request: VehicleUpdate, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.updateVehicle(id, request)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            vehicles = state.vehicles.map { if (it.id == id) res.data else it },
                            successMessage = "Vehicle updated."
                        )
                    }
                    onDone()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun deleteVehicle(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.deleteVehicle(id)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val remaining = state.vehicles.filterNot { it.id == id }
                        state.copy(
                            isActionLoading = false,
                            vehicles = remaining,
                            selectedVehicleId = if (state.selectedVehicleId == id) {
                                remaining.firstOrNull()?.id
                            } else state.selectedVehicleId,
                            successMessage = "Vehicle removed from garage."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun updateRadius(radiusKm: Float) {
        _uiState.update { it.copy(radiusKm = radiusKm) }
    }

    fun setCoordinatesAndSearch(lat: Double, lng: Double, radiusKm: Double = _uiState.value.radiusKm.toDouble()) {
        viewModelScope.launch {
            repository.preferences.saveLastCoordinates(lat, lng)
            _uiState.update { it.copy(latitude = lat, longitude = lng, radiusKm = radiusKm.toFloat()) }
            searchNearbyProviders(lat, lng, radiusKm)
        }
    }

    fun searchNearbyProviders(lat: Double, lng: Double, radiusKm: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.getNearbyProviders(lat, lng, radiusKm)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(nearbyProviders = res.data, isLoading = false) }
                    res.data.forEach { provider ->
                        launch { fetchProviderRating(provider.id) }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun fetchProviderRating(providerId: String) {
        viewModelScope.launch {
            when (val res = repository.getProviderRating(providerId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(providerRatings = state.providerRatings + (providerId to res.data))
                    }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun loadProviderReviews(providerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isReviewsLoading = true, selectedProviderReviews = emptyList()) }
            when (val res = repository.getProviderReviews(providerId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isReviewsLoading = false, selectedProviderReviews = res.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isReviewsLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun createServiceRequest(
        providerId: String,
        vehicleId: String,
        serviceId: String?,
        problemDescription: String,
        address: String?,
        latitude: Double,
        longitude: Double,
        onCreated: (ServiceRequestResponse) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDispatching = true, errorMessage = null) }
            val payload = ServiceRequestCreate(
                providerId = providerId,
                vehicleId = vehicleId,
                serviceId = serviceId?.ifBlank { null },
                problemDescription = problemDescription.trim(),
                customerAddress = address?.trim()?.ifBlank { null },
                latitude = latitude,
                longitude = longitude
            )
            when (val res = repository.createServiceRequest(payload)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isDispatching = false,
                            requests = listOf(res.data) + it.requests,
                            selectedRequest = res.data,
                            successMessage = "Dispatch request created!"
                        )
                    }
                    onCreated(res.data)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isDispatching = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun loadRequests() {
        viewModelScope.launch {
            when (val res = repository.getCustomerRequests()) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updatedSelected = state.selectedRequest?.id?.let { id ->
                            res.data.firstOrNull { it.id == id }
                        } ?: state.selectedRequest
                        state.copy(requests = res.data, selectedRequest = updatedSelected)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = res.message) }
                }
            }
        }
    }

    fun openRequestDetail(request: ServiceRequestResponse) {
        _uiState.update {
            it.copy(
                selectedRequest = request,
                trackedLocation = null,
                activePaymentOrder = null,
                verifiedPayment = null,
                lastPaymentTestUrl = null
            )
        }
        refreshRequestDetail(request.id)
    }

    fun refreshRequestDetail(requestId: String) {
        viewModelScope.launch {
            when (val res = repository.getServiceRequest(requestId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            selectedRequest = res.data,
                            requests = state.requests.map { if (it.id == requestId) res.data else it }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = res.message) }
                }
            }
            val url = repository.getPaymentTestUrl(requestId)
            _uiState.update { it.copy(lastPaymentTestUrl = url) }
            fetchProviderTrackingLocation(requestId)
        }
    }

    fun fetchProviderTrackingLocation(requestId: String) {
        viewModelScope.launch {
            when (val res = repository.getRequestProviderLocation(requestId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(trackedLocation = res.data) }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun cancelRequest(requestId: String, reason: String) {
        if (reason.trim().length < 3) {
            _uiState.update { it.copy(errorMessage = "Please enter at least 3 characters for the reason.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.cancelRequest(requestId, reason)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            selectedRequest = res.data,
                            requests = state.requests.map { if (it.id == requestId) res.data else it },
                            successMessage = "Service request cancelled."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun createPaymentOrder(
        serviceRequestId: String,
        onOrderReady: ((PaymentOrderResponse) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.createPaymentOrder(serviceRequestId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            activePaymentOrder = res.data,
                            successMessage = if (onOrderReady == null) {
                                "Razorpay order created (${res.data.razorpayOrderId})."
                            } else null
                        )
                    }
                    onOrderReady?.invoke(res.data)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun reportPaymentError(message: String) {
        _uiState.update { it.copy(errorMessage = message, successMessage = null) }
    }

    fun reportPaymentInfo(message: String) {
        _uiState.update { it.copy(successMessage = message, errorMessage = null) }
    }

    fun verifyPayment(orderId: String, paymentId: String, signature: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.verifyPayment(orderId, paymentId, signature)) {
                is ApiResult.Success -> {
                    val splitMessage = autoSettlePaymentSplit(res.data)
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            verifiedPayment = res.data,
                            successMessage = splitMessage
                                ?: "Payment verified (${res.data.status}). 5% platform fee applied."
                        )
                    }
                    loadRequests()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun checkPaymentStatus(paymentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.getPayment(paymentId)) {
                is ApiResult.Success -> {
                    val splitMessage = autoSettlePaymentSplit(res.data)
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            verifiedPayment = res.data,
                            successMessage = splitMessage ?: "Payment status: ${res.data.status}"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    private suspend fun autoSettlePaymentSplit(payment: PaymentResponse): String? {
        if (!PaymentSplitCalculator.isPaidStatus(payment.status)) return null
        val state = _uiState.value
        val matchedRequest = state.selectedRequest?.takeIf { it.id == payment.serviceRequestId }
            ?: state.requests.firstOrNull { it.id == payment.serviceRequestId }
        val split = PaymentSplitCalculator.fromPayment(payment)
        val matchedProviderName = matchedRequest?.providerId?.let { pid ->
            state.nearbyProviders.firstOrNull { it.id == pid }?.businessName
        }
        val ref = "AUTO-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val record = GaragePayoutRecord(
            paymentId = payment.id,
            serviceRequestId = payment.serviceRequestId,
            providerId = matchedRequest?.providerId,
            providerName = matchedProviderName,
            grossAmount = split.grossAmount.toPlainString(),
            adminCutAmount = split.adminCommission.toPlainString(),
            garagePayoutAmount = split.providerPayout.toPlainString(),
            currency = split.currency,
            referenceId = ref,
            status = WalletCalculator.STATUS_AUTO_CREDITED,
            paidAt = payment.paidAt?.takeIf { it.isNotBlank() }
                ?: SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        )
        repository.preferences.recordGaragePayoutIfMissing(record)
        return "Payment verified! ${PaymentSplitCalculator.formatAmount(split.providerPayout, split.currency)} (95%) auto-credited to Service Provider Wallet & ${PaymentSplitCalculator.formatAmount(split.adminCommission, split.currency)} (5%) Platform Fee applied."
    }

    fun submitReview(serviceRequestId: String, rating: Int, comment: String?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.createReview(serviceRequestId, rating, comment)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            successMessage = "Thank you for rating your mechanic!"
                        )
                    }
                    onDone()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun loadNotifications(unreadOnly: Boolean = _uiState.value.unreadOnly) {
        viewModelScope.launch {
            _uiState.update { it.copy(unreadOnly = unreadOnly) }
            val result = if (unreadOnly) {
                repository.getUnreadNotifications()
            } else {
                repository.getNotifications()
            }
            when (result) {
                is ApiResult.Success -> {
                    val unread = if (unreadOnly) result.data.size else result.data.count { !it.isRead }
                    _uiState.update {
                        it.copy(
                            notifications = result.data,
                            unreadCount = unread
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            when (val res = repository.markNotificationRead(id)) {
                is ApiResult.Success -> loadNotifications(_uiState.value.unreadOnly)
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            when (val res = repository.markAllNotificationsRead()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(successMessage = "All notifications marked read.") }
                    loadNotifications(_uiState.value.unreadOnly)
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
