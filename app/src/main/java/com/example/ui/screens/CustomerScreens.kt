package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun CustomerHomeScreen(
    uiState: FixihaUiState,
    onSelectTab: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectWilaya: (String) -> Unit,
    onSelectBaladiya: (String) -> Unit,
    onToggleOnlyAvailable: () -> Unit,
    onSetSortBy: (String) -> Unit,
    onToggleMaxPrice: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenHandymanProfile: (Handyman) -> Unit,
    onOpenBooking: (handymanId: String?, problemId: String?) -> Unit,
    onRequestLocation: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val user = uiState.currentUser ?: return
    val filteredHandymen = remember(uiState) { uiState.filteredHandymen() }
    val filteredProblems = remember(uiState.selectedCat) {
        FixihaConstants.PROBLEM_EXAMPLES
            .filter { uiState.selectedCat == "all" || it.cat == uiState.selectedCat }
            .take(4)
    }
    var showAllProblems by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRequestLocation() }

    val wilayaOptions = remember {
        listOf("الكل" to "📍 كل الولايات") + FixihaConstants.WILAYAS.keys.map { it to it }
    }
    val baladiyaOptions = remember(uiState.selectedWilaya) {
        val list = if (uiState.selectedWilaya == "الكل") emptyList()
        else FixihaConstants.WILAYAS[uiState.selectedWilaya].orEmpty()
        listOf("الكل" to "كل البلديات") + list.map { it to it }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Greeting + Points
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أهلاً، ${user.name} 👋",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "📍 ${user.baladiya}، ${user.wilaya}",
                        fontSize = 12.5.sp,
                        color = FixihaMuted
                    )
                }
                Surface(
                    onClick = { onSelectTab("profile") },
                    color = FixihaAccentSoft,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("home_points_pill")
                ) {
                    Text(
                        text = "⭐ ${user.points} نقطة",
                        color = FixihaAccentDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Quick Book Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(FixihaPrimary, FixihaPrimaryBright)))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🛠️ اطلب حرفياً موثوقاً في دقائق",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "ضمان 7 أيام على الإصلاح • دفع نقدي بعد الإنجاز",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.5.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onOpenBooking(null, null) },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("home_quick_book_button")
                    ) {
                        Text("احجز الآن", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }
            }
        }

        // Search + Map/List Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ابحث عن سباك، كهربائي، مكيف...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_search_input")
                )
                Button(
                    onClick = onToggleViewMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.viewMode == "map") FixihaAccent else FixihaPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("home_map_toggle_button")
                ) {
                    Icon(
                        imageVector = if (uiState.viewMode == "list") Icons.Default.Map else Icons.Default.ViewList,
                        contentDescription = "تبديل العرض",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (uiState.viewMode == "list") "خريطة" else "قائمة",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Wilaya & Baladiya Dropdowns
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DropdownSelectorField(
                    label = "الولاية",
                    selectedValue = uiState.selectedWilaya,
                    options = wilayaOptions,
                    onSelect = onSelectWilaya,
                    modifier = Modifier.weight(1f),
                    testTag = "home_wilaya_select"
                )
                DropdownSelectorField(
                    label = "البلدية",
                    selectedValue = uiState.selectedBaladiya,
                    options = baladiyaOptions,
                    onSelect = onSelectBaladiya,
                    enabled = uiState.selectedWilaya != "الكل",
                    modifier = Modifier.weight(1f),
                    testTag = "home_baladiya_select"
                )
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = uiState.onlyAvailable,
                    onClick = onToggleOnlyAvailable,
                    label = { Text("🟢 متاح الآن", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("filter_available")
                )
                FilterChip(
                    selected = uiState.sortBy == "rating",
                    onClick = { onSetSortBy("rating") },
                    label = { Text("⭐ الأعلى تقييماً", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("filter_rating")
                )
                FilterChip(
                    selected = uiState.sortBy == "price",
                    onClick = { onSetSortBy("price") },
                    label = { Text("💰 الأقل سعراً", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("filter_price")
                )
                FilterChip(
                    selected = uiState.maxPrice <= 1500,
                    onClick = onToggleMaxPrice,
                    label = { Text("🏷️ ≤ 1500 دج", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("filter_budget")
                )
                AssistChip(
                    onClick = { onOpenBooking(null, null) },
                    label = { Text("⚡ طلب سريع", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FixihaAccentDark) },
                    modifier = Modifier.testTag("filter_quick_order")
                )
            }
        }

        // FIX20 Promo Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = FixihaAccentSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FixihaAccent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FixihaBadge(
                            text = "🛡️ ضمان 7 أيام على كل إصلاح",
                            containerColor = Color.White,
                            contentColor = FixihaAccentDark
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "خصم 20% على أول طلب صيانة!",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            color = FixihaInk
                        )
                        Text(
                            text = "استخدم كود FIX20 عند الحجز • الدفع نقداً عند الإنجاز",
                            fontSize = 11.5.sp,
                            color = FixihaMuted
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString("FIX20"))
                            onShowToast("تم نسخ الكود FIX20")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccentDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("copy_fix20_button")
                    ) {
                        Text("نسخ FIX20", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Categories Strip
        item {
            Column {
                Text(
                    text = "🧰 تصنيفات الخدمات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FixihaConstants.CATEGORIES, key = { it.id }) { cat ->
                        val active = uiState.selectedCat == cat.id
                        Surface(
                            onClick = { onSelectCategory(cat.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) FixihaPrimary else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (active) FixihaPrimary else FixihaBorder
                            ),
                            modifier = Modifier
                                .width(84.dp)
                                .height(74.dp)
                                .testTag("category_${cat.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Text(cat.icon, fontSize = 22.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Common Problems 2-column grid
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📸 أمثلة ومشاكل شائعة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                    TextButton(
                        onClick = { showAllProblems = true },
                        modifier = Modifier.testTag("show_all_problems_button")
                    ) {
                        Text(
                            text = "عرض الكل (${FixihaConstants.PROBLEM_EXAMPLES.size})",
                            fontWeight = FontWeight.Bold,
                            color = FixihaPrimary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val rows = filteredProblems.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { prob ->
                                ProblemTileCard(
                                    prob = prob,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenBooking(null, prob.id) }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Map/Handymen Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (uiState.viewMode == "map") "🗺️ الحرفيون على الخريطة (GPS)" else "⭐ الأعلى تقييماً بالقرب منك"} (${filteredHandymen.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onToggleViewMode) {
                    Text(
                        text = if (uiState.viewMode == "list") "عرض الخريطة" else "عرض القائمة",
                        fontWeight = FontWeight.Bold,
                        color = FixihaPrimary
                    )
                }
            }
        }

        if (uiState.viewMode == "map") {
            item {
                InteractiveGpsMapCard(
                    handymen = filteredHandymen,
                    selectedWilaya = uiState.selectedWilaya,
                    userGps = uiState.userGps,
                    onRequestLocation = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) onRequestLocation()
                        else locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    onSelectHandyman = onOpenHandymanProfile
                )
            }
        }

        if (filteredHandymen.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لم نجد حرفيين مطابقين للفلتر الحالي.",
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
            items(filteredHandymen, key = { it.id }) { hm ->
                HandymanListCard(
                    handyman = hm,
                    isFavorite = hm.id in uiState.favorites,
                    onToggleFavorite = { onToggleFavorite(hm.id) },
                    onOpenProfile = { onOpenHandymanProfile(hm) },
                    onBook = { onOpenBooking(hm.id, null) }
                )
            }
        }

        item {
            Text(
                text = "Fixiha © 2026 • منصة الصيانة المنزلية في الجزائر 🇩🇿",
                color = FixihaMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }

    if (showAllProblems) {
        Dialog(
            onDismissRequest = { showAllProblems = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📸 دليل المشاكل الشائعة", style = MaterialTheme.typography.titleLarge, color = FixihaPrimary)
                        IconButton(onClick = { showAllProblems = false }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                        }
                    }
                    HorizontalDivider(color = FixihaBorder)
                    Spacer(Modifier.height(10.dp))
                    FixihaConstants.PROBLEM_EXAMPLES.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            pair.forEach { prob ->
                                ProblemTileCard(
                                    prob = prob,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        showAllProblems = false
                                        onOpenBooking(null, prob.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProblemTileCard(
    prob: ProblemExample,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag("problem_card_${prob.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(prob.startColorHex), Color(prob.endColorHex))
                        )
                    )
                    .padding(8.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = FixihaConstants.categoryName(prob.cat),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = prob.emoji,
                    fontSize = 28.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = prob.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "💵 ${prob.price}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = FixihaAccentDark
                )
            }
        }
    }
}

@Composable
fun HandymanListCard(
    handyman: Handyman,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenProfile: () -> Unit,
    onBook: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("handyman_card_${handyman.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                HandymanAvatar(
                    name = handyman.name,
                    available = handyman.available,
                    onClick = onOpenProfile
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = handyman.name,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.5.sp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenProfile)
                        )
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("fav_button_${handyman.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(id = R.string.cd_favorite),
                                tint = if (isFavorite) FixihaDanger else FixihaMuted
                            )
                        }
                    }
                    Text(
                        text = "🔧 ${handyman.specialtyName} • 📍 ${handyman.baladiya}، ${handyman.wilaya}",
                        fontSize = 12.sp,
                        color = FixihaMuted
                    )
                    Text(
                        text = "⭐ ${handyman.rating} (${handyman.reviewsCount} تقييم)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = FixihaAccentDark
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        if (handyman.verified) {
                            FixihaBadge("✓ حساب موثق", FixihaPrimarySoft, FixihaPrimary)
                        }
                        if (handyman.guarantee) {
                            FixihaBadge("🛡️ ضمان 7 أيام", FixihaAccentSoft, FixihaAccentDark)
                        }
                        FixihaBadge(
                            if (handyman.available) "● متاح الآن" else "● مشغول حالياً",
                            if (handyman.available) FixihaSuccessSoft else FixihaDangerSoft,
                            if (handyman.available) FixihaSuccess else FixihaDanger
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = FixihaBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${FixihaConstants.formatDzd(handyman.price)} دج",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.5.sp,
                        color = FixihaPrimary
                    )
                    Text("سعر الكشف الأولي", fontSize = 11.sp, color = FixihaMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onOpenProfile,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("hm_profile_btn_${handyman.id}")
                    ) {
                        Text("الملف", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onBook,
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("hm_book_btn_${handyman.id}")
                    ) {
                        Text("طلب خدمة", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrdersScreen(
    uiState: FixihaUiState,
    onOpenBooking: () -> Unit,
    onOpenChat: (Order) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitReview: (orderId: String, stars: Int, comment: String) -> Unit,
    onSubmitWarranty: (orderId: String, issue: String) -> Unit
) {
    val context = LocalContext.current
    val user = uiState.currentUser ?: return
    val myOrders = remember(uiState.orders, user) {
        uiState.orders.filter { it.customerPhone == user.phone || it.customerName == user.name }
    }

    var reviewOrderId by remember { mutableStateOf<String?>(null) }
    var warrantyOrderId by remember { mutableStateOf<String?>(null) }

    val steps = remember {
        listOf(
            "pending" to "الانتظار",
            "accepted" to "القبول",
            "on_the_way" to "في الطريق",
            "in_progress" to "جاري العمل",
            "completed" to "مكتمل"
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📋 طلباتي وتتبع الصيانة (${myOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onOpenBooking,
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("orders_new_button")
                ) {
                    Text("+ طلب جديد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (myOrders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد طلبات مسجلة لحسابك حالياً. ابدأ بطلب أول خدمة صيانة!",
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
            items(myOrders, key = { it.id }) { o ->
                val hm = uiState.handymen.firstOrNull { it.id == o.handymanId }
                val curIdx = steps.indexOfFirst { it.first == o.status }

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
                            Text(
                                text = "${o.id} • ${o.category}",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = FixihaPrimary
                            )
                            OrderStatusBadge(o.status)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(o.problemTitle, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text(
                            text = "👨‍🔧 الحرفي: ${o.handymanName} • 📅 ${o.date} (${o.time})",
                            fontSize = 12.sp,
                            color = FixihaMuted
                        )
                        Text("📍 ${o.address}", fontSize = 12.sp, color = FixihaMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "💵 الصافي نقداً: ${FixihaConstants.formatDzd(o.finalPrice)} دج",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = FixihaAccentDark
                        )

                        if (o.photos.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                o.photos.forEach { ph ->
                                    Base64ImageView(
                                        dataUrl = ph,
                                        contentDescription = "صورة المشكلة",
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }

                        if (o.status != "cancelled") {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                steps.forEachIndexed { idx, (_, label) ->
                                    val done = idx < curIdx
                                    val current = idx == curIdx
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        done -> FixihaSuccess
                                                        current -> FixihaAccent
                                                        else -> FixihaBorder
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (done) "✓" else "${idx + 1}",
                                                color = if (done || current) Color.White else FixihaMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (current) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (current) FixihaPrimary else FixihaMuted,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onOpenChat(o) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("order_chat_${o.id}")
                            ) {
                                Text("💬 محادثة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            if (hm != null && hm.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${hm.phone}")))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("order_call_${o.id}")
                                ) {
                                    Text("📞 اتصال", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (o.status == "pending") {
                                OutlinedButton(
                                    onClick = { onCancelOrder(o.id) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("order_cancel_${o.id}")
                                ) {
                                    Text("✕ إلغاء", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (o.status == "completed" && !o.reviewed) {
                                Button(
                                    onClick = { reviewOrderId = o.id },
                                    colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("order_review_${o.id}")
                                ) {
                                    Text("⭐ تقييم", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (o.status == "completed" && !o.warrantyClaimed) {
                                OutlinedButton(
                                    onClick = { warrantyOrderId = o.id },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("order_warranty_${o.id}")
                                ) {
                                    Text("🛡️ ضمان 7 أيام", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewOrderId?.let { ordId ->
        var stars by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { reviewOrderId = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⭐ تقييم الخدمة ($ordId)", style = MaterialTheme.typography.titleMedium, color = FixihaPrimary)
                        IconButton(onClick = { reviewOrderId = null }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { n ->
                            IconButton(onClick = { stars = n }) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "$n نجوم",
                                    tint = if (n <= stars) FixihaAccent else Color(0xFFCBD5E1),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("اكتب تجربتك...") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSubmitReview(ordId, stars, comment)
                            reviewOrderId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("إرسال التقييم (+50 نقطة)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    warrantyOrderId?.let { ordId ->
        var issue by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { warrantyOrderId = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🛡️ تفعيل ضمان 7 أيام", style = MaterialTheme.typography.titleMedium, color = FixihaPrimary)
                        IconButton(onClick = { warrantyOrderId = null }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = issue,
                        onValueChange = { issue = it },
                        label = { Text("اشرح المشكلة المتكررة...") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSubmitWarranty(ordId, issue)
                            warrantyOrderId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("إرسال طلب الضمان", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileScreen(
    uiState: FixihaUiState,
    onOpenCloudSetup: () -> Unit,
    onLogout: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenHandymanProfile: (Handyman) -> Unit,
    onOpenBooking: (String) -> Unit
) {
    val user = uiState.currentUser ?: return
    val favList = remember(uiState.handymen, uiState.favorites) {
        uiState.handymen.filter { it.id in uiState.favorites }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.fixiha_logo),
                        contentDescription = stringResource(id = R.string.cd_logo),
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.5.dp, FixihaAccent, RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(user.name, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("📱 ${user.phone} • 📍 ${user.baladiya}، ${user.wilaya}", fontSize = 12.5.sp, color = FixihaMuted)
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = FixihaAccentSoft,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "⭐ رصيد نقاط الولاء: ${user.points} نقطة",
                            color = FixihaAccentDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton(
                            onClick = onOpenCloudSetup,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("profile_cloud_button")
                        ) {
                            Text("☁️ السحابة", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("profile_logout_button")
                        ) {
                            Text("🚪 تسجيل الخروج", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "❤️ الحرفيون المفضلون (${favList.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        }

        if (favList.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لم تضف أي حرفي إلى المفضلة بعد.",
                        color = FixihaMuted,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            items(favList, key = { it.id }) { hm ->
                HandymanListCard(
                    handyman = hm,
                    isFavorite = true,
                    onToggleFavorite = { onToggleFavorite(hm.id) },
                    onOpenProfile = { onOpenHandymanProfile(hm) },
                    onBook = { onOpenBooking(hm.id) }
                )
            }
        }
    }
}
