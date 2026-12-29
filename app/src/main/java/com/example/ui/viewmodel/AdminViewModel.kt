package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminDashboardResponse
import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.AdminProviderResponse
import com.example.data.model.AdminServiceRequestResponse
import com.example.data.model.AdminUserResponse
import com.example.data.model.AdminWithdrawalRecord
import com.example.data.model.ApiResult
import com.example.data.model.GaragePayoutRecord
import com.example.data.model.ReviewResponse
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

data class AdminUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val dashboard: AdminDashboardResponse? = null,
    val users: List<AdminUserResponse> = emptyList(),
    val userSearch: String = "",
    val userRoleFilter: String? = null,
    val userActiveFilter: Boolean? = null,
    val selectedUser: AdminUserResponse? = null,
    val providers: List<AdminProviderResponse> = emptyList(),
    val providerSearch: String = "",
    val selectedProviderReviews: List<ReviewResponse> = emptyList(),
    val selectedProviderForReviews: AdminProviderResponse? = null,
    val isReviewsLoading: Boolean = false,
    val serviceRequests: List<AdminServiceRequestResponse> = emptyList(),
    val requestStatusFilter: String? = null,
    val selectedServiceRequest: AdminServiceRequestResponse? = null,
    val payments: List<AdminPaymentResponse> = emptyList(),
    val paymentStatusFilter: String? = null,
    val payoutAccount: AdminPayoutAccount? = null,
    val withdrawals: List<AdminWithdrawalRecord> = emptyList(),
    val garagePayouts: List<GaragePayoutRecord> = emptyList()
)

class AdminViewModel(
    private val repository: RoadSideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.preferences.adminPayoutAccountFlow.collect { account ->
                _uiState.update { it.copy(payoutAccount = account) }
            }
        }
        viewModelScope.launch {
            repository.preferences.adminWithdrawalsFlow.collect { list ->
                _uiState.update { it.copy(withdrawals = list) }
            }
        }
        viewModelScope.launch {
            repository.preferences.garagePayoutsFlow.collect { list ->
                _uiState.update { it.copy(garagePayouts = list) }
            }
        }
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            loadDashboard()
            loadUsers()
            loadProviders()
            loadServiceRequests()
            loadPayments()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            when (val res = repository.getAdminDashboard()) {
                is ApiResult.Success -> _uiState.update { it.copy(dashboard = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun loadUsers(
        role: String? = _uiState.value.userRoleFilter,
        isActive: Boolean? = _uiState.value.userActiveFilter,
        search: String = _uiState.value.userSearch
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    userRoleFilter = role,
                    userActiveFilter = isActive,
                    userSearch = search
                )
            }
            when (val res = repository.getAdminUsers(role = role, isActive = isActive, search = search)) {
                is ApiResult.Success -> _uiState.update { it.copy(users = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun inspectUser(userId: String) {
        viewModelScope.launch {
            when (val res = repository.getAdminUser(userId)) {
                is ApiResult.Success -> _uiState.update { it.copy(selectedUser = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearSelectedUser() {
        _uiState.update { it.copy(selectedUser = null) }
    }

    fun loadProviders(search: String = _uiState.value.providerSearch) {
        viewModelScope.launch {
            _uiState.update { it.copy(providerSearch = search) }
            when (val res = repository.getAdminProviders(search = search)) {
                is ApiResult.Success -> _uiState.update { it.copy(providers = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun inspectProviderReviews(provider: AdminProviderResponse) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedProviderForReviews = provider,
                    isReviewsLoading = true,
                    selectedProviderReviews = emptyList()
                )
            }
            when (val res = repository.getProviderReviews(provider.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isReviewsLoading = false, selectedProviderReviews = res.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isReviewsLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun closeProviderReviews() {
        _uiState.update { it.copy(selectedProviderForReviews = null, selectedProviderReviews = emptyList()) }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            when (val res = repository.deleteReview(reviewId)) {
                is ApiResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            selectedProviderReviews = state.selectedProviderReviews.filterNot { it.id == reviewId },
                            successMessage = "Review deleted."
                        )
                    }
                    loadDashboard()
                }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun loadServiceRequests(status: String? = _uiState.value.requestStatusFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(requestStatusFilter = status) }
            when (val res = repository.getAdminServiceRequests(requestStatus = status)) {
                is ApiResult.Success -> _uiState.update { it.copy(serviceRequests = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun inspectServiceRequest(requestId: String) {
        viewModelScope.launch {
            when (val res = repository.getAdminServiceRequest(requestId)) {
                is ApiResult.Success -> _uiState.update { it.copy(selectedServiceRequest = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearSelectedServiceRequest() {
        _uiState.update { it.copy(selectedServiceRequest = null) }
    }

    fun loadPayments(status: String? = _uiState.value.paymentStatusFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(paymentStatusFilter = status) }
            when (val res = repository.getAdminPayments(paymentStatus = status)) {
                is ApiResult.Success -> _uiState.update { it.copy(payments = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun savePayoutAccount(account: AdminPayoutAccount, onDone: () -> Unit = {}) {
        if (!account.isConfigured) {
            _uiState.update { it.copy(errorMessage = "Please enter valid Admin Bank Account or UPI details.") }
            return
        }
        viewModelScope.launch {
            repository.preferences.saveAdminPayoutAccount(account)
            _uiState.update {
                it.copy(
                    payoutAccount = account,
                    successMessage = "Admin payout account saved (${account.maskedDestination}).",
                    errorMessage = null
                )
            }
            onDone()
        }
    }

    fun withdrawToAdminAccount(amountRaw: String, note: String? = null, onDone: () -> Unit = {}) {
        val state = _uiState.value
        val summary = WalletCalculator.computeWalletSummary(
            payments = state.payments,
            withdrawals = state.withdrawals,
            garagePayouts = state.garagePayouts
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
        val ref = "WD-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val record = AdminWithdrawalRecord(
            id = UUID.randomUUID().toString(),
            amount = amount.toPlainString(),
            currency = summary.currency,
            method = account.method.label,
            destination = account.maskedDestination,
            referenceId = ref,
            note = note?.trim()?.ifBlank { null },
            status = "withdrawn",
            createdAt = nowIsoTimestamp()
        )
        viewModelScope.launch {
            repository.preferences.recordAdminWithdrawal(record)
            _uiState.update {
                it.copy(
                    successMessage = "Withdrew ${PaymentSplitCalculator.formatAmount(amount, summary.currency)} to ${account.maskedDestination} ($ref).",
                    errorMessage = null
                )
            }
            onDone()
        }
    }

    fun markGaragePayoutPaid(payment: AdminPaymentResponse) {
        val state = _uiState.value
        if (!PaymentSplitCalculator.isPaidStatus(payment.status)) {
            _uiState.update { it.copy(errorMessage = "Only paid customer transactions can be settled to a garage owner.") }
            return
        }
        if (WalletCalculator.isPaymentSettledToGarage(payment.id, state.garagePayouts)) {
            return
        }
        val record = buildGaragePayoutRecord(payment, state)
        viewModelScope.launch {
            repository.preferences.recordGaragePayout(record)
            _uiState.update {
                it.copy(
                    successMessage = "Marked ${PaymentSplitCalculator.formatAmount(PaymentSplitCalculator.parseAmount(record.garagePayoutAmount), record.currency)} (95%) paid to ${record.providerName ?: "Garage Owner"} (${record.referenceId}).",
                    errorMessage = null
                )
            }
        }
    }

    fun payAllPendingGarages() {
        val state = _uiState.value
        val settledIds = state.garagePayouts.map { it.paymentId }.toSet()
        val pendingPaid = state.payments.filter {
            PaymentSplitCalculator.isPaidStatus(it.status) && !settledIds.contains(it.id)
        }
        if (pendingPaid.isEmpty()) {
            _uiState.update { it.copy(successMessage = "All garage owner payouts (95%) are already settled.") }
            return
        }
        val records = pendingPaid.map { buildGaragePayoutRecord(it, state) }
        val total = records.fold(BigDecimal.ZERO) { acc, r ->
            acc.add(PaymentSplitCalculator.parseAmount(r.garagePayoutAmount))
        }
        val currency = records.firstOrNull()?.currency ?: "INR"
        viewModelScope.launch {
            repository.preferences.recordBulkGaragePayouts(records)
            _uiState.update {
                it.copy(
                    successMessage = "Paid ${PaymentSplitCalculator.formatAmount(total, currency)} (95%) across ${records.size} garage payout(s). 5% remains in Admin Wallet.",
                    errorMessage = null
                )
            }
        }
    }

    private fun buildGaragePayoutRecord(
        payment: AdminPaymentResponse,
        state: AdminUiState
    ): GaragePayoutRecord {
        val split = PaymentSplitCalculator.fromAdminPayment(payment)
        val matchedReq = state.serviceRequests.firstOrNull { it.id == payment.serviceRequestId }
        val providerId = matchedReq?.providerId
        val providerName = providerId?.let { id ->
            state.providers.firstOrNull { it.id == id }?.businessName
        }
        val ref = "GP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        return GaragePayoutRecord(
            paymentId = payment.id,
            serviceRequestId = payment.serviceRequestId,
            providerId = providerId,
            providerName = providerName,
            grossAmount = split.grossAmount.toPlainString(),
            adminCutAmount = split.adminCommission.toPlainString(),
            garagePayoutAmount = split.providerPayout.toPlainString(),
            currency = split.currency,
            referenceId = ref,
            status = "paid",
            paidAt = nowIsoTimestamp()
        )
    }

    private fun nowIsoTimestamp(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
