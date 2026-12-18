package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PosDatabase
import com.example.data.local.SessionStore
import com.example.data.model.ThemeModePreference
import com.example.data.remote.AppsScriptClient
import com.example.data.repository.PosRepository
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.PosBottomBar
import com.example.ui.components.PosSideNavigationRail
import com.example.ui.components.PosTopHeader
import com.example.ui.components.ReceiptModal
import com.example.ui.screens.CashflowScreen
import com.example.ui.screens.CounterBillingScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MenuStockScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.EatAndEarnTheme
import com.example.ui.viewmodel.PosTab
import com.example.ui.viewmodel.PosViewModel
import com.example.util.OrderAlertHelper
import com.example.util.PosFormatters

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = PosDatabase.getInstance(applicationContext)
        val sessionStore = SessionStore(applicationContext)
        val apiClient = AppsScriptClient()
        val repository = PosRepository(
            api = apiClient,
            dao = database.posDao(),
            sessionStore = sessionStore
        )

        setContent {
            val viewModel: PosViewModel = viewModel(
                factory = PosViewModel.Factory(repository)
            )
            EnePosRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun EnePosRoot(viewModel: PosViewModel) {
    val context = LocalContext.current
    val session by viewModel.session.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val apiUrl by viewModel.apiUrl.collectAsStateWithLifecycle()
    val lastSyncMs by viewModel.lastSyncMs.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val cashflowEntries by viewModel.cashflowEntries.collectAsStateWithLifecycle()
    val cashflowSummary by viewModel.cashflowSummary.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingOrdersCount.collectAsStateWithLifecycle()
    val lowStockCount by viewModel.lowStockCount.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val shiftSummary by viewModel.shiftSummary.collectAsStateWithLifecycle()
    val topBuyers by viewModel.topBuyers.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeModePreference.SYSTEM -> systemDark
        ThemeModePreference.LIGHT -> false
        ThemeModePreference.DARK -> true
    }

    val toggleTheme: () -> Unit = {
        val next = if (isDarkTheme) ThemeModePreference.LIGHT else ThemeModePreference.DARK
        viewModel.setThemeMode(next)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Trigger sound + vibration + toast whenever polling detects new incoming Pending orders
    LaunchedEffect(Unit) {
        viewModel.newOrderAlertEvents.collect { newOrderCount ->
            OrderAlertHelper.triggerNewOrderAlert(context, newOrderCount)
        }
    }

    EatAndEarnTheme(darkTheme = isDarkTheme) {
        if (!session.isAuthenticated) {
            LoginScreen(
                lastStaffEmail = session.email,
                isLoading = uiState.isLoggingIn,
                errorMessage = uiState.loginError,
                isDarkTheme = isDarkTheme,
                onToggleTheme = toggleTheme,
                onLogin = viewModel::loginStaff
            )
        } else {
            BackHandler(enabled = uiState.selectedTab != PosTab.ORDERS && uiState.activeReceipt == null) {
                viewModel.selectTab(PosTab.ORDERS)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useSideRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column {
                            PosTopHeader(
                                staffEmail = session.email,
                                lastSyncMs = lastSyncMs,
                                isRefreshing = uiState.isRefreshingOrders || uiState.isRefreshingMenu,
                                isDarkTheme = isDarkTheme,
                                soundAlertsEnabled = uiState.soundAlertsEnabled,
                                pendingSyncCount = pendingSyncCount,
                                onRefresh = { viewModel.refreshAllData(isUserTriggered = true) },
                                onToggleSoundAlerts = viewModel::toggleSoundAlerts,
                                onToggleTheme = toggleTheme,
                                onRetrySyncQueue = viewModel::retryPendingSyncQueue,
                                onLockTerminal = viewModel::lockTerminal,
                                onSwitchStaff = viewModel::switchStaffAccount
                            )
                            AnimatedVisibility(visible = uiState.isOffline) {
                                OfflineStatusBanner(
                                    detail = uiState.offlineDetail,
                                    onRetry = { viewModel.refreshAllData(isUserTriggered = true) }
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useSideRail) {
                            PosBottomBar(
                                selectedTab = uiState.selectedTab,
                                pendingOrdersCount = pendingCount,
                                cartItemCount = billingState.totalItemCount,
                                lowStockCount = lowStockCount,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useSideRail) {
                            PosSideNavigationRail(
                                selectedTab = uiState.selectedTab,
                                pendingOrdersCount = pendingCount,
                                cartItemCount = billingState.totalItemCount,
                                lowStockCount = lowStockCount,
                                onSelectTab = viewModel::selectTab
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (uiState.selectedTab) {
                                PosTab.ORDERS -> OrdersScreen(
                                    orders = orders,
                                    selectedFilter = uiState.selectedOrderFilter,
                                    isRefreshing = uiState.isRefreshingOrders,
                                    updatingOrderIds = uiState.updatingOrderIds,
                                    newOrdersAlertCount = uiState.newOrdersAlertCount,
                                    onSelectFilter = viewModel::selectOrderStatusFilter,
                                    onRefresh = { viewModel.refreshOrdersOnly(silent = false) },
                                    onDismissNewOrderAlert = viewModel::dismissNewOrdersAlert,
                                    onUpdateStatus = viewModel::updateOrderStatus,
                                    onOpenReceipt = viewModel::openReceiptForExistingOrder
                                )

                                PosTab.NEW_BILL -> CounterBillingScreen(
                                    menuItems = menuItems,
                                    customers = customers,
                                    billingState = billingState,
                                    onSelectCategory = viewModel::selectBillingCategory,
                                    onSearchChange = viewModel::updateBillingSearch,
                                    onAddItem = viewModel::addItemToCart,
                                    onDecrementItem = viewModel::decrementCartItem,
                                    onClearCart = viewModel::clearCart,
                                    onOrderTypeChange = viewModel::updateOrderType,
                                    onPaymentMethodChange = viewModel::updatePaymentMethod,
                                    onCustomerNameChange = viewModel::updateCustomerName,
                                    onCustomerPhoneChange = viewModel::updateCustomerPhone,
                                    onSelectCustomer = viewModel::applyMatchedCustomer,
                                    onKitchenNoteChange = viewModel::updateKitchenNote,
                                    onDeliveryFeeChange = viewModel::updateDeliveryFee,
                                    onDiscountChange = viewModel::updateDiscount,
                                    onSubmitSale = viewModel::submitCounterOrder,
                                    onRefreshMenu = { viewModel.refreshAllData(isUserTriggered = true) }
                                )

                                PosTab.CASHFLOW -> CashflowScreen(
                                    entries = cashflowEntries,
                                    summary = cashflowSummary,
                                    dateFilter = uiState.cashflowDateFilter,
                                    customDateMs = uiState.cashflowCustomDateMs,
                                    pendingSyncCount = pendingSyncCount,
                                    onSelectDateFilter = viewModel::selectCashflowDateFilter,
                                    onRecordEntry = viewModel::recordCashflowEntry,
                                    onDeleteLocalEntry = viewModel::deleteLocalCashflowEntry,
                                    onRetrySyncQueue = viewModel::retryPendingSyncQueue
                                )

                                PosTab.MENU_STOCK -> MenuStockScreen(
                                    subTab = uiState.menuSubTab,
                                    menuItems = menuItems,
                                    inventoryItems = inventoryItems,
                                    menuSearchQuery = uiState.menuSearchQuery,
                                    inventorySearchQuery = uiState.inventorySearchQuery,
                                    inventoryLowStockOnly = uiState.inventoryLowStockOnly,
                                    lowStockCount = lowStockCount,
                                    isRefreshing = uiState.isRefreshingMenu,
                                    updatingMenuIds = uiState.updatingMenuIds,
                                    onSelectSubTab = viewModel::selectMenuSubTab,
                                    onMenuSearchChange = viewModel::updateMenuSearchQuery,
                                    onInventorySearchChange = viewModel::updateInventorySearchQuery,
                                    onToggleLowStockFilter = viewModel::toggleInventoryLowStockOnly,
                                    onRefresh = { viewModel.refreshAllData(isUserTriggered = true) },
                                    onSaveMenuItem = viewModel::saveMenuItem,
                                    onDeleteMenuItem = viewModel::deleteMenuItem,
                                    onToggleStockQuick = viewModel::toggleMenuStockQuick,
                                    onAdjustInventory = viewModel::adjustInventoryQuantity,
                                    onEditInventory = viewModel::updateInventoryThresholdAndQty,
                                    onAddStandaloneInventory = viewModel::addStandaloneInventoryItem
                                )

                                PosTab.REPORTS -> ReportsScreen(
                                    subTab = uiState.reportsSubTab,
                                    selectedFilter = uiState.selectedReportFilter,
                                    customDateMs = uiState.reportCustomDateMs,
                                    summary = shiftSummary,
                                    buyers = topBuyers,
                                    buyerSearchQuery = uiState.buyerSearchQuery,
                                    buyerSortMode = uiState.buyerSortMode,
                                    staffEmail = session.email,
                                    onSelectSubTab = viewModel::selectReportsSubTab,
                                    onSelectFilter = viewModel::selectReportDateFilter,
                                    onBuyerSearchChange = viewModel::updateBuyerSearchQuery,
                                    onBuyerSortChange = viewModel::selectBuyerSortMode
                                )
                            }
                        }
                    }
                }
            }

            // Full-screen Thermal Receipt Modal Overlay
            uiState.activeReceipt?.let { receipt ->
                ReceiptModal(
                    receipt = receipt,
                    onCloseNewOrder = { viewModel.closeReceiptModal() }
                )
            }
        }

        // App Update Dialog — ONLY when latestVersionCode > installedVersionCode
        val updateConfig = uiState.pendingUpdateConfig
        if (updateConfig != null && (updateConfig.forceUpdate || !uiState.updateDismissedThisSession)) {
            AppUpdateDialog(
                config = updateConfig,
                onUpdateNow = { url -> PosFormatters.openExternalUrl(context, url) },
                onLater = viewModel::dismissOptionalUpdate
            )
        }
    }
}
