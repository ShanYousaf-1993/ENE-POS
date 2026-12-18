package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApiConfig
import com.example.data.model.BuyerSortMode
import com.example.data.model.CustomerAnalytics
import com.example.data.model.ReportDateFilter
import com.example.data.model.ShiftSummary
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ReportsSubTab
import com.example.util.PosFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    subTab: ReportsSubTab,
    selectedFilter: ReportDateFilter,
    customDateMs: Long?,
    summary: ShiftSummary,
    buyers: List<CustomerAnalytics>,
    buyerSearchQuery: String,
    buyerSortMode: BuyerSortMode,
    staffEmail: String,
    onSelectSubTab: (ReportsSubTab) -> Unit,
    onSelectFilter: (ReportDateFilter, Long?) -> Unit,
    onBuyerSearchChange: (String) -> Unit,
    onBuyerSortChange: (BuyerSortMode) -> Unit
) {
    val context = LocalContext.current
    val extras = EnePosThemeExtras.colors
    var showDatePicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-Tab Switcher: Shift Closing | Top Buyers
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            ReportsSubTab.entries.forEachIndexed { idx, tab ->
                SegmentedButton(
                    selected = subTab == tab,
                    onClick = { onSelectSubTab(tab) },
                    shape = SegmentedButtonDefaults.itemShape(idx, ReportsSubTab.entries.size),
                    modifier = Modifier.testTag("reports_subtab_${tab.name.lowercase()}")
                ) {
                    Text(tab.label, maxLines = 1)
                }
            }
        }

        if (subTab == ReportsSubTab.TOP_BUYERS) {
            TopBuyersContent(
                buyers = buyers,
                searchQuery = buyerSearchQuery,
                sortMode = buyerSortMode,
                onSearchChange = onBuyerSearchChange,
                onSortChange = onBuyerSortChange
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date Filter: Today / Yesterday / Custom / All
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReportDateFilter.entries.forEachIndexed { idx, filter ->
                        SegmentedButton(
                            selected = selectedFilter == filter,
                            onClick = {
                                if (filter == ReportDateFilter.CUSTOM) {
                                    showDatePicker = true
                                } else {
                                    onSelectFilter(filter, null)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, ReportDateFilter.entries.size),
                            modifier = Modifier.testTag("report_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = if (filter == ReportDateFilter.CUSTOM && selectedFilter == ReportDateFilter.CUSTOM && customDateMs != null) {
                                    PosFormatters.formatDateShort(customDateMs).substringBefore(" 20")
                                } else {
                                    filter.label
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                // Financial Hero Card: Sales, Expenses & Net Cash
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_revenue_kpi_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val periodTitle = if (selectedFilter == ReportDateFilter.CUSTOM && customDateMs != null) {
                            PosFormatters.formatDateShort(customDateMs)
                        } else {
                            selectedFilter.label
                        }
                        Text(
                            text = "Net Cashflow ($periodTitle)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Text(
                            text = PosFormatters.formatPkr(summary.netCash),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cash in Hand: ${PosFormatters.formatPkr(summary.cashInHand)} • Digital: ${PosFormatters.formatPkr(summary.digitalBalance)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        Text(
                            text = ApiConfig.BRANCH_HEADER,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                }

                // Sales vs Expenses KPI Pair
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoneyKpiCard(
                        title = "Total Sales",
                        amount = summary.totalRevenue,
                        subtitle = if (summary.manualCashIn > 0) "+${PosFormatters.formatPkr(summary.manualCashIn)} top-up" else "Orders revenue",
                        icon = Icons.Default.TrendingUp,
                        accent = extras.delivered,
                        container = extras.deliveredContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MoneyKpiCard(
                        title = "Total Expenses",
                        amount = summary.totalExpenses,
                        subtitle = "${summary.expensesByCategory.size} categories",
                        icon = Icons.Default.TrendingDown,
                        accent = extras.cancelled,
                        container = extras.cancelledContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Order Status KPI Row: Total Orders | Delivered | Cancelled
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallKpiCard(
                        title = "Orders",
                        value = summary.totalOrders.toString(),
                        subtitle = "${summary.activeCount} active",
                        icon = Icons.Default.ReceiptLong,
                        accentColor = extras.amberBright,
                        modifier = Modifier.weight(1f)
                    )
                    SmallKpiCard(
                        title = "Delivered",
                        value = summary.deliveredCount.toString(),
                        subtitle = "Completed",
                        icon = Icons.Default.CheckCircle,
                        accentColor = extras.delivered,
                        modifier = Modifier.weight(1f)
                    )
                    SmallKpiCard(
                        title = "Cancelled",
                        value = summary.cancelledCount.toString(),
                        subtitle = "Voided",
                        icon = Icons.Default.Cancel,
                        accentColor = extras.cancelled,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Breakdown by Order Type
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Breakdown by Order Type",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val revBase = summary.totalRevenue.coerceAtLeast(1.0)
                        BreakdownBarRow(
                            icon = Icons.Default.DeliveryDining,
                            label = "Delivery",
                            countText = "${summary.deliveryOrders} orders",
                            amount = summary.deliveryRevenue,
                            fraction = (summary.deliveryRevenue / revBase).toFloat().coerceIn(0f, 1f),
                            barColor = extras.skyBlue
                        )
                        BreakdownBarRow(
                            icon = Icons.Default.ShoppingBag,
                            label = "Takeaway",
                            countText = "${summary.takeawayOrders} orders",
                            amount = summary.takeawayRevenue,
                            fraction = (summary.takeawayRevenue / revBase).toFloat().coerceIn(0f, 1f),
                            barColor = MaterialTheme.colorScheme.primary
                        )
                        BreakdownBarRow(
                            icon = Icons.Default.Restaurant,
                            label = "Dine-In",
                            countText = "${summary.dineInOrders} orders",
                            amount = summary.dineInRevenue,
                            fraction = (summary.dineInRevenue / revBase).toFloat().coerceIn(0f, 1f),
                            barColor = extras.delivered
                        )
                    }
                }

                // Breakdown by Payment Mode
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Breakdown by Payment Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val revBase = summary.totalRevenue.coerceAtLeast(1.0)
                        BreakdownBarRow(
                            icon = Icons.Default.Payments,
                            label = "Cash Sales",
                            countText = "${summary.cashOrders} orders",
                            amount = summary.cashRevenue,
                            fraction = (summary.cashRevenue / revBase).toFloat().coerceIn(0f, 1f),
                            barColor = extras.delivered
                        )
                        BreakdownBarRow(
                            icon = Icons.Default.AccountBalance,
                            label = "Digital (Raast / Wallet)",
                            countText = "${summary.digitalOrders} orders",
                            amount = summary.digitalRevenue,
                            fraction = (summary.digitalRevenue / revBase).toFloat().coerceIn(0f, 1f),
                            barColor = extras.skyBlue
                        )
                        HorizontalDivider(color = extras.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Bank / Raast: ${PosFormatters.formatPkr(summary.bankRaastRevenue)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Wallet: ${PosFormatters.formatPkr(summary.walletRevenue)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Expense Breakdown by Category (if any expenses logged)
                if (summary.expensesByCategory.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, extras.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Expenses by Category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val expBase = summary.totalExpenses.coerceAtLeast(1.0)
                            summary.expensesByCategory.entries
                                .sortedByDescending { it.value }
                                .forEach { (cat, amt) ->
                                    BreakdownBarRow(
                                        icon = Icons.Default.TrendingDown,
                                        label = cat,
                                        countText = "${((amt / expBase) * 100).toInt()}%",
                                        amount = amt,
                                        fraction = (amt / expBase).toFloat().coerceIn(0f, 1f),
                                        barColor = extras.cancelled
                                    )
                                }
                        }
                    }
                }

                // 1-Tap Share Closing Report on WhatsApp
                Button(
                    onClick = {
                        val reportText = PosFormatters.buildClosingReportWhatsAppText(
                            filter = selectedFilter,
                            customDateMs = customDateMs,
                            summary = summary,
                            staffEmail = staffEmail
                        )
                        PosFormatters.openWhatsAppMessage(context, null, reportText)
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.whatsapp,
                        contentColor = extras.onWhatsapp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("share_closing_report_whatsapp_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_share_closing_report),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = customDateMs ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        onSelectFilter(ReportDateFilter.CUSTOM, pickerState.selectedDateMillis)
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun MoneyKpiCard(
    title: String,
    amount: Double,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = container,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
            }
            Text(
                text = PosFormatters.formatPkr(amount),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun SmallKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EnePosThemeExtras.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor
            )
        }
    }
}

@Composable
private fun BreakdownBarRow(
    icon: ImageVector,
    label: String,
    countText: String,
    amount: Double,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = barColor.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.extraSmall,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = barColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = PosFormatters.formatPkr(amount),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(if (amount > 0) 0.04f else 0f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
