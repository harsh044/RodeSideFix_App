package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Pair<Double, Double>? {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { continuation ->
            val tokenSource = CancellationTokenSource()
            continuation.invokeOnCancellation { tokenSource.cancel() }

            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        if (continuation.isActive) {
                            continuation.resume(location.latitude to location.longitude)
                        }
                    } else {
                        fused.lastLocation
                            .addOnSuccessListener { last ->
                                if (continuation.isActive) {
                                    continuation.resume(last?.let { it.latitude to it.longitude })
                                }
                            }
                            .addOnFailureListener {
                                if (continuation.isActive) continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    fused.lastLocation
                        .addOnSuccessListener { last ->
                            if (continuation.isActive) {
                                continuation.resume(last?.let { it.latitude to it.longitude })
                            }
                        }
                        .addOnFailureListener {
                            if (continuation.isActive) continuation.resume(null)
                        }
                }
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    fun formatCoord(value: Double): String = String.format("%.4f", value)

    fun formatDistance(km: Double): String {
        return if (km < 1.0) {
            "${(km * 1000).roundToInt()} m"
        } else {
            String.format("%.1f km", km)
        }
    }

    fun formatShortId(id: String): String =
        if (id.length > 8) "#${id.take(8).uppercase()}" else "#${id.uppercase()}"

    fun formatTimestamp(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return iso.replace("T", " ").substringBefore(".").substringBefore("+")
    }

    fun formatCurrency(amount: Double?, symbol: String = "₹"): String {
        if (amount == null) return "—"
        return if (amount % 1.0 == 0.0) {
            "$symbol${amount.toInt()}"
        } else {
            "$symbol${String.format("%.2f", amount)}"
        }
    }
}
