package com.example.data

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class FixihaUser(
    val phone: String,
    val name: String,
    val password: String,
    val role: String = "customer",
    val wilaya: String = "قسنطينة",
    val baladiya: String = "علي منجلي",
    val points: Int = 250,
    val handymanId: String = ""
)

data class PortfolioItem(
    val title: String,
    val colorHex: String = "#0D47A1",
    val icon: String = "🔧",
    val img: String = ""
)

data class Handyman(
    val id: String,
    val name: String,
    val phone: String,
    val specialty: String,
    val specialtyName: String,
    val wilaya: String,
    val baladiya: String,
    val exp: Int = 3,
    val price: Int = 1500,
    val rating: Double = 5.0,
    val reviewsCount: Int = 0,
    val verified: Boolean = false,
    val guarantee: Boolean = true,
    val available: Boolean = true,
    val approved: Boolean = true,
    val bio: String = "",
    val plan: String = "عمولة لكل طلب (10%)",
    val commissionRate: Int = 10,
    val walletBalance: Int = 0,
    val earnings: Int = 0,
    val completedJobs: Int = 0,
    val mapX: Int = 50,
    val mapY: Int = 50,
    val lat: Double? = null,
    val lng: Double? = null,
    val portfolio: List<PortfolioItem> = emptyList()
)

data class Order(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val handymanId: String,
    val handymanName: String,
    val category: String,
    val problemTitle: String,
    val description: String = "",
    val urgency: String = "عاجل / طارئ",
    val date: String = "",
    val time: String = "14:30",
    val address: String = "",
    val gps: String = "36.2451, 6.5712",
    val price: Int = 0,
    val discount: Int = 0,
    val finalPrice: Int = 0,
    val promoUsed: String = "",
    val offerAmount: Int = 0,
    val offerBy: String = "",
    val offerStatus: String = "",
    val status: String = "pending",
    val photos: List<String> = emptyList(),
    val reviewed: Boolean = false,
    val warrantyClaimed: Boolean = false,
    val createdAt: String = "الآن"
)

data class ChatMessage(
    val sender: String,
    val text: String = "",
    val img: String = "",
    val time: String = ""
)

data class ChatThread(
    val key: String,
    val customerPhone: String,
    val customerName: String,
    val handymanId: String,
    val handymanName: String,
    val orders: List<Order>
)

data class WarrantyClaim(
    val id: String,
    val orderId: String,
    val customer: String,
    val handyman: String,
    val issue: String,
    val status: String = "قيد المتابعة"
)

data class Settlement(
    val id: String,
    val handymanId: String,
    val handymanName: String,
    val amount: Int,
    val ref: String,
    val status: String = "pending",
    val date: String = ""
)

data class PromoCode(
    val code: String,
    val discountPercent: Int,
    val active: Boolean = true,
    val desc: String = ""
)

data class PaymentSettings(
    val ccp: String = "0000000000 clé 00",
    val rip: String = "00799999 0000000000 00",
    val holder: String = "Fixiha"
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val unread: Boolean = true
)

data class DevLogEntry(
    val time: String,
    val message: String
)

data class CloudConfig(
    val url: String,
    val key: String
)

enum class CloudConnectionStatus {
    CONNECTING,
    CONNECTED,
    ERROR,
    DISCONNECTED
}

data class FixihaCategory(
    val id: String,
    val name: String,
    val icon: String
)

data class ProblemExample(
    val id: String,
    val cat: String,
    val title: String,
    val price: String,
    val est: Int,
    val desc: String,
    val startColorHex: Long,
    val endColorHex: Long,
    val emoji: String
)

object FixihaConstants {
    const val WALLET_CAP = 2000
    const val DEFAULT_SB_URL = "https://ppzurzgbcvasvowyklpz.supabase.co"
    const val DEFAULT_SB_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InBwenVyemdiY3Zhc3Zvd3lrbHB6Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY0NjY2ODQsImV4cCI6MjExMjA0MjY4NH0.CFLCCKDbvrgn-A_EgwZsjTe9Ir82Kw5nRG4W53pfOgE"

    val ADMIN_USER = FixihaUser(
        phone = "0550000000",
        name = "إدارة Fixiha",
        password = "admin",
        role = "admin",
        wilaya = "قسنطينة",
        baladiya = "قسنطينة وسط",
        points = 0,
        handymanId = ""
    )

    val DEV_USER = FixihaUser(
        phone = "0660000000",
        name = "المطور",
        password = "dev@2026",
        role = "developer",
        wilaya = "قسنطينة",
        baladiya = "قسنطينة وسط",
        points = 0,
        handymanId = ""
    )

    val WILAYAS: LinkedHashMap<String, List<String>> = linkedMapOf(
        "قسنطينة" to listOf("قسنطينة وسط", "الخروب", "علي منجلي", "عين سمارة", "ديدوش مراد", "حامة بوزيان"),
        "أم البواقي" to listOf("أم البواقي", "عين البيضاء", "عين مليلة", "الضلعة", "مسكيانة"),
        "الجزائر العاصمة" to listOf("الجزائر الوسطى", "باب الزوار", "حيدرة", "الشراقة", "بئر مراد رايس", "القبة"),
        "وهران" to listOf("وهران وسط", "بئر الجير", "السانيا", "عين الترك"),
        "سطيف" to listOf("سطيف وسط", "العلمة", "عين أرنات"),
        "عنابة" to listOf("عنابة وسط", "البوني", "سيدي عمار"),
        "باتنة" to listOf("باتنة وسط", "بريكة", "عين التوتة")
    )

    val CATEGORIES = listOf(
        FixihaCategory("all", "الكل", "✨"),
        FixihaCategory("plumbing", "سباكة", "🚰"),
        FixihaCategory("electricity", "كهرباء", "⚡"),
        FixihaCategory("ac", "تكييف", "❄️"),
        FixihaCategory("painting", "دهان", "🎨"),
        FixihaCategory("carpentry", "نجارة", "🪚"),
        FixihaCategory("appliances", "كهرومنزلية", "🧺")
    )

    val PROBLEM_EXAMPLES = listOf(
        ProblemExample(
            id = "p1",
            cat = "plumbing",
            title = "تسرب أنبوب تحت الحوض",
            price = "1,500 - 3,000 دج",
            est = 2000,
            desc = "تسرب مياه من أنبوب الصرف أو خلاط المطبخ/الحمام مع تغيير الجوان.",
            startColorHex = 0xFF0284C7,
            endColorHex = 0xFF0369A1,
            emoji = "🚰💧"
        ),
        ProblemExample(
            id = "p2",
            cat = "plumbing",
            title = "تركيب أو إصلاح سخان ماء",
            price = "2,500 - 4,500 دج",
            est = 3000,
            desc = "صيانة سخان الماء الغازي (Chauffe-bain) وتنظيف الشمعات.",
            startColorHex = 0xFF0369A1,
            endColorHex = 0xFF0D47A1,
            emoji = "🔥🚿"
        ),
        ProblemExample(
            id = "p3",
            cat = "electricity",
            title = "تماس كهربائي وقاطع (Disjoncteur)",
            price = "1,500 - 3,500 دج",
            est = 2500,
            desc = "فحص اللوحة الكهربائية وإصلاح القاطع أو المآخذ المعطلة بأمان.",
            startColorHex = 0xFFD97706,
            endColorHex = 0xFFF59E0B,
            emoji = "⚡🔌"
        ),
        ProblemExample(
            id = "p4",
            cat = "ac",
            title = "تنظيف وشحن غاز المكيف",
            price = "3,000 - 5,500 دج",
            est = 4000,
            desc = "غسل الفلاتر والوحدة الخارجية وشحن غاز التبريد R410/R32.",
            startColorHex = 0xFF0891B2,
            endColorHex = 0xFF06B6D4,
            emoji = "❄️🌬️"
        ),
        ProblemExample(
            id = "p5",
            cat = "painting",
            title = "دهان غرفة أو تصليح الرطوبة",
            price = "8,000 - 15,000 دج",
            est = 10000,
            desc = "معالجة الجدران بالمعجون (Enduit) وطلاء طبقتين بدهان ساتيني.",
            startColorHex = 0xFFEA580C,
            endColorHex = 0xFFFB923C,
            emoji = "🎨🖌️"
        ),
        ProblemExample(
            id = "p6",
            cat = "carpentry",
            title = "تصليح قفل أو مفصلات باب",
            price = "1,500 - 3,000 دج",
            est = 2000,
            desc = "تغيير قفل باب خشبي أو تعديل باب خزانة لا يغلق بإحكام.",
            startColorHex = 0xFF92400E,
            endColorHex = 0xFFB45309,
            emoji = "🚪🔐"
        ),
        ProblemExample(
            id = "p7",
            cat = "appliances",
            title = "تصليح غسالة ملابس أو ثلاجة",
            price = "2,500 - 6,000 دج",
            est = 3500,
            desc = "تشخيص عطل تصريف المياه أو التبريد وتبديل القطعة التالفة.",
            startColorHex = 0xFF4F46E5,
            endColorHex = 0xFF6366F1,
            emoji = "🧺❄️"
        ),
        ProblemExample(
            id = "p8",
            cat = "electricity",
            title = "تركيب ثريات وإنارة LED",
            price = "1,200 - 2,500 دج",
            est = 1800,
            desc = "تركيب سبوتات LED أو ثريا سقفية مع توصيل القاطعة.",
            startColorHex = 0xFFB45309,
            endColorHex = 0xFFFF8F00,
            emoji = "💡✨"
        )
    )

    val DEFAULT_PROMOS = listOf(
        PromoCode("FIX20", 20, true, "خصم 20% لأول طلب صيانة"),
        PromoCode("CONST25", 25, true, "عرض خاص بولاية قسنطينة")
    )

    val SQL_SCRIPT = """
create table if not exists fixiha_users (
  phone text primary key,
  name text,
  password text,
  role text default 'customer',
  wilaya text,
  baladiya text,
  points int default 250,
  handyman_id text default '',
  created_at timestamptz default now()
);

create table if not exists fixiha_handymen (
  id text primary key,
  name text,
  phone text,
  specialty text,
  specialty_name text,
  wilaya text,
  baladiya text,
  exp int default 3,
  price int default 1500,
  rating numeric default 5.0,
  reviews_count int default 0,
  verified boolean default false,
  guarantee boolean default false,
  available boolean default true,
  approved boolean default false,
  bio text default '',
  plan text default '10%',
  commission_rate int default 10,
  wallet_balance int default 0,
  earnings int default 0,
  completed_jobs int default 0,
  map_x int default 50,
  map_y int default 50,
  created_at timestamptz default now()
);

create table if not exists fixiha_orders (
  id text primary key,
  customer_name text,
  customer_phone text,
  handyman_id text,
  handyman_name text,
  category text,
  problem_title text,
  description text default '',
  urgency text default 'urgent',
  order_date text,
  order_time text default '14:30',
  address text,
  gps text default '36.2451, 6.5712',
  price int,
  discount int default 0,
  final_price int,
  promo_used text default '',
  status text default 'pending',
  reviewed boolean default false,
  warranty_claimed boolean default false,
  created_at timestamptz default now()
);

create table if not exists fixiha_messages (
  id bigint generated always as identity primary key,
  thread_id text default '',
  order_id text,
  sender text,
  sender_name text default '',
  text text,
  time_label text,
  created_at timestamptz default now()
);

create table if not exists fixiha_warranty (
  id text primary key,
  order_id text,
  customer text,
  handyman text,
  issue text,
  status text default 'pending',
  created_at timestamptz default now()
);

alter table fixiha_users disable row level security;
alter table fixiha_handymen disable row level security;
alter table fixiha_orders disable row level security;
alter table fixiha_messages disable row level security;
alter table fixiha_warranty disable row level security;

alter table fixiha_messages add column if not exists thread_id text default '';
create index if not exists fixiha_messages_thread_idx on fixiha_messages (thread_id);

alter table fixiha_messages add column if not exists image text default '';
alter table fixiha_orders add column if not exists offer_amount int default 0;
alter table fixiha_orders add column if not exists offer_by text default '';
alter table fixiha_orders add column if not exists offer_status text default '';

create table if not exists fixiha_settlements (
  id text primary key,
  handyman_id text,
  handyman_name text,
  amount int,
  ref text,
  status text default 'pending',
  created_at timestamptz default now()
);

create table if not exists fixiha_settings (
  key text primary key,
  value text
);

alter table fixiha_settlements disable row level security;
alter table fixiha_settings disable row level security;
""".trimIndent()

    fun isLocked(handyman: Handyman?): Boolean =
        handyman != null && handyman.walletBalance >= WALLET_CAP

    fun statusLabel(status: String): String = when (status) {
        "pending" -> "قيد الانتظار"
        "accepted" -> "تم القبول"
        "on_the_way" -> "في الطريق"
        "in_progress" -> "جاري العمل"
        "completed" -> "مكتمل"
        "cancelled" -> "ملغى"
        else -> status
    }

    fun threadKey(customerPhone: String, handymanId: String): String =
        "$customerPhone|$handymanId"

    fun categoryName(catId: String): String =
        CATEGORIES.firstOrNull { it.id == catId }?.name ?: "صيانة"

    fun categoryIcon(catId: String): String =
        CATEGORIES.firstOrNull { it.id == catId }?.icon ?: "🔧"

    fun hmLatLng(h: Handyman): Pair<Double, Double> {
        if (h.lat != null && h.lng != null) return h.lat to h.lng
        val lat = 36.31 + (100 - h.mapY) / 100.0 * 0.10
        val lng = 6.52 + h.mapX / 100.0 * 0.16
        return lat to lng
    }

    fun distKm(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val r = 6371.0
        val dLa = Math.toRadians(b.first - a.first)
        val dLo = Math.toRadians(b.second - a.second)
        val q = sin(dLa / 2).pow(2) +
            cos(Math.toRadians(a.first)) * cos(Math.toRadians(b.first)) * sin(dLo / 2).pow(2)
        return 2 * r * asin(sqrt(q))
    }

    fun formatDzd(amount: Int): String = "%,d".format(java.util.Locale.US, amount)
}
