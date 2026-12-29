package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class UserRole(val apiValue: String, val displayLabel: String) {
    CUSTOMER("customer", "Customer"),
    SERVICE_PROVIDER("service_provider", "Service Provider"),
    ADMIN("admin", "Admin");

    companion object {
        fun fromApi(value: String?): UserRole =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class VehicleType(val apiValue: String, val displayLabel: String) {
    BIKE("bike", "Bike"),
    CAR("car", "Car"),
    AUTO("auto", "Auto"),
    OTHER("other", "Other");

    companion object {
        fun fromApi(value: String?): VehicleType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: CAR
    }
}

enum class FuelType(val apiValue: String, val displayLabel: String) {
    PETROL("petrol", "Petrol"),
    DIESEL("diesel", "Diesel"),
    CNG("cng", "CNG"),
    ELECTRIC("electric", "Electric"),
    HYBRID("hybrid", "Hybrid"),
    OTHER("other", "Other");

    companion object {
        fun fromApi(value: String?): FuelType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PETROL
    }
}

enum class ServiceRequestStatus(val apiValue: String, val displayLabel: String) {
    PENDING("pending", "Pending"),
    ACCEPTED("accepted", "Accepted"),
    REJECTED("rejected", "Rejected"),
    ON_THE_WAY("on_the_way", "On the Way"),
    ARRIVED("arrived", "Arrived"),
    IN_PROGRESS("in_progress", "In Progress"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromApi(value: String?): ServiceRequestStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

// --- Auth DTOs ---

@JsonClass(generateAdapter = true)
data class SignupRequest(
    val name: String,
    val email: String? = null,
    val phone: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val phone: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class TokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "token_type") val tokenType: String = "bearer"
)

@JsonClass(generateAdapter = true)
data class UserResponse(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String,
    val role: String,
    @Json(name = "is_active") val isActive: Boolean
)

// --- Vehicle DTOs ---

@JsonClass(generateAdapter = true)
data class VehicleCreate(
    @Json(name = "vehicle_type") val vehicleType: String,
    val brand: String,
    val model: String,
    @Json(name = "registration_number") val registrationNumber: String,
    val year: Int? = null,
    @Json(name = "fuel_type") val fuelType: String? = null,
    val color: String? = null
)

@JsonClass(generateAdapter = true)
data class VehicleUpdate(
    @Json(name = "vehicle_type") val vehicleType: String? = null,
    val brand: String? = null,
    val model: String? = null,
    @Json(name = "registration_number") val registrationNumber: String? = null,
    val year: Int? = null,
    @Json(name = "fuel_type") val fuelType: String? = null,
    val color: String? = null
)

@JsonClass(generateAdapter = true)
data class VehicleResponse(
    val id: String,
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "vehicle_type") val vehicleType: String,
    val brand: String,
    val model: String,
    @Json(name = "registration_number") val registrationNumber: String,
    val year: Int? = null,
    @Json(name = "fuel_type") val fuelType: String? = null,
    val color: String? = null,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String? = null
)

// --- Provider Profile & Location DTOs ---

@JsonClass(generateAdapter = true)
data class ProviderProfileCreate(
    @Json(name = "business_name") val businessName: String,
    val description: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @Json(name = "service_radius_km") val serviceRadiusKm: Double = 10.0
)

@JsonClass(generateAdapter = true)
data class ProviderProfileUpdate(
    @Json(name = "business_name") val businessName: String? = null,
    val description: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @Json(name = "service_radius_km") val serviceRadiusKm: Double? = null
)

@JsonClass(generateAdapter = true)
data class ProviderProfileResponse(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "business_name") val businessName: String,
    val description: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @Json(name = "service_radius_km") val serviceRadiusKm: Double,
    @Json(name = "is_available") val isAvailable: Boolean,
    @Json(name = "is_verified") val isVerified: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class LocationUpdate(
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
data class ProviderLocationUpdate(
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
data class ProviderLocationResponse(
    @Json(name = "provider_id") val providerId: String,
    @Json(name = "request_id") val requestId: String? = null,
    val latitude: Double,
    val longitude: Double,
    @Json(name = "last_seen_at") val lastSeenAt: String
)

@JsonClass(generateAdapter = true)
data class AvailabilityUpdate(
    @Json(name = "is_available") val isAvailable: Boolean
)

// --- Provider Service Catalog DTOs ---

@JsonClass(generateAdapter = true)
data class ProviderServiceCreate(
    val name: String,
    val description: String? = null,
    @Json(name = "base_price") val basePrice: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class ProviderServiceUpdate(
    val name: String? = null,
    val description: String? = null,
    @Json(name = "base_price") val basePrice: Double? = null,
    @Json(name = "is_active") val isActive: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class ProviderServiceResponse(
    val id: String,
    @Json(name = "provider_id") val providerId: String,
    val name: String,
    val description: String? = null,
    @Json(name = "base_price") val basePrice: Double,
    @Json(name = "is_active") val isActive: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String? = null
)

// --- Service Requests DTOs ---

@JsonClass(generateAdapter = true)
data class ServiceRequestCreate(
    @Json(name = "provider_id") val providerId: String,
    @Json(name = "vehicle_id") val vehicleId: String,
    @Json(name = "service_id") val serviceId: String? = null,
    @Json(name = "problem_description") val problemDescription: String,
    @Json(name = "customer_address") val customerAddress: String? = null,
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
data class CompleteServiceRequest(
    @Json(name = "final_price") val finalPrice: Double,
    @Json(name = "provider_note") val providerNote: String? = null
)

@JsonClass(generateAdapter = true)
data class ServiceRequestCancel(
    val reason: String
)

@JsonClass(generateAdapter = true)
data class ServiceRequestResponse(
    val id: String,
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "provider_id") val providerId: String,
    @Json(name = "vehicle_id") val vehicleId: String,
    @Json(name = "service_id") val serviceId: String? = null,
    val status: String,
    @Json(name = "problem_description") val problemDescription: String,
    @Json(name = "customer_address") val customerAddress: String? = null,
    val latitude: Double,
    val longitude: Double,
    @Json(name = "estimated_price") val estimatedPrice: Double? = null,
    @Json(name = "final_price") val finalPrice: Double? = null,
    @Json(name = "provider_note") val providerNote: String? = null,
    @Json(name = "cancellation_reason") val cancellationReason: String? = null,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String,
    @Json(name = "accepted_at") val acceptedAt: String? = null,
    @Json(name = "completed_at") val completedAt: String? = null
)

// --- Notifications DTOs ---

@JsonClass(generateAdapter = true)
data class NotificationResponse(
    val id: String,
    @Json(name = "user_id") val userId: String,
    val title: String,
    val message: String,
    @Json(name = "notification_type") val notificationType: String,
    @Json(name = "is_read") val isRead: Boolean,
    @Json(name = "created_at") val createdAt: String
)

// --- Payments DTOs ---

@JsonClass(generateAdapter = true)
data class PaymentCreate(
    @Json(name = "service_request_id") val serviceRequestId: String
)

@JsonClass(generateAdapter = true)
data class PaymentOrderResponse(
    @Json(name = "payment_id") val paymentId: String,
    @Json(name = "service_request_id") val serviceRequestId: String,
    @Json(name = "razorpay_order_id") val razorpayOrderId: String,
    @Json(name = "razorpay_key_id") val razorpayKeyId: String,
    val amount: String,
    val currency: String,
    val status: String,
    @Json(name = "commission_percent") val commissionPercent: Double? = null,
    @Json(name = "admin_commission_amount") val adminCommissionAmount: String? = null,
    @Json(name = "provider_payout_amount") val providerPayoutAmount: String? = null
)

@JsonClass(generateAdapter = true)
data class PaymentVerify(
    @Json(name = "razorpay_order_id") val razorpayOrderId: String,
    @Json(name = "razorpay_payment_id") val razorpayPaymentId: String,
    @Json(name = "razorpay_signature") val razorpaySignature: String
)

@JsonClass(generateAdapter = true)
data class PaymentResponse(
    val id: String,
    @Json(name = "service_request_id") val serviceRequestId: String,
    @Json(name = "customer_id") val customerId: String,
    val amount: String,
    val currency: String,
    val status: String,
    @Json(name = "razorpay_order_id") val razorpayOrderId: String? = null,
    @Json(name = "razorpay_payment_id") val razorpayPaymentId: String? = null,
    @Json(name = "paid_at") val paidAt: String? = null,
    @Json(name = "commission_percent") val commissionPercent: Double? = null,
    @Json(name = "admin_commission_amount") val adminCommissionAmount: String? = null,
    @Json(name = "provider_payout_amount") val providerPayoutAmount: String? = null
)

// --- Reviews DTOs ---

@JsonClass(generateAdapter = true)
data class ReviewCreate(
    @Json(name = "service_request_id") val serviceRequestId: String,
    val rating: Int,
    val comment: String? = null
)

@JsonClass(generateAdapter = true)
data class ReviewResponse(
    val id: String,
    @Json(name = "service_request_id") val serviceRequestId: String,
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "provider_id") val providerId: String,
    val rating: Int,
    val comment: String? = null,
    @Json(name = "created_at") val createdAt: String
)

// --- Admin DTOs ---

@JsonClass(generateAdapter = true)
data class AdminCreate(
    val name: String,
    val email: String,
    val phone: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AdminResponse(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class AdminDashboardResponse(
    @Json(name = "total_users") val totalUsers: Int,
    @Json(name = "total_customers") val totalCustomers: Int,
    @Json(name = "total_providers") val totalProviders: Int,
    @Json(name = "total_admins") val totalAdmins: Int,
    @Json(name = "active_users") val activeUsers: Int,
    @Json(name = "inactive_users") val inactiveUsers: Int,
    @Json(name = "total_service_requests") val totalServiceRequests: Int,
    @Json(name = "pending_requests") val pendingRequests: Int,
    @Json(name = "accepted_requests") val acceptedRequests: Int,
    @Json(name = "completed_requests") val completedRequests: Int,
    @Json(name = "cancelled_requests") val cancelledRequests: Int,
    @Json(name = "total_payments") val totalPayments: Int,
    @Json(name = "successful_payments") val successfulPayments: Int,
    @Json(name = "failed_payments") val failedPayments: Int,
    @Json(name = "total_reviews") val totalReviews: Int
)

@JsonClass(generateAdapter = true)
data class AdminUserResponse(
    val id: String,
    val name: String,
    val email: String,
    val phone: String? = null,
    val role: String,
    @Json(name = "is_active") val isActive: Boolean,
    @Json(name = "created_at") val createdAt: String
)

@JsonClass(generateAdapter = true)
data class AdminProviderResponse(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "business_name") val businessName: String,
    val description: String? = null,
    val phone: String? = null,
    val address: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminServiceRequestResponse(
    val id: String,
    @Json(name = "customer_id") val customerId: String,
    @Json(name = "provider_id") val providerId: String? = null,
    val status: String,
    @Json(name = "created_at") val createdAt: String
)

@JsonClass(generateAdapter = true)
data class AdminPaymentResponse(
    val id: String,
    @Json(name = "service_request_id") val serviceRequestId: String,
    @Json(name = "customer_id") val customerId: String,
    val amount: String,
    val currency: String,
    val status: String,
    @Json(name = "razorpay_order_id") val razorpayOrderId: String? = null,
    @Json(name = "razorpay_payment_id") val razorpayPaymentId: String? = null,
    @Json(name = "paid_at") val paidAt: String? = null,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "commission_percent") val commissionPercent: Double? = null,
    @Json(name = "admin_commission_amount") val adminCommissionAmount: String? = null,
    @Json(name = "provider_payout_amount") val providerPayoutAmount: String? = null
)

// --- Parsed UI Helper Models for Flexible Untyped OpenAPI Responses ---

data class NearbyServiceItem(
    val id: String,
    val name: String,
    val description: String?,
    val basePrice: Double?
)

data class NearbyProvider(
    val id: String,
    val userId: String? = null,
    val businessName: String,
    val description: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val city: String? = null,
    val state: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceKm: Double? = null,
    val serviceRadiusKm: Double? = null,
    val isAvailable: Boolean = true,
    val isVerified: Boolean = false,
    val averageRating: Double? = null,
    val totalReviews: Int? = null,
    val services: List<NearbyServiceItem> = emptyList()
)

data class ProviderRatingSummary(
    val providerId: String,
    val averageRating: Double,
    val totalReviews: Int
)

data class HealthStatus(
    val isHealthy: Boolean,
    val summary: String,
    val rawDetails: Map<String, String> = emptyMap()
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val statusCode: Int? = null
    ) : ApiResult<Nothing>()
}
