package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.data.model.PaymentOrderResponse
import com.example.data.model.ServiceRequestResponse
import com.example.data.model.UserResponse
import com.razorpay.Checkout
import com.razorpay.PaymentData
import org.json.JSONObject

sealed class RazorpayResult {
    data class Success(
        val orderId: String,
        val paymentId: String,
        val signature: String
    ) : RazorpayResult()

    data class Cancelled(val message: String) : RazorpayResult()
    data class Error(val code: Int, val message: String) : RazorpayResult()
}

object RazorpayCheckoutManager {

    private var activeCallback: ((RazorpayResult) -> Unit)? = null
    private var lastOrderId: String? = null

    fun preload(context: Context) {
        runCatching { Checkout.preload(context.applicationContext) }
    }

    fun launchCheckout(
        activity: Activity,
        order: PaymentOrderResponse,
        user: UserResponse,
        request: ServiceRequestResponse,
        split: PaymentSplit,
        onResult: (RazorpayResult) -> Unit
    ) {
        if (order.razorpayKeyId.isBlank()) {
            onResult(RazorpayResult.Error(-1, "Missing Razorpay key ID from server order."))
            return
        }
        if (order.razorpayOrderId.isBlank()) {
            onResult(RazorpayResult.Error(-1, "Missing Razorpay order ID from server."))
            return
        }
        val amountPaise = PaymentSplitCalculator.toRazorpayAmountPaise(order.amount, request.finalPrice)
        if (amountPaise <= 0L) {
            onResult(RazorpayResult.Error(-1, "Invalid payable amount for Razorpay checkout."))
            return
        }

        lastOrderId = order.razorpayOrderId
        activeCallback = onResult

        try {
            val checkout = Checkout()
            checkout.setKeyID(order.razorpayKeyId)

            val options = JSONObject().apply {
                put("name", "RoadSide Fix")
                put("description", "Service ${LocationHelper.formatShortId(request.id)} (incl. 5% platform fee)")
                put("order_id", order.razorpayOrderId)
                put("currency", order.currency.ifBlank { "INR" })
                put("amount", amountPaise)

                put("theme", JSONObject().apply {
                    put("color", "#EA580C")
                })

                put("prefill", JSONObject().apply {
                    put("name", user.name)
                    if (!user.email.isNullOrBlank()) {
                        put("email", user.email)
                    }
                    if (user.phone.isNotBlank()) {
                        put("contact", user.phone)
                    }
                })

                put("notes", JSONObject().apply {
                    put("service_request_id", request.id)
                    put("payment_id", order.paymentId)
                    put("provider_id", request.providerId)
                    put("admin_commission_percent", split.commissionPercent.stripTrailingZeros().toPlainString())
                    put("admin_commission_amount", split.adminCommission.toPlainString())
                    put("provider_payout_amount", split.providerPayout.toPlainString())
                })

                put("retry", JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 2)
                })
            }

            checkout.open(activity, options)
        } catch (e: Exception) {
            val callback = activeCallback
            activeCallback = null
            callback?.invoke(
                RazorpayResult.Error(-1, "Could not launch Razorpay Checkout: ${e.localizedMessage ?: "Unknown error"}")
            )
        }
    }

    fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val callback = activeCallback
        activeCallback = null
        val paymentId = paymentData?.paymentId?.takeIf { it.isNotBlank() } ?: razorpayPaymentId.orEmpty()
        val orderId = paymentData?.orderId?.takeIf { it.isNotBlank() } ?: lastOrderId.orEmpty()
        val signature = paymentData?.signature.orEmpty()

        if (orderId.isBlank() || paymentId.isBlank() || signature.isBlank()) {
            callback?.invoke(
                RazorpayResult.Error(-1, "Payment completed, but verification data was incomplete. Please refresh payment status.")
            )
            return
        }
        callback?.invoke(RazorpayResult.Success(orderId = orderId, paymentId = paymentId, signature = signature))
    }

    fun onPaymentError(code: Int, description: String?, @Suppress("UNUSED_PARAMETER") paymentData: PaymentData?) {
        val callback = activeCallback
        activeCallback = null
        val parsedMessage = parseErrorDescription(description)
        if (code == Checkout.PAYMENT_CANCELED) {
            callback?.invoke(RazorpayResult.Cancelled(parsedMessage.ifBlank { "Payment cancelled by user." }))
        } else {
            callback?.invoke(RazorpayResult.Error(code, parsedMessage.ifBlank { "Payment failed (code $code)." }))
        }
    }

    fun clearCallback() {
        activeCallback = null
    }

    private fun parseErrorDescription(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            val json = JSONObject(raw)
            json.optJSONObject("error")?.optString("description")?.takeIf { it.isNotBlank() }
                ?: json.optString("description").takeIf { it.isNotBlank() }
                ?: raw
        }.getOrDefault(raw)
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
