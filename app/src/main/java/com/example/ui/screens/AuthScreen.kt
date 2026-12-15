package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CloudConnectionStatus
import com.example.data.FixihaConstants
import com.example.data.FixihaUiState
import com.example.ui.components.DropdownSelectorField
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    uiState: FixihaUiState,
    onSelectAuthTab: (String) -> Unit,
    onLogin: (phone: String, password: String) -> Unit,
    onRegisterCustomer: (name: String, phone: String, pass: String, wilaya: String, baladiya: String) -> Unit,
    onRegisterHandyman: (name: String, phone: String, pass: String, specId: String, price: String, wilaya: String, baladiya: String) -> Unit,
    onOpenCloudSetup: () -> Unit
) {
    var loginPhone by remember { mutableStateOf("") }
    var loginPass by remember { mutableStateOf("") }
    var loginPassVisible by remember { mutableStateOf(false) }

    var custName by remember { mutableStateOf("") }
    var custPhone by remember { mutableStateOf("") }
    var custPass by remember { mutableStateOf("") }
    var custWilaya by remember { mutableStateOf("قسنطينة") }
    var custBaladiya by remember { mutableStateOf("") }

    var hmName by remember { mutableStateOf("") }
    var hmPhone by remember { mutableStateOf("") }
    var hmPass by remember { mutableStateOf("") }
    var hmSpec by remember { mutableStateOf("plumbing") }
    var hmPrice by remember { mutableStateOf("1500") }
    var hmWilaya by remember { mutableStateOf("قسنطينة") }
    var hmBaladiya by remember { mutableStateOf("") }

    val wilayaOptions = remember {
        FixihaConstants.WILAYAS.keys.map { it to it }
    }
    val specOptions = remember {
        FixihaConstants.CATEGORIES.filter { it.id != "all" }.map { it.id to "${it.icon} ${it.name}" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FixihaPrimary, FixihaPrimaryLight, FixihaBg, FixihaBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Image(
                painter = painterResource(id = R.drawable.fixiha_logo),
                contentDescription = stringResource(id = R.string.cd_logo),
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.5.dp, FixihaGold, RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Fixiha • فيكسيها",
                color = Color.White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "منصة الصيانة المنزلية والحرفيين الموثوقين في الجزائر 🇩🇿",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Sub tabs
                    Surface(
                        color = Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            AuthTabPill(
                                title = stringResource(id = R.string.tab_login),
                                active = uiState.authTab == "login",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_login"),
                                onClick = { onSelectAuthTab("login") }
                            )
                            AuthTabPill(
                                title = stringResource(id = R.string.tab_register_customer),
                                active = uiState.authTab == "register_customer",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_customer"),
                                onClick = { onSelectAuthTab("register_customer") }
                            )
                            AuthTabPill(
                                title = stringResource(id = R.string.tab_register_handyman),
                                active = uiState.authTab == "register_handyman",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_handyman"),
                                onClick = { onSelectAuthTab("register_handyman") }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    when (uiState.authTab) {
                        "login" -> {
                            OutlinedTextField(
                                value = loginPhone,
                                onValueChange = { loginPhone = it },
                                label = { Text("📱 رقم الهاتف") },
                                placeholder = { Text("05XXXXXXXX") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_phone_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = loginPass,
                                onValueChange = { loginPass = it },
                                label = { Text("🔒 كلمة المرور") },
                                placeholder = { Text("أدخل كلمة المرور") },
                                singleLine = true,
                                visualTransformation = if (loginPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { loginPassVisible = !loginPassVisible }) {
                                        Icon(
                                            imageVector = if (loginPassVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "إظهار كلمة المرور"
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { onLogin(loginPhone, loginPass) },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("login_submit_button")
                            ) {
                                Text("🚀 تسجيل الدخول", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                        }

                        "register_customer" -> {
                            OutlinedTextField(
                                value = custName,
                                onValueChange = { custName = it },
                                label = { Text("الاسم الكامل") },
                                placeholder = { Text("مثال: أحمد بن محمد") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_customer_name")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = custPhone,
                                onValueChange = { custPhone = it },
                                label = { Text("رقم الهاتف (الجزائر)") },
                                placeholder = { Text("05XXXXXXXX") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_customer_phone")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = custPass,
                                onValueChange = { custPass = it },
                                label = { Text("كلمة المرور") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_customer_pass")
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DropdownSelectorField(
                                    label = "الولاية",
                                    selectedValue = custWilaya,
                                    options = wilayaOptions,
                                    onSelect = { custWilaya = it },
                                    modifier = Modifier.weight(1f),
                                    testTag = "register_customer_wilaya"
                                )
                                OutlinedTextField(
                                    value = custBaladiya,
                                    onValueChange = { custBaladiya = it },
                                    label = { Text("البلدية") },
                                    placeholder = { Text("اسم البلدية") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_customer_baladiya")
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    onRegisterCustomer(custName, custPhone, custPass, custWilaya, custBaladiya)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("register_customer_submit")
                            ) {
                                Text("✅ إنشاء حساب زبون والدخول", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        else -> {
                            OutlinedTextField(
                                value = hmName,
                                onValueChange = { hmName = it },
                                label = { Text("الاسم الكامل للحرفي") },
                                placeholder = { Text("مثال: بلال مرابط") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_hm_name")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = hmPhone,
                                onValueChange = { hmPhone = it },
                                label = { Text("رقم الهاتف") },
                                placeholder = { Text("06XXXXXXXX") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_hm_phone")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = hmPass,
                                onValueChange = { hmPass = it },
                                label = { Text("كلمة المرور") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_hm_pass")
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DropdownSelectorField(
                                    label = "التخصص",
                                    selectedValue = hmSpec,
                                    options = specOptions,
                                    onSelect = { hmSpec = it },
                                    modifier = Modifier.weight(1.1f),
                                    testTag = "register_hm_spec"
                                )
                                OutlinedTextField(
                                    value = hmPrice,
                                    onValueChange = { hmPrice = it },
                                    label = { Text("سعر الكشف (دج)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("register_hm_price")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DropdownSelectorField(
                                    label = "الولاية",
                                    selectedValue = hmWilaya,
                                    options = wilayaOptions,
                                    onSelect = { hmWilaya = it },
                                    modifier = Modifier.weight(1f),
                                    testTag = "register_hm_wilaya"
                                )
                                OutlinedTextField(
                                    value = hmBaladiya,
                                    onValueChange = { hmBaladiya = it },
                                    label = { Text("البلدية") },
                                    placeholder = { Text("اسم البلدية") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("register_hm_baladiya")
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    onRegisterHandyman(hmName, hmPhone, hmPass, hmSpec, hmPrice, hmWilaya, hmBaladiya)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FixihaAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("register_hm_submit")
                            ) {
                                Text("🔧 إنشاء حساب حرفي والدخول", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onOpenCloudSetup,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = FixihaPrimarySoft,
                    contentColor = FixihaPrimary
                ),
                modifier = Modifier.testTag("auth_cloud_status_button")
            ) {
                val icon = when (uiState.cloudStatus) {
                    CloudConnectionStatus.CONNECTED -> "🟢"
                    CloudConnectionStatus.ERROR -> "🔴"
                    CloudConnectionStatus.CONNECTING -> "🟡"
                    CloudConnectionStatus.DISCONNECTED -> "⚪"
                }
                Text("$icon ${uiState.cloudLabel}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AuthTabPill(
    title: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) Color.White else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 42.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
            Text(
                text = title,
                color = if (active) FixihaPrimary else FixihaMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
