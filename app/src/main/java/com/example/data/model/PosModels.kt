package com.example.data.model

enum class OrderStatus(val sheetValue: String, val label: String) {
    PENDING("Pending", "Pending"),
    PREPARING("Preparing", "Preparing"),
    OUT_FOR_DELIVERY("Out for Delivery", "Out for Delivery"),
    DELIVERED("Delivered", "Delivered"),
    CANCELLED("Cancelled", "Cancelled");

    fun nextStatus(): OrderStatus? = when (this) {
        PENDING -> PREPARING
        PREPARING -> OUT_FOR_DELIVERY
        OUT_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    companion object {
        fun fromRaw(raw: String?): OrderStatus {
            val normalized = raw?.trim()?.lowercase() ?: return PENDING
            return when {
                normalized.contains("cancel") -> CANCELLED
                normalized.contains("deliver") && !normalized.contains("out") -> DELIVERED
                normalized.contains("out") || normalized.contains("dispatch") || normalized.contains("rider") -> OUT_FOR_DELIVERY
                normalized.contains("prepar") || normalized.contains("cook") || normalized.contains("kitchen") -> PREPARING
                else -> PENDING
            }
        }
    }
}

enum class OrderType(val sheetValue: String, val label: String) {
    DINE_IN("Dine-In", "Dine-In"),
    TAKEAWAY("Takeaway", "Takeaway"),
    DELIVERY("Delivery", "Delivery");

    companion object {
        fun fromRaw(raw: String?): OrderType {
            val normalized = raw?.trim()?.lowercase() ?: return DINE_IN
            return when {
                normalized.contains("deliver") -> DELIVERY
                normalized.contains("take") || normalized.contains("pick") -> TAKEAWAY
                else -> DINE_IN
            }
        }
    }
}

enum class PaymentMethod(val sheetValue: String, val label: String, val isDigital: Boolean) {
    CASH("Cash", "Cash", false),
    BANK_RAAST("Bank/Raast", "Bank/Raast", true),
    WALLET("Wallet", "Wallet", true);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod {
            val normalized = raw?.trim()?.lowercase() ?: return CASH
            return when {
                normalized.contains("wallet") || normalized.contains("jazz") || normalized.contains("easy") || normalized.contains("sada") || normalized.contains("naya") -> WALLET
                normalized.contains("bank") || normalized.contains("raast") || normalized.contains("card") || normalized.contains("online") || normalized.contains("transfer") -> BANK_RAAST
                else -> CASH
            }
        }
    }
}

data class PosOrder(
    val orderId: String,
    val customerId: String,
    val timestamp: String,
    val type: String,
    val orderType: OrderType,
    val customerInfoRaw: String,
    val customerName: String,
    val customerPhone: String,
    val itemsSummary: String,
    val paymentMethod: PaymentMethod,
    val paymentModeRaw: String,
    val amount: Double,
    val status: OrderStatus,
    val sortEpochMs: Long
)

data class MenuItem(
    val id: String,
    val name: String,
    val category: String,
    val price: Double,
    val description: String,
    val imageUrl: String,
    val isDeal: Boolean,
    val inStock: Boolean,
    val stockQuantity: Int = 25,
    val lowStockThreshold: Int = 5
)

data class MenuItemDraft(
    val id: String = "",
    val name: String,
    val category: String,
    val price: Double,
    val description: String,
    val imageUrl: String,
    val isDeal: Boolean,
    val inStock: Boolean,
    val stockQuantity: Int = 25,
    val lowStockThreshold: Int = 5
)

data class CustomerRecord(
    val id: String,
    val timestamp: String,
    val name: String,
    val phone: String,
    val email: String,
    val city: String
)

data class StaffSession(
    val email: String = "",
    val status: String = "",
    val isAuthenticated: Boolean = false
)

data class AppUpdateConfig(
    val appType: String,
    val latestVersionCode: Int,
    val versionName: String,
    val apkDownloadUrl: String,
    val forceUpdate: Boolean,
    val releaseNotes: String
)

data class CartItem(
    val menuItem: MenuItem,
    val quantity: Int
) {
    val lineTotal: Double get() = menuItem.price * quantity
}

data class ReceiptLineItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double,
    val lineTotal: Double
)

data class ReceiptData(
    val orderId: String,
    val customerId: String,
    val timestamp: String,
    val orderType: OrderType,
    val customerName: String,
    val customerPhone: String,
    val paymentMethod: PaymentMethod,
    val items: List<ReceiptLineItem>,
    val itemsSummaryFallback: String,
    val kitchenNote: String,
    val subtotal: Double,
    val deliveryFee: Double,
    val discount: Double,
    val grandTotal: Double
)

enum class ReportDateFilter(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    CUSTOM("Custom"),
    ALL("All")
}

enum class ThemeModePreference(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeModePreference =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class CashflowEntryType(val wireValue: String, val label: String) {
    CASH_IN("CashIn", "Cash In"),
    EXPENSE("Expense", "Cash Out / Expense");

    companion object {
        fun fromRaw(raw: String?): CashflowEntryType {
            val n = raw?.trim()?.lowercase().orEmpty()
            return if (n.contains("in") || n.contains("topup") || n.contains("sale") || n.contains("deposit")) {
                CASH_IN
            } else {
                EXPENSE
            }
        }
    }
}

enum class SyncStatus(val label: String) {
    SYNCED("Synced"),
    PENDING_LOCAL("Queued Locally")
}

data class CashflowEntry(
    val id: String,
    val entryType: CashflowEntryType,
    val category: String,
    val paymentMethod: PaymentMethod,
    val note: String,
    val amount: Double,
    val timestamp: String,
    val epochMs: Long,
    val recordedBy: String,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val isFromSalesOrder: Boolean = false
)

object CashflowCategories {
    val expenseCategories = listOf(
        "Vendor Payments",
        "Kitchen Supplies",
        "Utility Bills",
        "Packaging",
        "Salaries",
        "Repairs",
        "Rider Fuel",
        "Other Expense"
    )
    val cashInCategories = listOf(
        "Opening Float",
        "Owner Top-Up",
        "Catering Advance",
        "Bank Settlement",
        "Counter Cash In",
        "Other Income"
    )
}

data class CashflowSummary(
    val totalSalesIn: Double,
    val manualCashIn: Double,
    val totalCashOut: Double,
    val cashInHand: Double,
    val digitalBalance: Double,
    val netCashflow: Double,
    val cashOutByCategory: Map<String, Double>
)

data class InventoryItem(
    val id: String,
    val menuItemId: String?, // non-null if linked to a Menu item
    val name: String,
    val category: String,
    val unit: String,
    val quantity: Int,
    val lowStockThreshold: Int,
    val inStock: Boolean,
    val lastUpdatedMs: Long,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
) {
    val isOutOfStock: Boolean get() = !inStock || quantity <= 0
    val isLowStock: Boolean get() = inStock && quantity in 1..lowStockThreshold
}

data class CustomerAnalytics(
    val rank: Int,
    val customerId: String,
    val name: String,
    val phone: String,
    val city: String,
    val totalSpend: Double,
    val orderCount: Int,
    val lastOrderTimestamp: String,
    val lastOrderEpochMs: Long,
    val preferredOrderType: OrderType
)

enum class BuyerSortMode(val label: String) {
    TOP_SPEND("Top Spend"),
    MOST_ORDERS("Most Orders"),
    MOST_RECENT("Most Recent")
}

data class ShiftSummary(
    val totalOrders: Int,
    val totalRevenue: Double,
    val totalExpenses: Double,
    val manualCashIn: Double,
    val netCash: Double,
    val cashInHand: Double,
    val digitalBalance: Double,
    val deliveredCount: Int,
    val cancelledCount: Int,
    val activeCount: Int,
    val deliveryOrders: Int,
    val deliveryRevenue: Double,
    val takeawayOrders: Int,
    val takeawayRevenue: Double,
    val dineInOrders: Int,
    val dineInRevenue: Double,
    val cashOrders: Int,
    val cashRevenue: Double,
    val digitalOrders: Int,
    val digitalRevenue: Double,
    val bankRaastRevenue: Double,
    val walletRevenue: Double,
    val expensesByCategory: Map<String, Double>
)

enum class DispatchTemplate(val title: String, val subtitle: String) {
    CONFIRMED_PREPARING("Confirmed & Preparing", "Kitchen started cooking order"),
    READY_FOR_PICKUP("Ready for Pickup", "Order packed & ready at counter"),
    RIDER_ON_THE_WAY("Rider on the Way", "Dispatched for delivery")
}
