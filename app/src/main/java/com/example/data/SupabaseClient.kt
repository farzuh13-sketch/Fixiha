package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CloudSyncSnapshot(
    val users: List<FixihaUser>?,
    val handymen: List<Handyman>?,
    val orders: List<Order>?,
    val messages: Map<String, List<ChatMessage>>?,
    val warrantyClaims: List<WarrantyClaim>?,
    val settlements: List<Settlement>?,
    val settings: PaymentSettings?,
    val error: String? = null
)

class SupabaseClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun request(
        cfg: CloudConfig,
        path: String,
        method: String = "GET",
        jsonBody: String? = null,
        prefer: String = "return=representation"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = cleanUrl(cfg.url)
            val cleanKey = cfg.key.trim()
            if (cleanUrl.isBlank() || cleanKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("إعدادات السحابة غير مكتملة"))
            }

            val reqBuilder = Request.Builder()
                .url("$cleanUrl/rest/v1/$path")
                .addHeader("apikey", cleanKey)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", prefer)

            if (cleanKey.startsWith("eyJ")) {
                reqBuilder.addHeader("Authorization", "Bearer $cleanKey")
            }

            when (method.uppercase()) {
                "GET" -> reqBuilder.get()
                "POST" -> reqBuilder.post((jsonBody ?: "{}").toRequestBody(jsonMediaType))
                "PATCH" -> reqBuilder.patch((jsonBody ?: "{}").toRequestBody(jsonMediaType))
                "DELETE" -> reqBuilder.delete()
                else -> reqBuilder.get()
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    var errDetail = "HTTP ${response.code}"
                    try {
                        val errJson = JSONObject(bodyStr)
                        val msg = errJson.optString("message")
                        if (msg.isNotBlank()) errDetail += " - $msg"
                    } catch (_: Exception) {
                    }
                    return@withContext Result.failure(IllegalStateException(errDetail))
                }
                Result.success(bodyStr)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchUserByPhone(cfg: CloudConfig, phone: String): FixihaUser? {
        val encoded = URLEncoder.encode(phone, "UTF-8")
        val res = request(cfg, "fixiha_users?phone=eq.$encoded&select=*")
        val body = res.getOrNull() ?: return null
        return try {
            val arr = JSONArray(body)
            if (arr.length() == 0) null else parseUser(arr.getJSONObject(0))
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchAll(cfg: CloudConfig): CloudSyncSnapshot = coroutineScope {
        val uDef = async { request(cfg, "fixiha_users?select=*") }
        val hDef = async { request(cfg, "fixiha_handymen?select=*&order=created_at.desc") }
        val oDef = async { request(cfg, "fixiha_orders?select=*&order=created_at.desc") }
        val mDef = async { request(cfg, "fixiha_messages?select=*&order=id.asc") }
        val wDef = async { request(cfg, "fixiha_warranty?select=*&order=created_at.desc") }
        val sDef = async { request(cfg, "fixiha_settlements?select=*&order=created_at.desc") }
        val cDef = async { request(cfg, "fixiha_settings?select=*") }

        val uRes = uDef.await()
        val hRes = hDef.await()
        val oRes = oDef.await()
        val mRes = mDef.await()
        val wRes = wDef.await()
        val sRes = sDef.await()
        val cRes = cDef.await()

        if (uRes.isFailure && hRes.isFailure && oRes.isFailure) {
            val msg = uRes.exceptionOrNull()?.message ?: "تعذر الاتصال بالسحابة"
            return@coroutineScope CloudSyncSnapshot(null, null, null, null, null, null, null, msg)
        }

        val users = uRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                val map = LinkedHashMap<String, FixihaUser>()
                map[FixihaConstants.ADMIN_USER.phone] = FixihaConstants.ADMIN_USER
                map[FixihaConstants.DEV_USER.phone] = FixihaConstants.DEV_USER
                for (i in 0 until arr.length()) {
                    val u = parseUser(arr.getJSONObject(i))
                    map[u.phone] = u
                }
                map.values.toList()
            }.getOrNull()
        }

        val handymen = hRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        add(parseHandyman(arr.getJSONObject(i)))
                    }
                }
            }.getOrNull()
        }

        val orders = oRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        add(parseOrder(arr.getJSONObject(i)))
                    }
                }
            }.getOrNull()
        }

        val orderListForFallback = orders.orEmpty()
        val messages = mRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                val grouped = LinkedHashMap<String, MutableList<ChatMessage>>()
                for (i in 0 until arr.length()) {
                    val m = arr.getJSONObject(i)
                    var key = m.optString("thread_id", "")
                    if (key.isBlank()) {
                        val orderId = m.optString("order_id", "")
                        val found = orderListForFallback.firstOrNull { it.id == orderId }
                        if (found != null) {
                            key = FixihaConstants.threadKey(found.customerPhone, found.handymanId)
                        }
                    }
                    if (key.isNotBlank()) {
                        val list = grouped.getOrPut(key) { mutableListOf() }
                        list.add(
                            ChatMessage(
                                sender = m.optString("sender", "customer"),
                                text = m.optString("text", ""),
                                img = m.optString("image", ""),
                                time = m.optString("time_label", "")
                            )
                        )
                    }
                }
                grouped.mapValues { it.value.toList() }
            }.getOrNull()
        }

        val warranties = wRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val w = arr.getJSONObject(i)
                        add(
                            WarrantyClaim(
                                id = w.optString("id"),
                                orderId = w.optString("order_id"),
                                customer = w.optString("customer"),
                                handyman = w.optString("handyman"),
                                issue = w.optString("issue"),
                                status = w.optString("status", "قيد المتابعة")
                            )
                        )
                    }
                }
            }.getOrNull()
        }

        val settlements = sRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val r = arr.getJSONObject(i)
                        add(
                            Settlement(
                                id = r.optString("id"),
                                handymanId = r.optString("handyman_id"),
                                handymanName = r.optString("handyman_name"),
                                amount = r.optInt("amount", 0),
                                ref = r.optString("ref", ""),
                                status = r.optString("status", "pending"),
                                date = r.optString("created_at", "").take(10)
                            )
                        )
                    }
                }
            }.getOrNull()
        }

        val settings = cRes.getOrNull()?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                var ccp = "0000000000 clé 00"
                var rip = "00799999 0000000000 00"
                var holder = "Fixiha"
                for (i in 0 until arr.length()) {
                    val row = arr.getJSONObject(i)
                    when (row.optString("key")) {
                        "ccp" -> ccp = row.optString("value", ccp)
                        "rip" -> rip = row.optString("value", rip)
                        "holder" -> holder = row.optString("value", holder)
                    }
                }
                PaymentSettings(ccp = ccp, rip = rip, holder = holder)
            }.getOrNull()
        }

        CloudSyncSnapshot(
            users = users,
            handymen = handymen,
            orders = orders,
            messages = messages,
            warrantyClaims = warranties,
            settlements = settlements,
            settings = settings,
            error = null
        )
    }

    suspend fun upsertUser(cfg: CloudConfig, user: FixihaUser): Result<String> {
        val obj = JSONObject().apply {
            put("phone", user.phone)
            put("name", user.name)
            put("password", user.password)
            put("role", user.role)
            put("wilaya", user.wilaya)
            put("baladiya", user.baladiya)
            put("points", user.points)
            put("handyman_id", user.handymanId)
        }
        return request(
            cfg = cfg,
            path = "fixiha_users",
            method = "POST",
            jsonBody = JSONArray().put(obj).toString(),
            prefer = "resolution=merge-duplicates"
        )
    }

    suspend fun patchUserRole(cfg: CloudConfig, phone: String, role: String): Result<String> {
        val encoded = URLEncoder.encode(phone, "UTF-8")
        val obj = JSONObject().put("role", role)
        return request(cfg, "fixiha_users?phone=eq.$encoded", "PATCH", obj.toString())
    }

    suspend fun upsertHandyman(cfg: CloudConfig, hm: Handyman): Result<String> {
        val obj = JSONObject().apply {
            put("id", hm.id)
            put("name", hm.name)
            put("phone", hm.phone)
            put("specialty", hm.specialty)
            put("specialty_name", hm.specialtyName)
            put("wilaya", hm.wilaya)
            put("baladiya", hm.baladiya)
            put("exp", hm.exp)
            put("price", hm.price)
            put("bio", hm.bio)
            put("approved", hm.approved)
            put("verified", hm.verified)
            put("guarantee", hm.guarantee)
            put("available", hm.available)
            put("map_x", hm.mapX)
            put("map_y", hm.mapY)
        }
        return request(
            cfg = cfg,
            path = "fixiha_handymen",
            method = "POST",
            jsonBody = JSONArray().put(obj).toString(),
            prefer = "resolution=merge-duplicates"
        )
    }

    suspend fun patchHandyman(cfg: CloudConfig, id: String, fields: Map<String, Any>): Result<String> {
        val obj = JSONObject()
        fields.forEach { (k, v) -> obj.put(k, v) }
        return request(cfg, "fixiha_handymen?id=eq.${URLEncoder.encode(id, "UTF-8")}", "PATCH", obj.toString())
    }

    suspend fun insertOrder(cfg: CloudConfig, o: Order): Result<String> {
        val obj = JSONObject().apply {
            put("id", o.id)
            put("customer_name", o.customerName)
            put("customer_phone", o.customerPhone)
            put("handyman_id", o.handymanId)
            put("handyman_name", o.handymanName)
            put("category", o.category)
            put("problem_title", o.problemTitle)
            put("description", o.description)
            put("urgency", o.urgency)
            put("order_date", o.date)
            put("order_time", o.time)
            put("address", o.address)
            put("gps", o.gps)
            put("price", o.price)
            put("discount", o.discount)
            put("final_price", o.finalPrice)
            put("promo_used", o.promoUsed)
            put("status", o.status)
        }
        return request(cfg, "fixiha_orders", "POST", JSONArray().put(obj).toString())
    }

    suspend fun patchOrder(cfg: CloudConfig, id: String, fields: Map<String, Any>): Result<String> {
        val obj = JSONObject()
        fields.forEach { (k, v) -> obj.put(k, v) }
        return request(cfg, "fixiha_orders?id=eq.${URLEncoder.encode(id, "UTF-8")}", "PATCH", obj.toString())
    }

    suspend fun insertMessage(
        cfg: CloudConfig,
        threadId: String,
        orderId: String,
        sender: String,
        senderName: String,
        text: String,
        image: String,
        timeLabel: String
    ): Result<String> {
        val obj = JSONObject().apply {
            put("thread_id", threadId)
            put("order_id", orderId)
            put("sender", sender)
            put("sender_name", senderName)
            put("text", text)
            put("image", image)
            put("time_label", timeLabel)
        }
        return request(cfg, "fixiha_messages", "POST", JSONArray().put(obj).toString())
    }

    suspend fun insertWarranty(cfg: CloudConfig, claim: WarrantyClaim): Result<String> {
        val obj = JSONObject().apply {
            put("id", claim.id)
            put("order_id", claim.orderId)
            put("customer", claim.customer)
            put("handyman", claim.handyman)
            put("issue", claim.issue)
            put("status", claim.status)
        }
        return request(cfg, "fixiha_warranty", "POST", JSONArray().put(obj).toString())
    }

    suspend fun patchWarranty(cfg: CloudConfig, id: String, status: String): Result<String> {
        val obj = JSONObject().put("status", status)
        return request(cfg, "fixiha_warranty?id=eq.${URLEncoder.encode(id, "UTF-8")}", "PATCH", obj.toString())
    }

    suspend fun insertSettlement(cfg: CloudConfig, st: Settlement): Result<String> {
        val obj = JSONObject().apply {
            put("id", st.id)
            put("handyman_id", st.handymanId)
            put("handyman_name", st.handymanName)
            put("amount", st.amount)
            put("ref", st.ref)
            put("status", st.status)
        }
        return request(cfg, "fixiha_settlements", "POST", JSONArray().put(obj).toString())
    }

    suspend fun patchSettlement(cfg: CloudConfig, id: String, status: String): Result<String> {
        val obj = JSONObject().put("status", status)
        return request(cfg, "fixiha_settlements?id=eq.${URLEncoder.encode(id, "UTF-8")}", "PATCH", obj.toString())
    }

    suspend fun upsertPaymentSettings(cfg: CloudConfig, settings: PaymentSettings): Result<String> {
        val arr = JSONArray()
            .put(JSONObject().put("key", "ccp").put("value", settings.ccp))
            .put(JSONObject().put("key", "rip").put("value", settings.rip))
            .put(JSONObject().put("key", "holder").put("value", settings.holder))
        return request(
            cfg = cfg,
            path = "fixiha_settings",
            method = "POST",
            jsonBody = arr.toString(),
            prefer = "resolution=merge-duplicates"
        )
    }

    private fun parseUser(u: JSONObject): FixihaUser = FixihaUser(
        phone = u.optString("phone"),
        name = u.optString("name"),
        password = u.optString("password"),
        role = u.optString("role", "customer").ifBlank { "customer" },
        wilaya = u.optString("wilaya", "قسنطينة").ifBlank { "قسنطينة" },
        baladiya = u.optString("baladiya", "علي منجلي").ifBlank { "علي منجلي" },
        points = if (u.isNull("points")) 250 else u.optInt("points", 250),
        handymanId = u.optString("handyman_id", "")
    )

    private fun parseHandyman(r: JSONObject): Handyman {
        val specName = r.optString("specialty_name", "صيانة")
        return Handyman(
            id = r.optString("id"),
            name = r.optString("name"),
            phone = r.optString("phone"),
            specialty = r.optString("specialty", "plumbing"),
            specialtyName = specName,
            wilaya = r.optString("wilaya", "قسنطينة"),
            baladiya = r.optString("baladiya", "علي منجلي"),
            exp = r.optInt("exp", 3),
            price = r.optInt("price", 1500),
            rating = r.optDouble("rating", 5.0),
            reviewsCount = r.optInt("reviews_count", 0),
            verified = r.optBoolean("verified", false),
            guarantee = r.optBoolean("guarantee", true),
            available = if (r.has("available") && !r.isNull("available")) r.optBoolean("available", true) else true,
            approved = if (r.has("approved") && !r.isNull("approved")) r.optBoolean("approved", true) else true,
            bio = r.optString("bio", ""),
            plan = r.optString("plan", "عمولة لكل طلب (10%)").ifBlank { "عمولة لكل طلب (10%)" },
            commissionRate = r.optInt("commission_rate", 10),
            walletBalance = r.optInt("wallet_balance", 0),
            earnings = r.optInt("earnings", 0),
            completedJobs = r.optInt("completed_jobs", 0),
            mapX = r.optInt("map_x", 50),
            mapY = r.optInt("map_y", 50),
            portfolio = listOf(PortfolioItem(title = specName, colorHex = "#0D47A1", icon = "🔧"))
        )
    }

    private fun parseOrder(o: JSONObject): Order = Order(
        id = o.optString("id"),
        customerName = o.optString("customer_name"),
        customerPhone = o.optString("customer_phone"),
        handymanId = o.optString("handyman_id"),
        handymanName = o.optString("handyman_name"),
        category = o.optString("category"),
        problemTitle = o.optString("problem_title"),
        description = o.optString("description", ""),
        urgency = o.optString("urgency", "عاجل / طارئ"),
        date = o.optString("order_date", ""),
        time = o.optString("order_time", "14:30"),
        address = o.optString("address", ""),
        gps = o.optString("gps", "36.2451, 6.5712"),
        price = o.optInt("price", 0),
        discount = o.optInt("discount", 0),
        finalPrice = o.optInt("final_price", 0),
        promoUsed = o.optString("promo_used", ""),
        offerAmount = o.optInt("offer_amount", 0),
        offerBy = o.optString("offer_by", ""),
        offerStatus = o.optString("offer_status", ""),
        status = o.optString("status", "pending"),
        reviewed = o.optBoolean("reviewed", false),
        warrantyClaimed = o.optBoolean("warranty_claimed", false),
        createdAt = "مزامنة سحابية"
    )

    companion object {
        fun cleanUrl(url: String): String = url
            .trim()
            .replace(Regex("/rest/v1/?$", RegexOption.IGNORE_CASE), "")
            .trimEnd('/')
    }
}
