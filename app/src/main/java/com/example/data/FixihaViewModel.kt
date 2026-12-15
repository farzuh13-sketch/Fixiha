package com.example.data

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.LocationManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FixihaUiState(
    val isInitialized: Boolean = false,
    val isAuthenticated: Boolean = false,
    val currentUser: FixihaUser? = null,
    val authTab: String = "login", // login | register_customer | register_handyman
    val tab: String = "home",
    val viewMode: String = "list", // list | map
    val selectedCat: String = "all",
    val selectedWilaya: String = "قسنطينة",
    val selectedBaladiya: String = "الكل",
    val searchQuery: String = "",
    val onlyAvailable: Boolean = false,
    val maxPrice: Int = 5000,
    val sortBy: String = "rating", // rating | price
    val handymanTab: String = "new", // new | active | completed
    val favorites: List<String> = emptyList(),
    val users: List<FixihaUser> = listOf(FixihaConstants.ADMIN_USER, FixihaConstants.DEV_USER),
    val handymen: List<Handyman> = emptyList(),
    val orders: List<Order> = emptyList(),
    val chats: Map<String, List<ChatMessage>> = emptyMap(),
    val activeThreadKey: String = "",
    val promoCodes: List<PromoCode> = FixihaConstants.DEFAULT_PROMOS,
    val warrantyClaims: List<WarrantyClaim> = emptyList(),
    val settlements: List<Settlement> = emptyList(),
    val settings: PaymentSettings = PaymentSettings(),
    val notifications: List<AppNotification> = emptyList(),
    val devLog: List<DevLogEntry> = emptyList(),
    val userGps: Pair<Double, Double>? = null,
    val cloudConfig: CloudConfig? = CloudConfig(
        FixihaConstants.DEFAULT_SB_URL,
        FixihaConstants.DEFAULT_SB_KEY
    ),
    val cloudStatus: CloudConnectionStatus = CloudConnectionStatus.CONNECTING,
    val cloudLabel: String = "جاري الاتصال بالسحابة...",
    val cloudError: String = "",
    val isSyncing: Boolean = false,
    val toastMessage: String? = null
) {
    val activeRole: String get() = currentUser?.role ?: "customer"
    val isDev: Boolean get() = currentUser?.role == "developer"
    val canManagePayments: Boolean get() = isDev || activeRole == "admin"

    fun filteredHandymen(): List<Handyman> {
        val q = searchQuery.trim().lowercase()
        return handymen
            .filter { it.approved }
            .filter { !FixihaConstants.isLocked(it) }
            .filter { selectedCat == "all" || it.specialty == selectedCat }
            .filter { selectedWilaya == "الكل" || it.wilaya == selectedWilaya }
            .filter { selectedBaladiya == "الكل" || it.baladiya == selectedBaladiya }
            .filter { !onlyAvailable || it.available }
            .filter { it.price <= maxPrice }
            .filter { h ->
                if (q.isEmpty()) true
                else h.name.lowercase().contains(q) ||
                    h.specialtyName.lowercase().contains(q) ||
                    h.baladiya.lowercase().contains(q)
            }
            .sortedBy { if (sortBy == "price") it.price.toDouble() else -it.rating }
    }

    fun myHandymanRecord(): Handyman {
        val u = currentUser
        return handymen.firstOrNull {
            (u != null && (it.id == u.handymanId || it.phone == u.phone))
        } ?: Handyman(
            id = u?.handymanId?.ifBlank { "h-temp" } ?: "h-temp",
            name = u?.name ?: "حرفي Fixiha",
            phone = u?.phone ?: "",
            specialty = "plumbing",
            specialtyName = "خدمات الصيانة",
            wilaya = u?.wilaya ?: "قسنطينة",
            baladiya = u?.baladiya ?: "علي منجلي",
            exp = 4,
            price = 1500,
            rating = 5.0,
            reviewsCount = 0,
            verified = false,
            guarantee = true,
            available = true,
            approved = true,
            bio = "حرفي معتمد على منصة Fixiha"
        )
    }

    fun myThreads(): List<ChatThread> {
        val u = currentUser ?: return emptyList()
        val mine = when (activeRole) {
            "customer" -> orders.filter { it.customerPhone == u.phone }
            "handyman" -> {
                val hm = myHandymanRecord()
                orders.filter { it.handymanId == hm.id }
            }
            else -> emptyList()
        }
        val grouped = LinkedHashMap<String, MutableList<Order>>()
        val meta = LinkedHashMap<String, Order>()
        mine.forEach { o ->
            val key = FixihaConstants.threadKey(o.customerPhone, o.handymanId)
            val msgs = chats[key].orEmpty()
            if (o.status == "cancelled" && msgs.isEmpty()) return@forEach
            grouped.getOrPut(key) { mutableListOf() }.add(o)
            meta.putIfAbsent(key, o)
        }
        return grouped.map { (key, ordList) ->
            val first = meta.getValue(key)
            ChatThread(
                key = key,
                customerPhone = first.customerPhone,
                customerName = first.customerName,
                handymanId = first.handymanId,
                handymanName = first.handymanName,
                orders = ordList
            )
        }
    }
}

class FixihaViewModel(application: Application) : AndroidViewModel(application) {
    private val store = FixihaStore(application)
    private val supabase = SupabaseClient()

    private val _uiState = MutableStateFlow(FixihaUiState())
    val uiState: StateFlow<FixihaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = store.loadState()
            val cfg = store.loadCloudConfig()
            _uiState.update { s ->
                s.copy(
                    isInitialized = true,
                    isAuthenticated = saved.isAuthenticated,
                    currentUser = saved.currentUser,
                    selectedWilaya = saved.selectedWilaya,
                    favorites = saved.favorites,
                    users = saved.users,
                    handymen = saved.handymen,
                    orders = saved.orders,
                    chats = saved.chats,
                    promoCodes = saved.promoCodes,
                    warrantyClaims = saved.warrantyClaims,
                    settlements = saved.settlements,
                    settings = saved.settings,
                    devLog = saved.devLog,
                    userGps = saved.userGps,
                    cloudConfig = cfg,
                    cloudStatus = if (cfg == null) CloudConnectionStatus.DISCONNECTED else CloudConnectionStatus.CONNECTING,
                    cloudLabel = if (cfg == null) "الوضع المحلي فقط" else "جاري الاتصال بالسحابة..."
                )
            }
            if (cfg != null) {
                syncFromCloud(manual = false)
            }
        }

        // Background 15-second live sync polling
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                if (_uiState.value.cloudConfig != null) {
                    syncFromCloud(manual = false)
                }
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setAuthTab(tab: String) {
        _uiState.update { it.copy(authTab = tab) }
    }

    fun setTab(tab: String) {
        _uiState.update { it.copy(tab = tab) }
    }

    fun setViewMode(mode: String) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setCategory(catId: String) {
        _uiState.update { it.copy(selectedCat = catId) }
    }

    fun setWilaya(wilaya: String) {
        _uiState.update { it.copy(selectedWilaya = wilaya, selectedBaladiya = "الكل") }
    }

    fun setBaladiya(baladiya: String) {
        _uiState.update { it.copy(selectedBaladiya = baladiya) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleOnlyAvailable() {
        _uiState.update { it.copy(onlyAvailable = !it.onlyAvailable) }
    }

    fun toggleMaxPriceFilter() {
        _uiState.update { it.copy(maxPrice = if (it.maxPrice <= 1500) 5000 else 1500) }
    }

    fun setSortBy(sortBy: String) {
        _uiState.update { it.copy(sortBy = sortBy) }
    }

    fun setHandymanTab(tab: String) {
        _uiState.update { it.copy(handymanTab = tab) }
    }

    fun setActiveThread(threadKey: String) {
        _uiState.update { it.copy(activeThreadKey = threadKey) }
    }

    fun toggleFavorite(handymanId: String) {
        _uiState.update { s ->
            val next = if (handymanId in s.favorites) {
                s.favorites - handymanId
            } else {
                s.favorites + handymanId
            }
            s.copy(favorites = next)
        }
        persist()
    }

    fun markNotificationsRead() {
        _uiState.update { s ->
            s.copy(notifications = s.notifications.map { it.copy(unread = false) })
        }
        persist()
    }

    fun login(phoneRaw: String, passRaw: String) {
        val phone = phoneRaw.trim()
        val pass = passRaw.trim()
        if (phone.isEmpty() || pass.isEmpty()) {
            showToast("يرجى إدخال رقم الهاتف وكلمة المرور")
            return
        }
        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig
            if (cfg != null) {
                val cloudUser = supabase.fetchUserByPhone(cfg, phone)
                if (cloudUser != null) {
                    if (cloudUser.password != pass) {
                        showToast("❌ كلمة المرور غير صحيحة")
                        return@launch
                    }
                    completeSignIn(cloudUser)
                    return@launch
                }
            }
            val localUser = _uiState.value.users.firstOrNull { it.phone == phone }
            if (localUser == null) {
                showToast("❌ هذا الرقم غير مسجل. أنشئ حساباً جديداً أولاً")
                return@launch
            }
            if (localUser.password != pass) {
                showToast("❌ كلمة المرور غير صحيحة")
                return@launch
            }
            completeSignIn(localUser)
        }
    }

    fun registerCustomer(
        nameRaw: String,
        phoneRaw: String,
        passRaw: String,
        wilaya: String,
        baladiyaRaw: String
    ) {
        val name = nameRaw.trim()
        val phone = phoneRaw.trim()
        val pass = passRaw.trim()
        val baladiya = baladiyaRaw.trim().ifBlank { wilaya }
        if (name.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
            showToast("يرجى ملء الاسم، رقم الهاتف، وكلمة المرور")
            return
        }

        val newUser = FixihaUser(
            phone = phone,
            name = name,
            password = pass,
            role = "customer",
            wilaya = wilaya,
            baladiya = baladiya,
            points = 250,
            handymanId = ""
        )

        _uiState.update { s ->
            val updatedUsers = s.users.filterNot { it.phone == phone } + newUser
            s.copy(users = updatedUsers)
        }

        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig
            if (cfg != null) {
                val res = supabase.upsertUser(cfg, newUser)
                if (res.isSuccess) {
                    _uiState.update {
                        it.copy(
                            cloudStatus = CloudConnectionStatus.CONNECTED,
                            cloudLabel = "متصل بالسحابة • مباشر",
                            cloudError = ""
                        )
                    }
                } else {
                    showToast("⚠️ تم الحفظ محلياً لكن فشل الرفع للسحابة")
                }
            }
            completeSignIn(newUser, customGreeting = "🎉 تم إنشاء حسابك بنجاح وحصلت على 250 نقطة ترحيب!")
        }
    }

    fun registerHandyman(
        nameRaw: String,
        phoneRaw: String,
        passRaw: String,
        specId: String,
        priceRaw: String,
        wilaya: String,
        baladiyaRaw: String
    ) {
        val name = nameRaw.trim()
        val phone = phoneRaw.trim()
        val pass = passRaw.trim()
        val price = priceRaw.trim().toIntOrNull()?.coerceAtLeast(300) ?: 1500
        val baladiya = baladiyaRaw.trim().ifBlank { wilaya }

        if (name.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
            showToast("يرجى إدخال الاسم ورقم الهاتف وكلمة المرور")
            return
        }

        val specName = FixihaConstants.categoryName(specId)
        val specIcon = FixihaConstants.categoryIcon(specId)
        val hmId = "h-" + System.currentTimeMillis().toString().takeLast(5)
        val mapX = 30 + (Math.random() * 40).toInt()
        val mapY = 25 + (Math.random() * 50).toInt()

        val newHm = Handyman(
            id = hmId,
            name = name,
            phone = phone,
            specialty = specId,
            specialtyName = specName,
            wilaya = wilaya,
            baladiya = baladiya,
            exp = 4,
            price = price,
            rating = 5.0,
            reviewsCount = 0,
            verified = false,
            guarantee = true,
            available = true,
            approved = true,
            bio = "حرفي $specName محترف في $baladiya، $wilaya.",
            plan = "عمولة لكل طلب (10%)",
            commissionRate = 10,
            walletBalance = 0,
            earnings = 0,
            completedJobs = 0,
            mapX = mapX,
            mapY = mapY,
            portfolio = listOf(PortfolioItem(title = specName, colorHex = "#0D47A1", icon = specIcon))
        )

        val newUser = FixihaUser(
            phone = phone,
            name = name,
            password = pass,
            role = "handyman",
            wilaya = wilaya,
            baladiya = baladiya,
            points = 0,
            handymanId = hmId
        )

        _uiState.update { s ->
            s.copy(
                handymen = listOf(newHm) + s.handymen,
                users = s.users.filterNot { it.phone == phone } + newUser
            )
        }

        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig
            if (cfg != null) {
                val hmRes = supabase.upsertHandyman(cfg, newHm)
                val uRes = supabase.upsertUser(cfg, newUser)
                if (hmRes.isSuccess && uRes.isSuccess) {
                    _uiState.update {
                        it.copy(
                            cloudStatus = CloudConnectionStatus.CONNECTED,
                            cloudLabel = "متصل بالسحابة • مباشر",
                            cloudError = ""
                        )
                    }
                } else {
                    showToast("⚠️ تم الحفظ محلياً لكن فشل رفع بعض البيانات للسحابة")
                }
            }
            completeSignIn(newUser, customGreeting = "🔧 مرحباً بك في بوابة الحرفيين! حسابك جاهز لاستقبال الطلبات")
        }
    }

    private fun completeSignIn(user: FixihaUser, customGreeting: String? = null) {
        _uiState.update { s ->
            val wilaya = if (FixihaConstants.WILAYAS.containsKey(user.wilaya)) user.wilaya else s.selectedWilaya
            val nextState = s.copy(
                isAuthenticated = true,
                currentUser = user,
                tab = "home",
                selectedWilaya = wilaya
            )
            val scrubbed = scrubChats(nextState)
            scrubbed.copy(
                toastMessage = customGreeting ?: "أهلاً بك يا ${user.name} 👋"
            )
        }
        persist()
        if (_uiState.value.cloudConfig != null) {
            syncFromCloud(manual = false)
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                currentUser = null,
                authTab = "login",
                tab = "home",
                toastMessage = "تم تسجيل الخروج بنجاح"
            )
        }
        persist()
    }

    fun syncFromCloud(manual: Boolean = true) {
        val cfg = _uiState.value.cloudConfig ?: return
        if (_uiState.value.isSyncing && !manual) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val snap = supabase.fetchAll(cfg)
            if (snap.error != null) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        cloudStatus = CloudConnectionStatus.ERROR,
                        cloudLabel = "تعذر الاتصال بالسحابة",
                        cloudError = snap.error,
                        toastMessage = if (manual) "⚠️ ${snap.error}" else it.toastMessage
                    )
                }
                return@launch
            }

            _uiState.update { s ->
                val mergedHandymen = snap.handymen?.map { cloudHm ->
                    val localHm = s.handymen.firstOrNull { it.id == cloudHm.id }
                    if (localHm != null && localHm.portfolio.size > cloudHm.portfolio.size) {
                        cloudHm.copy(portfolio = localHm.portfolio)
                    } else cloudHm
                } ?: s.handymen

                val mergedOrders = snap.orders?.map { cloudOrd ->
                    val localOrd = s.orders.firstOrNull { it.id == cloudOrd.id }
                    if (localOrd != null && localOrd.photos.isNotEmpty()) {
                        cloudOrd.copy(photos = localOrd.photos)
                    } else cloudOrd
                } ?: s.orders

                val updatedUsers = snap.users ?: s.users
                val refreshedCurrent = s.currentUser?.let { cur ->
                    updatedUsers.firstOrNull { it.phone == cur.phone } ?: cur
                }

                val next = s.copy(
                    isSyncing = false,
                    cloudStatus = CloudConnectionStatus.CONNECTED,
                    cloudLabel = "متصل بالسحابة • مباشر",
                    cloudError = "",
                    users = updatedUsers,
                    currentUser = refreshedCurrent,
                    handymen = mergedHandymen,
                    orders = mergedOrders,
                    chats = snap.messages ?: s.chats,
                    warrantyClaims = snap.warrantyClaims ?: s.warrantyClaims,
                    settlements = snap.settlements ?: s.settlements,
                    settings = snap.settings ?: s.settings,
                    toastMessage = if (manual) "✅ تم تحديث البيانات من السحابة بنجاح" else s.toastMessage
                )
                scrubChats(next)
            }
            persist()
        }
    }

    fun applyCloudConfig(url: String, key: String) {
        viewModelScope.launch {
            store.saveCloudConfig(url, key)
            val cfg = store.loadCloudConfig()
            _uiState.update {
                it.copy(
                    cloudConfig = cfg,
                    cloudStatus = if (cfg == null) CloudConnectionStatus.DISCONNECTED else CloudConnectionStatus.CONNECTING,
                    cloudLabel = if (cfg == null) "تم فصل الربط السحابي" else "جاري الاتصال بالسحابة...",
                    cloudError = "",
                    toastMessage = if (cfg == null) "تم فصل الربط السحابي" else null
                )
            }
            if (cfg != null) {
                syncFromCloud(manual = true)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun captureGpsLocation(onCaptured: ((String) -> Unit)? = null) {
        val context = getApplication<Application>()
        showToast("📡 جارٍ تحديد موقعك...")
        viewModelScope.launch {
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val providers = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                )
                var bestLoc: android.location.Location? = null
                if (lm != null) {
                    for (p in providers) {
                        val enabled = runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)
                        if (!enabled && p != LocationManager.PASSIVE_PROVIDER) continue
                        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                        if (loc != null && (bestLoc == null || loc.accuracy < bestLoc.accuracy)) {
                            bestLoc = loc
                        }
                    }
                }
                if (bestLoc != null) {
                    val lat = bestLoc.latitude
                    val lng = bestLoc.longitude
                    val formatted = String.format(Locale.US, "%.5f, %.5f", lat, lng)
                    _uiState.update { it.copy(userGps = lat to lng) }
                    persist()
                    onCaptured?.invoke(formatted)
                    showToast("✅ تم تحديد موقعك: $formatted")
                } else {
                    // Fallback to Wilaya center coordinates if device has no cached fix yet
                    val wilaya = _uiState.value.selectedWilaya
                    val center = when (wilaya) {
                        "الجزائر العاصمة" -> 36.7538 to 3.0588
                        "وهران" -> 35.6971 to -0.6308
                        "سطيف" -> 36.1898 to 5.4108
                        "عنابة" -> 36.9000 to 7.7667
                        "باتنة" -> 35.5559 to 6.1741
                        "أم البواقي" -> 35.8754 to 7.1135
                        else -> 36.3650 to 6.6147
                    }
                    val formatted = String.format(Locale.US, "%.5f, %.5f", center.first, center.second)
                    _uiState.update { it.copy(userGps = center) }
                    persist()
                    onCaptured?.invoke(formatted)
                    showToast("📍 تم تثبيت موقع $wilaya ($formatted)")
                }
            } catch (_: Exception) {
                showToast("⚠️ تعذّر الوصول للموقع — فعّل GPS")
            }
        }
    }

    suspend fun compressUri(uri: Uri): String? = store.compressUriToDataUrl(uri)

    fun submitBooking(
        problem: ProblemExample,
        handymanId: String,
        description: String,
        photos: List<String>,
        urgency: String,
        date: String,
        confirmInstant: Boolean,
        address: String,
        gps: String,
        promoInput: String,
        useLoyaltyPoints: Boolean
    ): Boolean {
        val state = _uiState.value
        val user = state.currentUser ?: return false
        val hm = state.handymen.firstOrNull { it.id == handymanId } ?: state.handymen.firstOrNull()
        if (hm == null) {
            showToast("لا يوجد حرفيون متاحون حالياً")
            return false
        }
        if (FixihaConstants.isLocked(hm)) {
            showToast("🔒 هذا الحرفي موقوف مؤقتاً عن استقبال الطلبات، اختر حرفياً آخر")
            return false
        }

        val base = problem.est
        val cleanCode = promoInput.trim().uppercase()
        val promo = state.promoCodes.firstOrNull { it.code.uppercase() == cleanCode && it.active }
        var discount = if (promo != null) Math.round(base * (promo.discountPercent / 100.0)).toInt() else 0
        var ptsUsed = 0
        if (useLoyaltyPoints && user.points > 0) {
            ptsUsed = minOf(user.points, 200)
            discount += ptsUsed * 2
        }
        val finalPrice = maxOf(500, base - discount)
        val newId = "FX-${1043 + state.orders.size}"
        val status = if (confirmInstant) "accepted" else "pending"

        val order = Order(
            id = newId,
            customerName = user.name,
            customerPhone = user.phone,
            handymanId = hm.id,
            handymanName = hm.name,
            category = FixihaConstants.categoryName(problem.cat),
            problemTitle = problem.title,
            description = description.ifBlank { problem.desc },
            urgency = urgency,
            date = date,
            time = "14:30",
            address = address,
            gps = gps,
            price = base,
            discount = discount,
            finalPrice = finalPrice,
            promoUsed = promo?.code ?: "",
            status = status,
            photos = photos,
            createdAt = "الآن"
        )

        val tk = FixihaConstants.threadKey(order.customerPhone, order.handymanId)
        val firstMsg = ChatMessage(
            sender = "customer",
            text = "طلب جديد $newId: ${problem.title} — ${order.address}",
            time = "الآن"
        )

        _uiState.update { s ->
            val updatedUser = user.copy(points = (user.points - ptsUsed).coerceAtLeast(0))
            val updatedUsers = s.users.map { if (it.phone == updatedUser.phone) updatedUser else it }
            val nextChats = s.chats.toMutableMap()
            nextChats[tk] = nextChats[tk].orEmpty() + firstMsg
            s.copy(
                currentUser = updatedUser,
                users = updatedUsers,
                orders = listOf(order) + s.orders,
                chats = nextChats,
                activeThreadKey = tk,
                tab = "orders",
                toastMessage = if (status == "accepted") "⚡ تم تأكيد الطلب $newId فوراً"
                else "📨 أُرسل الطلب $newId بانتظار موافقة الحرفي"
            )
        }
        persist()

        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig ?: return@launch
            supabase.insertOrder(cfg, order)
            supabase.insertMessage(
                cfg = cfg,
                threadId = tk,
                orderId = order.id,
                sender = "customer",
                senderName = user.name,
                text = firstMsg.text,
                image = "",
                timeLabel = firstMsg.time
            )
        }
        return true
    }

    fun cancelOrder(orderId: String) {
        val ord = _uiState.value.orders.firstOrNull { it.id == orderId } ?: return
        if (ord.status != "pending") return
        _uiState.update { s ->
            s.copy(
                orders = s.orders.map { if (it.id == orderId) it.copy(status = "cancelled") else it },
                toastMessage = "تم إلغاء الطلب $orderId"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchOrder(cfg, orderId, mapOf("status" to "cancelled"))
            }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        val state = _uiState.value
        val ord = state.orders.firstOrNull { it.id == orderId } ?: return
        val hm = state.handymen.firstOrNull { it.id == ord.handymanId }
        if (newStatus == "accepted" && FixihaConstants.isLocked(hm)) {
            showToast("🔒 محفظتك بلغت 2,000 دج — سدّد العمولة أولاً لقبول طلبات جديدة")
            return
        }

        _uiState.update { s ->
            val updatedOrders = s.orders.map {
                if (it.id == orderId) it.copy(status = newStatus) else it
            }
            val updatedHandymen = if (newStatus == "completed") {
                s.handymen.map { h ->
                    if (h.id == ord.handymanId) {
                        val commission = Math.round(ord.finalPrice * (h.commissionRate / 100.0)).toInt()
                        h.copy(
                            completedJobs = h.completedJobs + 1,
                            earnings = h.earnings + ord.finalPrice,
                            walletBalance = h.walletBalance + commission
                        )
                    } else h
                }
            } else s.handymen

            s.copy(
                orders = updatedOrders,
                handymen = updatedHandymen,
                toastMessage = "تم تحديث الحالة: ${FixihaConstants.statusLabel(newStatus)}"
            )
        }
        persist()

        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig ?: return@launch
            supabase.patchOrder(cfg, orderId, mapOf("status" to newStatus))
            if (newStatus == "completed") {
                val updatedHm = _uiState.value.handymen.firstOrNull { it.id == ord.handymanId }
                if (updatedHm != null) {
                    supabase.patchHandyman(
                        cfg,
                        updatedHm.id,
                        mapOf(
                            "completed_jobs" to updatedHm.completedJobs,
                            "earnings" to updatedHm.earnings,
                            "wallet_balance" to updatedHm.walletBalance
                        )
                    )
                }
            }
        }
    }

    fun submitReview(orderId: String, stars: Int, comment: String) {
        val user = _uiState.value.currentUser ?: return
        _uiState.update { s ->
            val ord = s.orders.firstOrNull { it.id == orderId }
            val updatedHandymen = if (ord != null) {
                s.handymen.map { h ->
                    if (h.id == ord.handymanId) {
                        val newCount = h.reviewsCount + 1
                        val newRating = ((h.rating * h.reviewsCount) + stars) / newCount
                        h.copy(
                            rating = Math.round(newRating * 10.0) / 10.0,
                            reviewsCount = newCount
                        )
                    } else h
                }
            } else s.handymen

            val updatedUser = user.copy(points = user.points + 50)
            s.copy(
                orders = s.orders.map { if (it.id == orderId) it.copy(reviewed = true) else it },
                handymen = updatedHandymen,
                currentUser = updatedUser,
                users = s.users.map { if (it.phone == updatedUser.phone) updatedUser else it },
                toastMessage = "شكراً لتقييمك! +50 نقطة ⭐"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchOrder(cfg, orderId, mapOf("reviewed" to true))
            }
        }
    }

    fun submitWarranty(orderId: String, issueRaw: String) {
        val state = _uiState.value
        val ord = state.orders.firstOrNull { it.id == orderId } ?: return
        val claim = WarrantyClaim(
            id = "W-${202 + state.warrantyClaims.size}",
            orderId = ord.id,
            customer = ord.customerName,
            handyman = ord.handymanName,
            issue = issueRaw.trim().ifBlank { "عودة العطل خلال الضمان." },
            status = "قيد المتابعة"
        )
        _uiState.update { s ->
            s.copy(
                orders = s.orders.map { if (it.id == orderId) it.copy(warrantyClaimed = true) else it },
                warrantyClaims = listOf(claim) + s.warrantyClaims,
                toastMessage = "🛡️ تم تسجيل طلب الضمان!"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchOrder(cfg, orderId, mapOf("warranty_claimed" to true))
                supabase.insertWarranty(cfg, claim)
            }
        }
    }

    fun openOrderChat(order: Order) {
        val tk = FixihaConstants.threadKey(order.customerPhone, order.handymanId)
        _uiState.update { s ->
            val nextChats = s.chats.toMutableMap()
            if (!nextChats.containsKey(tk)) nextChats[tk] = emptyList()
            s.copy(activeThreadKey = tk, chats = nextChats, tab = "messages")
        }
    }

    fun sendChatMessage(threadKey: String, text: String = "", imageDataUrl: String = "") {
        val state = _uiState.value
        val threads = state.myThreads()
        val th = threads.firstOrNull { it.key == threadKey }
        if (th == null) {
            showToast("⛔ لا تملك صلاحية هذه المحادثة")
            return
        }
        if (text.isBlank() && imageDataUrl.isBlank()) return

        val sender = if (state.activeRole == "handyman") "handyman" else "customer"
        val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val msg = ChatMessage(sender = sender, text = text, img = imageDataUrl, time = timeStr)

        _uiState.update { s ->
            val nextChats = s.chats.toMutableMap()
            nextChats[threadKey] = nextChats[threadKey].orEmpty() + msg
            s.copy(chats = nextChats)
        }
        persist()

        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig ?: return@launch
            supabase.insertMessage(
                cfg = cfg,
                threadId = threadKey,
                orderId = th.orders.firstOrNull()?.id ?: "",
                sender = sender,
                senderName = state.currentUser?.name ?: "",
                text = text,
                image = imageDataUrl,
                timeLabel = timeStr
            )
        }
    }

    fun sendChatPhoto(threadKey: String, uri: Uri) {
        viewModelScope.launch {
            val img = store.compressUriToDataUrl(uri, maxDim = 640, quality = 70)
            if (img == null) {
                showToast("تعذّر قراءة الصورة")
                return@launch
            }
            sendChatMessage(threadKey = threadKey, imageDataUrl = img)
        }
    }

    fun sendOffer(orderId: String, amount: Int) {
        if (amount < 500 || amount > 100_000) {
            showToast("أدخل سعراً بين 500 و100,000 دج")
            return
        }
        val state = _uiState.value
        val ord = state.orders.firstOrNull { it.id == orderId } ?: return
        val tk = FixihaConstants.threadKey(ord.customerPhone, ord.handymanId)
        val me = if (state.activeRole == "handyman") "handyman" else "customer"

        _uiState.update { s ->
            s.copy(
                orders = s.orders.map {
                    if (it.id == orderId) it.copy(
                        offerAmount = amount,
                        offerBy = me,
                        offerStatus = "pending"
                    ) else it
                }
            )
        }
        persist()
        sendChatMessage(tk, text = "💰 عرض سعر للطلب ${ord.id}: ${FixihaConstants.formatDzd(amount)} دج")
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchOrder(
                    cfg,
                    orderId,
                    mapOf(
                        "final_price" to ord.finalPrice,
                        "offer_amount" to amount,
                        "offer_by" to me,
                        "offer_status" to "pending"
                    )
                )
            }
        }
    }

    fun respondOffer(orderId: String, accept: Boolean) {
        val state = _uiState.value
        val ord = state.orders.firstOrNull { it.id == orderId } ?: return
        if (ord.offerStatus != "pending") return
        val me = if (state.activeRole == "handyman") "handyman" else "customer"
        if (ord.offerBy == me) return

        val newFinal = if (accept) ord.offerAmount else ord.finalPrice
        val newOfferStatus = if (accept) "accepted" else "rejected"
        val tk = FixihaConstants.threadKey(ord.customerPhone, ord.handymanId)

        _uiState.update { s ->
            s.copy(
                orders = s.orders.map {
                    if (it.id == orderId) it.copy(
                        offerStatus = newOfferStatus,
                        finalPrice = newFinal
                    ) else it
                }
            )
        }
        persist()
        val msg = if (accept) {
            "✅ تم قبول السعر ${FixihaConstants.formatDzd(ord.offerAmount)} دج للطلب ${ord.id}"
        } else {
            "✕ تم رفض عرض السعر للطلب ${ord.id}"
        }
        sendChatMessage(tk, text = msg)
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchOrder(
                    cfg,
                    orderId,
                    mapOf(
                        "final_price" to newFinal,
                        "offer_amount" to ord.offerAmount,
                        "offer_by" to ord.offerBy,
                        "offer_status" to newOfferStatus
                    )
                )
            }
        }
    }

    // Handyman Actions
    fun toggleHandymanAvailability(id: String) {
        val hm = _uiState.value.handymen.firstOrNull { it.id == id } ?: return
        val nextAvail = !hm.available
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map { if (it.id == id) it.copy(available = nextAvail) else it }
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchHandyman(cfg, id, mapOf("available" to nextAvail))
            }
        }
    }

    fun saveHandymanProfile(id: String, bio: String, priceStr: String, baladiya: String) {
        val hm = _uiState.value.handymen.firstOrNull { it.id == id } ?: return
        val newPrice = priceStr.trim().toIntOrNull()?.coerceAtLeast(300) ?: hm.price
        val newBio = bio.trim()
        val newBaladiya = baladiya.trim().ifBlank { hm.baladiya }
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map {
                    if (it.id == id) it.copy(bio = newBio, price = newPrice, baladiya = newBaladiya) else it
                },
                toastMessage = "تم حفظ التعديلات ✓"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchHandyman(
                    cfg,
                    id,
                    mapOf("bio" to newBio, "price" to newPrice, "baladiya" to newBaladiya)
                )
            }
        }
    }

    fun addPortfolioPhoto(handymanId: String, uri: Uri) {
        viewModelScope.launch {
            val img = store.compressUriToDataUrl(uri, maxDim = 480, quality = 70) ?: return@launch
            _uiState.update { s ->
                s.copy(
                    handymen = s.handymen.map { h ->
                        if (h.id == handymanId) {
                            h.copy(portfolio = listOf(PortfolioItem(title = "عمل جديد", img = img)) + h.portfolio)
                        } else h
                    },
                    toastMessage = "تمت إضافة الصورة إلى معرض الأعمال ✓"
                )
            }
            persist()
        }
    }

    fun submitSettlement(handymanId: String, refRaw: String): Boolean {
        val state = _uiState.value
        val hm = state.handymen.firstOrNull { it.id == handymanId } ?: return false
        val ref = refRaw.trim()
        if (ref.length < 4) {
            showToast("أدخل رقم عملية التحويل")
            return false
        }
        if (state.settlements.any { it.handymanId == handymanId && it.status == "pending" }) {
            showToast("لديك طلب تسوية معلّق بالفعل")
            return false
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val st = Settlement(
            id = "ST-${1001 + state.settlements.size}",
            handymanId = hm.id,
            handymanName = hm.name,
            amount = hm.walletBalance,
            ref = ref,
            status = "pending",
            date = today
        )
        _uiState.update { s ->
            s.copy(
                settlements = listOf(st) + s.settlements,
                toastMessage = "📨 أُرسل طلب التسوية للإدارة"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.insertSettlement(cfg, st)
            }
        }
        return true
    }

    // Admin & Developer Actions
    fun approveHandyman(id: String) {
        val hm = _uiState.value.handymen.firstOrNull { it.id == id } ?: return
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map {
                    if (it.id == id) it.copy(
                        approved = true,
                        verified = true,
                        guarantee = true,
                        plan = "عمولة لكل طلب (10%)"
                    ) else it
                },
                toastMessage = "تم توثيق الحرفي ${hm.name} ✓"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchHandyman(
                    cfg,
                    id,
                    mapOf("approved" to true, "verified" to true, "guarantee" to true, "plan" to "عمولة لكل طلب (10%)")
                )
            }
        }
    }

    fun revokeHandyman(id: String) {
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map { if (it.id == id) it.copy(verified = false) else it },
                toastMessage = "تم تعليق توثيق الحرفي"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchHandyman(cfg, id, mapOf("verified" to false))
            }
        }
    }

    fun toggleHandymanPlan(id: String) {
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map { h ->
                    if (h.id == id) {
                        if (h.commissionRate == 10) h.copy(commissionRate = 8, plan = "باقة المحترف (شهري)")
                        else h.copy(commissionRate = 10, plan = "عمولة لكل طلب (10%)")
                    } else h
                }
            )
        }
        persist()
    }

    fun reviewSettlement(id: String, confirm: Boolean) {
        if (!_uiState.value.canManagePayments) {
            showToast("⛔ للإدارة فقط")
            return
        }
        val st = _uiState.value.settlements.firstOrNull { it.id == id } ?: return
        if (st.status != "pending") return
        val nextStatus = if (confirm) "confirmed" else "rejected"
        _uiState.update { s ->
            val updatedHandymen = if (confirm) {
                s.handymen.map { h ->
                    if (h.id == st.handymanId) h.copy(walletBalance = (h.walletBalance - st.amount).coerceAtLeast(0))
                    else h
                }
            } else s.handymen

            val logMsg = (if (confirm) "تأكيد تسوية " else "رفض تسوية ") + "${st.id} • ${st.handymanName}"
            s.copy(
                settlements = s.settlements.map { if (it.id == id) it.copy(status = nextStatus) else it },
                handymen = updatedHandymen,
                devLog = appendLog(s.devLog, logMsg),
                toastMessage = if (confirm) "✅ تم تأكيد التحويل وتصفير المستحقات" else "تم رفض الطلب"
            )
        }
        persist()
        viewModelScope.launch {
            val cfg = _uiState.value.cloudConfig ?: return@launch
            supabase.patchSettlement(cfg, id, nextStatus)
            if (confirm) {
                val updatedHm = _uiState.value.handymen.firstOrNull { it.id == st.handymanId }
                if (updatedHm != null) {
                    supabase.patchHandyman(cfg, updatedHm.id, mapOf("wallet_balance" to updatedHm.walletBalance))
                }
            }
        }
    }

    fun resetWallet(handymanId: String) {
        val hm = _uiState.value.handymen.firstOrNull { it.id == handymanId } ?: return
        _uiState.update { s ->
            s.copy(
                handymen = s.handymen.map { if (it.id == handymanId) it.copy(walletBalance = 0) else it },
                devLog = appendLog(s.devLog, "تصفير محفظة ${hm.name}"),
                toastMessage = "✅ تم تصفير المستحقات"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchHandyman(cfg, handymanId, mapOf("wallet_balance" to 0))
            }
        }
    }

    fun createPromoCode(codeRaw: String, pctRaw: String, descRaw: String) {
        val code = codeRaw.trim().uppercase()
        if (code.isBlank()) {
            showToast("أدخل الكود أولاً")
            return
        }
        val pct = pctRaw.trim().toIntOrNull()?.coerceIn(1, 90) ?: 15
        val desc = descRaw.trim().ifBlank { "خصم $pct%" }
        _uiState.update { s ->
            s.copy(
                promoCodes = listOf(PromoCode(code, pct, true, desc)) + s.promoCodes,
                toastMessage = "تمت إضافة الكود $code"
            )
        }
        persist()
    }

    fun deletePromoCode(index: Int) {
        _uiState.update { s ->
            val next = s.promoCodes.toMutableList()
            if (index in next.indices) next.removeAt(index)
            s.copy(promoCodes = next)
        }
        persist()
    }

    fun togglePromoActive(index: Int) {
        _uiState.update { s ->
            val next = s.promoCodes.mapIndexed { i, p ->
                if (i == index) p.copy(active = !p.active) else p
            }
            val codeName = s.promoCodes.getOrNull(index)?.code.orEmpty()
            s.copy(
                promoCodes = next,
                devLog = appendLog(s.devLog, "تبديل الكوبون $codeName")
            )
        }
        persist()
    }

    fun resolveWarranty(index: Int) {
        val claim = _uiState.value.warrantyClaims.getOrNull(index) ?: return
        _uiState.update { s ->
            s.copy(
                warrantyClaims = s.warrantyClaims.mapIndexed { i, w ->
                    if (i == index) w.copy(status = "تم الحل") else w
                },
                toastMessage = "✓ تم اعتماد التدخل وإغلاق الشكوى"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchWarranty(cfg, claim.id, "تم الحل")
            }
        }
    }

    fun setUserRole(phone: String, role: String) {
        if (!_uiState.value.isDev) {
            showToast("⛔ للمطور فقط")
            return
        }
        if (phone == FixihaConstants.DEV_USER.phone) return
        val user = _uiState.value.users.firstOrNull { it.phone == phone } ?: return
        _uiState.update { s ->
            s.copy(
                users = s.users.map { if (it.phone == phone) it.copy(role = role) else it },
                devLog = appendLog(s.devLog, "تغيير صلاحية ${user.name} إلى $role"),
                toastMessage = "✅ تم تحديث الصلاحية"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.patchUserRole(cfg, phone, role)
            }
        }
    }

    fun savePaymentSettings(ccp: String, rip: String, holder: String) {
        if (!_uiState.value.isDev) {
            showToast("⛔ للمطور فقط")
            return
        }
        val next = PaymentSettings(ccp.trim(), rip.trim(), holder.trim())
        _uiState.update { s ->
            s.copy(
                settings = next,
                devLog = appendLog(s.devLog, "تعديل بيانات الدفع"),
                toastMessage = "✅ حُفظت بيانات الدفع"
            )
        }
        persist()
        viewModelScope.launch {
            _uiState.value.cloudConfig?.let { cfg ->
                supabase.upsertPaymentSettings(cfg, next)
            }
        }
    }

    fun exportBackupJson(): String {
        _uiState.update { s ->
            s.copy(devLog = appendLog(s.devLog, "تصدير نسخة احتياطية"))
        }
        persist()
        return store.buildBackupJson(toPersistedSnapshot(_uiState.value))
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            store.clearLocalCache()
            _uiState.update { s ->
                s.copy(
                    orders = emptyList(),
                    handymen = emptyList(),
                    chats = emptyMap(),
                    warrantyClaims = emptyList(),
                    settlements = emptyList(),
                    favorites = emptyList(),
                    devLog = emptyList(),
                    toastMessage = "🧹 تم مسح الذاكرة المحلية"
                )
            }
            if (_uiState.value.cloudConfig != null) {
                syncFromCloud(manual = true)
            }
        }
    }

    private fun scrubChats(s: FixihaUiState): FixihaUiState {
        if (s.currentUser == null) return s
        val allowed = s.myThreads().map { it.key }.toSet()
        val kept = s.chats.filterKeys { it in allowed }
        return s.copy(chats = kept)
    }

    private fun appendLog(current: List<DevLogEntry>, msg: String): List<DevLogEntry> {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        return (listOf(DevLogEntry(now, msg)) + current).take(30)
    }

    private fun toPersistedSnapshot(s: FixihaUiState): PersistedSnapshot = PersistedSnapshot(
        isAuthenticated = s.isAuthenticated,
        currentUser = s.currentUser,
        selectedWilaya = s.selectedWilaya,
        favorites = s.favorites,
        users = s.users,
        handymen = s.handymen,
        orders = s.orders,
        chats = s.chats,
        promoCodes = s.promoCodes,
        warrantyClaims = s.warrantyClaims,
        settlements = s.settlements,
        settings = s.settings,
        devLog = s.devLog,
        userGps = s.userGps
    )

    private fun persist() {
        val snapshot = toPersistedSnapshot(_uiState.value)
        viewModelScope.launch {
            store.saveState(snapshot)
        }
    }
}
