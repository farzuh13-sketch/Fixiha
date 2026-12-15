package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FixihaViewModel
import com.example.data.Handyman
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.FixihaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FixihaTheme {
                FixihaRootApp()
            }
        }
    }
}

@Composable
fun FixihaRootApp(vm: FixihaViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCloudDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var profileHandyman by remember { mutableStateOf<Handyman?>(null) }
    var bookingTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            vm.clearToast()
        }
    }

    if (uiState.isAuthenticated && uiState.tab != "home") {
        BackHandler { vm.setTab("home") }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!uiState.isAuthenticated || uiState.currentUser == null) {
                AuthScreen(
                    uiState = uiState,
                    onSelectAuthTab = vm::setAuthTab,
                    onLogin = vm::login,
                    onRegisterCustomer = vm::registerCustomer,
                    onRegisterHandyman = vm::registerHandyman,
                    onOpenCloudSetup = { showCloudDialog = true }
                )
            } else {
                val user = uiState.currentUser!!
                val unreadCount = uiState.notifications.count { it.unread }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        FixihaTopBar(
                            user = user,
                            cloudStatus = uiState.cloudStatus,
                            isSyncing = uiState.isSyncing,
                            unreadCount = unreadCount,
                            onLogoClick = { vm.setTab("home") },
                            onOpenCloud = { showCloudDialog = true },
                            onSync = { vm.syncFromCloud(manual = true) },
                            onOpenNotifications = {
                                vm.markNotificationsRead()
                                showNotificationsDialog = true
                            },
                            onLogout = vm::logout
                        )
                    },
                    bottomBar = {
                        FixihaBottomNav(
                            role = uiState.activeRole,
                            currentTab = uiState.tab,
                            onSelectTab = vm::setTab
                        )
                    }
                ) { bodyPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bodyPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize()
                        ) {
                            when (uiState.activeRole) {
                                "handyman" -> when (uiState.tab) {
                                    "orders" -> HandymanOrdersScreen(
                                        uiState = uiState,
                                        onSelectSubTab = vm::setHandymanTab,
                                        onUpdateOrderStatus = vm::updateOrderStatus,
                                        onOpenChat = vm::openOrderChat
                                    )
                                    "messages" -> MessagesScreen(
                                        uiState = uiState,
                                        onSelectThread = vm::setActiveThread,
                                        onSendText = { key, txt -> vm.sendChatMessage(key, text = txt) },
                                        onSendPhoto = vm::sendChatPhoto,
                                        onSendOffer = vm::sendOffer,
                                        onRespondOffer = vm::respondOffer
                                    )
                                    "profile" -> HandymanProfileScreen(
                                        uiState = uiState,
                                        onSaveProfile = vm::saveHandymanProfile,
                                        onAddPortfolioPhoto = vm::addPortfolioPhoto
                                    )
                                    else -> HandymanHomeScreen(
                                        uiState = uiState,
                                        onToggleAvailability = vm::toggleHandymanAvailability,
                                        onUpdateOrderStatus = vm::updateOrderStatus,
                                        onOpenChat = vm::openOrderChat,
                                        onSubmitSettlement = vm::submitSettlement,
                                        onShowToast = vm::showToast
                                    )
                                }

                                "developer" -> DeveloperPortalScreen(
                                    uiState = uiState,
                                    onSync = { vm.syncFromCloud(manual = true) },
                                    onOpenCloudSetup = { showCloudDialog = true },
                                    onSetUserRole = vm::setUserRole,
                                    onSavePaymentSettings = vm::savePaymentSettings,
                                    onReviewSettlement = vm::reviewSettlement,
                                    onResetWallet = vm::resetWallet,
                                    onTogglePromoActive = vm::togglePromoActive,
                                    onExportBackupJson = vm::exportBackupJson,
                                    onClearLocalCache = vm::clearLocalCache
                                )

                                "admin" -> AdminPortalScreen(
                                    uiState = uiState,
                                    onSelectTab = vm::setTab,
                                    onOpenCloudSetup = { showCloudDialog = true },
                                    onApproveHandyman = vm::approveHandyman,
                                    onRevokeHandyman = vm::revokeHandyman,
                                    onTogglePlan = vm::toggleHandymanPlan,
                                    onReviewSettlement = vm::reviewSettlement,
                                    onResetWallet = vm::resetWallet,
                                    onCreatePromo = vm::createPromoCode,
                                    onDeletePromo = vm::deletePromoCode,
                                    onResolveWarranty = vm::resolveWarranty
                                )

                                else -> when (uiState.tab) {
                                    "orders" -> CustomerOrdersScreen(
                                        uiState = uiState,
                                        onOpenBooking = { bookingTarget = null to null },
                                        onOpenChat = vm::openOrderChat,
                                        onCancelOrder = vm::cancelOrder,
                                        onSubmitReview = vm::submitReview,
                                        onSubmitWarranty = vm::submitWarranty
                                    )
                                    "messages" -> MessagesScreen(
                                        uiState = uiState,
                                        onSelectThread = vm::setActiveThread,
                                        onSendText = { key, txt -> vm.sendChatMessage(key, text = txt) },
                                        onSendPhoto = vm::sendChatPhoto,
                                        onSendOffer = vm::sendOffer,
                                        onRespondOffer = vm::respondOffer
                                    )
                                    "profile" -> CustomerProfileScreen(
                                        uiState = uiState,
                                        onOpenCloudSetup = { showCloudDialog = true },
                                        onLogout = vm::logout,
                                        onToggleFavorite = vm::toggleFavorite,
                                        onOpenHandymanProfile = { profileHandyman = it },
                                        onOpenBooking = { hmId -> bookingTarget = hmId to null }
                                    )
                                    else -> CustomerHomeScreen(
                                        uiState = uiState,
                                        onSelectTab = vm::setTab,
                                        onSearchChange = vm::setSearchQuery,
                                        onToggleViewMode = {
                                            vm.setViewMode(if (uiState.viewMode == "list") "map" else "list")
                                        },
                                        onSelectWilaya = vm::setWilaya,
                                        onSelectBaladiya = vm::setBaladiya,
                                        onToggleOnlyAvailable = vm::toggleOnlyAvailable,
                                        onSetSortBy = vm::setSortBy,
                                        onToggleMaxPrice = vm::toggleMaxPriceFilter,
                                        onSelectCategory = vm::setCategory,
                                        onToggleFavorite = vm::toggleFavorite,
                                        onOpenHandymanProfile = { profileHandyman = it },
                                        onOpenBooking = { hmId, probId ->
                                            val approvedCount = uiState.handymen.count {
                                                it.approved && !com.example.data.FixihaConstants.isLocked(it)
                                            }
                                            if (approvedCount == 0) {
                                                vm.showToast("لا يوجد حرفيون متاحون حالياً — سجل حساب حرفي أولاً ليظهر هنا")
                                            } else {
                                                bookingTarget = hmId to probId
                                            }
                                        },
                                        onRequestLocation = { vm.captureGpsLocation() },
                                        onShowToast = vm::showToast
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    profileHandyman?.let { hm ->
        HandymanProfileDialog(
            handyman = hm,
            onDismiss = { profileHandyman = null },
            onBook = { selected -> bookingTarget = selected.id to null }
        )
    }

    bookingTarget?.let { (hmId, probId) ->
        BookingDialog(
            uiState = uiState,
            initialHandymanId = hmId,
            initialProblemId = probId,
            onCompressPhoto = { uri -> vm.compressUri(uri) },
            onRequestGps = { cb -> vm.captureGpsLocation(cb) },
            onSubmit = vm::submitBooking,
            onDismiss = { bookingTarget = null }
        )
    }

    if (showCloudDialog) {
        CloudSetupDialog(
            currentConfig = uiState.cloudConfig,
            onDismiss = { showCloudDialog = false },
            onApply = vm::applyCloudConfig,
            onShowToast = vm::showToast
        )
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            notifications = uiState.notifications,
            onDismiss = { showNotificationsDialog = false }
        )
    }
}
