package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Base64ImageView(
    dataUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    var bitmap by remember(dataUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(dataUrl) {
        bitmap = withContext(Dispatchers.IO) { FixihaStore.decodeDataUrlBitmap(dataUrl) }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(FixihaPrimarySoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = contentDescription,
                tint = FixihaPrimary
            )
        }
    }
}

@Composable
fun FixihaBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusBadge(status: String) {
    val (bg, fg) = when (status) {
        "completed" -> FixihaSuccessSoft to FixihaSuccess
        "cancelled" -> FixihaDangerSoft to FixihaDanger
        else -> FixihaAccentSoft to FixihaAccentDark
    }
    FixihaBadge(text = FixihaConstants.statusLabel(status), containerColor = bg, contentColor = fg)
}

@Composable
fun HandymanAvatar(
    name: String,
    available: Boolean,
    size: Dp = 54.dp,
    onClick: (() -> Unit)? = null
) {
    val initials = remember(name) {
        name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull() }.joinToString("")
            .ifBlank { "ف" }
    }
    Box(
        modifier = Modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(FixihaPrimary, FixihaPrimaryLight))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.34f).sp
            )
        }
        Box(
            modifier = Modifier
                .size(14.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-2).dp, y = 2.dp)
                .clip(CircleShape)
                .background(if (available) FixihaSuccess else FixihaMuted)
                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
        )
    }
}

@Composable
fun FixihaTopBar(
    user: FixihaUser,
    cloudStatus: CloudConnectionStatus,
    isSyncing: Boolean,
    unreadCount: Int,
    onLogoClick: () -> Unit,
    onOpenCloud: () -> Unit,
    onSync: () -> Unit,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    val roleTitle = when (user.role) {
        "handyman" -> "🔧 بوابة حرفي"
        "admin" -> "🛡️ لوحة الإدارة"
        "developer" -> "💻 لوحة المطور"
        else -> "🏠 حساب زبون"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(FixihaPrimary, FixihaPrimaryLight)),
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
            )
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onLogoClick)
                    .testTag("top_brand_button")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.fixiha_logo),
                    contentDescription = stringResource(id = R.string.cd_logo),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, FixihaGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Fixiha ",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "فيكسيها",
                            color = FixihaGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val dotColor = when (cloudStatus) {
                            CloudConnectionStatus.CONNECTED -> Color(0xFF4ADE80)
                            CloudConnectionStatus.ERROR -> Color(0xFFF87171)
                            CloudConnectionStatus.CONNECTING -> FixihaGold
                            CloudConnectionStatus.DISCONNECTED -> Color(0xFFCBD5E1)
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when (cloudStatus) {
                                CloudConnectionStatus.CONNECTED -> "متصل بالسحابة"
                                CloudConnectionStatus.ERROR -> "وضع محلي (تعذر الربط)"
                                CloudConnectionStatus.CONNECTING -> "جاري المزامنة..."
                                CloudConnectionStatus.DISCONNECTED -> "الجزائر 🇩🇿"
                            },
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenCloud,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("header_cloud_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = stringResource(id = R.string.cd_cloud),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onSync,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("header_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = stringResource(id = R.string.cd_sync),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = FixihaDanger) {
                                Text("$unreadCount", color = Color.White, fontSize = 10.sp)
                            }
                        }
                    }
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("header_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(id = R.string.cd_notifications),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FixihaAccent)
                        .testTag("header_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(id = R.string.cd_logout),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$roleTitle • ${user.name}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "📱 ${user.phone}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

data class NavTabSpec(
    val id: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun FixihaBottomNav(
    role: String,
    currentTab: String,
    onSelectTab: (String) -> Unit
) {
    val items = remember(role) {
        when (role) {
            "handyman" -> listOf(
                NavTabSpec("home", "لوحتي", Icons.Default.Assessment),
                NavTabSpec("orders", "الطلبات", Icons.Default.Build),
                NavTabSpec("messages", "المحادثات", Icons.Default.Chat),
                NavTabSpec("profile", "ملفي", Icons.Default.Badge)
            )
            "developer" -> listOf(
                NavTabSpec("home", "المراقبة", Icons.Default.Radar),
                NavTabSpec("perms", "الصلاحيات", Icons.Default.AdminPanelSettings),
                NavTabSpec("platform", "المنصة", Icons.Default.Settings)
            )
            "admin" -> listOf(
                NavTabSpec("home", "الإحصائيات", Icons.Default.BarChart),
                NavTabSpec("verify", "التوثيق", Icons.Default.VerifiedUser),
                NavTabSpec("promos", "الكوبونات", Icons.Default.ConfirmationNumber),
                NavTabSpec("warranty", "الضمان", Icons.Default.Security)
            )
            else -> listOf(
                NavTabSpec("home", "الرئيسية", Icons.Default.Home),
                NavTabSpec("orders", "طلباتي", Icons.Default.ReceiptLong),
                NavTabSpec("messages", "الرسائل", Icons.Default.Chat),
                NavTabSpec("profile", "حسابي", Icons.Default.Person)
            )
        }
    }

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        items.forEach { item ->
            val selected = currentTab == item.id
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(item.id) },
                modifier = Modifier.testTag("nav_tab_${item.id}"),
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = FixihaPrimary,
                    selectedTextColor = FixihaPrimary,
                    indicatorColor = FixihaPrimarySoft,
                    unselectedIconColor = FixihaMuted,
                    unselectedTextColor = FixihaMuted
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelectorField(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "dropdown_field"
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = if (label.isNotBlank()) ({ Text(label, fontSize = 12.sp) }) else null,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
                .testTag(testTag),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = { Text(display, fontWeight = FontWeight.SemiBold) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun InteractiveGpsMapCard(
    handymen: List<Handyman>,
    selectedWilaya: String,
    userGps: Pair<Double, Double>?,
    onRequestLocation: () -> Unit,
    onSelectHandyman: (Handyman) -> Unit
) {
    val ranked = remember(handymen, userGps) {
        if (userGps == null) emptyList()
        else handymen.map { h -> h to FixihaConstants.distKm(userGps, FixihaConstants.hmLatLng(h)) }
            .sortedBy { it.second }
            .take(4)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE8EEF5))
                    .border(1.dp, FixihaBorder, RoundedCornerShape(14.dp))
            ) {
                val mapWidth = maxWidth
                val mapHeight = maxHeight

                // Map road network & grid canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepX = size.width / 6f
                    val stepY = size.height / 5f
                    for (i in 1..5) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(stepX * i, 0f),
                            end = Offset(stepX * i, size.height),
                            strokeWidth = 2f
                        )
                    }
                    for (j in 1..4) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(0f, stepY * j),
                            end = Offset(size.width, stepY * j),
                            strokeWidth = 2f
                        )
                    }
                    // Main roads
                    drawLine(
                        color = Color.White,
                        start = Offset(0f, size.height * 0.48f),
                        end = Offset(size.width, size.height * 0.36f),
                        strokeWidth = 18f
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.44f, 0f),
                        end = Offset(size.width * 0.54f, size.height),
                        strokeWidth = 14f
                    )
                    drawCircle(
                        color = Color(0xFF93C5FD).copy(alpha = 0.25f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }

                // Region label
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "📍 ${if (selectedWilaya == "الكل") "الجزائر" else selectedWilaya} (${handymen.size})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = FixihaPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // User GPS dot if captured
                if (userGps != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(FixihaPrimary)
                            .border(3.dp, Color.White, CircleShape)
                    )
                }

                // Handyman pins positioned dynamically
                handymen.forEach { h ->
                    val xFrac = (h.mapX.coerceIn(10, 82)) / 100f
                    val yFrac = (h.mapY.coerceIn(18, 82)) / 100f
                    val xOff = mapWidth * xFrac - 42.dp
                    val yOff = mapHeight * yFrac - 18.dp
                    val firstName = h.name.split(" ").firstOrNull() ?: h.name
                    val ico = FixihaConstants.categoryIcon(h.specialty)

                    Surface(
                        color = if (h.available) FixihaPrimary else FixihaAccent,
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .offset(x = xOff.coerceAtLeast(4.dp), y = yOff.coerceAtLeast(28.dp))
                            .clickable { onSelectHandyman(h) }
                            .testTag("map_pin_${h.id}")
                    ) {
                        Text(
                            text = "$ico $firstName • ${h.rating}★",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRequestLocation,
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("map_locate_me_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "تحديد موقعي", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("موقعي الحالي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "اضغط على أي دبوس لعرض الحرفي وحجزه",
                    fontSize = 11.5.sp,
                    color = FixihaMuted
                )
            }

            if (ranked.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ranked.forEach { (h, km) ->
                        AssistChip(
                            onClick = { onSelectHandyman(h) },
                            label = {
                                Text(
                                    text = "${h.name.split(" ").first()} • ${String.format(java.util.Locale.US, "%.1f", km)} كم",
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HandymanProfileDialog(
    handyman: Handyman,
    onDismiss: () -> Unit,
    onBook: (Handyman) -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملف الحرفي",
                        style = MaterialTheme.typography.titleLarge,
                        color = FixihaPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("profile_dialog_close")) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                    }
                }
                HorizontalDivider(color = FixihaBorder)
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    HandymanAvatar(name = handyman.name, available = handyman.available, size = 62.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(handyman.name, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text(
                            "🔧 ${handyman.specialtyName} • خبرة ${handyman.exp} سنوات",
                            fontSize = 12.5.sp,
                            color = FixihaMuted
                        )
                        Text(
                            "📍 ${handyman.baladiya}، ${handyman.wilaya} • ⭐ ${handyman.rating} (${handyman.reviewsCount})",
                            fontSize = 12.5.sp,
                            color = FixihaMuted
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (handyman.verified) {
                        FixihaBadge("✓ حساب موثق", FixihaPrimarySoft, FixihaPrimary)
                    }
                    if (handyman.guarantee) {
                        FixihaBadge("🛡️ ضمان 7 أيام", FixihaAccentSoft, FixihaAccentDark)
                    }
                    FixihaBadge(
                        if (handyman.available) "متاح الآن" else "غير متاح",
                        if (handyman.available) FixihaSuccessSoft else FixihaDangerSoft,
                        if (handyman.available) FixihaSuccess else FixihaDanger
                    )
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    color = FixihaSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(handyman.bio.ifBlank { "حرفي معتمد على منصة Fixiha" }, fontSize = 13.sp, color = FixihaMuted)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "💵 سعر الكشف الأولي: ${FixihaConstants.formatDzd(handyman.price)} دج",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.5.sp,
                            color = FixihaAccentDark
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onDismiss()
                            onBook(handyman)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_dialog_book")
                    ) {
                        Text("⚡ طلب خدمة الآن", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            if (handyman.phone.isNotBlank()) {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${handyman.phone}"))
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_dialog_call")
                    ) {
                        Text("📞 اتصال مباشر", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSetupDialog(
    currentConfig: CloudConfig?,
    onDismiss: () -> Unit,
    onApply: (url: String, key: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    var url by remember { mutableStateOf(currentConfig?.url ?: FixihaConstants.DEFAULT_SB_URL) }
    var key by remember { mutableStateOf(currentConfig?.key ?: FixihaConstants.DEFAULT_SB_KEY) }
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "☁️ ربط قاعدة بيانات حقيقية (Supabase)",
                        style = MaterialTheme.typography.titleMedium,
                        color = FixihaPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                    }
                }
                HorizontalDivider(color = FixihaBorder)
                Spacer(Modifier.height(10.dp))
                Text(
                    "اربط تطبيق Fixiha بمشروع على supabase.com ليتم حفظ الحسابات والطلبات والمحادثات بشكل فوري بين هواتف الزبائن والحرفيين.",
                    fontSize = 12.5.sp,
                    color = FixihaMuted
                )

                Spacer(Modifier.height(10.dp))
                Text("1. كود إنشاء الجداول (SQL Editor):", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = Color(0xFF0F172A),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 130.dp)
                ) {
                    Text(
                        text = FixihaConstants.SQL_SCRIPT,
                        color = Color(0xFFE2E8F0),
                        fontSize = 10.sp,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        modifier = Modifier
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(FixihaConstants.SQL_SCRIPT))
                        onShowToast("تم نسخ كود SQL — الصقه في Supabase -> SQL Editor واضغط Run")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_sql_button")
                ) {
                    Text("📋 نسخ كود SQL بالكامل")
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("2. رابط المشروع (Project URL)") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_url_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("3. مفتاح API العام (Anon Public Key)") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_key_input")
                )

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onApply(url, key)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_save_button")
                    ) {
                        Text("✅ حفظ ومزامنة", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onApply("", "")
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_disconnect_button")
                    ) {
                        Text("فصل الربط", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔔 الإشعارات", style = MaterialTheme.typography.titleLarge, color = FixihaPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                    }
                }
                HorizontalDivider(color = FixihaBorder)
                Spacer(Modifier.height(10.dp))
                if (notifications.isEmpty()) {
                    Text(
                        "لا توجد إشعارات جديدة حالياً.",
                        color = FixihaMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.forEach { n ->
                            Surface(
                                color = FixihaSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(n.body, fontSize = 12.sp, color = FixihaMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
