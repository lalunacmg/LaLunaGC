package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class StampeeSignupResult(
    val outcome: String,
    val uniqueId: String,
    val cardUrl: String
)

data class StampeeHistoryItem(
    val id: String,
    val title: String,
    val date: String,
    val type: String,
    val amount: Int
)

data class StampeeLiveCard(
    val uniqueId: String,
    val customerName: String,
    val campaignName: String,
    val rewardName: String,
    val tagline: String = "",
    val stamps: Int,
    val totalStamps: Int,
    val status: String,
    val lastVisit: String,
    val logoImageUrl: String = "",
    val backgroundImageUrl: String = "",
    val backgroundOpacity: Float = 0.22f,
    val qrScanUrl: String = "",
    val history: List<StampeeHistoryItem> = emptyList()
) {
    val isRedeemed: Boolean
        get() = status.equals("Redeemed", ignoreCase = true)

    val isCompleted: Boolean
        get() = stamps >= totalStamps ||
            isRedeemed ||
            status.equals("Completed", ignoreCase = true) ||
            status.equals("Expired", ignoreCase = true)
}

object StampeeService {
    private const val SUPABASE_URL = "https://vsepdwoyecjqlsywbtod.supabase.co"
    private const val SUPABASE_ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZzZXBkd295ZWNqcWxzeXdidG9kIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzIwNzE3ODIsImV4cCI6MjA4NzY0Nzc4Mn0.RZ-axU-l26QZi-7QEmIIWuxWSP7wiKsmlR7pL6bbuO0"

    const val SLUG = MenuCatalog.STAMPEE_SLUG
    const val CAMPAIGN_ID = MenuCatalog.STAMPEE_CAMPAIGN_ID
    const val PUBLIC_CARD_BASE_URL = "https://stampee.co/$SLUG/"

    fun isValidPhoneNumber(phone: String): Boolean {
        return phone.count { it.isDigit() } >= 7
    }

    suspend fun registerCustomer(
        name: String,
        phone: String,
        email: String = ""
    ): Result<StampeeSignupResult> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanPhone = MenuCatalog.normalizePhoneInput(phone)
        val cleanEmail = email.trim()

        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Full Name is required."))
        }
        if (!isValidPhoneNumber(cleanPhone)) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid Mobile Number (at least 7 digits — required).")
            )
        }

        val payload = JSONObject().apply {
            put("slug_input", SLUG)
            put("campaign_id_input", CAMPAIGN_ID)
            put("customer_name_input", cleanName)
            put("customer_email_input", cleanEmail)
            put("customer_mobile_input", cleanPhone)
        }

        runCatching {
            val responseText = postRpc("register_public_campaign_signup", payload)
            val json = parseJsonObject(responseText)
            val outcome = json.optString("outcome", "")
            val uniqueId = json.optString("uniqueId", "").ifBlank { json.optString("unique_id", "") }
            val errorMsg = json.optString("error", "")

            if ((outcome == "issued" || outcome == "redirect_existing") && uniqueId.isNotBlank()) {
                StampeeSignupResult(
                    outcome = outcome,
                    uniqueId = uniqueId,
                    cardUrl = "$PUBLIC_CARD_BASE_URL$uniqueId"
                )
            } else if (outcome == "campaign_disabled_no_existing") {
                throw IllegalStateException("This LaLuna loyalty campaign is currently paused on Stampee.")
            } else {
                throw IllegalStateException(
                    errorMsg.ifBlank { "Unable to sync signup with Stampee. Please try again." }
                )
            }
        }
    }

    suspend fun fetchLiveCard(uniqueId: String): Result<StampeeLiveCard> = withContext(Dispatchers.IO) {
        val cleanId = uniqueId.trim()
        if (cleanId.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Missing Stampee card ID."))
        }

        val payload = JSONObject().apply {
            put("slug_input", SLUG)
            put("card_unique_id", cleanId)
        }

        runCatching {
            val responseText = postRpc("get_public_card", payload)
            val json = parseJsonObject(responseText)
            val card = json.optJSONObject("card")
                ?: throw IllegalStateException("Customer loyalty card not found on Stampee.")
            val customer = json.optJSONObject("customer")
            val campaign = json.optJSONObject("campaign")
            val snapshot = card.optJSONObject("templateSnapshot")

            val totalStamps = MenuCatalog.POINTS_FOR_FREE_DRINK

            val rewardName = snapshot?.optString("rewardName", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: snapshot?.optString("reward_name", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("reward_name", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("rewardName", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: "8th Drink FREE"

            val campaignName = card.optString("campaignName", "").takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("name", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: "LaLuna Loyalty Card"

            val tagline = snapshot?.optString("tagline", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("tagline", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: "Collect 7 stamps — 8th Drink is FREE!"

            val logoImageUrl = snapshot?.optString("logoImage", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("logo_image", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: ""

            val backgroundImageUrl = snapshot?.optString("backgroundImage", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: campaign?.optString("background_image", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: ""

            val rawOpacity = snapshot?.optDouble("backgroundOpacity", -1.0)?.takeIf { it >= 0 }
                ?: campaign?.optDouble("background_opacity", -1.0)?.takeIf { it >= 0 }
                ?: 22.0
            val backgroundOpacity = (rawOpacity / 100.0).toFloat().coerceIn(0.05f, 0.85f)

            val historyJson = card.optJSONArray("history")
            val historyList = buildList {
                if (historyJson != null) {
                    for (i in 0 until historyJson.length()) {
                        val obj = historyJson.optJSONObject(i) ?: continue
                        add(
                            StampeeHistoryItem(
                                id = obj.optString("id", "tx-$i"),
                                title = obj.optString("title", "Stamp Update"),
                                date = obj.optString("date", ""),
                                type = obj.optString("type", "stamp_add"),
                                amount = obj.optInt("amount", 0)
                            )
                        )
                    }
                }
            }

            val resolvedUniqueId = card.optString("uniqueId", cleanId).ifBlank { cleanId }

            StampeeLiveCard(
                uniqueId = resolvedUniqueId,
                customerName = customer?.optString("name", "").orEmpty().ifBlank { "LaLuna Member" },
                campaignName = campaignName,
                rewardName = rewardName,
                tagline = tagline,
                stamps = card.optInt("stamps", 0).coerceAtLeast(0),
                totalStamps = totalStamps,
                status = card.optString("status", "Active").ifBlank { "Active" },
                lastVisit = card.optString("lastVisit", "").takeUnless { it == "null" }.orEmpty(),
                logoImageUrl = logoImageUrl,
                backgroundImageUrl = backgroundImageUrl,
                backgroundOpacity = backgroundOpacity,
                qrScanUrl = "https://stampee.co/$SLUG/scan/$resolvedUniqueId",
                history = historyList
            )
        }
    }

    private fun parseJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            return arr.optJSONObject(0) ?: JSONObject()
        }
        return JSONObject(trimmed)
    }

    private fun postRpc(rpcName: String, body: JSONObject): String {
        val url = URL("$SUPABASE_URL/rest/v1/rpc/$rpcName")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("apikey", SUPABASE_ANON_KEY)
            setRequestProperty("Authorization", "Bearer $SUPABASE_ANON_KEY")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val responseBody = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (status !in 200..299) {
                val errMsg = runCatching { parseJsonObject(responseBody).optString("message", "") }.getOrDefault("")
                throw IllegalStateException(
                    errMsg.ifBlank { "Stampee sync error (HTTP $status). Please try again." }
                )
            }
            return responseBody
        } finally {
            conn.disconnect()
        }
    }
}
