package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.*
import com.example.ui.components.Base64ImageView
import com.example.ui.components.FixihaBadge
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.*

@Composable
fun HandymanHomeScreen(
    uiState: FixihaUiState,
    onToggleAvailability: (String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String) -> Unit,
    onOpenChat: (Order) -> Unit,
    onSubmitSettlement: (handymanId: String, ref: String) -> Boolean,
    onShowToast: (String) -> Unit
) {
    val hm = remember(uiState) { uiState.myHandymanRecord() }
    val myOrders = remember(uiState.orders, hm) {
        uiState.orders.filter { it.handymanId == hm.id || it.handymanName == hm.name }
    }
    val previewOrders = remember(myOrders) {
        myOrders.filter { it.status != "completed" && it.status != "cancelled" }.take(3)
    }
    val pendingCount = remember(myOrders) { myOrders.count { it.status == "pending" } }
    val bal = hm.walletBalance
    val pct = minOf(1f, bal.toFloat() / FixihaConstants.WALLET_CAP.toFloat())
    val full = FixihaConstants.isLocked(hm)
    val pendSettlement = remember(uiState.settlements, hm.id) {
        uiState.settlements.firstOrNull { it.handymanId == hm.id && it.status == "pending" }
    }

    var showSettlementDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Availability Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(FixihaPrimary, FixihaPrimaryLight)))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "بوابة الحرفي المعتمد",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp
                            )
                            Text(
                                hm.name,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                            Text(
                                "🔧 ${hm.specialtyName} • 📍 ${hm.baladiya}، ${hm.wilaya}",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = hm.available,
                            onCheckedChange = { onToggleAvailability(hm.id) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = FixihaSuccess
                            ),
                            modifier = Modifier.testTag("hm_availability_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (hm.available) "🟢 متاح لاستقبال الطلبات" else "⚪ غير متاح (مغلق مؤقتاً)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // KPI 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTileCard("💰 إجمالي الأرباح", "${FixihaConstants.formatDzd(hm.earnings)} دج", true, Modifier.weight(1f))
                    StatTileCard("✅ الأعمال المكتملة", "${hm.completedJobs} عمل", false, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTileCard("⭐ التقييم", "${hm.rating} / 5", false, Modifier.weight(1f))
                    StatTileCard("📥 طلبات جديدة", "$pendingCount", false, Modifier.weight(1f))
                }
            }
        }

        // Commission Wallet Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FixihaAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "💳 محفظة العمولات والاشتراك",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            color = FixihaPrimary
                        )
                        FixihaBadge(hm.plan, FixihaAccentSoft, FixihaAccentDark)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "نسبة العمولة: ${hm.commissionRate}% • الرصيد المستحق: ${FixihaConstants.formatDzd(bal)} / ${FixihaConstants.formatDzd(FixihaConstants.WALLET_CAP)} دج",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (full) FixihaDanger else FixihaMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (full) FixihaDanger else FixihaAccent,
                        trackColor = Color(0xFFE5E7EB),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(Modifier.height(10.dp))

                    if (full) {
                        Surface(
                            color = FixihaDangerSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🔒 بلغت محفظتك السقف (2,000 دج). أُوقف استقبال الطلبات الجديدة إلى أن تسدّد عبر BaridiMob ويؤكد المدير التحويل.",
                                color = FixihaDanger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    } else if (pct >= 0.75f) {
                        Surface(
                            color = FixihaWarningSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ اقتربت من السقف، سدّد قريباً لتفادي القفل.",
                                color = FixihaAccentDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    when {
                        pendSettlement != null -> {
                            FixihaBadge(
                                text = "⏳ طلب تسوية ${pendSettlement.id} (${FixihaConstants.formatDzd(pendSettlement.amount)} دج) بانتظار تأكيد الإدارة",
                                containerColor = FixihaAccentSoft,
                                contentColor = FixihaAccentDark
                            )
                        }
                        bal > 0 -> {
                            Button(
                                onClick = { showSettlementDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (full) FixihaAccent else FixihaPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("hm_open_settlement_button")
                            ) {
                                Text("💳 تسوية الرصيد عبر BaridiMob", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                        else -> {
                            Text("لا مستحقات حالياً ✓", fontSize = 12.sp, color = FixihaSuccess, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "⚡ أحدث الطلبات الواردة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        }

        if (previewOrders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد طلبات واردة في هذا القسم حالياً.",
                        color = FixihaMuted,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            items(previewOrders, key = { it.id }) { o ->
                HandymanOrderCard(
                    order = o,
                    onUpdateStatus = onUpdateOrderStatus,
                    onOpenChat = onOpenChat
                )
            }
        }
    }

    if (showSettlementDialog) {
        SettlementDialog(
            handyman = hm,
            settings = uiState.settings,
            onDismiss = { showSettlementDialog = false },
            onSubmit = { ref ->
                if (onSubmitSettlement(hm.id, ref)) {
                    showSettlementDialog = false
                }
            },
            onShowToast = onShowToast
        )
    }
}

@Composable
fun HandymanOrdersScreen(
    uiState: FixihaUiState,
    onSelectSubTab: (String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String) -> Unit,
    onOpenChat: (Order) -> Unit
) {
    val hm = remember(uiState) { uiState.myHandymanRecord() }
    val filtered = remember(uiState.orders, uiState.handymanTab, hm) {
        val mine = uiState.orders.filter { it.handymanId == hm.id || it.handymanName == hm.name }
        when (uiState.handymanTab) {
            "new" -> mine.filter { it.status == "pending" }
            "active" -> mine.filter { it.status in listOf("accepted", "on_the_way", "in_progress") }
            else -> mine.filter { it.status == "completed" }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "🛠️ إدارة طلبات الزبائن",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = Color(0xFFE2E8F0),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("new" to "الجديدة", "active" to "الجارية", "completed" to "المكتملة").forEach { (id, label) ->
                        val active = uiState.handymanTab == id
                        Surface(
                            onClick = { onSelectSubTab(id) },
                            color = if (active) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hm_orders_tab_$id")
                        ) {
                            Text(
                                text = label,
                                color = if (active) FixihaPrimary else FixihaMuted,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد طلبات في هذا القسم حالياً.",
                        color = FixihaMuted,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { o ->
                HandymanOrderCard(
                    order = o,
                    onUpdateStatus = onUpdateOrderStatus,
                    onOpenChat = onOpenChat
                )
            }
        }
    }
}

@Composable
private fun HandymanOrderCard(
    order: Order,
    onUpdateStatus: (orderId: String, status: String) -> Unit,
    onOpenChat: (Order) -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${order.id} • ${order.customerName}", fontWeight = FontWeight.Black, color = FixihaPrimary)
                OrderStatusBadge(order.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(order.problemTitle, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            if (order.description.isNotBlank()) {
                Text(order.description, fontSize = 12.sp, color = FixihaMuted)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "📍 ${order.address} (GPS: ${order.gps})",
                fontSize = 12.sp,
                color = FixihaPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "📅 ${order.date} - ${order.time} • 💵 ${FixihaConstants.formatDzd(order.finalPrice)} دج",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (order.status) {
                    "pending" -> {
                        Button(
                            onClick = { onUpdateStatus(order.id, "accepted") },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hm_accept_${order.id}")
                        ) {
                            Text("✓ قبول", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onUpdateStatus(order.id, "cancelled") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hm_reject_${order.id}")
                        ) {
                            Text("✕ رفض", fontSize = 12.sp)
                        }
                    }
                    "accepted" -> {
                        Button(
                            onClick = { onUpdateStatus(order.id, "on_the_way") },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🚗 في الطريق", fontSize = 12.sp)
                        }
                    }
                    "on_the_way" -> {
                        Button(
                            onClick = { onUpdateStatus(order.id, "in_progress") },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🔧 بدء العمل", fontSize = 12.sp)
                        }
                    }
                    "in_progress" -> {
                        Button(
                            onClick = { onUpdateStatus(order.id, "completed") },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("✅ إكمال", fontSize = 12.sp)
                        }
                    }
                }
                FilledTonalButton(
                    onClick = { onOpenChat(order) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("💬 محادثة", fontSize = 12.sp)
                }
                if (order.customerPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.customerPhone}")))
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("📞 اتصال", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HandymanProfileScreen(
    uiState: FixihaUiState,
    onSaveProfile: (id: String, bio: String, price: String, baladiya: String) -> Unit,
    onAddPortfolioPhoto: (id: String, uri: Uri) -> Unit
) {
    val hm = remember(uiState) { uiState.myHandymanRecord() }
    var bio by remember(hm.id, hm.bio) { mutableStateOf(hm.bio) }
    var price by remember(hm.id, hm.price) { mutableStateOf(hm.price.toString()) }
    var baladiya by remember(hm.id, hm.baladiya) { mutableStateOf(hm.baladiya) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddPortfolioPhoto(hm.id, uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🪪 تعديل الملف الشخصي للحرفي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("النبذة التعريفية") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hm_bio_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it },
                            label = { Text("سعر الكشف (دج)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hm_price_input")
                        )
                        OutlinedTextField(
                            value = baladiya,
                            onValueChange = { baladiya = it },
                            label = { Text("البلدية") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hm_baladiya_input")
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveProfile(hm.id, bio, price, baladiya) },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hm_save_profile_button")
                    ) {
                        Text("💾 حفظ التعديلات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🖼️ معرض الأعمال", fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Button(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("hm_add_portfolio_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "إضافة صورة", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ صورة", fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val rows = hm.portfolio.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowItems.forEach { item ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(FixihaPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.img.isNotBlank()) {
                                            Base64ImageView(
                                                dataUrl = item.img,
                                                contentDescription = item.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(item.icon, fontSize = 22.sp)
                                                Text(
                                                    item.title,
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatTileCard(
    label: String,
    value: String,
    isAccent: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.5.sp, color = FixihaMuted, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = if (isAccent) FixihaAccentDark else FixihaPrimary
            )
        }
    }
}

@Composable
private fun SettlementDialog(
    handyman: Handyman,
    settings: PaymentSettings,
    onDismiss: () -> Unit,
    onSubmit: (ref: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var ref by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💳 تسوية العمولة عبر BaridiMob", style = MaterialTheme.typography.titleMedium, color = FixihaPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                    }
                }
                HorizontalDivider(color = FixihaBorder)
                Spacer(Modifier.height(10.dp))

                Surface(
                    color = FixihaAccentSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text("المبلغ المطلوب تحويله", fontSize = 12.sp, color = FixihaMuted)
                        Text(
                            "${FixihaConstants.formatDzd(handyman.walletBalance)} دج",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = FixihaAccentDark
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                CopyableRow("رقم CCP", settings.ccp) {
                    clipboard.setText(AnnotatedString(settings.ccp))
                    onShowToast("📋 تم نسخ CCP")
                }
                Spacer(Modifier.height(8.dp))
                CopyableRow("رقم RIP (BaridiMob)", settings.rip) {
                    clipboard.setText(AnnotatedString(settings.rip))
                    onShowToast("📋 تم نسخ RIP")
                }
                Text("باسم: ${settings.holder}", fontSize = 11.5.sp, color = FixihaMuted, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text("رقم عملية التحويل (إيصال BaridiMob)") },
                    placeholder = { Text("1234567890") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settlement_ref_input")
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSubmit(ref) },
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settlement_submit_button")
                ) {
                    Text("✅ أكدت التحويل", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "بعد إرسال الطلب تراجع الإدارة التحويل ثم تُصفَّر محفظتك ويُرفع القفل.",
                    fontSize = 11.sp,
                    color = FixihaMuted
                )
            }
        }
    }
}

@Composable
private fun CopyableRow(label: String, value: String, onCopy: () -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr, fontSize = 12.5.sp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FixihaPrimarySoft)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = FixihaPrimary)
            }
        }
    }
}
