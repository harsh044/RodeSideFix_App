package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.ApiResult
import com.example.data.model.GaragePayoutRecord
import com.example.data.model.NotificationResponse
import com.example.data.model.ProviderProfileCreate
import com.example.data.model.ProviderProfileResponse
import com.example.data.model.ProviderProfileUpdate
import com.example.data.model.ProviderRatingSummary
import com.example.data.model.ProviderServiceCreate
import com.example.data.model.ProviderServiceResponse
import com.example.data.model.ProviderServiceUpdate
import com.example.data.model.ProviderWithdrawalRecord
import com.example.data.model.ReviewResponse
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.WalletCalculator
import com.example.data.repository.RoadSideRepository
import com.example.util.PaymentSplitCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ProviderUiState(
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val dashboardMetrics: Map<String, String> = emptyMap(),
    val profile: ProviderProfileResponse? = null,
    val profileNotCreated: Boolean = false,
    val services: List<ProviderServiceResponse> = emptyList(),
    val requests: List<ServiceRequestResponse> = emptyList(),
    val selectedRequest: ServiceRequestResponse? = null,
    val ratingSummary: ProviderRatingSummary? = null,
    val reviews: List<ReviewResponse> = emptyList(),
    val notifications: List<NotificationResponse> = emptyList(),
    val unreadOnly: Boolean = false,
    val unreadCount: Int = 0,
    val garagePayouts: List<GaragePayoutRecord> = emptyList(),
    val providerPayoutAccounts: Map<String, AdminPayoutAccount> = emptyMap(),
    val payoutAccount: AdminPayoutAccount? = null,
    val providerWithdrawals: List<ProviderWithdrawalRecord> = emptyList()
)

class ProviderViewModel(
    private val repository: RoadSideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderUiState())
    val uiState: StateFlow<ProviderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.preferences.garagePayoutsFlow.collect { payouts ->
                _uiState.update { it.copy(garagePayouts = payouts) }
            }
        }
        viewModelScope.launch {
            repository.preferences.providerPayoutAccountsFlow.collect { accounts ->
                _uiState.update { state ->
                    val key = state.profile?.id ?: DEFAULT_PROVIDER_ACCOUNT_KEY
                    state.copy(
                        providerPayoutAccounts = accounts,
                        payoutAccount = accounts[key] ?: accounts[DEFAULT_PROVIDER_ACCOUNT_KEY]
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.preferences.providerWithdrawalsFlow.collect { list ->
                _uiState.update { it.copy(providerWithdrawals = list) }
            }
        }
    }

    companion object {
        private const val DEFAULT_PROVIDER_ACCOUNT_KEY = "default_provider"
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            loadDashboard()
            loadProfile()
            loadServices()
            loadRequests()
            loadNotifications()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            when (val res = repository.getProviderDashboardMetrics()) {
                is ApiResult.Success -> _uiState.update { it.copy(dashboardMetrics = res.data) }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun loadProfile() {
        viewModelScope.launch {
            when (val res = repository.getProviderProfile()) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val resolvedAccount = state.providerPayoutAccounts[res.data.id]
                            ?: state.providerPayoutAccounts[DEFAULT_PROVIDER_ACCOUNT_KEY]
                        state.copy(
                            profile = res.data,
                            profileNotCreated = false,
                            payoutAccount = resolvedAccount
                        )
                    }
                    loadOwnReviews(res.data.id)
                }
                is ApiResult.Error -> {
                    if (res.statusCode == 404) {
                        _uiState.update { it.copy(profile = null, profileNotCreated = true) }
                    } else {
                        _uiState.update { it.copy(errorMessage = res.message) }
                    }
                }
            }
        }
    }

    fun saveProfile(
        businessName: String,
        description: String?,
        phone: String?,
        address: String?,
        city: String?,
        state: String?,
        pincode: String?,
        latitude: Double?,
        longitude: Double?,
        serviceRadiusKm: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            val result = if (_uiState.value.profile == null) {
                repository.createProviderProfile(
                    ProviderProfileCreate(
                        businessName = businessName.trim(),
                        description = description?.trim()?.ifBlank { null },
                        phone = phone?.trim()?.ifBlank { null },
                        address = address?.trim()?.ifBlank { null },
                        city = city?.trim()?.ifBlank { null },
                        state = state?.trim()?.ifBlank { null },
                        pincode = pincode?.trim()?.ifBlank { null },
                        latitude = latitude,
                        longitude = longitude,
                        serviceRadiusKm = serviceRadiusKm
                    )
                )
            } else {
                repository.updateProviderProfile(
                    ProviderProfileUpdate(
                        businessName = businessName.trim(),
                        description = description?.trim()?.ifBlank { null },
                        phone = phone?.trim()?.ifBlank { null },
                        address = address?.trim()?.ifBlank { null },
                        city = city?.trim()?.ifBlank { null },
                        state = state?.trim()?.ifBlank { null },
                        pincode = pincode?.trim()?.ifBlank { null },
                        latitude = latitude,
                        longitude = longitude,
                        serviceRadiusKm = serviceRadiusKm
                    )
                )
            }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            profile = result.data,
                            profileNotCreated = false,
                            successMessage = "Workshop profile saved."
                        )
                    }
                    onDone()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun toggleAvailability(isAvailable: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.updateProviderAvailability(isAvailable)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            profile = res.data,
                            successMessage = if (res.data.isAvailable) {
                                "You are now online and accepting jobs."
                            } else {
                                "You are now offline."
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun pushLocation(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            val liveRes = repository.updateProviderLiveLocation(lat, lng)
            val profileRes = repository.updateProviderProfileLocation(lat, lng)
            if (profileRes is ApiResult.Success) {
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        profile = profileRes.data,
                        successMessage = "GPS location updated (${String.format("%.4f", lat)}, ${String.format("%.4f", lng)})."
                    )
                }
            } else if (liveRes is ApiResult.Success) {
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        successMessage = "Live GPS ping sent!"
                    )
                }
            } else {
                val err = (liveRes as? ApiResult.Error)?.message
                    ?: (profileRes as? ApiResult.Error)?.message
                    ?: "Failed to update location."
                _uiState.update { it.copy(isActionLoading = false, errorMessage = err) }
            }
        }
    }

    fun loadServices() {
        viewModelScope.launch {
            when (val res = repository.getProviderServices()) {
                is ApiResult.Success -> _uiState.update { it.copy(services = res.data) }
                is ApiResult.Error -> {
                    if (res.statusCode != 404) {
                        _uiState.update { it.copy(errorMessage = res.message) }
                    }
                }
            }
        }
    }

    fun createService(name: String, description: String?, basePrice: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.createProviderService(
                ProviderServiceCreate(name.trim(), description?.trim()?.ifBlank { null }, basePrice)
            )) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            services = listOf(res.data) + it.services,
                            successMessage = "Service '${res.data.name}' added."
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

    fun updateService(
        serviceId: String,
        name: String?,
        description: String?,
        basePrice: Double?,
        isActive: Boolean?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.updateProviderService(
                serviceId,
                ProviderServiceUpdate(
                    name = name?.trim(),
                    description = description?.trim()?.ifBlank { null },
                    basePrice = basePrice,
                    isActive = isActive
                )
            )) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            services = state.services.map { if (it.id == serviceId) res.data else it },
                            successMessage = "Service updated."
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

    fun deleteService(serviceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = repository.deleteProviderService(serviceId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            services = state.services.filterNot { it.id == serviceId },
                            successMessage = "Service removed."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun loadRequests() {
        viewModelScope.launch {
            when (val res = repository.getProviderRequests()) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        val updatedSelected = state.selectedRequest?.id?.let { id ->
                            res.data.firstOrNull { it.id == id }
                        } ?: state.selectedRequest
                        state.copy(requests = res.data, selectedRequest = updatedSelected)
                    }
                }
                is ApiResult.Error -> {
                    if (res.statusCode != 404) {
                        _uiState.update { it.copy(errorMessage = res.message) }
                    }
                }
            }
        }
    }

    fun selectRequest(request: ServiceRequestResponse?) {
        _uiState.update { it.copy(selectedRequest = request) }
    }

    fun performJobTransition(
        requestId: String,
        actionLabel: String,
        call: suspend (String) -> ApiResult<ServiceRequestResponse>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, errorMessage = null) }
            when (val res = call(requestId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isActionLoading = false,
                            selectedRequest = res.data,
                            requests = state.requests.map { if (it.id == requestId) res.data else it },
                            successMessage = "$actionLabel."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isActionLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun acceptJob(requestId: String) =
        performJobTransition(requestId, "Job accepted") { repository.acceptRequest(it) }

    fun rejectJob(requestId: String) =
        performJobTransition(requestId, "Job rejected") { repository.rejectRequest(it) }

    fun markOnTheWay(requestId: String) =
        performJobTransition(requestId, "Status updated: On the way") { repository.markOnTheWay(it) }

    fun markArrived(requestId: String) =
        performJobTransition(requestId, "Status updated: Arrived") { repository.markArrived(it) }

    fun startRepair(requestId: String) =
        performJobTransition(requestId, "Repair started") { repository.startRepair(it) }

    fun completeJob(requestId: String, finalPrice: Double, providerNote: String?) =
        performJobTransition(requestId, "Job completed") {
            repository.completeRequest(it, finalPrice, providerNote)
        }

    fun cancelJob(requestId: String, reason: String) =
        performJobTransition(requestId, "Job cancelled") {
            repository.cancelRequest(it, reason)
        }

    fun loadOwnReviews(providerId: String) {
        viewModelScope.launch {
            when (val rating = repository.getProviderRating(providerId)) {
                is ApiResult.Success -> _uiState.update { it.copy(ratingSummary = rating.data) }
                is ApiResult.Error -> Unit
            }
            when (val list = repository.getProviderReviews(providerId)) {
                is ApiResult.Success -> _uiState.update { it.copy(reviews = list.data) }
                is ApiResult.Error -> Unit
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
                    _uiState.update { it.copy(notifications = result.data, unreadCount = unread) }
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            if (repository.markNotificationRead(id) is ApiResult.Success) {
                loadNotifications(_uiState.value.unreadOnly)
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            if (repository.markAllNotificationsRead() is ApiResult.Success) {
                _uiState.update { it.copy(successMessage = "All notifications marked read.") }
                loadNotifications(_uiState.value.unreadOnly)
            }
        }
    }

    fun savePayoutAccount(account: AdminPayoutAccount, onDone: () -> Unit = {}) {
        if (!account.isConfigured) {
            _uiState.update { it.copy(errorMessage = "Please enter valid Bank Account or UPI details.") }
            return
        }
        val key = _uiState.value.profile?.id ?: DEFAULT_PROVIDER_ACCOUNT_KEY
        viewModelScope.launch {
            repository.preferences.saveProviderPayoutAccount(key, account)
            _uiState.update {
                it.copy(
                    payoutAccount = account,
                    successMessage = "Payout account saved (${account.maskedDestination}).",
                    errorMessage = null
                )
            }
            onDone()
        }
    }

    fun withdrawToProviderAccount(amountRaw: String, note: String? = null, onDone: () -> Unit = {}) {
        val state = _uiState.value
        val providerId = state.profile?.id ?: DEFAULT_PROVIDER_ACCOUNT_KEY
        val summary = WalletCalculator.computeProviderWalletSummary(
            providerId = state.profile?.id,
            requests = state.requests,
            allGaragePayouts = state.garagePayouts,
            withdrawals = state.providerWithdrawals
        )
        val validationError = WalletCalculator.validateWithdrawal(
            amountRaw = amountRaw,
            availableBalance = summary.availableBalance,
            account = state.payoutAccount
        )
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }
        val account = state.payoutAccount ?: return
        val amount = BigDecimal(amountRaw.trim().replace(",", "")).setScale(2, RoundingMode.HALF_UP)
        val ref = "PWD-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val record = ProviderWithdrawalRecord(
            id = UUID.randomUUID().toString(),
            providerId = providerId,
            amount = amount.toPlainString(),
            currency = summary.currency,
            method = account.method.label,
            destination = account.maskedDestination,
            referenceId = ref,
            note = note?.trim()?.ifBlank { null },
            status = "withdrawn",
            createdAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        )
        viewModelScope.launch {
            repository.preferences.recordProviderWithdrawal(record)
            _uiState.update {
                it.copy(
                    successMessage = "Withdrew ${PaymentSplitCalculator.formatAmount(amount, summary.currency)} to ${account.maskedDestination} ($ref).",
                    errorMessage = null
                )
            }
            onDone()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
