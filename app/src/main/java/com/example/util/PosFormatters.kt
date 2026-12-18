package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.ApiConfig
import com.example.data.model.CustomerAnalytics
import com.example.data.model.DispatchTemplate
import com.example.data.model.ReceiptData
import com.example.data.model.ReportDateFilter
import com.example.data.model.ShiftSummary
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object PosFormatters {

    private val numberFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(Locale.US)

    fun formatPkr(amount: Double): String {
        val rounded = amount.roundToLong()
        val prefix = if (amount < 0) "-${ApiConfig.CURRENCY_SYMBOL} " else "${ApiConfig.CURRENCY_SYMBOL} "
        val absVal = abs(amount)
        val absRounded = abs(rounded)
        return if (abs(absVal - absRounded.toDouble()) < 0.005) {
            "$prefix${numberFormat.format(absRounded)}"
        } else {
            "$prefix${String.format(Locale.US, "%,.2f", absVal)}"
        }
    }

    fun extractCustomerNameAndPhone(
        rawInfo: String,
        explicitName: String = "",
        explicitPhone: String = ""
    ): Pair<String, String> {
        val cleanedRaw = rawInfo.trim()
        val phoneRegex = Regex("""(?:\+?92|0)?3\d{2}[\s-]?\d{7}|\+?\d[\d\s-]{8,14}\d""")
        val matchedPhone = explicitPhone.trim().ifEmpty {
            phoneRegex.find(cleanedRaw)?.value?.trim().orEmpty()
        }
        val derivedName = explicitName.trim().ifEmpty {
            if (cleanedRaw.isEmpty()) {
                "Walk-in Customer"
            } else if (matchedPhone.isNotEmpty()) {
                cleanedRaw
                    .replace(matchedPhone, "")
                    .replace(Regex("""[()|•\-–—]+"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .ifEmpty { "Walk-in Customer" }
            } else {
                cleanedRaw
            }
        }
        return derivedName to matchedPhone
    }

    fun normalizePhoneDigits(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("0092") && digits.length >= 14 -> digits.removePrefix("00")
            digits.startsWith("92") && digits.length >= 12 -> digits
            digits.startsWith("0") && digits.length == 11 -> "92${digits.drop(1)}"
            digits.startsWith("3") && digits.length == 10 -> "92$digits"
            else -> digits
        }
    }

    fun phonesMatch(a: String, b: String): Boolean {
        val na = normalizePhoneDigits(a)
        val nb = normalizePhoneDigits(b)
        if (na.length < 7 || nb.length < 7) return false
        return na == nb || na.takeLast(10) == nb.takeLast(10)
    }

    fun parseTimestampToEpochMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0L
        trimmed.toLongOrNull()?.let { numeric ->
            return if (numeric < 10_000_000_000L) numeric * 1000L else numeric
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy, hh:mm:ss a",
            "dd/MM/yyyy, hh:mm a",
            "MM/dd/yyyy HH:mm:ss",
            "MM/dd/yyyy HH:mm",
            "dd-MM-yyyy HH:mm:ss",
            "dd-MM-yyyy HH:mm",
            "dd MMM yyyy, hh:mm a",
            "dd MMM yyyy HH:mm",
            "MMM dd, yyyy hh:mm a",
            "EEE MMM dd yyyy HH:mm:ss",
            "yyyy-MM-dd",
            "dd/MM/yyyy",
            "MM/dd/yyyy"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.isLenient = true
                val date = sdf.parse(trimmed)
                if (date != null) return date.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }

    fun formatDisplayTime(rawTimestamp: String, epochMs: Long): String {
        if (epochMs > 0L) {
            val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
            return sdf.format(Date(epochMs))
        }
        return rawTimestamp.ifBlank { "Just now" }
    }

    fun formatDateShort(epochMs: Long): String {
        if (epochMs <= 0L) return "Select Date"
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun formatCurrentTimestamp(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return sdf.format(Date())
    }

    fun formatSyncClock(epochMs: Long): String {
        if (epochMs <= 0L) return "Not synced yet"
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale.US)
        return "Synced ${sdf.format(Date(epochMs))}"
    }

    fun matchesDateFilter(epochMs: Long, filter: ReportDateFilter, customDateMs: Long?): Boolean {
        if (filter == ReportDateFilter.ALL) return true
        if (epochMs <= 0L) return filter == ReportDateFilter.TODAY
        val itemCal = Calendar.getInstance().apply { timeInMillis = epochMs }
        val targetCal = Calendar.getInstance().apply {
            when (filter) {
                ReportDateFilter.TODAY -> Unit
                ReportDateFilter.YESTERDAY -> add(Calendar.DAY_OF_YEAR, -1)
                ReportDateFilter.CUSTOM -> if (customDateMs != null && customDateMs > 0L) {
                    timeInMillis = customDateMs
                }
                ReportDateFilter.ALL -> Unit
            }
        }
        return itemCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            itemCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
    }

    fun buildReceiptWhatsAppText(receipt: ReceiptData): String {
        val sb = StringBuilder()
        sb.appendLine("*${ApiConfig.RESTAURANT_BRAND}*")
        sb.appendLine(ApiConfig.BRANCH_FULL_ADDRESS)
        sb.appendLine("Phone/WhatsApp: ${ApiConfig.BRANCH_PHONE}")
        sb.appendLine("------------------------------")
        sb.appendLine("Order ID: *${receipt.orderId}*")
        if (receipt.customerId.isNotBlank()) {
            sb.appendLine("Customer ID: ${receipt.customerId}")
        }
        sb.appendLine("Order Type: ${receipt.orderType.label}")
        sb.appendLine("Customer: ${receipt.customerName}")
        if (receipt.customerPhone.isNotBlank()) {
            sb.appendLine("Phone: ${receipt.customerPhone}")
        }
        sb.appendLine("Payment: ${receipt.paymentMethod.label}")
        sb.appendLine("Time: ${receipt.timestamp}")
        sb.appendLine("------------------------------")
        if (receipt.items.isNotEmpty()) {
            receipt.items.forEach { item ->
                sb.appendLine("${item.quantity}x ${item.name} - ${formatPkr(item.lineTotal)}")
            }
        } else {
            sb.appendLine(receipt.itemsSummaryFallback)
        }
        if (receipt.kitchenNote.isNotBlank()) {
            sb.appendLine("Note: ${receipt.kitchenNote}")
        }
        sb.appendLine("------------------------------")
        sb.appendLine("Subtotal: ${formatPkr(receipt.subtotal)}")
        if (receipt.deliveryFee > 0.0) {
            sb.appendLine("Delivery Fee: ${formatPkr(receipt.deliveryFee)}")
        }
        if (receipt.discount > 0.0) {
            sb.appendLine("Discount: -${formatPkr(receipt.discount)}")
        }
        sb.append("*Grand Total: ${formatPkr(receipt.grandTotal)}*")
        return sb.toString()
    }

    fun buildDispatchTemplateMessage(receipt: ReceiptData, template: DispatchTemplate): String {
        val greeting = if (receipt.customerName.isNotBlank() && receipt.customerName != "Walk-in Customer") {
            "Assalam-o-Alaikum ${receipt.customerName},"
        } else {
            "Assalam-o-Alaikum,"
        }
        val statusLine = when (template) {
            DispatchTemplate.CONFIRMED_PREPARING ->
                "Your order *${receipt.orderId}* at *${ApiConfig.RESTAURANT_BRAND}* is confirmed and our kitchen is preparing it fresh!"
            DispatchTemplate.READY_FOR_PICKUP ->
                "Your order *${receipt.orderId}* at *${ApiConfig.RESTAURANT_BRAND}* (${ApiConfig.BRANCH_HEADER}) is packed and ready for pickup!"
            DispatchTemplate.RIDER_ON_THE_WAY ->
                "Your order *${receipt.orderId}* from *${ApiConfig.RESTAURANT_BRAND}* is out for delivery! Our rider is on the way."
        }
        return buildString {
            appendLine(greeting)
            appendLine(statusLine)
            appendLine("Total: *${formatPkr(receipt.grandTotal)}* (${receipt.paymentMethod.label})")
            append("Support: ${ApiConfig.BRANCH_PHONE}")
        }
    }

    fun buildBuyerWhatsAppGreeting(buyer: CustomerAnalytics): String {
        return buildString {
            appendLine("Assalam-o-Alaikum ${buyer.name},")
            appendLine("Thank you for being a valued guest at *${ApiConfig.RESTAURANT_BRAND}* (${ApiConfig.BRANCH_HEADER})!")
            append("Order fresh deals anytime on ${ApiConfig.BRANCH_PHONE}.")
        }
    }

    fun buildClosingReportWhatsAppText(
        filter: ReportDateFilter,
        customDateMs: Long?,
        summary: ShiftSummary,
        staffEmail: String
    ): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val periodText = if (filter == ReportDateFilter.CUSTOM && customDateMs != null) {
            formatDateShort(customDateMs)
        } else {
            filter.label
        }
        return buildString {
            appendLine("*${ApiConfig.POS_TITLE} — Shift Closing Report*")
            appendLine(ApiConfig.BRANCH_FULL_ADDRESS)
            appendLine("Period: *$periodText* | Generated: $dateStr")
            if (staffEmail.isNotBlank()) {
                appendLine("Staff: $staffEmail")
            }
            appendLine("------------------------------")
            appendLine("Total Sales: *${formatPkr(summary.totalRevenue)}*")
            if (summary.manualCashIn > 0.0) {
                appendLine("Manual Cash In: ${formatPkr(summary.manualCashIn)}")
            }
            appendLine("Total Expenses: *${formatPkr(summary.totalExpenses)}*")
            appendLine("Net Cashflow: *${formatPkr(summary.netCash)}*")
            appendLine("Cash in Hand: ${formatPkr(summary.cashInHand)} | Digital/Bank: ${formatPkr(summary.digitalBalance)}")
            appendLine("------------------------------")
            appendLine("Total Orders: *${summary.totalOrders}*")
            appendLine("Delivered: ${summary.deliveredCount} | Active: ${summary.activeCount} | Cancelled: ${summary.cancelledCount}")
            appendLine("------------------------------")
            appendLine("*By Order Type:*")
            appendLine("• Delivery: ${summary.deliveryOrders} (${formatPkr(summary.deliveryRevenue)})")
            appendLine("• Takeaway: ${summary.takeawayOrders} (${formatPkr(summary.takeawayRevenue)})")
            appendLine("• Dine-In: ${summary.dineInOrders} (${formatPkr(summary.dineInRevenue)})")
            appendLine("------------------------------")
            appendLine("*By Payment Mode:*")
            appendLine("• Cash Sales: ${summary.cashOrders} (${formatPkr(summary.cashRevenue)})")
            appendLine("• Digital Sales: ${summary.digitalOrders} (${formatPkr(summary.digitalRevenue)})")
            append("  - Bank/Raast: ${formatPkr(summary.bankRaastRevenue)} | Wallet: ${formatPkr(summary.walletRevenue)}")
        }
    }

    fun openWhatsAppMessage(context: Context, phone: String?, message: String) {
        val normalized = phone?.let { normalizePhoneDigits(it) }.orEmpty()
        val encoded = try {
            URLEncoder.encode(message, "UTF-8")
        } catch (_: Exception) {
            message
        }
        val uri = if (normalized.length >= 10) {
            Uri.parse("https://wa.me/$normalized?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
            } catch (_: Exception) {
                Toast.makeText(context, "No app available to share message", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun dialCustomerPhone(context: Context, phone: String) {
        val cleaned = phone.trim().filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) {
            Toast.makeText(context, "No phone number available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open phone dialer", Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalUrl(context: Context, url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            Toast.makeText(context, "Invalid download URL configured", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open update link", Toast.LENGTH_SHORT).show()
        }
    }
}
