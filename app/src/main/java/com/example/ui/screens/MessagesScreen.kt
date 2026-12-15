package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.*
import com.example.ui.components.Base64ImageView
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.*

@Composable
fun MessagesScreen(
    uiState: FixihaUiState,
    onSelectThread: (String) -> Unit,
    onSendText: (threadKey: String, text: String) -> Unit,
    onSendPhoto: (threadKey: String, uri: Uri) -> Unit,
    onSendOffer: (orderId: String, amount: Int) -> Unit,
    onRespondOffer: (orderId: String, accept: Boolean) -> Unit
) {
    val threads = remember(uiState.orders, uiState.chats, uiState.currentUser) {
        uiState.myThreads()
    }

    if (threads.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🔒 لا توجد محادثات بعد. تظهر المحادثة هنا بعد أول طلب بينك وبين الطرف الآخر.",
                    color = FixihaMuted,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(28.dp)
                )
            }
        }
        return
    }

    val activeThread = remember(threads, uiState.activeThreadKey) {
        threads.firstOrNull { it.key == uiState.activeThreadKey } ?: threads.first()
    }
    LaunchedEffect(activeThread.key) {
        if (uiState.activeThreadKey != activeThread.key) {
            onSelectThread(activeThread.key)
        }
    }

    val meRole = if (uiState.activeRole == "handyman") "handyman" else "customer"
    val otherName = if (meRole == "handyman") activeThread.customerName else activeThread.handymanName
    val lastOrder = activeThread.orders.first()
    val negotiableOrder = remember(activeThread.orders) {
        activeThread.orders.firstOrNull { it.status in listOf("pending", "accepted", "on_the_way") }
    }
    val messages = uiState.chats[activeThread.key].orEmpty()
    val listState = rememberLazyListState()
    var messageInput by remember { mutableStateOf("") }
    var offerDialogOrder by remember { mutableStateOf<Order?>(null) }
    var fullscreenImage by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSendPhoto(activeThread.key, uri)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Text(
            text = "💬 محادثاتي الخاصة 🔒",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            threads.forEach { t ->
                val label = if (meRole == "handyman") t.customerName else t.handymanName
                FilterChip(
                    selected = t.key == activeThread.key,
                    onClick = { onSelectThread(t.key) },
                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("thread_chip_${t.key}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$otherName 🔒", fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                        Text(
                            text = "${lastOrder.problemTitle} (${lastOrder.id}) • ${activeThread.orders.size} طلب",
                            fontSize = 11.5.sp,
                            color = FixihaMuted
                        )
                    }
                    OrderStatusBadge(lastOrder.status)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FixihaBorder)

                // Price Negotiation Offer Card
                if (negotiableOrder != null) {
                    val hasOffer = negotiableOrder.offerStatus == "pending" && negotiableOrder.offerAmount > 0
                    Surface(
                        color = FixihaAccentSoft.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FixihaAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "💰 سعر الطلب ${negotiableOrder.id}: ${FixihaConstants.formatDzd(negotiableOrder.finalPrice)} دج",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            when {
                                hasOffer && negotiableOrder.offerBy != meRole -> {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "عرض جديد من ${if (negotiableOrder.offerBy == "handyman") "الحرفي" else "الزبون"}: ${FixihaConstants.formatDzd(negotiableOrder.offerAmount)} دج",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = FixihaAccentDark
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { onRespondOffer(negotiableOrder.id, true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = FixihaSuccess),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("offer_accept_button")
                                        ) {
                                            Text("✓ قبول", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onRespondOffer(negotiableOrder.id, false) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FixihaDanger),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("offer_reject_button")
                                        ) {
                                            Text("✕ رفض", fontSize = 12.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = { offerDialogOrder = negotiableOrder },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("offer_counter_button")
                                        ) {
                                            Text("↔ عرض مضاد", fontSize = 12.sp)
                                        }
                                    }
                                }
                                hasOffer -> {
                                    Text(
                                        text = "⏳ عرضك ${FixihaConstants.formatDzd(negotiableOrder.offerAmount)} دج بانتظار رد الطرف الآخر",
                                        fontSize = 12.sp,
                                        color = FixihaMuted,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                else -> {
                                    if (negotiableOrder.offerStatus == "accepted") {
                                        Text(
                                            text = "✓ تم الاتفاق على هذا السعر",
                                            color = FixihaSuccess,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(top = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    FilledTonalButton(
                                        onClick = { offerDialogOrder = negotiableOrder },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("offer_propose_button")
                                    ) {
                                        Text("💬 اقترح سعراً", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Messages List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FixihaSurfaceVariant)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Text(
                                text = "ابدأ المحادثة لتنسيق موعد الزيارة.",
                                color = FixihaMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            )
                        }
                    } else {
                        itemsIndexed(messages) { _, msg ->
                            val isMe = msg.sender == meRole
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.Start else Arrangement.End
                            ) {
                                Surface(
                                    color = if (isMe) FixihaPrimary else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    tonalElevation = if (isMe) 0.dp else 1.dp,
                                    modifier = Modifier.widthIn(max = 260.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        if (msg.img.isNotBlank()) {
                                            Base64ImageView(
                                                dataUrl = msg.img,
                                                contentDescription = "صورة مرسلة",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(150.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { fullscreenImage = msg.img }
                                            )
                                            if (msg.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                                        }
                                        if (msg.text.isNotBlank()) {
                                            Text(
                                                text = msg.text,
                                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = msg.time,
                                            color = if (isMe) Color.White.copy(alpha = 0.75f) else FixihaMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Quick Replies
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "أنا في الطريق إليك الآن 🚗" to "في الطريق 🚗",
                        "هل يمكنك إرسال الموقع الدقيق؟ 📍" to "طلب الموقع 📍",
                        "شكراً جزيلاً على الخدمة الممتازة 👍" to "شكراً لك 👍"
                    ).forEach { (full, chipLabel) ->
                        AssistChip(
                            onClick = { onSendText(activeThread.key, full) },
                            label = { Text(chipLabel, fontSize = 11.5.sp) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FixihaPrimarySoft)
                            .testTag("chat_attach_photo_button")
                    ) {
                        Icon(
                            Icons.Default.AddPhotoAlternate,
                            contentDescription = stringResource(id = R.string.cd_attach_photo),
                            tint = FixihaPrimary
                        )
                    }

                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = { Text("اكتب رسالتك هنا...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    IconButton(
                        onClick = {
                            val txt = messageInput.trim()
                            if (txt.isNotEmpty()) {
                                onSendText(activeThread.key, txt)
                                messageInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FixihaPrimary)
                            .testTag("chat_send_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(id = R.string.cd_send_message),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    offerDialogOrder?.let { ord ->
        var amountInput by remember { mutableStateOf(ord.finalPrice.toString()) }
        Dialog(onDismissRequest = { offerDialogOrder = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💬 اقتراح سعر للطلب ${ord.id}", style = MaterialTheme.typography.titleMedium, color = FixihaPrimary)
                        IconButton(onClick = { offerDialogOrder = null }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "السعر الحالي: ${FixihaConstants.formatDzd(ord.finalPrice)} دج",
                        fontSize = 12.5.sp,
                        color = FixihaMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("اقتراحك (دج)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offer_amount_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val amt = amountInput.trim().toIntOrNull() ?: 0
                            onSendOffer(ord.id, amt)
                            offerDialogOrder = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("offer_send_button")
                    ) {
                        Text("إرسال العرض", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    fullscreenImage?.let { imgData ->
        Dialog(onDismissRequest = { fullscreenImage = null }) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📷 صورة", fontWeight = FontWeight.Bold, color = FixihaPrimary)
                        IconButton(onClick = { fullscreenImage = null }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.cd_close))
                        }
                    }
                    Base64ImageView(
                        dataUrl = imgData,
                        contentDescription = "معاينة الصورة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}
