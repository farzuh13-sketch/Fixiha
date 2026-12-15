package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

data class PersistedSnapshot(
    val isAuthenticated: Boolean = false,
    val currentUser: FixihaUser? = null,
    val selectedWilaya: String = "قسنطينة",
    val favorites: List<String> = emptyList(),
    val users: List<FixihaUser> = listOf(FixihaConstants.ADMIN_USER, FixihaConstants.DEV_USER),
    val handymen: List<Handyman> = emptyList(),
    val orders: List<Order> = emptyList(),
    val chats: Map<String, List<ChatMessage>> = emptyMap(),
    val promoCodes: List<PromoCode> = FixihaConstants.DEFAULT_PROMOS,
    val warrantyClaims: List<WarrantyClaim> = emptyList(),
    val settlements: List<Settlement> = emptyList(),
    val settings: PaymentSettings = PaymentSettings(),
    val devLog: List<DevLogEntry> = emptyList(),
    val userGps: Pair<Double, Double>? = null
)

class FixihaStore(private val context: Context) {
    private val stateFile: File get() = File(context.filesDir, "fixiha_v7_prod_state.json")
    private val cloudFile: File get() = File(context.filesDir, "fixiha_cloud_cfg.json")

    suspend fun loadCloudConfig(): CloudConfig? = withContext(Dispatchers.IO) {
        try {
            if (!cloudFile.exists()) {
                return@withContext CloudConfig(
                    FixihaConstants.DEFAULT_SB_URL,
                    FixihaConstants.DEFAULT_SB_KEY
                )
            }
            val obj = JSONObject(cloudFile.readText())
            if (obj.optBoolean("disconnected", false)) {
                return@withContext null
            }
            val url = SupabaseClient.cleanUrl(obj.optString("url", ""))
            val key = obj.optString("key", "").trim()
            if (url.isBlank() || key.isBlank()) {
                CloudConfig(FixihaConstants.DEFAULT_SB_URL, FixihaConstants.DEFAULT_SB_KEY)
            } else {
                CloudConfig(url, key)
            }
        } catch (_: Exception) {
            CloudConfig(FixihaConstants.DEFAULT_SB_URL, FixihaConstants.DEFAULT_SB_KEY)
        }
    }

    suspend fun saveCloudConfig(url: String, key: String) = withContext(Dispatchers.IO) {
        val cleanUrl = SupabaseClient.cleanUrl(url)
        val cleanKey = key.trim()
        val obj = JSONObject()
        if (cleanUrl.isBlank() || cleanKey.isBlank()) {
            obj.put("disconnected", true)
        } else {
            obj.put("disconnected", false)
            obj.put("url", cleanUrl)
            obj.put("key", cleanKey)
        }
        cloudFile.writeText(obj.toString())
    }

    suspend fun loadState(): PersistedSnapshot = withContext(Dispatchers.IO) {
        if (!stateFile.exists()) return@withContext PersistedSnapshot()
        return@withContext try {
            val root = JSONObject(stateFile.readText())
            val usersArr = root.optJSONArray("users") ?: JSONArray()
            val usersMap = LinkedHashMap<String, FixihaUser>()
            usersMap[FixihaConstants.ADMIN_USER.phone] = FixihaConstants.ADMIN_USER
            usersMap[FixihaConstants.DEV_USER.phone] = FixihaConstants.DEV_USER
            for (i in 0 until usersArr.length()) {
                val u = userFromJson(usersArr.getJSONObject(i))
                usersMap[u.phone] = u
            }

            val hmArr = root.optJSONArray("handymen") ?: JSONArray()
            val handymen = buildList {
                for (i in 0 until hmArr.length()) {
                    add(handymanFromJson(hmArr.getJSONObject(i)))
                }
            }

            val ordArr = root.optJSONArray("orders") ?: JSONArray()
            val orders = buildList {
                for (i in 0 until ordArr.length()) {
                    add(orderFromJson(ordArr.getJSONObject(i)))
                }
            }

            val chatsObj = root.optJSONObject("chats") ?: JSONObject()
            val chats = LinkedHashMap<String, List<ChatMessage>>()
            chatsObj.keys().forEach { key ->
                val arr = chatsObj.optJSONArray(key) ?: JSONArray()
                chats[key] = buildList {
                    for (i in 0 until arr.length()) {
                        val m = arr.getJSONObject(i)
                        add(
                            ChatMessage(
                                sender = m.optString("sender"),
                                text = m.optString("text"),
                                img = m.optString("img"),
                                time = m.optString("time")
                            )
                        )
                    }
                }
            }

            val promosArr = root.optJSONArray("promoCodes")
            val promos = if (promosArr != null) {
                buildList {
                    for (i in 0 until promosArr.length()) {
                        val p = promosArr.getJSONObject(i)
                        add(
                            PromoCode(
                                code = p.optString("code"),
                                discountPercent = p.optInt("discountPercent", 10),
                                active = p.optBoolean("active", true),
                                desc = p.optString("desc", "")
                            )
                        )
                    }
                }
            } else FixihaConstants.DEFAULT_PROMOS

            val warArr = root.optJSONArray("warrantyClaims") ?: JSONArray()
            val warranties = buildList {
                for (i in 0 until warArr.length()) {
                    val w = warArr.getJSONObject(i)
                    add(
                        WarrantyClaim(
                            id = w.optString("id"),
                            orderId = w.optString("orderId"),
                            customer = w.optString("customer"),
                            handyman = w.optString("handyman"),
                            issue = w.optString("issue"),
                            status = w.optString("status", "قيد المتابعة")
                        )
                    )
                }
            }

            val setArr = root.optJSONArray("settlements") ?: JSONArray()
            val settlements = buildList {
                for (i in 0 until setArr.length()) {
                    val s = setArr.getJSONObject(i)
                    add(
                        Settlement(
                            id = s.optString("id"),
                            handymanId = s.optString("handymanId"),
                            handymanName = s.optString("handymanName"),
                            amount = s.optInt("amount", 0),
                            ref = s.optString("ref", ""),
                            status = s.optString("status", "pending"),
                            date = s.optString("date", "")
                        )
                    )
                }
            }

            val stObj = root.optJSONObject("settings")
            val settings = if (stObj != null) {
                PaymentSettings(
                    ccp = stObj.optString("ccp", "0000000000 clé 00"),
                    rip = stObj.optString("rip", "00799999 0000000000 00"),
                    holder = stObj.optString("holder", "Fixiha")
                )
            } else PaymentSettings()

            val favArr = root.optJSONArray("favorites") ?: JSONArray()
            val favorites = buildList {
                for (i in 0 until favArr.length()) add(favArr.getString(i))
            }

            val logArr = root.optJSONArray("devLog") ?: JSONArray()
            val devLog = buildList {
                for (i in 0 until logArr.length()) {
                    val l = logArr.getJSONObject(i)
                    add(DevLogEntry(l.optString("time"), l.optString("message")))
                }
            }

            val gpsObj = root.optJSONObject("userGps")
            val gps = if (gpsObj != null) {
                gpsObj.optDouble("lat") to gpsObj.optDouble("lng")
            } else null

            val curUserObj = root.optJSONObject("currentUser")
            val currentUser = if (curUserObj != null) userFromJson(curUserObj) else null

            PersistedSnapshot(
                isAuthenticated = root.optBoolean("isAuthenticated", false) && currentUser != null,
                currentUser = currentUser,
                selectedWilaya = root.optString("selectedWilaya", "قسنطينة"),
                favorites = favorites,
                users = usersMap.values.toList(),
                handymen = handymen,
                orders = orders,
                chats = chats,
                promoCodes = promos,
                warrantyClaims = warranties,
                settlements = settlements,
                settings = settings,
                devLog = devLog,
                userGps = gps
            )
        } catch (_: Exception) {
            PersistedSnapshot()
        }
    }

    suspend fun saveState(snapshot: PersistedSnapshot) = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject()
            root.put("isAuthenticated", snapshot.isAuthenticated)
            if (snapshot.currentUser != null) {
                root.put("currentUser", userToJson(snapshot.currentUser))
            }
            root.put("selectedWilaya", snapshot.selectedWilaya)
            root.put("favorites", JSONArray(snapshot.favorites))

            val usersArr = JSONArray()
            snapshot.users.forEach { usersArr.put(userToJson(it)) }
            root.put("users", usersArr)

            val hmArr = JSONArray()
            snapshot.handymen.forEach { hmArr.put(handymanToJson(it)) }
            root.put("handymen", hmArr)

            val ordArr = JSONArray()
            snapshot.orders.forEach { ordArr.put(orderToJson(it)) }
            root.put("orders", ordArr)

            val chatsObj = JSONObject()
            snapshot.chats.forEach { (key, list) ->
                val arr = JSONArray()
                list.forEach { m ->
                    arr.put(
                        JSONObject()
                            .put("sender", m.sender)
                            .put("text", m.text)
                            .put("img", m.img)
                            .put("time", m.time)
                    )
                }
                chatsObj.put(key, arr)
            }
            root.put("chats", chatsObj)

            val promoArr = JSONArray()
            snapshot.promoCodes.forEach { p ->
                promoArr.put(
                    JSONObject()
                        .put("code", p.code)
                        .put("discountPercent", p.discountPercent)
                        .put("active", p.active)
                        .put("desc", p.desc)
                )
            }
            root.put("promoCodes", promoArr)

            val warArr = JSONArray()
            snapshot.warrantyClaims.forEach { w ->
                warArr.put(
                    JSONObject()
                        .put("id", w.id)
                        .put("orderId", w.orderId)
                        .put("customer", w.customer)
                        .put("handyman", w.handyman)
                        .put("issue", w.issue)
                        .put("status", w.status)
                )
            }
            root.put("warrantyClaims", warArr)

            val setArr = JSONArray()
            snapshot.settlements.forEach { s ->
                setArr.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("handymanId", s.handymanId)
                        .put("handymanName", s.handymanName)
                        .put("amount", s.amount)
                        .put("ref", s.ref)
                        .put("status", s.status)
                        .put("date", s.date)
                )
            }
            root.put("settlements", setArr)

            root.put(
                "settings",
                JSONObject()
                    .put("ccp", snapshot.settings.ccp)
                    .put("rip", snapshot.settings.rip)
                    .put("holder", snapshot.settings.holder)
            )

            val logArr = JSONArray()
            snapshot.devLog.forEach { l ->
                logArr.put(JSONObject().put("time", l.time).put("message", l.message))
            }
            root.put("devLog", logArr)

            snapshot.userGps?.let { (lat, lng) ->
                root.put("userGps", JSONObject().put("lat", lat).put("lng", lng))
            }

            stateFile.writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    suspend fun clearLocalCache() = withContext(Dispatchers.IO) {
        if (stateFile.exists()) stateFile.delete()
    }

    fun buildBackupJson(snapshot: PersistedSnapshot): String {
        val root = JSONObject()
        val usersArr = JSONArray()
        snapshot.users.forEach { u ->
            usersArr.put(userToJson(u.copy(password = "***")))
        }
        root.put("users", usersArr)
        val hmArr = JSONArray()
        snapshot.handymen.forEach { hmArr.put(handymanToJson(it)) }
        root.put("handymen", hmArr)
        val ordArr = JSONArray()
        snapshot.orders.forEach { ordArr.put(orderToJson(it)) }
        root.put("orders", ordArr)
        return root.toString(2)
    }

    suspend fun compressUriToDataUrl(
        uri: Uri,
        maxDim: Int = 560,
        quality: Int = 72
    ): String? = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scale = minOf(
                1f,
                maxDim.toFloat() / max(original.width, original.height).coerceAtLeast(1)
            )
            val targetW = (original.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (original.height * scale).roundToInt().coerceAtLeast(1)
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else original

            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (resized !== original) resized.recycle()
            original.recycle()
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    private fun userToJson(u: FixihaUser) = JSONObject()
        .put("phone", u.phone)
        .put("name", u.name)
        .put("password", u.password)
        .put("role", u.role)
        .put("wilaya", u.wilaya)
        .put("baladiya", u.baladiya)
        .put("points", u.points)
        .put("handymanId", u.handymanId)

    private fun userFromJson(obj: JSONObject) = FixihaUser(
        phone = obj.optString("phone"),
        name = obj.optString("name"),
        password = obj.optString("password"),
        role = obj.optString("role", "customer"),
        wilaya = obj.optString("wilaya", "قسنطينة"),
        baladiya = obj.optString("baladiya", "علي منجلي"),
        points = obj.optInt("points", 250),
        handymanId = obj.optString("handymanId", "")
    )

    private fun handymanToJson(h: Handyman): JSONObject {
        val portArr = JSONArray()
        h.portfolio.forEach { p ->
            portArr.put(
                JSONObject()
                    .put("title", p.title)
                    .put("colorHex", p.colorHex)
                    .put("icon", p.icon)
                    .put("img", p.img)
            )
        }
        return JSONObject()
            .put("id", h.id)
            .put("name", h.name)
            .put("phone", h.phone)
            .put("specialty", h.specialty)
            .put("specialtyName", h.specialtyName)
            .put("wilaya", h.wilaya)
            .put("baladiya", h.baladiya)
            .put("exp", h.exp)
            .put("price", h.price)
            .put("rating", h.rating)
            .put("reviewsCount", h.reviewsCount)
            .put("verified", h.verified)
            .put("guarantee", h.guarantee)
            .put("available", h.available)
            .put("approved", h.approved)
            .put("bio", h.bio)
            .put("plan", h.plan)
            .put("commissionRate", h.commissionRate)
            .put("walletBalance", h.walletBalance)
            .put("earnings", h.earnings)
            .put("completedJobs", h.completedJobs)
            .put("mapX", h.mapX)
            .put("mapY", h.mapY)
            .put("portfolio", portArr)
    }

    private fun handymanFromJson(obj: JSONObject): Handyman {
        val portArr = obj.optJSONArray("portfolio") ?: JSONArray()
        val portfolio = buildList {
            for (i in 0 until portArr.length()) {
                val p = portArr.getJSONObject(i)
                add(
                    PortfolioItem(
                        title = p.optString("title", "عمل"),
                        colorHex = p.optString("colorHex", "#0D47A1"),
                        icon = p.optString("icon", "🔧"),
                        img = p.optString("img", "")
                    )
                )
            }
        }
        return Handyman(
            id = obj.optString("id"),
            name = obj.optString("name"),
            phone = obj.optString("phone"),
            specialty = obj.optString("specialty", "plumbing"),
            specialtyName = obj.optString("specialtyName", "سباكة"),
            wilaya = obj.optString("wilaya", "قسنطينة"),
            baladiya = obj.optString("baladiya", "علي منجلي"),
            exp = obj.optInt("exp", 3),
            price = obj.optInt("price", 1500),
            rating = obj.optDouble("rating", 5.0),
            reviewsCount = obj.optInt("reviewsCount", 0),
            verified = obj.optBoolean("verified", false),
            guarantee = obj.optBoolean("guarantee", true),
            available = obj.optBoolean("available", true),
            approved = obj.optBoolean("approved", true),
            bio = obj.optString("bio", ""),
            plan = obj.optString("plan", "عمولة لكل طلب (10%)"),
            commissionRate = obj.optInt("commissionRate", 10),
            walletBalance = obj.optInt("walletBalance", 0),
            earnings = obj.optInt("earnings", 0),
            completedJobs = obj.optInt("completedJobs", 0),
            mapX = obj.optInt("mapX", 50),
            mapY = obj.optInt("mapY", 50),
            portfolio = portfolio
        )
    }

    private fun orderToJson(o: Order): JSONObject = JSONObject()
        .put("id", o.id)
        .put("customerName", o.customerName)
        .put("customerPhone", o.customerPhone)
        .put("handymanId", o.handymanId)
        .put("handymanName", o.handymanName)
        .put("category", o.category)
        .put("problemTitle", o.problemTitle)
        .put("description", o.description)
        .put("urgency", o.urgency)
        .put("date", o.date)
        .put("time", o.time)
        .put("address", o.address)
        .put("gps", o.gps)
        .put("price", o.price)
        .put("discount", o.discount)
        .put("finalPrice", o.finalPrice)
        .put("promoUsed", o.promoUsed)
        .put("offerAmount", o.offerAmount)
        .put("offerBy", o.offerBy)
        .put("offerStatus", o.offerStatus)
        .put("status", o.status)
        .put("photos", JSONArray(o.photos))
        .put("reviewed", o.reviewed)
        .put("warrantyClaimed", o.warrantyClaimed)
        .put("createdAt", o.createdAt)

    private fun orderFromJson(obj: JSONObject): Order {
        val phArr = obj.optJSONArray("photos") ?: JSONArray()
        val photos = buildList {
            for (i in 0 until phArr.length()) add(phArr.getString(i))
        }
        return Order(
            id = obj.optString("id"),
            customerName = obj.optString("customerName"),
            customerPhone = obj.optString("customerPhone"),
            handymanId = obj.optString("handymanId"),
            handymanName = obj.optString("handymanName"),
            category = obj.optString("category"),
            problemTitle = obj.optString("problemTitle"),
            description = obj.optString("description"),
            urgency = obj.optString("urgency", "عاجل / طارئ"),
            date = obj.optString("date"),
            time = obj.optString("time", "14:30"),
            address = obj.optString("address"),
            gps = obj.optString("gps", "36.2451, 6.5712"),
            price = obj.optInt("price", 0),
            discount = obj.optInt("discount", 0),
            finalPrice = obj.optInt("finalPrice", 0),
            promoUsed = obj.optString("promoUsed", ""),
            offerAmount = obj.optInt("offerAmount", 0),
            offerBy = obj.optString("offerBy", ""),
            offerStatus = obj.optString("offerStatus", ""),
            status = obj.optString("status", "pending"),
            photos = photos,
            reviewed = obj.optBoolean("reviewed", false),
            warrantyClaimed = obj.optBoolean("warrantyClaimed", false),
            createdAt = obj.optString("createdAt", "الآن")
        )
    }

    companion object {
        fun decodeDataUrlBitmap(dataUrl: String): Bitmap? {
            if (dataUrl.isBlank()) return null
            return try {
                val base64Part = dataUrl.substringAfter("base64,", dataUrl)
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        }
    }
}
