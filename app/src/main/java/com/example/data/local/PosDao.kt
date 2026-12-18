package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {
    // --- Orders ---
    @Query("SELECT * FROM cached_orders ORDER BY sortEpochMs DESC, orderId DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Query("UPDATE cached_orders SET status = :status WHERE orderId = :orderId")
    suspend fun updateOrderStatusLocal(orderId: String, status: String)

    @Query("DELETE FROM cached_orders")
    suspend fun clearOrders()

    @Transaction
    suspend fun replaceOrders(orders: List<OrderEntity>) {
        clearOrders()
        insertOrders(orders)
    }

    // --- Menu ---
    @Query("SELECT * FROM cached_menu ORDER BY isDeal DESC, category ASC, name ASC")
    fun observeMenu(): Flow<List<MenuEntity>>

    @Query("SELECT * FROM cached_menu")
    suspend fun getMenuSnapshot(): List<MenuEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenu(items: List<MenuEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuEntity)

    @Query("DELETE FROM cached_menu WHERE id = :id")
    suspend fun deleteMenuItemLocal(id: String)

    @Query("UPDATE cached_menu SET inStock = :inStock WHERE id = :id")
    suspend fun updateMenuStockLocal(id: String, inStock: Boolean)

    @Query("UPDATE cached_menu SET stockQuantity = :qty, inStock = :inStock WHERE id = :id")
    suspend fun updateMenuStockQtyLocal(id: String, qty: Int, inStock: Boolean)

    @Query("UPDATE cached_menu SET price = :price WHERE id = :id")
    suspend fun updateMenuPriceLocal(id: String, price: Double)

    @Query("DELETE FROM cached_menu")
    suspend fun clearMenu()

    @Transaction
    suspend fun replaceMenu(items: List<MenuEntity>) {
        clearMenu()
        insertMenu(items)
    }

    // --- Customers ---
    @Query("SELECT * FROM cached_customers ORDER BY name ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Query("DELETE FROM cached_customers")
    suspend fun clearCustomers()

    @Transaction
    suspend fun replaceCustomers(customers: List<CustomerEntity>) {
        clearCustomers()
        insertCustomers(customers)
    }

    // --- Cashflow / Expenses ---
    @Query("SELECT * FROM cached_cashflow ORDER BY epochMs DESC, id DESC")
    fun observeCashflow(): Flow<List<CashflowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashflow(entry: CashflowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashflow(entries: List<CashflowEntity>)

    @Query("DELETE FROM cached_cashflow WHERE syncStatus = 'SYNCED'")
    suspend fun clearSyncedCashflow()

    @Query("DELETE FROM cached_cashflow WHERE id = :id")
    suspend fun deleteCashflowById(id: String)

    @Transaction
    suspend fun replaceSyncedCashflow(remoteEntries: List<CashflowEntity>) {
        clearSyncedCashflow()
        insertCashflow(remoteEntries)
    }

    // --- Inventory ---
    @Query("SELECT * FROM cached_inventory ORDER BY inStock ASC, quantity ASC, name ASC")
    fun observeInventory(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM cached_inventory")
    suspend fun getInventorySnapshot(): List<InventoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventory(item: InventoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(items: List<InventoryEntity>)

    @Query("DELETE FROM cached_inventory WHERE id = :id")
    suspend fun deleteInventoryById(id: String)

    // --- Optimistic Pending Sync Queue ---
    @Query("SELECT * FROM pending_sync_queue ORDER BY createdAtMs ASC")
    fun observePendingActions(): Flow<List<PendingActionEntity>>

    @Query("SELECT * FROM pending_sync_queue ORDER BY createdAtMs ASC")
    suspend fun getPendingActionsSnapshot(): List<PendingActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueuePendingAction(action: PendingActionEntity)

    @Query("DELETE FROM pending_sync_queue WHERE queueId = :queueId")
    suspend fun removePendingAction(queueId: Long)

    @Query("UPDATE pending_sync_queue SET lastError = :error WHERE queueId = :queueId")
    suspend fun updatePendingActionError(queueId: Long, error: String)
}
