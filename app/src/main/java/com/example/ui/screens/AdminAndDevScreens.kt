package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.FixihaBadge
import com.example.ui.theme.*

@Composable
fun AdminPortalScreen(
    uiState: FixihaUiState,
    onSelectTab: (String) -> Unit,
    onOpenCloudSetup: () -> Unit,
    onApproveHandyman: (String) -> Unit,
    onRevokeHandyman: (String) -> Unit,
    onTogglePlan: (String) -> Unit,
    onReviewSettlement: (id: String, confirm: Boolean) -> Unit,
    onResetWallet: (String) -> Unit,
    onCreatePromo: (code: String, pct: String, desc: String) -> Unit,
    onDeletePromo: (Int) -> Unit,
    onResolveWarranty: (Int) -> Unit
) {
    val totalCommission = remember(uiState.orders) {
        uiState.orders.filter { it.status == "completed" }.sumOf { Math.round(it.finalPrice * 0.1).toInt() }
    }
    val pendingVerifyCount = remember(uiState.handymen) {
        uiState.handymen.count { !it.approved || !it.verified }
    }
    val openWarrantyCount = remember(uiState.warrantyClaims) {
        uiState.warrantyClaims.count { it.status != "تم الحل" }
    }

    var resetConfirmTarget by remember { mutableStateOf<Handyman?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (uiState.tab) {
            "verify" -> {
                item {
                    Text("✅ توثيق الحرفيين والاشتراكات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                item {
                    SettlementsPanelCard(uiState.settlements, onReview = onReviewSettlement)
                }
                item {
                    WalletListCard(uiState.handymen, onRequestReset = { resetConfirmTarget = it })
                }
                items(uiState.handymen, key = { it.id }) { h ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.name, fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                                    Text(
                                        "${h.specialtyName} • ${h.wilaya} (${h.baladiya}) • 📱 ${h.phone}",
                                        fontSize = 12.sp,
                                        color = FixihaMuted
                                    )
                                }
                                FixihaBadge(
                                    text = if (h.verified) "موثق ✓" else "قيد المراجعة",
                                    containerColor = if (h.verified) FixihaPrimarySoft else FixihaAccentSoft,
                                    contentColor = if (h.verified) FixihaPrimary else FixihaAccentDark
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("الباقة: ${h.plan} • العمولة: ${h.commissionRate}%", fontSize = 12.sp, color = FixihaMuted)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!h.verified) {
                                    Button(
                                        onClick = { onApproveHandyman(h.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("admin_approve_${h.id}")
                                    ) {
                                        Text("✓ قبول وتوثيق", fontSize = 12.sp)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onRevokeHandyman(h.id) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("admin_revoke_${h.id}")
                                    ) {
                                        Text("تعليق التوثيق", fontSize = 12.sp)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onTogglePlan(h.id) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("تبديل الباقة", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            "promos" -> {
                item {
                    var code by remember { mutableStateOf("") }
                    var pct by remember { mutableStateOf("15") }
                    var desc by remember { mutableStateOf("") }

                    Text("🎟️ إدارة أكواد الخصم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { code = it },
                                    label = { Text("الكود (RAMADAN30)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("admin_promo_code_input")
                                )
                                OutlinedTextField(
                                    value = pct,
                                    onValueChange = { pct = it },
                                    label = { Text("%") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .testTag("admin_promo_pct_input")
                                )
                            }
                            OutlinedTextField(
                                value = desc,
                                onValueChange = { desc = it },
                                label = { Text("وصف العرض...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onCreatePromo(code, pct, desc)
                                    code = ""
                                    desc = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_promo_add_button")
                            ) {
                                Text("+ إضافة الكود", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                itemsIndexed(uiState.promoCodes) { idx, p ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.code, fontWeight = FontWeight.Black, color = FixihaPrimary, fontSize = 15.sp)
                                    FixihaBadge("خصم ${p.discountPercent}%", FixihaAccentSoft, FixihaAccentDark)
                                }
                                Text(p.desc, fontSize = 12.sp, color = FixihaMuted)
                            }
                            OutlinedButton(
                                onClick = { onDeletePromo(idx) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("حذف", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            "warranty" -> {
                item {
                    Text(
                        "🛡️ طلبات الضمان (${uiState.warrantyClaims.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }
                if (uiState.warrantyClaims.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("لا توجد طلبات ضمان حالياً.", color = FixihaMuted, modifier = Modifier.padding(24.dp))
                        }
                    }
                } else {
                    itemsIndexed(uiState.warrantyClaims) { idx, w ->
                        val resolved = w.status == "تم الحل"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${w.id} • طلب ${w.orderId}", fontWeight = FontWeight.Black, color = FixihaPrimary)
                                    FixihaBadge(
                                        w.status,
                                        if (resolved) FixihaSuccessSoft else FixihaDangerSoft,
                                        if (resolved) FixihaSuccess else FixihaDanger
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("الزبون: ${w.customer} • الحرفي: ${w.handyman}", fontSize = 12.5.sp)
                                Text(w.issue, fontSize = 12.5.sp, color = FixihaMuted)
                                if (!resolved) {
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = { onResolveWarranty(idx) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("✓ اعتماد التدخل وإغلاق الشكوى", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Text("📈 إحصائيات منصة Fixiha", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTileCard(
                                "👥 الزبائن المسجلون",
                                "${uiState.users.count { it.role == "customer" }}",
                                false,
                                Modifier.weight(1f)
                            )
                            StatTileCard("🔧 الحرفيون", "${uiState.handymen.size}", false, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTileCard("📋 الطلبات", "${uiState.orders.size}", false, Modifier.weight(1f))
                            StatTileCard(
                                "💰 عمولات المنصة",
                                "${FixihaConstants.formatDzd(totalCommission)} دج",
                                true,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🔔 مهام الإدارة", fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                            FilledTonalButton(
                                onClick = { onSelectTab("verify") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("✅ مراجعة طلبات التوثيق ($pendingVerifyCount)")
                            }
                            FilledTonalButton(
                                onClick = { onSelectTab("warranty") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🛡️ متابعة طلبات ضمان الـ 7 أيام ($openWarrantyCount)")
                            }
                            FilledTonalButton(
                                onClick = { onSelectTab("promos") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🎟️ إدارة أكواد الخصم (${uiState.promoCodes.size})")
                            }
                            Button(
                                onClick = onOpenCloudSetup,
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("☁️ إعدادات الربط السحابي (Supabase)")
                            }
                        }
                    }
                }
            }
        }
    }

    resetConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resetConfirmTarget = null },
            title = { Text("تصفير المستحقات") },
            text = { Text("تأكيد تصفير محفظة ${target.name} بعد التحقق من تحويل BaridiMob؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetWallet(target.id)
                        resetConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaDanger)
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { resetConfirmTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun DeveloperPortalScreen(
    uiState: FixihaUiState,
    onSync: () -> Unit,
    onOpenCloudSetup: () -> Unit,
    onSetUserRole: (phone: String, role: String) -> Unit,
    onSavePaymentSettings: (ccp: String, rip: String, holder: String) -> Unit,
    onReviewSettlement: (id: String, confirm: Boolean) -> Unit,
    onResetWallet: (String) -> Unit,
    onTogglePromoActive: (Int) -> Unit,
    onExportBackupJson: () -> String,
    onClearLocalCache: () -> Unit
) {
    val context = LocalContext.current
    var resetConfirmTarget by remember { mutableStateOf<Handyman?>(null) }
    var clearCacheConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (uiState.tab) {
            "perms" -> {
                item {
                    Text("🔐 إدارة الصلاحيات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                items(uiState.users.filter { it.phone != FixihaConstants.DEV_USER.phone }, key = { it.phone }) { u ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.name, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text(u.phone, fontSize = 12.sp, color = FixihaMuted)
                            }
                            DropdownSelectorField(
                                label = "",
                                selectedValue = u.role,
                                options = listOf("customer" to "زبون", "handyman" to "حرفي", "admin" to "مدير"),
                                onSelect = { onSetUserRole(u.phone, it) },
                                modifier = Modifier.width(135.dp),
                                testTag = "dev_role_select_${u.phone}"
                            )
                        }
                    }
                }
            }

            "platform" -> {
                item {
                    Text("⚙️ إدارة المنصة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                item {
                    var ccp by remember(uiState.settings.ccp) { mutableStateOf(uiState.settings.ccp) }
                    var rip by remember(uiState.settings.rip) { mutableStateOf(uiState.settings.rip) }
                    var holder by remember(uiState.settings.holder) { mutableStateOf(uiState.settings.holder) }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🏦 بيانات استلام العمولات", fontWeight = FontWeight.Black)
                            OutlinedTextField(
                                value = ccp,
                                onValueChange = { ccp = it },
                                label = { Text("CCP") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = rip,
                                onValueChange = { rip = it },
                                label = { Text("RIP") },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = holder,
                                onValueChange = { holder = it },
                                label = { Text("اسم صاحب الحساب") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSavePaymentSettings(ccp, rip, holder) },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dev_save_payment_button")
                            ) {
                                Text("💾 حفظ", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item { SettlementsPanelCard(uiState.settlements, onReview = onReviewSettlement) }
                item { WalletListCard(uiState.handymen, onRequestReset = { resetConfirmTarget = it }) }
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🎟️ الكوبونات", fontWeight = FontWeight.Black)
                            uiState.promoCodes.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${p.code} • ${p.discountPercent}%", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Button(
                                        onClick = { onTogglePromoActive(idx) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (p.active) FixihaSuccess else FixihaDanger
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (p.active) "مفعّل" else "متوقف", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val json = onExportBackupJson()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "Fixiha Backup JSON")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "تصدير نسخة احتياطية"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📦 تصدير نسخة احتياطية")
                            }
                            Button(
                                onClick = onOpenCloudSetup,
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimaryLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("☁️ إعدادات السحابة وSQL")
                            }
                            OutlinedButton(
                                onClick = { clearCacheConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🧹 مسح الذاكرة المحلية")
                            }
                        }
                    }
                }
            }

            else -> {
                val doneOrders = uiState.orders.filter { it.status == "completed" }
                val gross = doneOrders.sumOf { it.finalPrice }
                val cloudOk = uiState.cloudStatus == CloudConnectionStatus.CONNECTED

                item {
                    Text("📡 مراقبة التشغيل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                }
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${if (cloudOk) "🟢" else "🔴"} ${uiState.cloudLabel}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            if (uiState.cloudError.isNotBlank()) {
                                Text(uiState.cloudError, color = FixihaDanger, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onSync,
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("dev_sync_button")
                            ) {
                                Text("🔄 مزامنة الآن", fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    val metrics = listOf(
                        "👥 المستخدمون" to "${uiState.users.size}",
                        "🔧 الحرفيون" to "${uiState.handymen.size}",
                        "📋 الطلبات" to "${uiState.orders.size}",
                        "⏳ قيد الانتظار" to "${uiState.orders.count { it.status == "pending" }}",
                        "✅ المكتملة" to "${doneOrders.size}",
                        "💵 المبيعات" to "${FixihaConstants.formatDzd(gross)} دج",
                        "💬 عروض أسعار معلّقة" to "${uiState.orders.count { it.offerStatus == "pending" }}",
                        "🤝 أسعار متفق عليها" to "${uiState.orders.count { it.offerStatus == "accepted" }}",
                        "💳 تسويات معلّقة" to "${uiState.settlements.count { it.status == "pending" }}",
                        "🔒 محافظ مقفلة" to "${uiState.handymen.count { FixihaConstants.isLocked(it) }}",
                        "🛡️ ضمان مفتوح" to "${uiState.warrantyClaims.count { it.status != "تم الحل" }}",
                        "🪪 بانتظار التوثيق" to "${uiState.handymen.count { !it.approved }}"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { (label, value) ->
                                    StatTileCard(label, value, false, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🕘 آخر الطلبات", fontWeight = FontWeight.Black)
                            if (uiState.orders.isEmpty()) {
                                Text("لا طلبات", color = FixihaMuted, fontSize = 12.5.sp)
                            } else {
                                uiState.orders.take(6).forEach { o ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${o.id} • ${o.problemTitle}", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                        Text(FixihaConstants.statusLabel(o.status), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("📝 سجل إجراءات المطور", fontWeight = FontWeight.Black)
                            if (uiState.devLog.isEmpty()) {
                                Text("لا إجراءات بعد", color = FixihaMuted, fontSize = 12.5.sp)
                            } else {
                                uiState.devLog.take(8).forEach { l ->
                                    Text("${l.time} — ${l.message}", fontSize = 12.sp, color = FixihaMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    resetConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resetConfirmTarget = null },
            title = { Text("تصفير المستحقات") },
            text = { Text("تأكيد تصفير محفظة ${target.name} بعد التحقق من تحويل BaridiMob؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetWallet(target.id)
                        resetConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaDanger)
                ) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { resetConfirmTarget = null }) { Text("إلغاء") }
            }
        )
    }

    if (clearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { clearCacheConfirm = false },
            title = { Text("مسح البيانات المحلية") },
            text = { Text("هل تريد مسح الذاكرة المحلية؟ ستعاد المزامنة من السحابة.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearLocalCache()
                        clearCacheConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaDanger)
                ) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { clearCacheConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun SettlementsPanelCard(
    settlements: List<Settlement>,
    onReview: (id: String, confirm: Boolean) -> Unit
) {
    val pendingCount = settlements.count { it.status == "pending" }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("💳 طلبات التسوية (BaridiMob) • $pendingCount معلّق", fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            if (settlements.isEmpty()) {
                Text("لا طلبات تسوية بعد", color = FixihaMuted, fontSize = 12.5.sp)
            } else {
                settlements.take(12).forEach { s ->
                    val statusLabel = when (s.status) {
                        "pending" -> "⏳ معلّق"
                        "confirmed" -> "✅ مؤكد"
                        "rejected" -> "✕ مرفوض"
                        else -> s.status
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FixihaBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${s.id} • ${s.handymanName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(statusLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${FixihaConstants.formatDzd(s.amount)} دج • إيصال: ${s.ref} • ${s.date}",
                        fontSize = 12.sp,
                        color = FixihaMuted
                    )
                    if (s.status == "pending") {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onReview(s.id, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("✓ تأكيد وتصفير", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onReview(s.id, false) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("✕ رفض", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WalletListCard(
    handymen: List<Handyman>,
    onRequestReset: (Handyman) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("💰 محافظ العمولات (سقف 2,000 دج)", fontWeight = FontWeight.Black)
            if (handymen.isEmpty()) {
                Text("لا يوجد حرفيون بعد", color = FixihaMuted, fontSize = 12.5.sp)
            } else {
                handymen.forEach { h ->
                    val full = FixihaConstants.isLocked(h)
                    val pct = minOf(1f, h.walletBalance.toFloat() / FixihaConstants.WALLET_CAP.toFloat())
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(h.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = "${h.walletBalance} دج ${if (full) "🔒" else ""}",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = if (full) FixihaDanger else FixihaPrimary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            color = if (full) FixihaDanger else FixihaAccent,
                            trackColor = Color(0xFFE5E7EB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { onRequestReset(h) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("💰 تصفير المستحقات", fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}
