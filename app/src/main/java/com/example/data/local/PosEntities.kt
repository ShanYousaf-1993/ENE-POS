package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CashflowEntry
import com.example.data.model.CashflowEntryType
import com.example.data.model.CustomerRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PosOrder
import com.example.data.model.SyncStatus

@Entity(tableName = "cached_orders")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val customerId: String,
    val timestamp: String,
    val type: String,
    val orderType: String,
    val customerInfoRaw: String,
    val customerName: String,
    val customerPhone: String,
    val itemsSummary: String,
    val paymentModeRaw: String,
    val amount: Double,
    val status: String,
    val sortEpochMs: Long
) {
    fun toDomain(): PosOrder = PosOrder(
        orderId = orderId,
        customerId = customerId,
        timestamp = timestamp,
        type = type,
        orderType = OrderType.fromRaw(orderType),
        customerInfoRaw = customerInfoRaw,
        customerName = customerName,
        customerPhone = customerPhone,
        itemsSummary = itemsSummary,
        paymentMethod = PaymentMethod.fromRaw(paymentModeRaw),
        paymentModeRaw = paymentModeRaw,
        amount = amount,
        status = OrderStatus.fromRaw(status),
        sortEpochMs = sortEpochMs
    )

    companion object {
        fun fromDomain(order: PosOrder): OrderEntity = OrderEntity(
            orderId = order.orderId,
            customerId = order.customerId,
            timestamp = order.timestamp,
            type = order.type,
            orderType = order.orderType.sheetValue,
            customerInfoRaw = order.customerInfoRaw,
            customerName = order.customerName,
            customerPhone = order.customerPhone,
            itemsSummary = order.itemsSummary,
            paymentModeRaw = order.paymentModeRaw,
            amount = order.amount,
            status = order.status.sheetValue,
            sortEpochMs = order.sortEpochMs
        )
    }
}

@Entity(tableName = "cached_menu")
data class MenuEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val description: String,
    val imageUrl: String,
    val isDeal: Boolean,
    val inStock: Boolean,
    val stockQuantity: Int = 25,
    val lowStockThreshold: Int = 5
) {
    fun toDomain(): MenuItem = MenuItem(
        id = id,
        name = name,
        category = category,
        price = price,
        description = description,
        imageUrl = imageUrl,
        isDeal = isDeal,
        inStock = inStock,
        stockQuantity = stockQuantity,
        lowStockThreshold = lowStockThreshold
    )

    companion object {
        fun fromDomain(item: MenuItem): MenuEntity = MenuEntity(
            id = item.id,
            name = item.name,
            category = item.category,
            price = item.price,
            description = item.description,
            imageUrl = item.imageUrl,
            isDeal = item.isDeal,
            inStock = item.inStock,
            stockQuantity = item.stockQuantity,
            lowStockThreshold = item.lowStockThreshold
        )
    }
}

@Entity(tableName = "cached_customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val timestamp: String,
    val name: String,
    val phone: String,
    val email: String,
    val city: String
) {
    fun toDomain(): CustomerRecord = CustomerRecord(
        id = id,
        timestamp = timestamp,
        name = name,
        phone = phone,
        email = email,
        city = city
    )

    companion object {
        fun fromDomain(record: CustomerRecord): CustomerEntity = CustomerEntity(
            id = record.id,
            timestamp = record.timestamp,
            name = record.name,
            phone = record.phone,
            email = record.email,
            city = record.city
        )
    }
}

@Entity(tableName = "cached_cashflow")
data class CashflowEntity(
    @PrimaryKey val id: String,
    val entryType: String,
    val category: String,
    val paymentModeRaw: String,
    val note: String,
    val amount: Double,
    val timestamp: String,
    val epochMs: Long,
    val recordedBy: String,
    val syncStatus: String
) {
    fun toDomain(): CashflowEntry = CashflowEntry(
        id = id,
        entryType = CashflowEntryType.fromRaw(entryType),
        category = category,
        paymentMethod = PaymentMethod.fromRaw(paymentModeRaw),
        note = note,
        amount = amount,
        timestamp = timestamp,
        epochMs = epochMs,
        recordedBy = recordedBy,
        syncStatus = if (syncStatus == SyncStatus.PENDING_LOCAL.name) SyncStatus.PENDING_LOCAL else SyncStatus.SYNCED
    )

    companion object {
        fun fromDomain(entry: CashflowEntry): CashflowEntity = CashflowEntity(
            id = entry.id,
            entryType = entry.entryType.wireValue,
            category = entry.category,
            paymentModeRaw = entry.paymentMethod.sheetValue,
            note = entry.note,
            amount = entry.amount,
            timestamp = entry.timestamp,
            epochMs = entry.epochMs,
            recordedBy = entry.recordedBy,
            syncStatus = entry.syncStatus.name
        )
    }
}

@Entity(tableName = "cached_inventory")
data class InventoryEntity(
    @PrimaryKey val id: String,
    val menuItemId: String?,
    val name: String,
    val category: String,
    val unit: String,
    val quantity: Int,
    val lowStockThreshold: Int,
    val inStock: Boolean,
    val lastUpdatedMs: Long,
    val syncStatus: String
) {
    fun toDomain(): InventoryItem = InventoryItem(
        id = id,
        menuItemId = menuItemId,
        name = name,
        category = category,
        unit = unit,
        quantity = quantity,
        lowStockThreshold = lowStockThreshold,
        inStock = inStock,
        lastUpdatedMs = lastUpdatedMs,
        syncStatus = if (syncStatus == SyncStatus.PENDING_LOCAL.name) SyncStatus.PENDING_LOCAL else SyncStatus.SYNCED
    )

    companion object {
        fun fromDomain(item: InventoryItem): InventoryEntity = InventoryEntity(
            id = item.id,
            menuItemId = item.menuItemId,
            name = item.name,
            category = item.category,
            unit = item.unit,
            quantity = item.quantity,
            lowStockThreshold = item.lowStockThreshold,
            inStock = item.inStock,
            lastUpdatedMs = item.lastUpdatedMs,
            syncStatus = item.syncStatus.name
        )
    }
}

@Entity(tableName = "pending_sync_queue")
data class PendingActionEntity(
    @PrimaryKey(autoGenerate = true) val queueId: Long = 0,
    val actionName: String,
    val targetId: String,
    val payloadJson: String,
    val createdAtMs: Long,
    val lastError: String = ""
)
