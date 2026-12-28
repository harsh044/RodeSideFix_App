package com.example.data.network

import com.example.data.local.SessionPreferences
import com.example.data.model.RefreshRequest
import com.example.data.model.TokenResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(private val preferences: SessionPreferences) {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Volatile
    private var currentBaseUrl: String? = null

    @Volatile
    private var cachedApi: RoadSideFixApi? = null

    @Synchronized
    fun getApi(baseUrl: String): RoadSideFixApi {
        val normalized = SessionPreferences.normalizeBaseUrl(baseUrl)
        val existing = cachedApi
        if (existing != null && currentBaseUrl == normalized) {
            return existing
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
            if (response.request.url.encodedPath.contains("/auth/login") ||
                response.request.url.encodedPath.contains("/auth/refresh") ||
                responseCount(response) >= 2
            ) {
                return@Authenticator null
            }

            val refreshToken = runBlocking { preferences.getRefreshToken() } ?: return@Authenticator null

            try {
                val jsonBody = moshi.adapter(RefreshRequest::class.java)
                    .toJson(RefreshRequest(refreshToken))
                val refreshReq = Request.Builder()
                    .url("${normalized}api/v1/auth/refresh")
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .build()

                val refreshResp = refreshClient.newCall(refreshReq).execute()
                if (!refreshResp.isSuccessful) {
                    refreshResp.close()
                    runBlocking { preferences.clearTokens() }
                    return@Authenticator null
                }

                val bodyString = refreshResp.body?.string()
                refreshResp.close()
                val newTokens = bodyString?.let {
                    moshi.adapter(TokenResponse::class.java).fromJson(it)
                } ?: return@Authenticator null

                runBlocking {
                    preferences.saveTokens(newTokens.accessToken, newTokens.refreshToken)
                }

                response.request.newBuilder()
                    .header("Authorization", "Bearer ${newTokens.accessToken}")
                    .build()
            } catch (_: Exception) {
                null
            }
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val path = original.url.encodedPath
                val isPublicAuth = path.endsWith("/auth/login") ||
                    path.endsWith("/auth/refresh") ||
                    path.endsWith("/auth/customer/signup") ||
                    path.endsWith("/auth/provider/signup") ||
                    path.endsWith("/admin/create") ||
                    path.endsWith("/system/system")
                val token = if (isPublicAuth) null else runBlocking { preferences.getAccessToken() }
                val requestBuilder = original.newBuilder()
                    .header("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    requestBuilder.header("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }
            .authenticator(tokenAuthenticator)
            .addInterceptor(logging)
            .build()

        val api = Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RoadSideFixApi::class.java)

        currentBaseUrl = normalized
        cachedApi = api
        return api
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    fun parseErrorMessage(errorBody: String?, statusCode: Int?): String {
        if (errorBody.isNullOrBlank()) {
            return when (statusCode) {
                401 -> "Session expired or invalid credentials."
                403 -> "You do not have permission for this action."
                404 -> "Requested record was not found."
                422 -> "Please check your input fields and try again."
                in 500..599 -> "Server error ($statusCode). Please try again."
                else -> "Request failed${statusCode?.let { " ($it)" } ?: ""}."
            }
        }
        return try {
            val json = JSONObject(errorBody)
            when (val detail = json.opt("detail")) {
                is String -> detail
                is JSONArray -> {
                    val messages = mutableListOf<String>()
                    for (i in 0 until detail.length()) {
                        val item = detail.optJSONObject(i)
                        if (item != null) {
                            val loc = item.optJSONArray("loc")
                            val field = if (loc != null && loc.length() > 0) {
                                loc.optString(loc.length() - 1)
                            } else ""
                            val msg = item.optString("msg")
                            messages.add(if (field.isNotBlank()) "$field: $msg" else msg)
                        }
                    }
                    if (messages.isNotEmpty()) messages.joinToString("\n") else "Validation error."
                }
                else -> json.optString("message").ifBlank { errorBody.take(180) }
            }
        } catch (_: Exception) {
            errorBody.take(180)
        }
    }
}
