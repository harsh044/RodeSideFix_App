package com.example.data.repository

import com.example.data.local.SessionPreferences
import com.example.data.model.AdminCreate
import com.example.data.model.AdminDashboardResponse
import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminProviderResponse
import com.example.data.model.AdminResponse
import com.example.data.model.AdminServiceRequestResponse
import com.example.data.model.AdminUserResponse
import com.example.data.model.ApiResult
import com.example.data.model.AvailabilityUpdate
import com.example.data.model.CompleteServiceRequest
import com.example.data.model.HealthStatus
import com.example.data.model.LocationUpdate
import com.example.data.model.LoginRequest
import com.example.data.model.NearbyProvider
import com.example.data.model.NearbyServiceItem
import com.example.data.model.NotificationResponse
import com.example.data.model.PaymentCreate
import com.example.data.model.PaymentOrderResponse
import com.example.data.model.PaymentResponse
import com.example.data.model.PaymentVerify
import com.example.data.model.ProviderLocationResponse
import com.example.data.model.ProviderLocationUpdate
import com.example.data.model.ProviderProfileCreate
import com.example.data.model.ProviderProfileResponse
import com.example.data.model.ProviderProfileUpdate
import com.example.data.model.ProviderRatingSummary
import com.example.data.model.ProviderServiceCreate
import com.example.data.model.ProviderServiceResponse
import com.example.data.model.ProviderServiceUpdate
import com.example.data.model.ReviewCreate
import com.example.data.model.ReviewResponse
import com.example.data.model.ServiceRequestCancel
import com.example.data.model.ServiceRequestCreate
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.SignupRequest
import com.example.data.model.TokenResponse
import com.example.data.model.UserResponse
import com.example.data.model.VehicleCreate
import com.example.data.model.VehicleResponse
import com.example.data.model.VehicleUpdate
import com.example.data.network.ApiClient
import com.example.data.network.RoadSideFixApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class RoadSideRepository(
    val preferences: SessionPreferences,
    private val apiClient: ApiClient
) {

    private suspend fun api(): RoadSideFixApi {
        return apiClient.getApi(preferences.getBaseUrl())
    }

    private suspend fun <T> safeCall(block: suspend () -> Response<T>): ApiResult<T> =
        withContext(Dispatchers.IO) {
            try {
                val response = block()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        ApiResult.Success(body)
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        ApiResult.Success(Unit as T)
                    }
                } else {
                    val errText = response.errorBody()?.string()
                    ApiResult.Error(
                        message = apiClient.parseErrorMessage(errText, response.code()),
                        statusCode = response.code()
                    )
                }
            } catch (e: UnknownHostException) {
                ApiResult.Error("Cannot reach server. Verify the API URL in Server Settings.")
            } catch (e: SocketTimeoutException) {
                ApiResult.Error("Connection timed out. Check your network or server status.")
            } catch (e: IOException) {
                ApiResult.Error("Network error: ${e.localizedMessage ?: "Unable to connect to server"}")
            } catch (e: IllegalArgumentException) {
                ApiResult.Error("Invalid server URL: ${e.localizedMessage ?: "Check URL format"}")
            } catch (e: Exception) {
                ApiResult.Error(e.localizedMessage ?: "Unexpected error occurred.")
            }
        }

    // --- System Health ---
    suspend fun checkHealth(overrideUrl: String? = null): ApiResult<HealthStatus> =
        withContext(Dispatchers.IO) {
            try {
                val targetApi = apiClient.getApi(overrideUrl ?: preferences.getBaseUrl())
                val response = targetApi.systemHealth()
                if (response.isSuccessful) {
                    val raw = response.body()?.string().orEmpty()
                    val details = mutableMapOf<String, String>()
                    var summary = "API Online"
                    try {
                        val obj = JSONObject(raw)
                        obj.keys().forEach { key ->
                            details[key] = obj.optString(key)
                        }
                        summary = obj.optString("status")
                            .ifBlank { obj.optString("message") }
                            .ifBlank { "API Online" }
                    } catch (_: Exception) {
                        if (raw.isNotBlank()) summary = raw.take(60)
                    }
                    ApiResult.Success(HealthStatus(true, summary, details))
                } else {
                    ApiResult.Error("Server responded with HTTP ${response.code()}", response.code())
                }
            } catch (e: Exception) {
                ApiResult.Error(
                    when (e) {
                        is UnknownHostException -> "Host not found"
                        is SocketTimeoutException -> "Server timed out"
                        else -> e.localizedMessage ?: "Server unreachable"
                    }
                )
            }
        }

    suspend fun getPaymentTestUrl(serviceRequestId: String): String {
        val base = preferences.getBaseUrl()
        return "${base}api/v1/payments/test/$serviceRequestId"
    }

    // --- Auth ---
    suspend fun login(phone: String, password: String): ApiResult<TokenResponse> {
        val result = safeCall { api().login(LoginRequest(phone.trim(), password)) }
        if (result is ApiResult.Success) {
            preferences.saveTokens(result.data.accessToken, result.data.refreshToken)
        }
        return result
    }

    suspend fun customerSignup(
        name: String,
        email: String?,
        phone: String,
        password: String
    ): ApiResult<UserResponse> = safeCall {
        api().customerSignup(
            SignupRequest(
                name = name.trim(),
                email = email?.trim()?.ifBlank { null },
                phone = phone.trim(),
                password = password
            )
        )
    }

    suspend fun providerSignup(
        name: String,
        email: String?,
        phone: String,
        password: String
    ): ApiResult<UserResponse> = safeCall {
        api().providerSignup(
            SignupRequest(
                name = name.trim(),
                email = email?.trim()?.ifBlank { null },
                phone = phone.trim(),
                password = password
            )
        )
    }

    suspend fun createAdmin(
        name: String,
        email: String,
        phone: String,
        password: String
    ): ApiResult<AdminResponse> = safeCall {
        api().createAdmin(
            AdminCreate(
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                password = password
            )
        )
    }

    suspend fun getMe(): ApiResult<UserResponse> = safeCall { api().getMe() }

    suspend fun signOut() {
        preferences.clearTokens()
    }

    // --- Flexible Dashboards ---
    suspend fun getCustomerDashboardMetrics(): ApiResult<Map<String, String>> =
        fetchKeyValueMap { api().getCustomerDashboard() }

    suspend fun getProviderDashboardMetrics(): ApiResult<Map<String, String>> =
        fetchKeyValueMap { api().getProviderDashboard() }

    private suspend fun fetchKeyValueMap(
        call: suspend () -> Response<okhttp3.ResponseBody>
    ): ApiResult<Map<String, String>> = withContext(Dispatchers.IO) {
        when (val result = safeCall(call)) {
            is ApiResult.Success -> {
                val raw = try { result.data.string() } catch (_: Exception) { "" }
                val map = linkedMapOf<String, String>()
                try {
                    val obj = JSONObject(raw)
                    obj.keys().forEach { key ->
                        val value = obj.opt(key)
                        if (value is String || value is Number || value is Boolean) {
                            map[key] = value.toString()
                        }
                    }
                } catch (_: Exception) {
                    // Leave empty map if non-object response
                }
                ApiResult.Success(map)
            }
            is ApiResult.Error -> result
        }
    }

    // --- Vehicles ---
    suspend fun getMyVehicles(): ApiResult<List<VehicleResponse>> = safeCall { api().getMyVehicles() }

    suspend fun createVehicle(request: VehicleCreate): ApiResult<VehicleResponse> =
        safeCall { api().createVehicle(request) }

    suspend fun updateVehicle(id: String, request: VehicleUpdate): ApiResult<VehicleResponse> =
        safeCall { api().updateVehicle(id, request) }

    suspend fun deleteVehicle(id: String): ApiResult<Unit> =
        safeCall { api().deleteVehicle(id) }

    // --- Provider Profile & Location ---
    suspend fun getProviderProfile(): ApiResult<ProviderProfileResponse> =
        safeCall { api().getProviderProfile() }

    suspend fun createProviderProfile(request: ProviderProfileCreate): ApiResult<ProviderProfileResponse> =
        safeCall { api().createProviderProfile(request) }

    suspend fun updateProviderProfile(request: ProviderProfileUpdate): ApiResult<ProviderProfileResponse> =
        safeCall { api().updateProviderProfile(request) }

    suspend fun updateProviderProfileLocation(lat: Double, lng: Double): ApiResult<ProviderProfileResponse> =
        safeCall { api().updateProviderProfileLocation(LocationUpdate(lat, lng)) }

    suspend fun updateProviderAvailability(isAvailable: Boolean): ApiResult<ProviderProfileResponse> =
        safeCall { api().updateProviderAvailability(AvailabilityUpdate(isAvailable)) }

    suspend fun updateProviderLiveLocation(lat: Double, lng: Double): ApiResult<ProviderLocationResponse> =
        safeCall { api().updateProviderLiveLocation(ProviderLocationUpdate(lat, lng)) }

    // --- Provider Services ---
    suspend fun getProviderServices(): ApiResult<List<ProviderServiceResponse>> =
        safeCall { api().getProviderServices() }

    suspend fun createProviderService(request: ProviderServiceCreate): ApiResult<ProviderServiceResponse> =
        safeCall { api().createProviderService(request) }

    suspend fun updateProviderService(
        serviceId: String,
        request: ProviderServiceUpdate
    ): ApiResult<ProviderServiceResponse> =
        safeCall { api().updateProviderService(serviceId, request) }

    suspend fun deleteProviderService(serviceId: String): ApiResult<Unit> =
        safeCall { api().deleteProviderService(serviceId) }

    // --- Nearby Providers ---
    suspend fun getNearbyProviders(
        latitude: Double,
        longitude: Double,
        radiusKm: Double
    ): ApiResult<List<NearbyProvider>> = withContext(Dispatchers.IO) {
        when (val result = safeCall { api().getNearbyProviders(latitude, longitude, radiusKm) }) {
            is ApiResult.Success -> {
                val raw = try { result.data.string() } catch (_: Exception) { "[]" }
                ApiResult.Success(parseNearbyProviders(raw))
            }
            is ApiResult.Error -> result
        }
    }

    private fun parseNearbyProviders(raw: String): List<NearbyProvider> {
        val list = mutableListOf<NearbyProvider>()
        val array: JSONArray = try {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("providers")
                    ?: obj.optJSONArray("results")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }
        } catch (_: Exception) {
            return emptyList()
        }

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val servicesList = mutableListOf<NearbyServiceItem>()
            val servicesArr = item.optJSONArray("services")
            if (servicesArr != null) {
                for (j in 0 until servicesArr.length()) {
                    val s = servicesArr.optJSONObject(j) ?: continue
                    servicesList.add(
                        NearbyServiceItem(
                            id = s.optString("id"),
                            name = s.optString("name", "Roadside Service"),
                            description = s.optString("description").ifBlank { null },
                            basePrice = if (s.has("base_price") && !s.isNull("base_price")) {
                                s.optDouble("base_price")
                            } else null
                        )
                    )
                }
            }
            val id = item.optString("id").ifBlank { item.optString("provider_id") }
            if (id.isBlank()) continue
            list.add(
                NearbyProvider(
                    id = id,
                    userId = item.optString("user_id").ifBlank { null },
                    businessName = item.optString("business_name")
                        .ifBlank { item.optString("name", "Roadside Provider") },
                    description = item.optString("description").ifBlank { null },
                    phone = item.optString("phone").ifBlank { null },
                    address = item.optString("address").ifBlank { null },
                    city = item.optString("city").ifBlank { null },
                    state = item.optString("state").ifBlank { null },
                    latitude = if (item.has("latitude") && !item.isNull("latitude")) item.optDouble("latitude") else null,
                    longitude = if (item.has("longitude") && !item.isNull("longitude")) item.optDouble("longitude") else null,
                    distanceKm = when {
                        item.has("distance_km") && !item.isNull("distance_km") -> item.optDouble("distance_km")
                        item.has("distance") && !item.isNull("distance") -> item.optDouble("distance")
                        else -> null
                    },
                    serviceRadiusKm = if (item.has("service_radius_km") && !item.isNull("service_radius_km")) {
                        item.optDouble("service_radius_km")
                    } else null,
                    isAvailable = if (item.has("is_available")) item.optBoolean("is_available", true) else true,
                    isVerified = item.optBoolean("is_verified", false),
                    averageRating = when {
                        item.has("average_rating") && !item.isNull("average_rating") -> item.optDouble("average_rating")
                        item.has("avg_rating") && !item.isNull("avg_rating") -> item.optDouble("avg_rating")
                        item.has("rating") && !item.isNull("rating") -> item.optDouble("rating")
                        else -> null
                    },
                    totalReviews = when {
                        item.has("total_reviews") && !item.isNull("total_reviews") -> item.optInt("total_reviews")
                        item.has("review_count") && !item.isNull("review_count") -> item.optInt("review_count")
                        else -> null
                    },
                    services = servicesList
                )
            )
        }
        return list
    }

    // --- Service Requests ---
    suspend fun createServiceRequest(request: ServiceRequestCreate): ApiResult<ServiceRequestResponse> =
        safeCall { api().createServiceRequest(request) }

    suspend fun getCustomerRequests(): ApiResult<List<ServiceRequestResponse>> =
        safeCall { api().getCustomerRequests() }

    suspend fun getProviderRequests(): ApiResult<List<ServiceRequestResponse>> =
        safeCall { api().getProviderRequests() }

    suspend fun getServiceRequest(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().getServiceRequest(requestId) }

    suspend fun acceptRequest(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().acceptRequest(requestId) }

    suspend fun rejectRequest(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().rejectRequest(requestId) }

    suspend fun markOnTheWay(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().markOnTheWay(requestId) }

    suspend fun markArrived(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().markArrived(requestId) }

    suspend fun startRepair(requestId: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().startRepair(requestId) }

    suspend fun completeRequest(
        requestId: String,
        finalPrice: Double,
        providerNote: String?
    ): ApiResult<ServiceRequestResponse> = safeCall {
        api().completeRequest(
            requestId,
            CompleteServiceRequest(finalPrice, providerNote?.trim()?.ifBlank { null })
        )
    }

    suspend fun cancelRequest(requestId: String, reason: String): ApiResult<ServiceRequestResponse> =
        safeCall { api().cancelRequest(requestId, ServiceRequestCancel(reason.trim())) }

    suspend fun getRequestProviderLocation(requestId: String): ApiResult<ProviderLocationResponse?> =
        withContext(Dispatchers.IO) {
            when (val result = safeCall { api().getRequestProviderLocation(requestId) }) {
                is ApiResult.Success -> {
                    val raw = try { result.data.string() } catch (_: Exception) { "" }
                    val parsed = try {
                        val obj = JSONObject(raw)
                        if (obj.has("latitude") && obj.has("longitude")) {
                            ProviderLocationResponse(
                                providerId = obj.optString("provider_id", ""),
                                requestId = obj.optString("request_id").ifBlank { requestId },
                                latitude = obj.optDouble("latitude"),
                                longitude = obj.optDouble("longitude"),
                                lastSeenAt = obj.optString("last_seen_at")
                                    .ifBlank { obj.optString("updated_at", "") }
                            )
                        } else null
                    } catch (_: Exception) {
                        null
                    }
                    ApiResult.Success(parsed)
                }
                is ApiResult.Error -> result
            }
        }

    // --- Notifications ---
    suspend fun getNotifications(): ApiResult<List<NotificationResponse>> =
        safeCall { api().getNotifications() }

    suspend fun getUnreadNotifications(): ApiResult<List<NotificationResponse>> =
        safeCall { api().getUnreadNotifications() }

    suspend fun markNotificationRead(id: String): ApiResult<Unit> =
        when (val result = safeCall { api().markNotificationRead(id) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> result
        }

    suspend fun markAllNotificationsRead(): ApiResult<Unit> =
        when (val result = safeCall { api().markAllNotificationsRead() }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> result
        }

    // --- Payments ---
    suspend fun createPaymentOrder(serviceRequestId: String): ApiResult<PaymentOrderResponse> =
        safeCall { api().createPaymentOrder(PaymentCreate(serviceRequestId)) }

    suspend fun verifyPayment(
        orderId: String,
        paymentId: String,
        signature: String
    ): ApiResult<PaymentResponse> = safeCall {
        api().verifyPayment(PaymentVerify(orderId, paymentId, signature))
    }

    suspend fun getPayment(paymentId: String): ApiResult<PaymentResponse> =
        safeCall { api().getPayment(paymentId) }

    // --- Reviews & History ---
    suspend fun createReview(
        serviceRequestId: String,
        rating: Int,
        comment: String?
    ): ApiResult<ReviewResponse> = safeCall {
        api().createReview(ReviewCreate(serviceRequestId, rating, comment?.trim()?.ifBlank { null }))
    }

    suspend fun getProviderRating(providerId: String): ApiResult<ProviderRatingSummary> =
        withContext(Dispatchers.IO) {
            when (val result = safeCall { api().getProviderRating(providerId) }) {
                is ApiResult.Success -> {
                    val raw = try { result.data.string() } catch (_: Exception) { "{}" }
                    val summary = try {
                        val obj = JSONObject(raw)
                        val avg = when {
                            obj.has("average_rating") && !obj.isNull("average_rating") -> obj.optDouble("average_rating")
                            obj.has("avg_rating") && !obj.isNull("avg_rating") -> obj.optDouble("avg_rating")
                            obj.has("rating") && !obj.isNull("rating") -> obj.optDouble("rating")
                            else -> 0.0
                        }
                        val count = when {
                            obj.has("total_reviews") && !obj.isNull("total_reviews") -> obj.optInt("total_reviews")
                            obj.has("review_count") && !obj.isNull("review_count") -> obj.optInt("review_count")
                            obj.has("count") && !obj.isNull("count") -> obj.optInt("count")
                            else -> 0
                        }
                        ProviderRatingSummary(providerId, avg, count)
                    } catch (_: Exception) {
                        ProviderRatingSummary(providerId, 0.0, 0)
                    }
                    ApiResult.Success(summary)
                }
                is ApiResult.Error -> result
            }
        }

    suspend fun getProviderReviews(providerId: String): ApiResult<List<ReviewResponse>> =
        safeCall { api().getProviderReviews(providerId) }

    // --- Admin ---
    suspend fun getAdminDashboard(): ApiResult<AdminDashboardResponse> =
        safeCall { api().getAdminDashboard() }

    suspend fun getAdminUsers(
        page: Int = 1,
        limit: Int = 40,
        role: String? = null,
        isActive: Boolean? = null,
        search: String? = null
    ): ApiResult<List<AdminUserResponse>> = safeCall {
        api().getAdminUsers(page, limit, role, isActive, search?.ifBlank { null })
    }

    suspend fun getAdminUser(userId: String): ApiResult<AdminUserResponse> =
        safeCall { api().getAdminUser(userId) }

    suspend fun getAdminProviders(
        page: Int = 1,
        limit: Int = 40,
        search: String? = null
    ): ApiResult<List<AdminProviderResponse>> = safeCall {
        api().getAdminProviders(page, limit, search?.ifBlank { null })
    }

    suspend fun getAdminServiceRequests(
        page: Int = 1,
        limit: Int = 40,
        requestStatus: String? = null
    ): ApiResult<List<AdminServiceRequestResponse>> = safeCall {
        api().getAdminServiceRequests(page, limit, requestStatus)
    }

    suspend fun getAdminServiceRequest(requestId: String): ApiResult<AdminServiceRequestResponse> =
        safeCall { api().getAdminServiceRequest(requestId) }

    suspend fun getAdminPayments(
        page: Int = 1,
        limit: Int = 40,
        paymentStatus: String? = null
    ): ApiResult<List<AdminPaymentResponse>> = safeCall {
        api().getAdminPayments(page, limit, paymentStatus)
    }

    suspend fun deleteReview(reviewId: String): ApiResult<Unit> =
        when (val result = safeCall { api().deleteReview(reviewId) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Error -> result
        }
}
