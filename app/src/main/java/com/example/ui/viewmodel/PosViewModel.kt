package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ApiConfig
import com.example.data.model.AppUpdateConfig
import com.example.data.model.BuyerSortMode
import com.example.data.model.CartItem
import com.example.data.model.CashflowEntry
import com.example.data.model.CashflowEntryType
import com.example.data.model.CashflowSummary
import com.example.data.model.CustomerAnalytics
import com.example.data.model.CustomerRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.MenuItemDraft
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PosOrder
import com.example.data.model.ReceiptData
import com.example.data.model.ReceiptLineItem
import com.example.data.model.ReportDateFilter
import com.example.data.model.ShiftSummary
import com.example.data.model.StaffSession
import com.example.data.model.ThemeModePreference
import com.example.data.repository.PosRepository
import com.example.util.PosFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PosTab(val route: String, val label: String) {
    ORDERS("orders", "Orders"),
    NEW_BILL("new_bill", "New Bill"),
    CASHFLOW("cashflow", "Cashflow"),
    MENU_STOCK("menu_stock", "Menu"),
    REPORTS("reports", "Reports")
}

enum class MenuSubTab(val label: String) {
    MENU_CRUD("Menu CRUD"),
    INVENTORY("Inventory & Stock")
}

enum class ReportsSubTab(val label: String) {
    SHIFT_CLOSING("Shift Closing"),
    TOP_BUYERS("Top Buyers")
}

data class BillingFormState(
    val cart: List<CartItem> = emptyList(),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val orderType: OrderType = OrderType.DINE_IN,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val customerName: String = "",
    val customerPhone: String = "",
    val matchedCustomer: CustomerRecord? = null,
    val kitchenNote: String = "",
    val deliveryFeeText: String = "",
    val discountText: String = "",
    val isSubmitting: Boolean = false
) {
    val subtotal: Double get() = cart.sumOf { it.lineTotal }
    val deliveryFee: Double get() = deliveryFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discount: Double get() = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val grandTotal: Double get() = (subtotal + deliveryFee - discount).coerceAtLeast(0.0)
    val totalItemCount: Int get() = cart.sumOf { it.quantity }
}

data class PosUiState(
    val selectedTab: PosTab = PosTab.ORDERS,
    val menuSubTab: MenuSubTab = MenuSubTab.MENU_CRUD,
    val reportsSubTab: ReportsSubTab = ReportsSubTab.SHIFT_CLOSING,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val isOffline: Boolean = false,
    val offlineDetail: String = "",
    val isRefreshingOrders: Boolean = false,
    val isRefreshingMenu: Boolean = false,
    val selectedOrderFilter: OrderStatus? = null,
    val updatingOrderIds: Set<String> = emptySet(),
    val newOrdersAlertCount: Int = 0,
    val soundAlertsEnabled: Boolean = true,
    val menuSearchQuery: String = "",
    val inventorySearchQuery: String = "",
    val inventoryLowStockOnly: Boolean = false,
    val updatingMenuIds: Set<String> = emptySet(),
    val cashflowDateFilter: ReportDateFilter = ReportDateFilter.TODAY,
    val cashflowCustomDateMs: Long? = null,
    val selectedReportFilter: ReportDateFilter = ReportDateFilter.TODAY,
    val reportCustomDateMs: Long? = null,
    val buyerSearchQuery: String = "",
    val buyerSortMode: BuyerSortMode = BuyerSortMode.TOP_SPEND,
    val activeReceipt: ReceiptData? = null,
    val pendingUpdateConfig: AppUpdateConfig? = null,
    val updateDismissedThisSession: Boolean = false
)

class PosViewModel(
    private val repository: PosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PosUiState())
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    private val _billingState = MutableStateFlow(BillingFormState())
    val billingState: StateFlow<BillingFormState> = _billingState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    // Triggers audible + haptic + toast alert when new Pending orders arrive
    private val _newOrderAlertEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val newOrderAlertEvents: SharedFlow<Int> = _newOrderAlertEvents.asSharedFlow()

    val session: StateFlow<StaffSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, StaffSession())

    val themeMode: StateFlow<ThemeModePreference> = repository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeModePreference.DARK)

    val apiUrl: StateFlow<String> = repository.apiUrlFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ApiConfig.API_URL)

    val lastSyncMs: StateFlow<Long> = repository.lastSyncFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val orders: StateFlow<List<PosOrder>> = repository.ordersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuItems: StateFlow<List<MenuItem>> = repository.menuFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customers: StateFlow<List<CustomerRecord>> = repository.customersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cashflowEntries: StateFlow<List<CashflowEntry>> = repository.cashflowFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val inventoryItems: StateFlow<List<InventoryItem>> = repository.inventoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val pendingOrdersCount: StateFlow<Int> = orders
        .combine(_uiState) { list, _ -> list.count { it.status == OrderStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val lowStockCount: StateFlow<Int> = inventoryItems
        .combine(_uiState) { items, _ -> items.count { it.isLowStock || it.isOutOfStock } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val cashflowSummary: StateFlow<CashflowSummary> =
        combine(orders, cashflowEntries, _uiState) { allOrders, ledger, state ->
            computeCashflowSummary(
                allOrders = allOrders,
                ledger = ledger,
                filter = state.cashflowDateFilter,
                customDateMs = state.cashflowCustomDateMs
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            CashflowSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, emptyMap())
        )

    val shiftSummary: StateFlow<ShiftSummary> =
        combine(orders, cashflowEntries, _uiState) { allOrders, ledger, state ->
            computeShiftSummary(
                allOrders = allOrders,
                ledger = ledger,
                filter = state.selectedReportFilter,
                customDateMs = state.reportCustomDateMs
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            ShiftSummary(
                0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
                0, 0, 0, 0, 0.0, 0, 0.0, 0, 0.0,
                0, 0.0, 0, 0.0, 0.0, 0.0, emptyMap()
            )
        )

    val topBuyers: StateFlow<List<CustomerAnalytics>> =
        combine(customers, orders, _uiState) { users, allOrders, state ->
            computeTopBuyers(
                users = users,
                orders = allOrders,
                query = state.buyerSearchQuery,
                sortMode = state.buyerSortMode
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var autoRefreshJob: Job? = null
    private var knownPendingOrderIds: Set<String> = emptySet()
    private var hasCompletedInitialOrderLoad = false

    init {
        viewModelScope.launch {
            session.collectLatest { staff ->
                if (staff.isAuthenticated) {
                    refreshAllData(isUserTriggered = false)
                    checkForAppUpdate()
                    startPeriodicAutoRefresh()
                } else {
                    autoRefreshJob?.cancel()
                    checkForAppUpdate()
                }
            }
        }
    }

    // --- Navigation & Preferences ---

    fun selectTab(tab: PosTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == PosTab.ORDERS) {
            dismissNewOrdersAlert()
        }
    }

    fun selectMenuSubTab(subTab: MenuSubTab) {
        _uiState.update { it.copy(menuSubTab = subTab) }
    }

    fun selectReportsSubTab(subTab: ReportsSubTab) {
        _uiState.update { it.copy(reportsSubTab = subTab) }
    }

    fun toggleSoundAlerts() {
        _uiState.update { it.copy(soundAlertsEnabled = !it.soundAlertsEnabled) }
    }

    fun setThemeMode(mode: ThemeModePreference) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun saveApiUrlOverride(url: String) {
        viewModelScope.launch {
            repository.setApiUrlOverride(url)
            _uiState.update { it.copy(loginError = null, isOffline = false, offlineDetail = "") }
            emitSnackbar("Apps Script URL saved")
            checkForAppUpdate()
            if (session.value.isAuthenticated) {
                refreshAllData(isUserTriggered = true)
            }
        }
    }

    // --- Staff Auth & Session Lock ---

    fun loginStaff(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(loginError = "Enter both Staff Email/ID and Password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginError = null) }
            val result = repository.loginStaff(email, password)
            result.onSuccess { admin ->
                _uiState.update { it.copy(isLoggingIn = false, loginError = null, isOffline = false) }
                emitSnackbar("Welcome, ${admin.email}")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoggingIn = false,
                        loginError = err.message ?: "Unable to verify staff credentials."
                    )
                }
            }
        }
    }

    fun lockTerminal() {
        viewModelScope.launch {
            autoRefreshJob?.cancel()
            repository.lockSession()
            _uiState.update { it.copy(activeReceipt = null, loginError = null) }
        }
    }

    fun switchStaffAccount() {
        viewModelScope.launch {
            autoRefreshJob?.cancel()
            repository.clearSession()
            _uiState.update { it.copy(activeReceipt = null, loginError = null) }
        }
    }

    // --- App Update Checker ---

    fun checkForAppUpdate() {
        viewModelScope.launch {
            repository.checkAppUpdate().onSuccess { config ->
                if (config != null && config.latestVersionCode > BuildConfig.VERSION_CODE) {
                    _uiState.update { it.copy(pendingUpdateConfig = config) }
                } else {
                    _uiState.update { it.copy(pendingUpdateConfig = null) }
                }
            }
        }
    }

    fun dismissOptionalUpdate() {
        val current = _uiState.value.pendingUpdateConfig
        if (current != null && !current.forceUpdate) {
            _uiState.update { it.copy(updateDismissedThisSession = true) }
        }
    }

    // --- Data Sync & Polling ---

    private fun startPeriodicAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(ApiConfig.AUTO_REFRESH_INTERVAL_MS)
                refreshOrdersOnly(silent = true)
            }
        }
    }

    fun refreshAllData(isUserTriggered: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingOrders = true, isRefreshingMenu = true) }
            val ordersDeferred = async { repository.refreshOrders() }
            val menuDeferred = async { repository.refreshMenu() }
            val usersDeferred = async { repository.refreshUsers() }

            val ordersRes = ordersDeferred.await()
            val menuRes = menuDeferred.await()
            usersDeferred.await()

            ordersRes.onSuccess { fetched -> detectNewIncomingOrders(fetched) }

            val anySuccess = ordersRes.isSuccess || menuRes.isSuccess
            val firstError = ordersRes.exceptionOrNull() ?: menuRes.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isRefreshingOrders = false,
                    isRefreshingMenu = false,
                    isOffline = !anySuccess && firstError != null,
                    offlineDetail = if (!anySuccess) firstError?.message.orEmpty() else ""
                )
            }

            if (isUserTriggered) {
                if (anySuccess) {
                    emitSnackbar("Synced Orders, Ledger, Menu & Customers")
                } else {
                    emitSnackbar(firstError?.message ?: "Offline — showing cached POS data")
                }
            }
        }
    }

    fun refreshOrdersOnly(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshingOrders = true) }
            }
            val result = repository.refreshOrders()
            result.onSuccess { fetched ->
                detectNewIncomingOrders(fetched)
                _uiState.update {
                    it.copy(isRefreshingOrders = false, isOffline = false, offlineDetail = "")
                }
                if (!silent) emitSnackbar("Orders queue updated")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isRefreshingOrders = false, isOffline = true, offlineDetail = err.message.orEmpty())
                }
                if (!silent) emitSnackbar("Offline — showing cached orders")
            }
        }
    }

    fun retryPendingSyncQueue() {
        viewModelScope.launch {
            val (synced, remaining) = repository.retryPendingSyncQueue()
            when {
                synced > 0 && remaining == 0 -> emitSnackbar("Synced $synced queued admin action(s) to Sheets!")
                synced > 0 -> emitSnackbar("Synced $synced action(s); $remaining still waiting on Code.gs")
                remaining > 0 -> emitSnackbar("$remaining action(s) still queued (add handlers in Code.gs or check internet)")
                else -> emitSnackbar("All admin actions are already synced")
            }
        }
    }

    private fun detectNewIncomingOrders(fetched: List<PosOrder>) {
        val currentPendingIds = fetched
            .filter { it.status == OrderStatus.PENDING }
            .map { it.orderId }
            .toSet()

        if (hasCompletedInitialOrderLoad) {
            val newlyArrived = currentPendingIds - knownPendingOrderIds
            if (newlyArrived.isNotEmpty()) {
                _uiState.update { it.copy(newOrdersAlertCount = it.newOrdersAlertCount + newlyArrived.size) }
                if (_uiState.value.soundAlertsEnabled) {
                    _newOrderAlertEvents.tryEmit(newlyArrived.size)
                }
            }
        }
        knownPendingOrderIds = currentPendingIds
        hasCompletedInitialOrderLoad = true
    }

    fun dismissNewOrdersAlert() {
        _uiState.update { it.copy(newOrdersAlertCount = 0) }
    }

    fun selectOrderStatusFilter(status: OrderStatus?) {
        _uiState.update { it.copy(selectedOrderFilter = status) }
    }

    fun updateOrderStatus(order: PosOrder, newStatus: OrderStatus) {
        viewModelScope.launch {
            _uiState.update { it.copy(updatingOrderIds = it.updatingOrderIds + order.orderId) }
            val result = repository.updateOrderStatus(order.orderId, newStatus)
            _uiState.update { it.copy(updatingOrderIds = it.updatingOrderIds - order.orderId) }
            result.onSuccess { msg ->
                _uiState.update { it.copy(isOffline = false, offlineDetail = "") }
                emitSnackbar(msg)
            }.onFailure { err ->
                _uiState.update { it.copy(isOffline = true, offlineDetail = err.message.orEmpty()) }
                emitSnackbar(err.message ?: "Failed to update order status")
            }
        }
    }

    fun openReceiptForExistingOrder(order: PosOrder) {
        val receipt = ReceiptData(
            orderId = order.orderId,
            customerId = order.customerId,
            timestamp = PosFormatters.formatDisplayTime(order.timestamp, order.sortEpochMs),
            orderType = order.orderType,
            customerName = order.customerName,
            customerPhone = order.customerPhone,
            paymentMethod = order.paymentMethod,
            items = emptyList(),
            itemsSummaryFallback = order.itemsSummary,
            kitchenNote = "",
            subtotal = order.amount,
            deliveryFee = 0.0,
            discount = 0.0,
            grandTotal = order.amount
        )
        _uiState.update { it.copy(activeReceipt = receipt) }
    }

    // --- Counter Billing ---

    fun selectBillingCategory(category: String) {
        _billingState.update { it.copy(selectedCategory = category) }
    }

    fun updateBillingSearch(query: String) {
        _billingState.update { it.copy(searchQuery = query) }
    }

    fun addItemToCart(item: MenuItem) {
        if (!item.inStock) {
            emitSnackbar("${item.name} is currently Sold Out")
            return
        }
        _billingState.update { state ->
            val existing = state.cart.find { it.menuItem.id == item.id }
            val updated = if (existing != null) {
                state.cart.map {
                    if (it.menuItem.id == item.id) it.copy(quantity = it.quantity + 1) else it
                }
            } else {
                state.cart + CartItem(item, 1)
            }
            state.copy(cart = updated)
        }
    }

    fun decrementCartItem(itemId: String) {
        _billingState.update { state ->
            val updated = state.cart.mapNotNull { cartItem ->
                if (cartItem.menuItem.id == itemId) {
                    if (cartItem.quantity > 1) cartItem.copy(quantity = cartItem.quantity - 1) else null
                } else {
                    cartItem
                }
            }
            state.copy(cart = updated)
        }
    }

    fun clearCart() {
        _billingState.update { BillingFormState(selectedCategory = it.selectedCategory) }
    }

    fun updateOrderType(orderType: OrderType) {
        _billingState.update { state ->
            val newFee = if (orderType != OrderType.DELIVERY) "" else state.deliveryFeeText
            state.copy(orderType = orderType, deliveryFeeText = newFee)
        }
    }

    fun updatePaymentMethod(method: PaymentMethod) {
        _billingState.update { it.copy(paymentMethod = method) }
    }

    fun updateCustomerName(name: String) {
        _billingState.update { it.copy(customerName = name) }
    }

    fun updateCustomerPhone(phone: String) {
        val matched = customers.value.firstOrNull { PosFormatters.phonesMatch(it.phone, phone) }
        _billingState.update { state ->
            state.copy(
                customerPhone = phone,
                matchedCustomer = matched,
                customerName = if (matched != null && state.customerName.isBlank()) matched.name else state.customerName
            )
        }
    }

    fun applyMatchedCustomer(customer: CustomerRecord) {
        _billingState.update {
            it.copy(customerName = customer.name, customerPhone = customer.phone, matchedCustomer = customer)
        }
    }

    fun updateKitchenNote(note: String) {
        _billingState.update { it.copy(kitchenNote = note) }
    }

    fun updateDeliveryFee(value: String) {
        _billingState.update { it.copy(deliveryFeeText = value.filter { c -> c.isDigit() || c == '.' }) }
    }

    fun updateDiscount(value: String) {
        _billingState.update { it.copy(discountText = value.filter { c -> c.isDigit() || c == '.' }) }
    }

    fun submitCounterOrder() {
        val form = _billingState.value
        if (form.cart.isEmpty()) {
            emitSnackbar("Add at least one item to create a bill")
            return
        }
        viewModelScope.launch {
            _billingState.update { it.copy(isSubmitting = true) }

            val itemsDescription = buildString {
                append(form.cart.joinToString(", ") { "${it.quantity}x ${it.menuItem.name}" })
                if (form.kitchenNote.isNotBlank()) {
                    append(" [Note: ").append(form.kitchenNote.trim()).append("]")
                }
                if (form.deliveryFee > 0.0) {
                    append(" (+Del: ").append(PosFormatters.formatPkr(form.deliveryFee)).append(")")
                }
                if (form.discount > 0.0) {
                    append(" (-Disc: ").append(PosFormatters.formatPkr(form.discount)).append(")")
                }
            }

            val resolvedCustomerId = form.matchedCustomer?.id.orEmpty()
            val resolvedName = form.customerName.trim()
                .ifBlank { form.matchedCustomer?.name.orEmpty() }
                .ifBlank { "Walk-in Customer" }

            val result = repository.submitCounterSale(
                customerId = resolvedCustomerId,
                orderType = form.orderType,
                customerName = resolvedName,
                customerPhone = form.customerPhone.trim(),
                itemsOrDescription = itemsDescription,
                paymentMethod = form.paymentMethod,
                amount = form.grandTotal,
                soldCartItems = form.cart,
                status = OrderStatus.PENDING
            )

            _billingState.update { it.copy(isSubmitting = false) }

            result.onSuccess { saleResp ->
                val receipt = ReceiptData(
                    orderId = saleResp.orderId,
                    customerId = saleResp.customerId,
                    timestamp = PosFormatters.formatCurrentTimestamp(),
                    orderType = form.orderType,
                    customerName = resolvedName,
                    customerPhone = form.customerPhone.trim(),
                    paymentMethod = form.paymentMethod,
                    items = form.cart.map {
                        ReceiptLineItem(
                            name = it.menuItem.name,
                            quantity = it.quantity,
                            unitPrice = it.menuItem.price,
                            lineTotal = it.lineTotal
                        )
                    },
                    itemsSummaryFallback = itemsDescription,
                    kitchenNote = form.kitchenNote.trim(),
                    subtotal = form.subtotal,
                    deliveryFee = form.deliveryFee,
                    discount = form.discount,
                    grandTotal = form.grandTotal
                )
                _uiState.update { it.copy(activeReceipt = receipt, isOffline = false, offlineDetail = "") }
                clearCart()
                emitSnackbar(saleResp.message)
                refreshOrdersOnly(silent = true)
            }.onFailure { err ->
                _uiState.update { it.copy(isOffline = true, offlineDetail = err.message.orEmpty()) }
                emitSnackbar(err.message ?: "Failed to save order. Check internet connection.")
            }
        }
    }

    fun closeReceiptModal() {
        _uiState.update { it.copy(activeReceipt = null) }
    }

    // --- Cashflow & Expense Ledger ---

    fun selectCashflowDateFilter(filter: ReportDateFilter, customDateMs: Long? = null) {
        _uiState.update {
            it.copy(
                cashflowDateFilter = filter,
                cashflowCustomDateMs = if (filter == ReportDateFilter.CUSTOM) {
                    customDateMs ?: it.cashflowCustomDateMs ?: System.currentTimeMillis()
                } else {
                    it.cashflowCustomDateMs
                }
            )
        }
    }

    fun recordCashflowEntry(
        entryType: CashflowEntryType,
        category: String,
        paymentMethod: PaymentMethod,
        note: String,
        amount: Double
    ) {
        if (amount <= 0.0) {
            emitSnackbar("Enter an amount greater than Rs. 0")
            return
        }
        viewModelScope.launch {
            val outcome = repository.recordCashflowEntry(
                entryType = entryType,
                category = category,
                paymentMethod = paymentMethod,
                note = note,
                amount = amount,
                recordedBy = session.value.email.ifBlank { "Admin" }
            )
            emitSnackbar(outcome.message)
        }
    }

    fun deleteLocalCashflowEntry(entry: CashflowEntry) {
        viewModelScope.launch {
            repository.deleteLocalCashflowEntry(entry.id)
            emitSnackbar("Entry removed from local ledger")
        }
    }

    // --- Menu CRUD & Inventory Management ---

    fun updateMenuSearchQuery(query: String) {
        _uiState.update { it.copy(menuSearchQuery = query) }
    }

    fun updateInventorySearchQuery(query: String) {
        _uiState.update { it.copy(inventorySearchQuery = query) }
    }

    fun toggleInventoryLowStockOnly() {
        _uiState.update { it.copy(inventoryLowStockOnly = !it.inventoryLowStockOnly) }
    }

    fun saveMenuItem(draft: MenuItemDraft, isEdit: Boolean) {
        if (draft.name.isBlank() || draft.price <= 0.0) {
            emitSnackbar("Enter a valid item name and price (PKR)")
            return
        }
        viewModelScope.launch {
            val outcome = if (isEdit) {
                repository.updateMenuItem(draft)
            } else {
                repository.addMenuItem(draft)
            }
            emitSnackbar(outcome.message)
        }
    }

    fun deleteMenuItem(item: MenuItem) {
        viewModelScope.launch {
            val outcome = repository.deleteMenuItem(item)
            emitSnackbar(outcome.message)
        }
    }

    fun toggleMenuStockQuick(item: MenuItem, newInStock: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(updatingMenuIds = it.updatingMenuIds + item.id) }
            val linkedInv = inventoryItems.value.firstOrNull { it.menuItemId == item.id }
            val targetInv = linkedInv ?: InventoryItem(
                id = "INV-${item.id}",
                menuItemId = item.id,
                name = item.name,
                category = item.category,
                unit = "pcs",
                quantity = if (newInStock) item.stockQuantity.coerceAtLeast(1) else 0,
                lowStockThreshold = item.lowStockThreshold,
                inStock = newInStock,
                lastUpdatedMs = System.currentTimeMillis()
            )
            val nextQty = if (newInStock && targetInv.quantity <= 0) 10 else targetInv.quantity
            val outcome = repository.updateInventoryStock(
                item = targetInv,
                newQuantity = nextQty,
                newInStock = newInStock,
                reason = if (newInStock) "Marked In Stock" else "Marked Sold Out"
            )
            _uiState.update { it.copy(updatingMenuIds = it.updatingMenuIds - item.id) }
            emitSnackbar(outcome.message)
        }
    }

    fun adjustInventoryQuantity(item: InventoryItem, delta: Int, reason: String) {
        viewModelScope.launch {
            val nextQty = (item.quantity + delta).coerceAtLeast(0)
            val nextInStock = nextQty > 0
            val outcome = repository.updateInventoryStock(
                item = item,
                newQuantity = nextQty,
                newInStock = nextInStock,
                reason = reason
            )
            emitSnackbar(outcome.message)
        }
    }

    fun updateInventoryThresholdAndQty(
        item: InventoryItem,
        newQty: Int,
        newThreshold: Int,
        newInStock: Boolean
    ) {
        viewModelScope.launch {
            val outcome = repository.updateInventoryStock(
                item = item,
                newQuantity = newQty,
                newInStock = newInStock,
                newLowThreshold = newThreshold,
                reason = "Manual Inventory Adjustment"
            )
            emitSnackbar(outcome.message)
        }
    }

    fun addStandaloneInventoryItem(
        name: String,
        category: String,
        unit: String,
        quantity: Int,
        lowStockThreshold: Int
    ) {
        if (name.isBlank()) {
            emitSnackbar("Enter an inventory item name")
            return
        }
        viewModelScope.launch {
            val outcome = repository.addStandaloneInventoryItem(name, category, unit, quantity, lowStockThreshold)
            emitSnackbar(outcome.message)
        }
    }

    // --- Reports & Top Buyers ---

    fun selectReportDateFilter(filter: ReportDateFilter, customDateMs: Long? = null) {
        _uiState.update {
            it.copy(
                selectedReportFilter = filter,
                reportCustomDateMs = if (filter == ReportDateFilter.CUSTOM) {
                    customDateMs ?: it.reportCustomDateMs ?: System.currentTimeMillis()
                } else {
                    it.reportCustomDateMs
                }
            )
        }
    }

    fun updateBuyerSearchQuery(query: String) {
        _uiState.update { it.copy(buyerSearchQuery = query) }
    }

    fun selectBuyerSortMode(mode: BuyerSortMode) {
        _uiState.update { it.copy(buyerSortMode = mode) }
    }

    private fun computeCashflowSummary(
        allOrders: List<PosOrder>,
        ledger: List<CashflowEntry>,
        filter: ReportDateFilter,
        customDateMs: Long?
    ): CashflowSummary {
        val validSales = allOrders.filter {
            it.status != OrderStatus.CANCELLED &&
                PosFormatters.matchesDateFilter(it.sortEpochMs, filter, customDateMs)
        }
        val filteredLedger = ledger.filter {
            PosFormatters.matchesDateFilter(it.epochMs, filter, customDateMs)
        }

        val cashSales = validSales.filter { !it.paymentMethod.isDigital }.sumOf { it.amount }
        val digitalSales = validSales.filter { it.paymentMethod.isDigital }.sumOf { it.amount }

        val cashInManualCash = filteredLedger
            .filter { it.entryType == CashflowEntryType.CASH_IN && !it.paymentMethod.isDigital }
            .sumOf { it.amount }
        val cashInManualDigital = filteredLedger
            .filter { it.entryType == CashflowEntryType.CASH_IN && it.paymentMethod.isDigital }
            .sumOf { it.amount }

        val cashOutCash = filteredLedger
            .filter { it.entryType == CashflowEntryType.EXPENSE && !it.paymentMethod.isDigital }
            .sumOf { it.amount }
        val cashOutDigital = filteredLedger
            .filter { it.entryType == CashflowEntryType.EXPENSE && it.paymentMethod.isDigital }
            .sumOf { it.amount }

        val totalSalesIn = cashSales + digitalSales
        val manualCashIn = cashInManualCash + cashInManualDigital
        val totalCashOut = cashOutCash + cashOutDigital
        val cashInHand = cashSales + cashInManualCash - cashOutCash
        val digitalBalance = digitalSales + cashInManualDigital - cashOutDigital

        val byCategory = filteredLedger
            .filter { it.entryType == CashflowEntryType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        return CashflowSummary(
            totalSalesIn = totalSalesIn,
            manualCashIn = manualCashIn,
            totalCashOut = totalCashOut,
            cashInHand = cashInHand,
            digitalBalance = digitalBalance,
            netCashflow = totalSalesIn + manualCashIn - totalCashOut,
            cashOutByCategory = byCategory
        )
    }

    private fun computeShiftSummary(
        allOrders: List<PosOrder>,
        ledger: List<CashflowEntry>,
        filter: ReportDateFilter,
        customDateMs: Long?
    ): ShiftSummary {
        val filteredOrders = allOrders.filter {
            PosFormatters.matchesDateFilter(it.sortEpochMs, filter, customDateMs)
        }
        val nonCancelled = filteredOrders.filter { it.status != OrderStatus.CANCELLED }
        val cashflow = computeCashflowSummary(allOrders, ledger, filter, customDateMs)

        val delivered = filteredOrders.count { it.status == OrderStatus.DELIVERED }
        val cancelled = filteredOrders.count { it.status == OrderStatus.CANCELLED }
        val active = filteredOrders.size - delivered - cancelled

        val deliveryList = nonCancelled.filter { it.orderType == OrderType.DELIVERY }
        val takeawayList = nonCancelled.filter { it.orderType == OrderType.TAKEAWAY }
        val dineInList = nonCancelled.filter { it.orderType == OrderType.DINE_IN }

        val cashList = nonCancelled.filter { it.paymentMethod == PaymentMethod.CASH }
        val digitalList = nonCancelled.filter { it.paymentMethod.isDigital }
        val bankList = nonCancelled.filter { it.paymentMethod == PaymentMethod.BANK_RAAST }
        val walletList = nonCancelled.filter { it.paymentMethod == PaymentMethod.WALLET }

        return ShiftSummary(
            totalOrders = filteredOrders.size,
            totalRevenue = nonCancelled.sumOf { it.amount },
            totalExpenses = cashflow.totalCashOut,
            manualCashIn = cashflow.manualCashIn,
            netCash = cashflow.netCashflow,
            cashInHand = cashflow.cashInHand,
            digitalBalance = cashflow.digitalBalance,
            deliveredCount = delivered,
            cancelledCount = cancelled,
            activeCount = active,
            deliveryOrders = deliveryList.size,
            deliveryRevenue = deliveryList.sumOf { it.amount },
            takeawayOrders = takeawayList.size,
            takeawayRevenue = takeawayList.sumOf { it.amount },
            dineInOrders = dineInList.size,
            dineInRevenue = dineInList.sumOf { it.amount },
            cashOrders = cashList.size,
            cashRevenue = cashList.sumOf { it.amount },
            digitalOrders = digitalList.size,
            digitalRevenue = digitalList.sumOf { it.amount },
            bankRaastRevenue = bankList.sumOf { it.amount },
            walletRevenue = walletList.sumOf { it.amount },
            expensesByCategory = cashflow.cashOutByCategory
        )
    }

    private fun computeTopBuyers(
        users: List<CustomerRecord>,
        orders: List<PosOrder>,
        query: String,
        sortMode: BuyerSortMode
    ): List<CustomerAnalytics> {
        val validOrders = orders.filter { it.status != OrderStatus.CANCELLED }
        val usersById = users.associateBy { it.id.trim().uppercase() }

        class Acc(
            var customerId: String,
            var name: String,
            var phone: String,
            var city: String,
            var totalSpend: Double = 0.0,
            var orderCount: Int = 0,
            var lastEpoch: Long = 0L,
            var lastTs: String = "",
            val typeCounts: MutableMap<OrderType, Int> = mutableMapOf()
        )

        val buckets = linkedMapOf<String, Acc>()

        // Seed with registered Users so customers appear even with 0 orders if searched
        users.forEach { user ->
            val key = user.id.trim().uppercase().ifBlank { PosFormatters.normalizePhoneDigits(user.phone) }
            if (key.isNotBlank()) {
                buckets[key] = Acc(
                    customerId = user.id,
                    name = user.name,
                    phone = user.phone,
                    city = user.city
                )
            }
        }

        validOrders.forEach { order ->
            val normId = order.customerId.trim().uppercase()
            val normPhone = PosFormatters.normalizePhoneDigits(order.customerPhone)
            val matchedUser = usersById[normId] ?: users.firstOrNull {
                normPhone.length >= 7 && PosFormatters.phonesMatch(it.phone, order.customerPhone)
            }

            val key = when {
                matchedUser != null -> matchedUser.id.trim().uppercase()
                normId.isNotBlank() -> normId
                normPhone.length >= 7 -> "PH-$normPhone"
                else -> "NAME-${order.customerName.trim().lowercase()}"
            }

            val acc = buckets.getOrPut(key) {
                Acc(
                    customerId = matchedUser?.id ?: order.customerId,
                    name = matchedUser?.name?.ifBlank { order.customerName } ?: order.customerName,
                    phone = matchedUser?.phone?.ifBlank { order.customerPhone } ?: order.customerPhone,
                    city = matchedUser?.city.orEmpty()
                )
            }

            if (acc.phone.isBlank() && order.customerPhone.isNotBlank()) acc.phone = order.customerPhone
            if (acc.name == "Walk-in Customer" && order.customerName.isNotBlank()) acc.name = order.customerName
            acc.totalSpend += order.amount
            acc.orderCount += 1
            if (order.sortEpochMs >= acc.lastEpoch) {
                acc.lastEpoch = order.sortEpochMs
                acc.lastTs = PosFormatters.formatDisplayTime(order.timestamp, order.sortEpochMs)
            }
            acc.typeCounts[order.orderType] = (acc.typeCounts[order.orderType] ?: 0) + 1
        }

        val q = query.trim().lowercase()
        val sorted = buckets.values
            .filter { it.orderCount > 0 || q.isNotEmpty() }
            .filter {
                q.isEmpty() ||
                    it.name.lowercase().contains(q) ||
                    it.customerId.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.city.lowercase().contains(q)
            }
            .sortedWith(
                when (sortMode) {
                    BuyerSortMode.TOP_SPEND -> compareByDescending<Acc> { it.totalSpend }.thenByDescending { it.orderCount }
                    BuyerSortMode.MOST_ORDERS -> compareByDescending<Acc> { it.orderCount }.thenByDescending { it.totalSpend }
                    BuyerSortMode.MOST_RECENT -> compareByDescending<Acc> { it.lastEpoch }.thenByDescending { it.totalSpend }
                }
            )

        return sorted.mapIndexed { index, acc ->
            val preferred = acc.typeCounts.maxByOrNull { it.value }?.key ?: OrderType.DINE_IN
            CustomerAnalytics(
                rank = index + 1,
                customerId = acc.customerId,
                name = acc.name.ifBlank { "Walk-in Customer" },
                phone = acc.phone,
                city = acc.city,
                totalSpend = acc.totalSpend,
                orderCount = acc.orderCount,
                lastOrderTimestamp = acc.lastTs.ifBlank { "No orders yet" },
                lastOrderEpochMs = acc.lastEpoch,
                preferredOrderType = preferred
            )
        }
    }

    private fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    class Factory(private val repository: PosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(repository) as T
        }
    }
}
