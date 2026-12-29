package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdminPayoutAccount
import com.example.data.model.AdminPayoutMethod
import com.example.data.model.AdminWithdrawalRecord
import com.example.data.model.GaragePayoutRecord
import com.example.data.model.ProviderWithdrawalRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "roadside_fix_prefs")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Night Shift");

    companion object {
        fun fromKey(value: String?): ThemeMode =
            entries.firstOrNull { it.key == value } ?: LIGHT
    }
}

class SessionPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_BASE_URL = "https://road-side-fix.vercel.app/"
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_BASE_URL = stringPreferencesKey("api_base_url")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LAST_LAT = doublePreferencesKey("last_lat")
        private val KEY_LAST_LNG = doublePreferencesKey("last_lng")
        private val KEY_ADMIN_PAYOUT_ACCOUNT = stringPreferencesKey("admin_payout_account_json")
        private val KEY_ADMIN_WITHDRAWALS = stringPreferencesKey("admin_withdrawals_json")
        private val KEY_GARAGE_PAYOUTS = stringPreferencesKey("garage_payouts_json")
        private val KEY_PROVIDER_PAYOUT_ACCOUNTS = stringPreferencesKey("provider_payout_accounts_json")
        private val KEY_PROVIDER_WITHDRAWALS = stringPreferencesKey("provider_withdrawals_json")

        fun normalizeBaseUrl(raw: String): String {
            var trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_BASE_URL
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "https://$trimmed"
            }
            if (!trimmed.endsWith("/")) {
                trimmed = "$trimmed/"
            }
            return trimmed
        }
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACCESS_TOKEN] }
    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_REFRESH_TOKEN] }
    val baseUrlFlow: Flow<String> = context.dataStore.data.map {
        normalizeBaseUrl(it[KEY_BASE_URL] ?: DEFAULT_BASE_URL)
    }
    //val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map {
    //    ThemeMode.fromKey(it[KEY_THEME_MODE])
    //}
    val lastCoordinatesFlow: Flow<Pair<Double, Double>?> = context.dataStore.data.map { prefs ->
        val lat = prefs[KEY_LAST_LAT]
        val lng = prefs[KEY_LAST_LNG]
        if (lat != null && lng != null) lat to lng else null
    }

    val adminPayoutAccountFlow: Flow<AdminPayoutAccount?> = context.dataStore.data.map { prefs ->
        parsePayoutAccount(prefs[KEY_ADMIN_PAYOUT_ACCOUNT])
    }

    val adminWithdrawalsFlow: Flow<List<AdminWithdrawalRecord>> = context.dataStore.data.map { prefs ->
        parseWithdrawals(prefs[KEY_ADMIN_WITHDRAWALS])
    }

    val garagePayoutsFlow: Flow<List<GaragePayoutRecord>> = context.dataStore.data.map { prefs ->
        parseGaragePayouts(prefs[KEY_GARAGE_PAYOUTS])
    }

    val providerPayoutAccountsFlow: Flow<Map<String, AdminPayoutAccount>> = context.dataStore.data.map { prefs ->
        parseProviderPayoutAccounts(prefs[KEY_PROVIDER_PAYOUT_ACCOUNTS])
    }

    val providerWithdrawalsFlow: Flow<List<ProviderWithdrawalRecord>> = context.dataStore.data.map { prefs ->
        parseProviderWithdrawals(prefs[KEY_PROVIDER_WITHDRAWALS])
    }

    suspend fun getAccessToken(): String? = accessTokenFlow.first()
    suspend fun getRefreshToken(): String? = refreshTokenFlow.first()
    suspend fun getBaseUrl(): String = baseUrlFlow.first()

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_ACCESS_TOKEN)
            prefs.remove(KEY_REFRESH_TOKEN)
        }
    }

    suspend fun saveBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalized
        }
    }

//    suspend fun saveThemeMode(mode: ThemeMode) {
//        context.dataStore.edit { prefs ->
//            prefs[KEY_THEME_MODE] = mode.key
//        }
//    }

    suspend fun saveLastCoordinates(lat: Double, lng: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_LAT] = lat
            prefs[KEY_LAST_LNG] = lng
        }
    }

    suspend fun saveAdminPayoutAccount(account: AdminPayoutAccount) {
        val obj = JSONObject().apply {
            put("method", account.method.key)
            put("account_holder_name", account.accountHolderName.trim())
            put("account_number", account.accountNumber.trim())
            put("ifsc_code", account.ifscCode.trim().uppercase())
            put("upi_id", account.upiId.trim())
        }
        context.dataStore.edit { prefs ->
            prefs[KEY_ADMIN_PAYOUT_ACCOUNT] = obj.toString()
        }
    }

    suspend fun recordAdminWithdrawal(record: AdminWithdrawalRecord) {
        context.dataStore.edit { prefs ->
            val current = parseWithdrawals(prefs[KEY_ADMIN_WITHDRAWALS])
            val updated = listOf(record) + current
            prefs[KEY_ADMIN_WITHDRAWALS] = serializeWithdrawals(updated)
        }
    }

    suspend fun recordGaragePayout(record: GaragePayoutRecord) {
        recordBulkGaragePayouts(listOf(record))
    }

    suspend fun recordGaragePayoutIfMissing(record: GaragePayoutRecord): Boolean {
        var added = false
        context.dataStore.edit { prefs ->
            val current = parseGaragePayouts(prefs[KEY_GARAGE_PAYOUTS])
            if (current.none { it.paymentId == record.paymentId }) {
                val updated = listOf(record) + current
                prefs[KEY_GARAGE_PAYOUTS] = serializeGaragePayouts(updated)
                added = true
            }
        }
        return added
    }

    suspend fun saveProviderPayoutAccount(providerId: String, account: AdminPayoutAccount) {
        context.dataStore.edit { prefs ->
            val current = parseProviderPayoutAccounts(prefs[KEY_PROVIDER_PAYOUT_ACCOUNTS]).toMutableMap()
            current[providerId] = account
            prefs[KEY_PROVIDER_PAYOUT_ACCOUNTS] = serializeProviderPayoutAccounts(current)
        }
    }

    suspend fun recordProviderWithdrawal(record: ProviderWithdrawalRecord) {
        context.dataStore.edit { prefs ->
            val current = parseProviderWithdrawals(prefs[KEY_PROVIDER_WITHDRAWALS])
            val updated = listOf(record) + current
            prefs[KEY_PROVIDER_WITHDRAWALS] = serializeProviderWithdrawals(updated)
        }
    }

    suspend fun recordBulkGaragePayouts(records: List<GaragePayoutRecord>) {
        if (records.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseGaragePayouts(prefs[KEY_GARAGE_PAYOUTS])
            val incomingIds = records.map { it.paymentId }.toSet()
            val updated = records + current.filterNot { it.paymentId in incomingIds }
            prefs[KEY_GARAGE_PAYOUTS] = serializeGaragePayouts(updated)
        }
    }

    private fun parsePayoutAccount(raw: String?): AdminPayoutAccount? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            AdminPayoutAccount(
                method = AdminPayoutMethod.fromKey(obj.optString("method")),
                accountHolderName = obj.optString("account_holder_name"),
                accountNumber = obj.optString("account_number"),
                ifscCode = obj.optString("ifsc_code"),
                upiId = obj.optString("upi_id")
            )
        }.getOrNull()
    }

    private fun parseWithdrawals(raw: String?): List<AdminWithdrawalRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                AdminWithdrawalRecord(
                    id = obj.optString("id"),
                    amount = obj.optString("amount"),
                    currency = obj.optString("currency", "INR"),
                    method = obj.optString("method"),
                    destination = obj.optString("destination"),
                    referenceId = obj.optString("reference_id"),
                    note = obj.optString("note").takeIf { it.isNotBlank() },
                    status = obj.optString("status", "withdrawn"),
                    createdAt = obj.optString("created_at")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeWithdrawals(list: List<AdminWithdrawalRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("amount", r.amount)
                    put("currency", r.currency)
                    put("method", r.method)
                    put("destination", r.destination)
                    put("reference_id", r.referenceId)
                    put("note", r.note.orEmpty())
                    put("status", r.status)
                    put("created_at", r.createdAt)
                }
            )
        }
        return arr.toString()
    }

    private fun parseGaragePayouts(raw: String?): List<GaragePayoutRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                GaragePayoutRecord(
                    paymentId = obj.optString("payment_id"),
                    serviceRequestId = obj.optString("service_request_id"),
                    providerId = obj.optString("provider_id").takeIf { it.isNotBlank() },
                    providerName = obj.optString("provider_name").takeIf { it.isNotBlank() },
                    grossAmount = obj.optString("gross_amount"),
                    adminCutAmount = obj.optString("admin_cut_amount"),
                    garagePayoutAmount = obj.optString("garage_payout_amount"),
                    currency = obj.optString("currency", "INR"),
                    referenceId = obj.optString("reference_id"),
                    status = obj.optString("status", "paid"),
                    paidAt = obj.optString("paid_at")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeGaragePayouts(list: List<GaragePayoutRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("payment_id", r.paymentId)
                    put("service_request_id", r.serviceRequestId)
                    put("provider_id", r.providerId.orEmpty())
                    put("provider_name", r.providerName.orEmpty())
                    put("gross_amount", r.grossAmount)
                    put("admin_cut_amount", r.adminCutAmount)
                    put("garage_payout_amount", r.garagePayoutAmount)
                    put("currency", r.currency)
                    put("reference_id", r.referenceId)
                    put("status", r.status)
                    put("paid_at", r.paidAt)
                }
            )
        }
        return arr.toString()
    }

    private fun parseProviderPayoutAccounts(raw: String?): Map<String, AdminPayoutAccount> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, AdminPayoutAccount>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key) ?: return@forEach
                result[key] = AdminPayoutAccount(
                    method = AdminPayoutMethod.fromKey(obj.optString("method")),
                    accountHolderName = obj.optString("account_holder_name"),
                    accountNumber = obj.optString("account_number"),
                    ifscCode = obj.optString("ifsc_code"),
                    upiId = obj.optString("upi_id")
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun serializeProviderPayoutAccounts(map: Map<String, AdminPayoutAccount>): String {
        val root = JSONObject()
        map.forEach { (key, account) ->
            root.put(
                key,
                JSONObject().apply {
                    put("method", account.method.key)
                    put("account_holder_name", account.accountHolderName.trim())
                    put("account_number", account.accountNumber.trim())
                    put("ifsc_code", account.ifscCode.trim().uppercase())
                    put("upi_id", account.upiId.trim())
                }
            )
        }
        return root.toString()
    }

    private fun parseProviderWithdrawals(raw: String?): List<ProviderWithdrawalRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ProviderWithdrawalRecord(
                    id = obj.optString("id"),
                    providerId = obj.optString("provider_id"),
                    amount = obj.optString("amount"),
                    currency = obj.optString("currency", "INR"),
                    method = obj.optString("method"),
                    destination = obj.optString("destination"),
                    referenceId = obj.optString("reference_id"),
                    note = obj.optString("note").takeIf { it.isNotBlank() },
                    status = obj.optString("status", "withdrawn"),
                    createdAt = obj.optString("created_at")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeProviderWithdrawals(list: List<ProviderWithdrawalRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("provider_id", r.providerId)
                    put("amount", r.amount)
                    put("currency", r.currency)
                    put("method", r.method)
                    put("destination", r.destination)
                    put("reference_id", r.referenceId)
                    put("note", r.note.orEmpty())
                    put("status", r.status)
                    put("created_at", r.createdAt)
                }
            )
        }
        return arr.toString()
    }
}
