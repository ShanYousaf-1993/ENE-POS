package com.example.data.remote

import com.example.data.ApiConfig
import com.example.data.model.AppUpdateConfig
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
import com.example.util.PosFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AdminLoginResult(
    val email: String,
    val status: String
)

data class SaleSubmitResponse(
    val orderId: String,
    val customerId: String,
    val message: String
)

data class TransactionsFetchBundle(
    val orders: List<PosOrder>,
    val ledgerEntries: List<CashflowEntry>
)

class AppsScriptClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun adminLogin(baseUrl: String, email: String, password: String): AdminLoginResult =
        withContext(Dispatchers.IO) {
            validateUrl(baseUrl)
            val payload = JSONObject().apply {
                put("action", "adminLogin")
                put("email", email.trim())
                put("password", password)
            }
            val bodyText = postJson(baseUrl, payload)
            val json = parseObject(bodyText)

            val statusFlag = json.optString("status").trim().lowercase()
            val successBool = json.optBoolean("success", false)
            val isOk = statusFlag == "success" || statusFlag == "ok" || successBool

            if (!isOk) {
                val msg = json.optString("message").ifBlank {
                    json.optString("error").ifBlank { "Invalid staff credentials or unapproved account." }
                }
                throw IOException(msg)
            }

            val adminObj = json.optJSONObject("admin")
            val returnedEmail = adminObj?.optString("email").orEmpty().ifBlank { email.trim() }
            val returnedStatus = adminObj?.optString("status").orEmpty().ifBlank { "Active" }
            AdminLoginResult(email = returnedEmail, status = returnedStatus)
        }

    /**
     * Fetches Transactions sheet (?action=orders) and cleanly splits:
     * - Sales orders (type != expense / cashin) -> Orders Queue
     * - Expenses & manual Cash In entries -> Cashflow Ledger
     */
    suspend fun fetchTransactions(baseUrl: String): TransactionsFetchBundle = withContext(Dispatchers.IO) {
        validateUrl(baseUrl)
        val rawText = getQuery(baseUrl, mapOf("action" to "orders"))
        val rows = extractRowObjects(rawText, listOf("orders", "data", "transactions", "rows", "items"))

        val orders = mutableListOf<PosOrder>()
        val ledgerEntries = mutableListOf<CashflowEntry>()

        rows.forEachIndexed { idx, obj ->
            val type = obj.optFlexible("Type", "type", "txType").ifBlank { "Sale" }
            val normalizedType = type.trim().lowercase()
            val timestamp = obj.optFlexible("Timestamp", "timestamp", "Date", "date", "createdAt")
            val sortEpoch = PosFormatters.parseTimestampToEpochMs(timestamp)
            val amount = obj.optFlexibleDouble("Amount", "amount", "total", "grandTotal", "price")
            val paymentModeRaw = obj.optFlexible(
                "Payment Mode",
                "paymentMode",
                "paymentMethod",
                "payment_method",
                "Payment"
            ).ifBlank { "Cash" }

            if (normalizedType == "expense" || normalizedType == "cashout" || normalizedType == "cash out" ||
                normalizedType == "cashin" || normalizedType == "cash in"
            ) {
                val txId = obj.optFlexible("Order ID", "orderId", "ID", "id").ifBlank { "LED-${idx + 1}" }
                val category = obj.optFlexible("Customer Info", "customerInfo", "customerOrCategory", "Category", "category")
                    .ifBlank { if (normalizedType.contains("in")) "Counter Cash In" else "General Expense" }
                val note = obj.optFlexible("Items", "items", "itemsOrDescription", "Description", "note")
                val entryType = if (normalizedType == "cashin" || normalizedType == "cash in") {
                    CashflowEntryType.CASH_IN
                } else {
                    CashflowEntryType.EXPENSE
                }
                ledgerEntries.add(
                    CashflowEntry(
                        id = txId,
                        entryType = entryType,
                        category = category,
                        paymentMethod = PaymentMethod.fromRaw(paymentModeRaw),
                        note = note,
                        amount = amount,
                        timestamp = timestamp.ifBlank { PosFormatters.formatCurrentTimestamp() },
                        epochMs = if (sortEpoch > 0L) sortEpoch else idx.toLong(),
                        recordedBy = obj.optFlexible("Customer ID", "customerId", "recordedBy"),
                        syncStatus = SyncStatus.SYNCED
                    )
                )
                return@forEachIndexed
            }

            val orderId = obj.optFlexible("Order ID", "orderId", "order_id", "ID", "id")
                .ifBlank { "ENE-O${idx + 1}" }
            val customerId = obj.optFlexible("Customer ID", "customerId", "customer_id")
            val orderTypeRaw = obj.optFlexible("Order Type", "orderType", "order_type")
            val customerInfoRaw = obj.optFlexible(
                "Customer Info",
                "customerInfo",
                "customerOrCategory",
                "Customer",
                "customer"
            )
            val explicitName = obj.optFlexible("Customer Name", "customerName", "name")
            val explicitPhone = obj.optFlexible("Phone", "phone", "customerPhone", "mobile")
            val (parsedName, parsedPhone) = PosFormatters.extractCustomerNameAndPhone(
                rawInfo = customerInfoRaw,
                explicitName = explicitName,
                explicitPhone = explicitPhone
            )
            val itemsSummary = obj.optFlexible(
                "Items",
                "items",
                "itemsOrDescription",
                "Description",
                "description"
            )
            val statusRaw = obj.optFlexible("Status", "status").ifBlank { "Pending" }

            orders.add(
                PosOrder(
                    orderId = orderId,
                    customerId = customerId,
                    timestamp = timestamp,
                    type = type,
                    orderType = OrderType.fromRaw(orderTypeRaw),
                    customerInfoRaw = customerInfoRaw,
                    customerName = parsedName,
                    customerPhone = parsedPhone,
                    itemsSummary = itemsSummary,
                    paymentMethod = PaymentMethod.fromRaw(paymentModeRaw),
                    paymentModeRaw = paymentModeRaw,
                    amount = amount,
                    status = OrderStatus.fromRaw(statusRaw),
                    sortEpochMs = if (sortEpoch > 0L) sortEpoch else idx.toLong()
                )
            )
        }

        TransactionsFetchBundle(
            orders = orders.sortedWith(compareByDescending<PosOrder> { it.sortEpochMs }.thenByDescending { it.orderId }),
            ledgerEntries = ledgerEntries.sortedByDescending { it.epochMs }
        )
    }

    suspend fun updateOrderStatus(baseUrl: String, orderId: String, status: OrderStatus): String =
        withContext(Dispatchers.IO) {
            validateUrl(baseUrl)
            val payload = JSONObject().apply {
                put("action", "updateOrderStatus")
                put("orderId", orderId)
                put("status", status.sheetValue)
            }
            val rawText = postJson(baseUrl, payload)
            val json = parseObject(rawText)
            assertJsonSuccess(json, "Failed to update order status.")
            json.optString("message").ifBlank { "Order $orderId marked ${status.label}" }
        }

    suspend fun submitCounterSale(
        baseUrl: String,
        customerId: String,
        orderType: OrderType,
        customerOrCategory: String,
        itemsOrDescription: String,
        paymentMethod: PaymentMethod,
        amount: Double,
        status: OrderStatus = OrderStatus.PENDING
    ): SaleSubmitResponse = withContext(Dispatchers.IO) {
        validateUrl(baseUrl)
        val payload = JSONObject().apply {
            put("type", "Sale")
            put("customerId", customerId)
            put("orderType", orderType.sheetValue)
            put("customerOrCategory", customerOrCategory)
            put("itemsOrDescription", itemsOrDescription)
            put("paymentMethod", paymentMethod.sheetValue)
            put("amount", amount)
            put("status", status.sheetValue)
        }
        val rawText = postJson(baseUrl, payload)
        val json = parseObject(rawText)
        assertJsonSuccess(json, "Could not save order to Google Sheets.")

        val nested = json.optJSONObject("data") ?: json.optJSONObject("order") ?: json
        val returnedOrderId = nested.optFlexible("orderId", "Order ID", "order_id", "id")
            .ifBlank { json.optFlexible("orderId", "Order ID", "id") }
            .ifBlank { "ENE-O${System.currentTimeMillis() % 10000}" }
        val returnedCustomerId = nested.optFlexible("customerId", "Customer ID", "customer_id")
            .ifBlank { json.optFlexible("customerId", "Customer ID") }
            .ifBlank { customerId }
        val msg = json.optString("message").ifBlank { "Order $returnedOrderId saved!" }
        SaleSubmitResponse(
            orderId = returnedOrderId,
            customerId = returnedCustomerId,
            message = msg
        )
    }

    suspend fun fetchMenu(baseUrl: String): List<MenuItem> = withContext(Dispatchers.IO) {
        validateUrl(baseUrl)
        val rawText = getQuery(baseUrl, mapOf("action" to "menu"))
        val rows = extractRowObjects(rawText, listOf("menu", "items", "data", "rows"))
        rows.mapIndexedNotNull { idx, obj ->
            val name = obj.optFlexible("Name", "name", "itemName", "Title", "title")
            if (name.isBlank()) return@mapIndexedNotNull null
            val id = obj.optFlexible("ID", "id", "itemId", "menuId").ifBlank { "MENU-${idx + 1}" }
            val category = obj.optFlexible("Category", "category").ifBlank { "Specials" }
            val price = obj.optFlexibleDouble("Price", "price", "rate", "amount")
            val description = obj.optFlexible("Description", "description", "details")
            val imageUrl = obj.optFlexible("Image URL", "imageUrl", "image_url", "image")
            val isDeal = obj.optFlexibleBoolean("Is Deal", "isDeal", "is_deal", "deal", defaultValue = false)
            val inStock = obj.optFlexibleBoolean("In Stock", "inStock", "in_stock", "available", defaultValue = true)
            val stockQty = obj.optFlexibleDouble("Stock Qty", "stockQuantity", "stock", "qty").toInt()
                .let { if (it > 0) it else if (inStock) 25 else 0 }
            val lowThreshold = obj.optFlexibleDouble("Low Stock", "lowStockThreshold", "minStock").toInt()
                .let { if (it > 0) it else 5 }
            MenuItem(
                id = id,
                name = name,
                category = category,
                price = price,
                description = description,
                imageUrl = imageUrl,
                isDeal = isDeal,
                inStock = inStock,
                stockQuantity = stockQty,
                lowStockThreshold = lowThreshold
            )
        }
    }

    suspend fun fetchUsers(baseUrl: String): List<CustomerRecord> = withContext(Dispatchers.IO) {
        validateUrl(baseUrl)
        val rawText = getQuery(baseUrl, mapOf("sheet" to "Users"))
        val rows = extractRowObjects(rawText, listOf("users", "customers", "data", "rows"))
        rows.mapIndexedNotNull { idx, obj ->
            val id = obj.optFlexible("ID", "id", "Customer ID", "customerId")
            val name = obj.optFlexible("Name", "name", "customerName")
            val phone = obj.optFlexible("Phone", "phone", "mobile")
            if (id.isBlank() && name.isBlank() && phone.isBlank()) return@mapIndexedNotNull null
            CustomerRecord(
                id = id.ifBlank { "ENE-C${1001 + idx}" },
                timestamp = obj.optFlexible("Timestamp", "timestamp"),
                name = name.ifBlank { "Registered Customer" },
                phone = phone,
                email = obj.optFlexible("Email", "email"),
                city = obj.optFlexible("City", "city")
            )
        }
    }

    suspend fun fetchAppConfig(baseUrl: String): AppUpdateConfig? = withContext(Dispatchers.IO) {
        validateUrl(baseUrl)
        val rawText = getQuery(baseUrl, mapOf("action" to "appConfig", "app" to "pos"))
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return@withContext null

        val configObj: JSONObject? = when {
            trimmed.startsWith("[") -> {
                val list = extractRowObjects(trimmed, emptyList())
                list.firstOrNull {
                    it.optFlexible("App Type", "appType", "app").equals("pos", ignoreCase = true)
                } ?: list.firstOrNull()
            }
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                root.optJSONObject("config")
                    ?: root.optJSONObject("data")
                    ?: root.optJSONObject("appConfig")
                    ?: run {
                        val arr = root.optJSONArray("data") ?: root.optJSONArray("rows")
                        if (arr != null && arr.length() > 0) {
                            val objs = extractRowObjects(arr.toString(), emptyList())
                            objs.firstOrNull {
                                it.optFlexible("App Type", "appType", "app").equals("pos", ignoreCase = true)
                            } ?: objs.firstOrNull()
                        } else {
                            root
                        }
                    }
            }
            else -> null
        }

        if (configObj == null) return@withContext null
        val versionCode = configObj.optFlexibleDouble(
            "Latest Version Code",
            "latestVersionCode",
            "versionCode",
            "latest_version_code"
        ).toInt()
        if (versionCode <= 0) return@withContext null

        AppUpdateConfig(
            appType = configObj.optFlexible("App Type", "appType", "app").ifBlank { "pos" },
            latestVersionCode = versionCode,
            versionName = configObj.optFlexible("Version Name", "versionName", "version_name").ifBlank { versionCode.toString() },
            apkDownloadUrl = configObj.optFlexible("APK Download URL", "apkDownloadUrl", "downloadUrl", "apkUrl", "url"),
            forceUpdate = configObj.optFlexibleBoolean("Force Update", "forceUpdate", "force_update", defaultValue = false),
            releaseNotes = configObj.optFlexible("Release Notes", "releaseNotes", "notes")
        )
    }

    // --- Documented New Admin Action Payload Builders & Senders ---

    fun buildAddExpensePayload(entry: CashflowEntry): JSONObject = JSONObject().apply {
        put("action", "addExpense")
        put("id", entry.id)
        put("type", entry.entryType.wireValue) // "Expense" or "CashIn"
        put("customerOrCategory", entry.category)
        put("category", entry.category)
        put("itemsOrDescription", entry.note.ifBlank { entry.category })
        put("note", entry.note)
        put("paymentMethod", entry.paymentMethod.sheetValue)
        put("amount", entry.amount)
        put("recordedBy", entry.recordedBy)
        put("timestamp", entry.timestamp)
        put("status", "Recorded")
    }

    fun buildMenuItemPayload(action: String, item: MenuItem): JSONObject = JSONObject().apply {
        put("action", action) // "addMenuItem" or "updateMenuItem"
        put("id", item.id)
        put("name", item.name)
        put("category", item.category)
        put("price", item.price)
        put("description", item.description)
        put("imageUrl", item.imageUrl)
        put("isDeal", if (item.isDeal) "Yes" else "No")
        put("inStock", if (item.inStock) "Yes" else "No")
        put("stockQuantity", item.stockQuantity)
        put("lowStockThreshold", item.lowStockThreshold)
    }

    fun buildDeleteMenuItemPayload(itemId: String): JSONObject = JSONObject().apply {
        put("action", "deleteMenuItem")
        put("id", itemId)
    }

    fun buildUpdateInventoryPayload(item: InventoryItem, delta: Int, reason: String): JSONObject = JSONObject().apply {
        put("action", "updateInventory")
        put("id", item.id)
        put("menuItemId", item.menuItemId.orEmpty())
        put("name", item.name)
        put("category", item.category)
        put("unit", item.unit)
        put("quantity", item.quantity)
        put("lowStockThreshold", item.lowStockThreshold)
        put("inStock", if (item.inStock) "Yes" else "No")
        put("delta", delta)
        put("reason", reason)
    }

    suspend fun postAdminActionPayload(baseUrl: String, payload: JSONObject): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                validateUrl(baseUrl)
                val rawText = postJson(baseUrl, payload)
                val json = parseObject(rawText)
                val st = json.optString("status").trim().lowercase()
                val ok = st == "success" || st == "ok" || json.optBoolean("success", false)
                if (!ok) {
                    val err = json.optString("message").ifBlank {
                        json.optString("error").ifBlank {
                            "Handler '${payload.optString("action")}' not active in Code.gs yet"
                        }
                    }
                    throw UnsupportedOperationException(err)
                }
                json.optString("message").ifBlank { "Synced with Google Sheets" }
            }
        }

    suspend fun replayRawPayloadJson(baseUrl: String, payloadJson: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject(payloadJson)
                postAdminActionPayload(baseUrl, payload).getOrThrow()
            }
        }

    private fun assertJsonSuccess(json: JSONObject, fallbackMessage: String) {
        val st = json.optString("status").trim().lowercase()
        if (st == "error" || st == "failed" || (json.has("success") && !json.optBoolean("success", true))) {
            val err = json.optString("message").ifBlank {
                json.optString("error").ifBlank { fallbackMessage }
            }
            throw IOException(err)
        }
    }

    private fun validateUrl(baseUrl: String) {
        if (ApiConfig.isPlaceholderUrl(baseUrl)) {
            throw IOException("Apps Script API_URL is not configured yet.")
        }
    }

    private fun getQuery(baseUrl: String, params: Map<String, String>): String {
        val parsed = baseUrl.trim().toHttpUrlOrNull()
            ?: throw IOException("Invalid Apps Script URL format.")
        val urlBuilder = parsed.newBuilder()
        params.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}")
            }
            if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                body.trimStart().startsWith("<html", ignoreCase = true)
            ) {
                throw IOException("Apps Script returned an HTML page instead of JSON. Verify deployment access is 'Anyone'.")
            }
            return body
        }
    }

    private fun postJson(baseUrl: String, payload: JSONObject): String {
        val parsed = baseUrl.trim().toHttpUrlOrNull()
            ?: throw IOException("Invalid Apps Script URL format.")
        val requestBody = payload.toString().toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(parsed)
            .post(requestBody)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}")
            }
            if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                body.trimStart().startsWith("<html", ignoreCase = true)
            ) {
                throw IOException("Apps Script returned HTML instead of JSON. Check Web App deployment permissions.")
            }
            return body
        }
    }

    private fun parseObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return JSONObject()
        return if (trimmed.startsWith("{")) {
            JSONObject(trimmed)
        } else {
            JSONObject().apply { put("raw", trimmed) }
        }
    }

    private fun extractRowObjects(rawText: String, preferredArrayKeys: List<String>): List<JSONObject> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val jsonArray: JSONArray? = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                var found: JSONArray? = null
                for (key in preferredArrayKeys) {
                    val candidate = root.optJSONArray(key)
                    if (candidate != null) {
                        found = candidate
                        break
                    }
                }
                if (found == null) {
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val arr = root.optJSONArray(k)
                        if (arr != null) {
                            found = arr
                            break
                        }
                    }
                }
                found
            }
            else -> null
        }

        if (jsonArray == null || jsonArray.length() == 0) return emptyList()

        val first = jsonArray.opt(0)
        if (first is JSONArray) {
            val headers = (0 until first.length()).map { first.optString(it).trim() }
            val result = mutableListOf<JSONObject>()
            for (r in 1 until jsonArray.length()) {
                val rowArr = jsonArray.optJSONArray(r) ?: continue
                val obj = JSONObject()
                for (c in headers.indices) {
                    if (headers[c].isNotEmpty()) {
                        obj.put(headers[c], rowArr.opt(c) ?: "")
                    }
                }
                result.add(obj)
            }
            return result
        }

        val result = mutableListOf<JSONObject>()
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.optJSONObject(i)
            if (item != null) result.add(item)
        }
        return result
    }

    private fun JSONObject.optFlexible(vararg candidateKeys: String): String {
        for (key in candidateKeys) {
            if (has(key) && !isNull(key)) {
                val value = opt(key)?.toString()?.trim().orEmpty()
                if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) {
                    return value
                }
            }
        }
        val normalizedMap = mutableMapOf<String, Any?>()
        val it = keys()
        while (it.hasNext()) {
            val k = it.next()
            normalizedMap[normalizeKey(k)] = opt(k)
        }
        for (candidate in candidateKeys) {
            val v = normalizedMap[normalizeKey(candidate)]?.toString()?.trim().orEmpty()
            if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) {
                return v
            }
        }
        return ""
    }

    private fun JSONObject.optFlexibleDouble(vararg candidateKeys: String): Double {
        val raw = optFlexible(*candidateKeys)
        if (raw.isEmpty()) return 0.0
        val cleaned = raw.replace("Rs.", "", ignoreCase = true)
            .replace("PKR", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    private fun JSONObject.optFlexibleBoolean(vararg candidateKeys: String, defaultValue: Boolean): Boolean {
        val raw = optFlexible(*candidateKeys).lowercase()
        if (raw.isEmpty()) return defaultValue
        return when (raw) {
            "yes", "true", "1", "y", "available", "in stock", "active" -> true
            "no", "false", "0", "n", "sold out", "out of stock", "inactive" -> false
            else -> defaultValue
        }
    }

    private fun normalizeKey(key: String): String =
        key.lowercase().replace(" ", "").replace("_", "").replace("-", "")
}
