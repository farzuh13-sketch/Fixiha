package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.FixihaConstants
import com.example.data.FixihaUiState
import com.example.data.Handyman
import com.example.data.ProblemExample
import com.example.ui.components.Base64ImageView
import com.example.ui.components.DropdownSelectorField
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BookingDialog(
    uiState: FixihaUiState,
    initialHandymanId: String?,
    initialProblemId: String?,
    onCompressPhoto: suspend (android.net.Uri) -> String?,
    onRequestGps: ((String) -> Unit) -> Unit,
    onSubmit: (
        problem: ProblemExample,
        handymanId: String,
        description: String,
        photos: List<String>,
        urgency: String,
        date: String,
        confirmInstant: Boolean,
        address: String,
        gps: String,
        promoCode: String,
        useLoyaltyPoints: Boolean
    ) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val approvedList = remember(uiState.handymen) {
        uiState.handymen.filter { it.approved && !FixihaConstants.isLocked(it) }
    }
    if (approvedList.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val initialProblem = remember(initialProblemId) {
        FixihaConstants.PROBLEM_EXAMPLES.firstOrNull { it.id == initialProblemId }
            ?: FixihaConstants.PROBLEM_EXAMPLES.first()
    }
    val initialHm = remember(initialHandymanId, approvedList) {
        approvedList.firstOrNull { it.id == initialHandymanId }
            ?: approvedList.firstOrNull { it.specialty == initialProblem.cat }
            ?: approvedList.first()
    }

    var selectedProblemId by remember { mutableStateOf(initialProblem.id) }
    val selectedProblem = remember(selectedProblemId) {
        FixihaConstants.PROBLEM_EXAMPLES.firstOrNull { it.id == selectedProblemId } ?: initialProblem
    }
    var selectedHandymanId by remember { mutableStateOf(initialHm.id) }
    var description by remember(selectedProblemId) { mutableStateOf(selectedProblem.desc) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var urgency by remember { mutableStateOf("عاجل / طارئ") }
    var date by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var confirmMode by remember { mutableStateOf("instant") }
    var address by remember {
        mutableStateOf(
            "${uiState.currentUser?.baladiya ?: "علي منجلي"}، ${uiState.currentUser?.wilaya ?: "قسنطينة"}"
        )
    }
    var gpsCoords by remember {
        mutableStateOf(
            uiState.userGps?.let { String.format(Locale.US, "%.5f, %.5f", it.first, it.second) }
                ?: "36.2451, 6.5712"
        )
    }
    var promoInput by remember { mutableStateOf("") }
    var usePoints by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val encoded = uris.take(3).mapNotNull { onCompressPhoto(it) }
                photos = encoded
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRequestGps { gpsCoords = it }
        } else {
            onRequestGps { gpsCoords = it }
        }
    }

    // Live pricing calculation
    val userPoints = uiState.currentUser?.points ?: 0
    val redeemablePoints = minOf(userPoints, 200)
    val basePrice = selectedProblem.est
    val matchedPromo = remember(promoInput, uiState.promoCodes) {
        val clean = promoInput.trim().uppercase()
        uiState.promoCodes.firstOrNull { it.code.uppercase() == clean && it.active }
    }
    val promoDiscount = if (matchedPromo != null) {
        Math.round(basePrice * (matchedPromo.discountPercent / 100.0)).toInt()
    } else 0
    val ptsDiscount = if (usePoints && redeemablePoints > 0) redeemablePoints * 2 else 0
    val totalDiscount = promoDiscount + ptsDiscount
    val finalPrice = maxOf(500, basePrice - totalDiscount)

    Dialog(
        onDismissRequest = onDismiss,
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
                    Text(
                        text = "🛠️ حجز خدمة صيانة منزلية",
                        style = MaterialTheme.typography.titleLarge,
                        color = FixihaPrimary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("booking_close")) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                    }
                }
                HorizontalDivider(color = FixihaBorder)
                Spacer(Modifier.height(12.dp))

                DropdownSelectorField(
                    label = "1. اختر المشكلة أو الخدمة",
                    selectedValue = selectedProblemId,
                    options = FixihaConstants.PROBLEM_EXAMPLES.map { it.id to "${it.emoji} ${it.title} (${it.price})" },
                    onSelect = { selectedProblemId = it },
                    testTag = "booking_problem_select"
                )
                Spacer(Modifier.height(10.dp))

                DropdownSelectorField(
                    label = "2. الحرفي المختار",
                    selectedValue = selectedHandymanId,
                    options = approvedList.map { it.id to "${it.name} - ${it.specialtyName} (${it.baladiya})" },
                    onSelect = { selectedHandymanId = it },
                    testTag = "booking_handyman_select"
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("3. وصف المشكلة") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_description_input")
                )
                Spacer(Modifier.height(10.dp))

                Text("4. صور المشكلة (حتى 3 صور)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("booking_pick_photos")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "اختيار صور", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة صور", fontSize = 12.5.sp)
                    }
                    photos.forEach { dataUrl ->
                        Base64ImageView(
                            dataUrl = dataUrl,
                            contentDescription = "صورة مرفقة",
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DropdownSelectorField(
                        label = "5. الاستعجال",
                        selectedValue = urgency,
                        options = listOf("عاجل / طارئ" to "🚨 عاجل / طارئ", "موعد محدد" to "📅 موعد محدد"),
                        onSelect = { urgency = it },
                        modifier = Modifier.weight(1f),
                        testTag = "booking_urgency_select"
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("booking_date_input")
                    )
                }
                Spacer(Modifier.height(10.dp))

                DropdownSelectorField(
                    label = "6. طريقة تأكيد الحجز",
                    selectedValue = confirmMode,
                    options = listOf(
                        "instant" to "⚡ تأكيد فوري (يُقبل الطلب مباشرة)",
                        "manual" to "✋ بانتظار موافقة الحرفي"
                    ),
                    onSelect = { confirmMode = it },
                    testTag = "booking_confirm_mode"
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("7. العنوان التفصيلي") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_address_input")
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = FixihaPrimarySoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "📍 إحداثيات الدبوس: $gpsCoords",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = FixihaPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onRequestGps { gpsCoords = it }
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("booking_gps_button")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = "تحديد موقعي", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("موقعي", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = promoInput,
                    onValueChange = { promoInput = it },
                    label = { Text("8. كود الخصم (FIX20 أو CONST25)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_promo_input")
                )
                if (redeemablePoints > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Checkbox(
                            checked = usePoints,
                            onCheckedChange = { usePoints = it },
                            modifier = Modifier.testTag("booking_use_points_checkbox")
                        )
                        Text(
                            text = "استخدام $redeemablePoints نقطة ولاء (خصم ${redeemablePoints * 2} دج)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    color = FixihaSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FixihaBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("السعر التقديري:", fontSize = 12.5.sp)
                            Text("${FixihaConstants.formatDzd(basePrice)} دج", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        if (totalDiscount > 0) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (matchedPromo != null) "الخصم (${matchedPromo.code}):" else "الخصم (نقاط الولاء):",
                                    fontSize = 12.5.sp,
                                    color = FixihaSuccess
                                )
                                Text(
                                    "- ${FixihaConstants.formatDzd(totalDiscount)} دج",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = FixihaSuccess
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FixihaBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الصافي عند الإنجاز (نقداً):", fontWeight = FontWeight.Black, color = FixihaPrimary)
                            Text(
                                "${FixihaConstants.formatDzd(finalPrice)} دج",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = FixihaPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        val ok = onSubmit(
                            selectedProblem,
                            selectedHandymanId,
                            description,
                            photos,
                            urgency,
                            date,
                            confirmMode == "instant",
                            address,
                            gpsCoords,
                            promoInput,
                            usePoints
                        )
                        if (ok) onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("booking_submit_button")
                ) {
                    Text("✅ تأكيد الطلب (الدفع نقداً عند الإنجاز)", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
