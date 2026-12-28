package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.local.ThemeMode
import com.example.data.model.ApiResult
import com.example.data.model.HealthStatus
import com.example.data.model.UserResponse
import com.example.data.model.UserRole
import com.example.data.repository.RoadSideRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class SessionState {
    data object Checking : SessionState()
    data object Unauthenticated : SessionState()
    data class Authenticated(val user: UserResponse) : SessionState()
}

data class AuthUiState(
    val session: SessionState = SessionState.Checking,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val baseUrl: String = SessionPreferences.DEFAULT_BASE_URL,
    val healthStatus: HealthStatus? = null,
    val isCheckingHealth: Boolean = false,
    val healthError: String? = null,
    val isServerSheetOpen: Boolean = false
)

class AuthViewModel(
    private val repository: RoadSideRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.LIGHT)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUrl = repository.preferences.getBaseUrl()
            _uiState.update { it.copy(baseUrl = savedUrl) }
            checkServerHealth(savedUrl)
            restoreSession()
        }
    }

    fun restoreSession() {
        viewModelScope.launch {
            val token = repository.preferences.getAccessToken()
            if (token.isNullOrBlank()) {
                _uiState.update { it.copy(session = SessionState.Unauthenticated) }
                return@launch
            }
            _uiState.update { it.copy(session = SessionState.Checking, errorMessage = null) }
            when (val result = repository.getMe()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            session = SessionState.Authenticated(result.data),
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    if (result.statusCode == 401 || result.statusCode == 403) {
                        repository.signOut()
                    }
                    _uiState.update {
                        it.copy(
                            session = SessionState.Unauthenticated,
                            errorMessage = if (result.statusCode == 401) {
                                "Your session expired. Please sign in again."
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }

    fun login(phone: String, password: String) {
        if (phone.trim().length < 10) {
            _uiState.update { it.copy(errorMessage = "Enter a valid phone number (at least 10 digits).") }
            return
        }
        if (password.length < 8) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 8 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val loginRes = repository.login(phone, password)) {
                is ApiResult.Success -> {
                    when (val meRes = repository.getMe()) {
                        is ApiResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    session = SessionState.Authenticated(meRes.data),
                                    errorMessage = null
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = "Signed in, but failed to load profile: ${meRes.message}"
                                )
                            }
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = loginRes.message) }
                }
            }
        }
    }

    fun signup(
        role: UserRole,
        name: String,
        email: String,
        phone: String,
        password: String,
        onSuccessAutoLogin: Boolean = true
    ) {
        if (name.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Name must be at least 2 characters.") }
            return
        }
        if (role == UserRole.ADMIN && email.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Email is required for admin accounts.") }
            return
        }
        if (phone.trim().length < 10) {
            _uiState.update { it.copy(errorMessage = "Enter a valid phone number (at least 10 digits).") }
            return
        }
        if (password.length < 8) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 8 characters.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result: ApiResult<*> = when (role) {
                UserRole.CUSTOMER -> repository.customerSignup(name, email, phone, password)
                UserRole.SERVICE_PROVIDER -> repository.providerSignup(name, email, phone, password)
                UserRole.ADMIN -> repository.createAdmin(name, email, phone, password)
            }
            when (result) {
                is ApiResult.Success -> {
                    if (onSuccessAutoLogin) {
                        login(phone, password)
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                infoMessage = "${role.displayLabel} account created. Please sign in."
                            )
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _uiState.update {
                it.copy(
                    session = SessionState.Unauthenticated,
                    errorMessage = null,
                    infoMessage = "Signed out successfully."
                )
            }
        }
    }

    fun openServerSheet(open: Boolean) {
        _uiState.update { it.copy(isServerSheetOpen = open) }
    }

    fun saveBaseUrlAndTest(rawUrl: String) {
        viewModelScope.launch {
            val normalized = SessionPreferences.normalizeBaseUrl(rawUrl)
            repository.preferences.saveBaseUrl(normalized)
            _uiState.update {
                it.copy(
                    baseUrl = normalized,
                    infoMessage = "Server URL updated to $normalized",
                    errorMessage = null
                )
            }
            checkServerHealth(normalized)
        }
    }

    fun checkServerHealth(overrideUrl: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHealth = true, healthError = null) }
            when (val res = repository.checkHealth(overrideUrl)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthStatus = res.data,
                            healthError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthStatus = HealthStatus(false, "Offline"),
                            healthError = res.message
                        )
                    }
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }
}
