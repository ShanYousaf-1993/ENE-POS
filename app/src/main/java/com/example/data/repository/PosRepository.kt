package com.example.data.repository

import com.example.data.local.CashflowEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.InventoryEntity
import com.example.data.local.MenuEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PendingActionEntity
import com.example.data.local.PosDao
import com.example.data.local.SessionStore
import com.example.data.model.AppUpdateConfig
import com.example.data.model.CartItem
import com.example.data.model.CashflowEntry
import com.example.data.model.CashflowEntryType
import com.example.data.model.CustomerRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.MenuItemDraft
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PosOrder
import com.example.data.model.StaffSession
import com.example.data.model.SyncStatus
import com.example.data.model.ThemeModePreference
import com.example.data.remote.AdminLoginResult
import com.example.data.remote.AppsScriptClient
import com.example.data.remote.SaleSubmitResponse
import com.example.util.PosFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class OptimisticSyncOutcome(
    val syncedRemote: Boolean,
    val message: String
)

class PosRepository(
    private val api: AppsScriptClient,
    private val dao: PosDao,
    private val sessionStore: SessionStore
) {
    val ordersFlow: Flow<List<PosOrder>> = dao.observeOrders().map { list ->
        list.map { it.toDomain() }
    }

    val menuFlow: Flow<List<MenuItem>> = dao.observeMenu().map { list ->
        list.map { it.toDomain() }
    }

    val customersFlow: Flow<List<CustomerRecord>> = dao.observeCustomers().map { list ->
        list.map { it.toDomain() }
    }

    val cashflowFlow: Flow<List<CashflowEntry>> = dao.observeCashflow().map { list ->
        list.map { it.toDomain() }
    }

    val inventoryFlow: Flow<List<InventoryItem>> = dao.observeInventory().map { list ->
        list.map { it.toDomain() }
    }

    val pendingSyncCountFlow: Flow<Int> = dao.observePendingActions().map { it.size }

    val sessionFlow: Flow<StaffSession> = sessionStore.sessionFlow
    val themeModeFlow: Flow<ThemeModePreference> = sessionStore.themeModeFlow
    val apiUrlFlow: Flow<String> = sessionStore.apiUrlFlow
    val lastSyncFlow: Flow<Long> = sessionStore.lastSyncFlow

    suspend fun loginStaff(email: String, password: String): Result<AdminLoginResult> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val result = api.adminLogin(baseUrl, email, password)
            sessionStore.saveSession(result.email, result.status)
            result
        }
    }

    suspend fun lockSession() = sessionStore.lockSession()

    suspend fun clearSession() = sessionStore.clearSession()

    suspend fun setThemeMode(mode: ThemeModePreference) = sessionStore.setThemeMode(mode)

    suspend fun setApiUrlOverride(url: String) = sessionStore.setApiUrlOverride(url)

    suspend fun refreshOrders(): Result<List<PosOrder>> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val bundle = api.fetchTransactions(baseUrl)
            dao.replaceOrders(bundle.orders.map { OrderEntity.fromDomain(it) })
            dao.replaceSyncedCashflow(bundle.ledgerEntries.map { CashflowEntity.fromDomain(it) })
            sessionStore.recordLastSync(System.currentTimeMillis())
            bundle.orders
        }
    }

    suspend fun refreshMenu(): Result<List<MenuItem>> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val remoteMenu = api.fetchMenu(baseUrl)
            val existingMenuMap = dao.getMenuSnapshot().associateBy { it.id }
            val existingInvMap = dao.getInventorySnapshot().associateBy { it.menuItemId ?: it.id }
            val pendingActions = dao.getPendingActionsSnapshot()
            val locallyDeletedIds = pendingActions
                .filter { it.actionName == "deleteMenuItem" }
                .map { it.targetId }
                .toSet()
            val locallyModifiedIds = pendingActions
                .filter { it.actionName in setOf("addMenuItem", "updateMenuItem", "updateInventory") }
                .map { it.targetId }
                .toSet()

            val mergedMenu = remoteMenu
                .filterNot { locallyDeletedIds.contains(it.id) }
                .map { remote ->
                    val local = existingMenuMap[remote.id]
                    if (local != null && locallyModifiedIds.contains(remote.id)) {
                        local
                    } else {
                        val preservedQty = existingInvMap[remote.id]?.quantity ?: local?.stockQuantity ?: remote.stockQuantity
                        val preservedThreshold = existingInvMap[remote.id]?.lowStockThreshold ?: local?.lowStockThreshold ?: remote.lowStockThreshold
                        MenuEntity.fromDomain(
                            remote.copy(
                                stockQuantity = preservedQty,
                                lowStockThreshold = preservedThreshold
                            )
                        )
                    }
                }
                .toMutableList()

            // Keep newly added local items that haven't synced to Google Sheets yet
            val remoteIds = remoteMenu.map { it.id }.toSet()
            existingMenuMap.values
                .filter { !remoteIds.contains(it.id) && locallyModifiedIds.contains(it.id) }
                .forEach { mergedMenu.add(it) }

            dao.replaceMenu(mergedMenu)

            // Sync linked inventory records for every menu item
            val nowMs = System.currentTimeMillis()
            val syncedInventory = mergedMenu.map { menuEntity ->
                val existingInv = existingInvMap[menuEntity.id]
                InventoryEntity(
                    id = existingInv?.id ?: "INV-${menuEntity.id}",
                    menuItemId = menuEntity.id,
                    name = menuEntity.name,
                    category = menuEntity.category,
                    unit = existingInv?.unit ?: "pcs",
                    quantity = existingInv?.quantity ?: menuEntity.stockQuantity,
                    lowStockThreshold = existingInv?.lowStockThreshold ?: menuEntity.lowStockThreshold,
                    inStock = menuEntity.inStock,
                    lastUpdatedMs = existingInv?.lastUpdatedMs ?: nowMs,
                    syncStatus = existingInv?.syncStatus ?: SyncStatus.SYNCED.name
                )
            }
            if (syncedInventory.isNotEmpty()) {
                dao.insertInventory(syncedInventory)
            }

            mergedMenu.map { it.toDomain() }
        }
    }

    suspend fun refreshUsers(): Result<List<CustomerRecord>> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val remoteUsers = api.fetchUsers(baseUrl)
            dao.replaceCustomers(remoteUsers.map { CustomerEntity.fromDomain(it) })
            remoteUsers
        }
    }

    suspend fun checkAppUpdate(): Result<AppUpdateConfig?> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            api.fetchAppConfig(baseUrl)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<String> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val message = api.updateOrderStatus(baseUrl, orderId, newStatus)
            dao.updateOrderStatusLocal(orderId, newStatus.sheetValue)
            message
        }
    }

    suspend fun submitCounterSale(
        customerId: String,
        orderType: OrderType,
        customerName: String,
        customerPhone: String,
        itemsOrDescription: String,
        paymentMethod: PaymentMethod,
        amount: Double,
        soldCartItems: List<CartItem>,
        status: OrderStatus = OrderStatus.PENDING
    ): Result<SaleSubmitResponse> {
        return runCatching {
            val baseUrl = sessionStore.getActiveApiUrl()
            val customerInfoCombined = buildString {
                append(customerName.ifBlank { "Walk-in Customer" })
                if (customerPhone.isNotBlank()) {
                    append(" (").append(customerPhone.trim()).append(")")
                }
            }
            val response = api.submitCounterSale(
                baseUrl = baseUrl,
                customerId = customerId,
                orderType = orderType,
                customerOrCategory = customerInfoCombined,
                itemsOrDescription = itemsOrDescription,
                paymentMethod = paymentMethod,
                amount = amount,
                status = status
            )
            val nowMs = System.currentTimeMillis()
            dao.upsertOrder(
                OrderEntity(
                    orderId = response.orderId,
                    customerId = response.customerId,
                    timestamp = PosFormatters.formatCurrentTimestamp(),
                    type = "Sale",
                    orderType = orderType.sheetValue,
                    customerInfoRaw = customerInfoCombined,
                    customerName = customerName.ifBlank { "Walk-in Customer" },
                    customerPhone = customerPhone.trim(),
                    itemsSummary = itemsOrDescription,
                    paymentModeRaw = paymentMethod.sheetValue,
                    amount = amount,
                    status = status.sheetValue,
                    sortEpochMs = nowMs
                )
            )
            // Optimistically deduct sold quantities from linked local inventory
            if (soldCartItems.isNotEmpty()) {
                val invMap = dao.getInventorySnapshot().associateBy { it.menuItemId }
                soldCartItems.forEach { cartLine ->
                    val inv = invMap[cartLine.menuItem.id]
                    if (inv != null) {
                        val nextQty = (inv.quantity - cartLine.quantity).coerceAtLeast(0)
                        val nextInStock = nextQty > 0
                        dao.upsertInventory(
                            inv.copy(
                                quantity = nextQty,
                                inStock = nextInStock,
                                lastUpdatedMs = nowMs
                            )
                        )
                        dao.updateMenuStockQtyLocal(cartLine.menuItem.id, nextQty, nextInStock)
                    }
                }
            }
            response
        }
    }

    // --- Cash In / Cash Out / Expense Ledger (Optimistic + Sync Queue) ---

    suspend fun recordCashflowEntry(
        entryType: CashflowEntryType,
        category: String,
        paymentMethod: PaymentMethod,
        note: String,
        amount: Double,
        recordedBy: String
    ): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        val prefix = if (entryType == CashflowEntryType.CASH_IN) "IN" else "EXP"
        val entry = CashflowEntry(
            id = "ENE-$prefix-${nowMs % 100000}",
            entryType = entryType,
            category = category,
            paymentMethod = paymentMethod,
            note = note.trim(),
            amount = amount,
            timestamp = PosFormatters.formatCurrentTimestamp(),
            epochMs = nowMs,
            recordedBy = recordedBy,
            syncStatus = SyncStatus.PENDING_LOCAL
        )
        // Save locally first so UI updates immediately
        dao.upsertCashflow(CashflowEntity.fromDomain(entry))

        val baseUrl = sessionStore.getActiveApiUrl()
        val payload = api.buildAddExpensePayload(entry)
        val remoteRes = api.postAdminActionPayload(baseUrl, payload)

        return if (remoteRes.isSuccess) {
            dao.upsertCashflow(CashflowEntity.fromDomain(entry.copy(syncStatus = SyncStatus.SYNCED)))
            OptimisticSyncOutcome(true, "${entryType.label} synced to Google Sheets")
        } else {
            val err = remoteRes.exceptionOrNull()?.message.orEmpty()
            dao.enqueuePendingAction(
                PendingActionEntity(
                    actionName = "addExpense",
                    targetId = entry.id,
                    payloadJson = payload.toString(),
                    createdAtMs = nowMs,
                    lastError = err
                )
            )
            OptimisticSyncOutcome(false, "${entryType.label} saved locally (queued for Code.gs sync)")
        }
    }

    suspend fun deleteLocalCashflowEntry(id: String) {
        dao.deleteCashflowById(id)
    }

    // --- Full Menu CRUD (Add / Edit / Delete with Optimistic Queue) ---

    suspend fun addMenuItem(draft: MenuItemDraft): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        val generatedId = draft.id.ifBlank { "ENE-M${(nowMs % 9000) + 1000}" }
        val item = MenuItem(
            id = generatedId,
            name = draft.name.trim(),
            category = draft.category.trim().ifBlank { "Specials" },
            price = draft.price,
            description = draft.description.trim(),
            imageUrl = draft.imageUrl.trim(),
            isDeal = draft.isDeal,
            inStock = draft.inStock,
            stockQuantity = draft.stockQuantity.coerceAtLeast(0),
            lowStockThreshold = draft.lowStockThreshold.coerceAtLeast(1)
        )
        dao.upsertMenuItem(MenuEntity.fromDomain(item))
        dao.upsertInventory(
            InventoryEntity(
                id = "INV-${item.id}",
                menuItemId = item.id,
                name = item.name,
                category = item.category,
                unit = "pcs",
                quantity = item.stockQuantity,
                lowStockThreshold = item.lowStockThreshold,
                inStock = item.inStock,
                lastUpdatedMs = nowMs,
                syncStatus = SyncStatus.PENDING_LOCAL.name
            )
        )

        val baseUrl = sessionStore.getActiveApiUrl()
        val payload = api.buildMenuItemPayload("addMenuItem", item)
        val remoteRes = api.postAdminActionPayload(baseUrl, payload)
        return if (remoteRes.isSuccess) {
            OptimisticSyncOutcome(true, "${item.name} added to live Menu")
        } else {
            dao.enqueuePendingAction(
                PendingActionEntity(
                    actionName = "addMenuItem",
                    targetId = item.id,
                    payloadJson = payload.toString(),
                    createdAtMs = nowMs,
                    lastError = remoteRes.exceptionOrNull()?.message.orEmpty()
                )
            )
            OptimisticSyncOutcome(false, "${item.name} added locally (queued for Code.gs addMenuItem)")
        }
    }

    suspend fun updateMenuItem(draft: MenuItemDraft): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        val item = MenuItem(
            id = draft.id,
            name = draft.name.trim(),
            category = draft.category.trim().ifBlank { "Specials" },
            price = draft.price,
            description = draft.description.trim(),
            imageUrl = draft.imageUrl.trim(),
            isDeal = draft.isDeal,
            inStock = draft.inStock,
            stockQuantity = draft.stockQuantity.coerceAtLeast(0),
            lowStockThreshold = draft.lowStockThreshold.coerceAtLeast(1)
        )
        dao.upsertMenuItem(MenuEntity.fromDomain(item))
        val existingInv = dao.getInventorySnapshot().firstOrNull { it.menuItemId == item.id }
        if (existingInv != null) {
            dao.upsertInventory(
                existingInv.copy(
                    name = item.name,
                    category = item.category,
                    quantity = item.stockQuantity,
                    lowStockThreshold = item.lowStockThreshold,
                    inStock = item.inStock,
                    lastUpdatedMs = nowMs
                )
            )
        }

        val baseUrl = sessionStore.getActiveApiUrl()
        val payload = api.buildMenuItemPayload("updateMenuItem", item)
        val remoteRes = api.postAdminActionPayload(baseUrl, payload)
        return if (remoteRes.isSuccess) {
            OptimisticSyncOutcome(true, "${item.name} updated in live Menu")
        } else {
            dao.enqueuePendingAction(
                PendingActionEntity(
                    actionName = "updateMenuItem",
                    targetId = item.id,
                    payloadJson = payload.toString(),
                    createdAtMs = nowMs,
                    lastError = remoteRes.exceptionOrNull()?.message.orEmpty()
                )
            )
            OptimisticSyncOutcome(false, "${item.name} updated locally (queued for Code.gs updateMenuItem)")
        }
    }

    suspend fun deleteMenuItem(item: MenuItem): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        dao.deleteMenuItemLocal(item.id)
        dao.deleteInventoryById("INV-${item.id}")

        val baseUrl = sessionStore.getActiveApiUrl()
        val payload = api.buildDeleteMenuItemPayload(item.id)
        val remoteRes = api.postAdminActionPayload(baseUrl, payload)
        return if (remoteRes.isSuccess) {
            OptimisticSyncOutcome(true, "${item.name} removed from Menu")
        } else {
            dao.enqueuePendingAction(
                PendingActionEntity(
                    actionName = "deleteMenuItem",
                    targetId = item.id,
                    payloadJson = payload.toString(),
                    createdAtMs = nowMs,
                    lastError = remoteRes.exceptionOrNull()?.message.orEmpty()
                )
            )
            OptimisticSyncOutcome(false, "${item.name} deleted locally (queued for Code.gs deleteMenuItem)")
        }
    }

    // --- Stock & Inventory Management (Restock / Deduct / Toggle / Add Raw Stock) ---

    suspend fun updateInventoryStock(
        item: InventoryItem,
        newQuantity: Int,
        newInStock: Boolean,
        newLowThreshold: Int = item.lowStockThreshold,
        reason: String
    ): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        val safeQty = newQuantity.coerceAtLeast(0)
        val delta = safeQty - item.quantity
        val updated = item.copy(
            quantity = safeQty,
            lowStockThreshold = newLowThreshold.coerceAtLeast(1),
            inStock = newInStock,
            lastUpdatedMs = nowMs,
            syncStatus = SyncStatus.PENDING_LOCAL
        )
        dao.upsertInventory(InventoryEntity.fromDomain(updated))
        item.menuItemId?.let { menuId ->
            dao.updateMenuStockQtyLocal(menuId, safeQty, newInStock)
        }

        val baseUrl = sessionStore.getActiveApiUrl()
        val payload = api.buildUpdateInventoryPayload(updated, delta, reason)
        val remoteRes = api.postAdminActionPayload(baseUrl, payload)
        return if (remoteRes.isSuccess) {
            dao.upsertInventory(InventoryEntity.fromDomain(updated.copy(syncStatus = SyncStatus.SYNCED)))
            OptimisticSyncOutcome(true, "${item.name} inventory synced")
        } else {
            dao.enqueuePendingAction(
                PendingActionEntity(
                    actionName = "updateInventory",
                    targetId = item.menuItemId ?: item.id,
                    payloadJson = payload.toString(),
                    createdAtMs = nowMs,
                    lastError = remoteRes.exceptionOrNull()?.message.orEmpty()
                )
            )
            OptimisticSyncOutcome(false, "${item.name} stock updated locally (queued for Code.gs)")
        }
    }

    suspend fun addStandaloneInventoryItem(
        name: String,
        category: String,
        unit: String,
        quantity: Int,
        lowStockThreshold: Int
    ): OptimisticSyncOutcome {
        val nowMs = System.currentTimeMillis()
        val item = InventoryItem(
            id = "RAW-${(nowMs % 9000) + 1000}",
            menuItemId = null,
            name = name.trim(),
            category = category.trim().ifBlank { "Kitchen Stock" },
            unit = unit.trim().ifBlank { "kg" },
            quantity = quantity.coerceAtLeast(0),
            lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
            inStock = quantity > 0,
            lastUpdatedMs = nowMs,
            syncStatus = SyncStatus.PENDING_LOCAL
        )
        return updateInventoryStock(
            item = item,
            newQuantity = item.quantity,
            newInStock = item.inStock,
            newLowThreshold = item.lowStockThreshold,
            reason = "Initial Stock Added"
        )
    }

    suspend fun retryPendingSyncQueue(): Pair<Int, Int> {
        val pending = dao.getPendingActionsSnapshot()
        if (pending.isEmpty()) return 0 to 0
        val baseUrl = sessionStore.getActiveApiUrl()
        var synced = 0
        var remaining = 0
        pending.forEach { action ->
            val res = api.replayRawPayloadJson(baseUrl, action.payloadJson)
            if (res.isSuccess) {
                dao.removePendingAction(action.queueId)
                synced++
            } else {
                dao.updatePendingActionError(action.queueId, res.exceptionOrNull()?.message.orEmpty())
                remaining++
            }
        }
        return synced to remaining
    }
}
