package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminDashboardResponse
import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminProviderResponse
import com.example.data.model.AdminServiceRequestResponse
import com.example.data.model.AdminUserResponse
import com.example.data.model.ApiResult
import com.example.data.model.ReviewResponse
import com.example.data.repository.RoadSideRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val paymentStatusFilter: String? = null
)

class AdminViewModel(
    private val repository: RoadSideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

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

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
