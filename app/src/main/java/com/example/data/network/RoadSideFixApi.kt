package com.example.data.network

import com.example.data.model.AdminCreate
import com.example.data.model.AdminDashboardResponse
import com.example.data.model.AdminPaymentResponse
import com.example.data.model.AdminProviderResponse
import com.example.data.model.AdminResponse
import com.example.data.model.AdminServiceRequestResponse
import com.example.data.model.AdminUserResponse
import com.example.data.model.AvailabilityUpdate
import com.example.data.model.CompleteServiceRequest
import com.example.data.model.LocationUpdate
import com.example.data.model.LoginRequest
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
import com.example.data.model.ProviderServiceCreate
import com.example.data.model.ProviderServiceResponse
import com.example.data.model.ProviderServiceUpdate
import com.example.data.model.RefreshRequest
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
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface RoadSideFixApi {

    // --- System ---
    @GET("api/v1/system/system")
    suspend fun systemHealth(): Response<ResponseBody>

    @GET("/")
    suspend fun root(): Response<ResponseBody>

    // --- Authentication ---
    @POST("api/v1/auth/customer/signup")
    suspend fun customerSignup(@Body request: SignupRequest): Response<UserResponse>

    @POST("api/v1/auth/provider/signup")
    suspend fun providerSignup(@Body request: SignupRequest): Response<UserResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<TokenResponse>

    @POST("api/v1/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshRequest): Response<TokenResponse>

    @GET("api/v1/auth/me")
    suspend fun getMe(): Response<UserResponse>

    // --- Dashboards ---
    @GET("api/v1/customer/dashboard")
    suspend fun getCustomerDashboard(): Response<ResponseBody>

    @GET("api/v1/provider/dashboard")
    suspend fun getProviderDashboard(): Response<ResponseBody>

    // --- Customer Vehicles ---
    @GET("api/v1/customer/vehicles")
    suspend fun getMyVehicles(): Response<List<VehicleResponse>>

    @POST("api/v1/customer/vehicles")
    suspend fun createVehicle(@Body request: VehicleCreate): Response<VehicleResponse>

    @GET("api/v1/customer/vehicles/{vehicle_id}")
    suspend fun getVehicle(@Path("vehicle_id") vehicleId: String): Response<VehicleResponse>

    @PUT("api/v1/customer/vehicles/{vehicle_id}")
    suspend fun updateVehicle(
        @Path("vehicle_id") vehicleId: String,
        @Body request: VehicleUpdate
    ): Response<VehicleResponse>

    @DELETE("api/v1/customer/vehicles/{vehicle_id}")
    suspend fun deleteVehicle(@Path("vehicle_id") vehicleId: String): Response<Unit>

    // --- Provider Profile ---
    @GET("api/v1/provider/profile")
    suspend fun getProviderProfile(): Response<ProviderProfileResponse>

    @POST("api/v1/provider/profile")
    suspend fun createProviderProfile(
        @Body request: ProviderProfileCreate
    ): Response<ProviderProfileResponse>

    @PUT("api/v1/provider/profile")
    suspend fun updateProviderProfile(
        @Body request: ProviderProfileUpdate
    ): Response<ProviderProfileResponse>

    @PUT("api/v1/provider/profile/location")
    suspend fun updateProviderProfileLocation(
        @Body request: LocationUpdate
    ): Response<ProviderProfileResponse>

    @PUT("api/v1/provider/profile/availability")
    suspend fun updateProviderAvailability(
        @Body request: AvailabilityUpdate
    ): Response<ProviderProfileResponse>

    // --- Provider Services ---
    @GET("api/v1/provider/services")
    suspend fun getProviderServices(): Response<List<ProviderServiceResponse>>

    @POST("api/v1/provider/services")
    suspend fun createProviderService(
        @Body request: ProviderServiceCreate
    ): Response<ProviderServiceResponse>

    @PUT("api/v1/provider/services/{service_id}")
    suspend fun updateProviderService(
        @Path("service_id") serviceId: String,
        @Body request: ProviderServiceUpdate
    ): Response<ProviderServiceResponse>

    @DELETE("api/v1/provider/services/{service_id}")
    suspend fun deleteProviderService(@Path("service_id") serviceId: String): Response<Unit>

    // --- Provider Search ---
    @GET("api/v1/providers/nearby")
    suspend fun getNearbyProviders(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("radius_km") radiusKm: Double = 5.0
    ): Response<ResponseBody>

    // --- Provider Live Location ---
    @PUT("api/v1/providers/location")
    suspend fun updateProviderLiveLocation(
        @Body request: ProviderLocationUpdate
    ): Response<ProviderLocationResponse>

    // --- Service Requests ---
    @POST("api/v1/service-requests")
    suspend fun createServiceRequest(
        @Body request: ServiceRequestCreate
    ): Response<ServiceRequestResponse>

    @GET("api/v1/service-requests/customer")
    suspend fun getCustomerRequests(): Response<List<ServiceRequestResponse>>

    @GET("api/v1/service-requests/provider")
    suspend fun getProviderRequests(): Response<List<ServiceRequestResponse>>

    @GET("api/v1/service-requests/{request_id}")
    suspend fun getServiceRequest(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/accept")
    suspend fun acceptRequest(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/reject")
    suspend fun rejectRequest(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/on-the-way")
    suspend fun markOnTheWay(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/arrived")
    suspend fun markArrived(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/start")
    suspend fun startRepair(
        @Path("request_id") requestId: String
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/complete")
    suspend fun completeRequest(
        @Path("request_id") requestId: String,
        @Body request: CompleteServiceRequest
    ): Response<ServiceRequestResponse>

    @PATCH("api/v1/service-requests/{request_id}/cancel")
    suspend fun cancelRequest(
        @Path("request_id") requestId: String,
        @Body request: ServiceRequestCancel
    ): Response<ServiceRequestResponse>

    @GET("api/v1/service-requests/{request_id}/provider-location")
    suspend fun getRequestProviderLocation(
        @Path("request_id") requestId: String
    ): Response<ResponseBody>

    // --- Notifications ---
    @GET("api/v1/notifications")
    suspend fun getNotifications(): Response<List<NotificationResponse>>

    @GET("api/v1/notifications/unread")
    suspend fun getUnreadNotifications(): Response<List<NotificationResponse>>

    @PATCH("api/v1/notifications/{notification_id}/read")
    suspend fun markNotificationRead(
        @Path("notification_id") notificationId: String
    ): Response<ResponseBody>

    @PATCH("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ResponseBody>

    // --- Payments ---
    @POST("api/v1/payments/create-order")
    suspend fun createPaymentOrder(@Body request: PaymentCreate): Response<PaymentOrderResponse>

    @POST("api/v1/payments/verify")
    suspend fun verifyPayment(@Body request: PaymentVerify): Response<PaymentResponse>

    @GET("api/v1/payments/{payment_id}")
    suspend fun getPayment(@Path("payment_id") paymentId: String): Response<PaymentResponse>

    // --- Reviews & History ---
    @POST("api/v1/reviews")
    suspend fun createReview(@Body request: ReviewCreate): Response<ReviewResponse>

    @GET("api/v1/reviews/provider/{provider_id}")
    suspend fun getProviderRating(@Path("provider_id") providerId: String): Response<ResponseBody>

    @GET("api/v1/reviews/provider/{provider_id}/list")
    suspend fun getProviderReviews(
        @Path("provider_id") providerId: String
    ): Response<List<ReviewResponse>>

    @GET("api/v1/reviews/history")
    suspend fun getCustomerHistory(): Response<ResponseBody>

    @GET("api/v1/reviews/provider/history")
    suspend fun getProviderHistory(): Response<ResponseBody>

    // --- Admin ---
    @POST("api/v1/admin/create")
    suspend fun createAdmin(@Body request: AdminCreate): Response<AdminResponse>

    @GET("api/v1/admin/dashboard")
    suspend fun getAdminDashboard(): Response<AdminDashboardResponse>

    @GET("api/v1/admin/users")
    suspend fun getAdminUsers(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("role") role: String? = null,
        @Query("is_active") isActive: Boolean? = null,
        @Query("search") search: String? = null
    ): Response<List<AdminUserResponse>>

    @GET("api/v1/admin/users/{user_id}")
    suspend fun getAdminUser(@Path("user_id") userId: String): Response<AdminUserResponse>

    @GET("api/v1/admin/providers")
    suspend fun getAdminProviders(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("search") search: String? = null
    ): Response<List<AdminProviderResponse>>

    @GET("api/v1/admin/service-requests")
    suspend fun getAdminServiceRequests(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("request_status") requestStatus: String? = null
    ): Response<List<AdminServiceRequestResponse>>

    @GET("api/v1/admin/service-requests/{request_id}")
    suspend fun getAdminServiceRequest(
        @Path("request_id") requestId: String
    ): Response<AdminServiceRequestResponse>

    @GET("api/v1/admin/payments")
    suspend fun getAdminPayments(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("payment_status") paymentStatus: String? = null
    ): Response<List<AdminPaymentResponse>>

    @DELETE("api/v1/admin/reviews/{review_id}")
    suspend fun deleteReview(@Path("review_id") reviewId: String): Response<ResponseBody>
}
