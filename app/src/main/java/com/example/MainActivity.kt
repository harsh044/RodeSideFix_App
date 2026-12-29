package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SessionPreferences
import com.example.data.local.ThemeMode
import com.example.data.model.UserRole
import com.example.data.network.ApiClient
import com.example.data.repository.RoadSideRepository
import com.example.ui.components.ServerSettingsBottomSheet
import com.example.ui.screens.AdminShellScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerShellScreen
import com.example.ui.screens.ProviderShellScreen
import com.example.ui.theme.RoadSideFixTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.ProviderViewModel
import com.example.ui.viewmodel.SessionState
import com.example.util.RazorpayCheckoutManager
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RazorpayCheckoutManager.preload(applicationContext)

        val preferences = SessionPreferences(applicationContext)
        val apiClient = ApiClient(preferences)
        val repository = RoadSideRepository(preferences, apiClient)

        setContent {
            val authViewModel = remember { AuthViewModel(repository) }
            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()

            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            RoadSideFixTheme(darkTheme = useDarkTheme) {
                when (val session = authState.session) {
                    is SessionState.Checking -> SplashCheckingScreen()
                    is SessionState.Unauthenticated -> {
                        AuthScreen(
                            uiState = authState,
                            onLogin = authViewModel::login,
                            onSignup = { role, name, email, phone, password ->
                                authViewModel.signup(role, name, email, phone, password)
                            },
                            onOpenSettings = { authViewModel.openServerSheet(true) },
                            onDismissMessages = authViewModel::clearMessages
                        )
                    }
                    is SessionState.Authenticated -> {
                        val user = session.user
                        when (UserRole.fromApi(user.role)) {
                            UserRole.CUSTOMER -> {
                                val customerViewModel = remember(user.id) { CustomerViewModel(repository) }
                                val customerState by customerViewModel.uiState.collectAsStateWithLifecycle()
                                CustomerShellScreen(
                                    user = user,
                                    authState = authState,
                                    viewModel = customerViewModel,
                                    uiState = customerState,
                                    onOpenSettings = { authViewModel.openServerSheet(true) },
                                    onSignOut = authViewModel::signOut
                                )
                            }
                            UserRole.SERVICE_PROVIDER -> {
                                val providerViewModel = remember(user.id) { ProviderViewModel(repository) }
                                val providerState by providerViewModel.uiState.collectAsStateWithLifecycle()
                                ProviderShellScreen(
                                    user = user,
                                    authState = authState,
                                    viewModel = providerViewModel,
                                    uiState = providerState,
                                    onOpenSettings = { authViewModel.openServerSheet(true) },
                                    onSignOut = authViewModel::signOut
                                )
                            }
                            UserRole.ADMIN -> {
                                val adminViewModel = remember(user.id) { AdminViewModel(repository) }
                                val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()
                                AdminShellScreen(
                                    user = user,
                                    authState = authState,
                                    viewModel = adminViewModel,
                                    uiState = adminState,
                                    onOpenSettings = { authViewModel.openServerSheet(true) },
                                    onSignOut = authViewModel::signOut
                                )
                            }
                        }
                    }
                }

                if (authState.isServerSheetOpen) {
                    ServerSettingsBottomSheet(
                        currentBaseUrl = authState.baseUrl,
                        healthStatus = authState.healthStatus,
                        isCheckingHealth = authState.isCheckingHealth,
                        healthError = authState.healthError,
                        themeMode = themeMode,
                        onDismiss = { authViewModel.openServerSheet(false) },
                        onSaveUrl = authViewModel::saveBaseUrlAndTest,
                        onCheckHealth = { authViewModel.checkServerHealth(it) },
                        onSelectTheme = authViewModel::setThemeMode
                    )
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayCheckoutManager.onPaymentSuccess(razorpayPaymentId, paymentData)
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        RazorpayCheckoutManager.onPaymentError(code, description, paymentData)
    }

    override fun onDestroy() {
        if (isFinishing) {
            RazorpayCheckoutManager.clearCallback()
        }
        super.onDestroy()
    }
}

@Composable
private fun SplashCheckingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(strokeWidth = 3.dp)
        }
    }
}
