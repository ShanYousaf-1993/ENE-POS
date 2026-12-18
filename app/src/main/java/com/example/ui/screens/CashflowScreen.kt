package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CashflowCategories
import com.example.data.model.CashflowEntry
import com.example.data.model.CashflowEntryType
import com.example.data.model.CashflowSummary
import com.example.data.model.PaymentMethod
import com.example.data.model.ReportDateFilter
import com.example.data.model.SyncStatus
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.PosFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashflowScreen(
    entries: List<CashflowEntry>,
    summary: CashflowSummary,
    dateFilter: ReportDateFilter,
    customDateMs: Long?,
    pendingSyncCount: Int,
    onSelectDateFilter: (ReportDateFilter, Long?) -> Unit,
    onRecordEntry: (CashflowEntryType, String, PaymentMethod, String, Double) -> Unit,
    onDeleteLocalEntry: (CashflowEntry) -> Unit,
    onRetrySyncQueue: () -> Unit
) {
    val extras = EnePosThemeExtras.colors
    var sheetEntryType by remember { mutableStateOf<CashflowEntryType?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, dateFilter, customDateMs) {
        entries.filter { PosFormatters.matchesDateFilter(it.epochMs, dateFilter, customDateMs) }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Date Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cashflow & Expense Ledger",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (pendingSyncCount > 0) {
                        Surface(
                            onClick = onRetrySyncQueue,
                            color = extras.amberContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Sync,
                                    contentDescription = "Retry queued actions",
                                    tint = extras.amberSoft,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$pendingSyncCount Queued",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.amberSoft
                                )
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReportDateFilter.entries.forEachIndexed { idx, filter ->
                        SegmentedButton(
                            selected = dateFilter == filter,
                            onClick = {
                                if (filter == ReportDateFilter.CUSTOM) {
                                    showDatePicker = true
                                } else {
                                    onSelectDateFilter(filter, null)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, ReportDateFilter.entries.size),
                            modifier = Modifier.testTag("cashflow_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = if (filter == ReportDateFilter.CUSTOM && dateFilter == ReportDateFilter.CUSTOM && customDateMs != null) {
                                    PosFormatters.formatDateShort(customDateMs).substringBefore(" 20")
                                } else {
                                    filter.label
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Net Cashflow Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("net_cashflow_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NET CASHFLOW",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = PosFormatters.formatPkr(summary.netCashflow),
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (summary.netCashflow >= 0) extras.delivered else extras.cancelled,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (dateFilter == ReportDateFilter.CUSTOM && customDateMs != null) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(PosFormatters.formatDateShort(customDateMs))
                            }
                        }
                    }

                    HorizontalDivider(color = extras.border)

                    // Cash in Hand vs Digital / Bank Balance
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = extras.deliveredContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.Payments, contentDescription = null, tint = extras.delivered, modifier = Modifier.size(16.dp))
                                    Text("Cash in Hand", style = MaterialTheme.typography.labelMedium, color = extras.delivered)
                                }
                                Text(
                                    text = PosFormatters.formatPkr(summary.cashInHand),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extras.delivered,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = extras.skyBlueContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = extras.skyBlue, modifier = Modifier.size(16.dp))
                                    Text("Digital / Bank", style = MaterialTheme.typography.labelMedium, color = extras.skyBlue)
                                }
                                Text(
                                    text = PosFormatters.formatPkr(summary.digitalBalance),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extras.skyBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Inflow vs Outflow quick strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Inflow (Sales + Top-ups): ${PosFormatters.formatPkr(summary.totalSalesIn + summary.manualCashIn)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extras.delivered
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Expenses / Cash Out: ${PosFormatters.formatPkr(summary.totalCashOut)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extras.cancelled
                        )
                    }
                }
            }
        }

        // Quick Action Buttons: Record Cash In | Record Cash Out / Expense
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { sheetEntryType = CashflowEntryType.CASH_IN },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.delivered,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("record_cash_in_button")
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cash In", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { sheetEntryType = CashflowEntryType.EXPENSE },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.cancelled,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("record_expense_button")
                ) {
                    Icon(Icons.Default.RemoveCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cash Out", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ledger Entries (${filteredEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sales auto-included above",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textMuted
                )
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extras.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No Cash In / Expense entries for this period",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Cash In or Cash Out above to log vendor payments, bills, packaging, salaries, or opening float.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                CashflowEntryCard(
                    entry = entry,
                    onDelete = { onDeleteLocalEntry(entry) }
                )
            }
        }
    }

    sheetEntryType?.let { initialType ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetEntryType = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CashflowEntrySheet(
                initialType = initialType,
                onSubmit = { type, category, payMethod, note, amount ->
                    onRecordEntry(type, category, payMethod, note, amount)
                    sheetEntryType = null
                },
                onCancel = { sheetEntryType = null }
            )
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
                        onSelectDateFilter(ReportDateFilter.CUSTOM, pickerState.selectedDateMillis)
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
private fun CashflowEntryCard(
    entry: CashflowEntry,
    onDelete: () -> Unit
) {
    val extras = EnePosThemeExtras.colors
    val isIn = entry.entryType == CashflowEntryType.CASH_IN
    val accent = if (isIn) extras.delivered else extras.cancelled
    val accentBg = if (isIn) extras.deliveredContainer else extras.cancelledContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cashflow_entry_${entry.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extras.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accentBg,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isIn) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        contentDescription = entry.entryType.label,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (entry.syncStatus == SyncStatus.PENDING_LOCAL) {
                        Surface(
                            color = extras.amberContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = "Local Queue",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.amberSoft,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${entry.paymentMethod.label} • ${PosFormatters.formatDisplayTime(entry.timestamp, entry.epochMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIn) "+" else "-"}${PosFormatters.formatPkr(entry.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                if (entry.syncStatus == SyncStatus.PENDING_LOCAL) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove local entry",
                            tint = extras.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CashflowEntrySheet(
    initialType: CashflowEntryType,
    onSubmit: (CashflowEntryType, String, PaymentMethod, String, Double) -> Unit,
    onCancel: () -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    val categories = if (selectedType == CashflowEntryType.EXPENSE) {
        CashflowCategories.expenseCategories
    } else {
        CashflowCategories.cashInCategories
    }
    var selectedCategory by remember(selectedType) { mutableStateOf(categories.first()) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (selectedType == CashflowEntryType.CASH_IN) "Record Cash In" else "Record Cash Out / Expense",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CashflowEntryType.entries.forEachIndexed { idx, type ->
                SegmentedButton(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    shape = SegmentedButtonDefaults.itemShape(idx, CashflowEntryType.entries.size)
                ) {
                    Text(type.label, maxLines = 1)
                }
            }
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Amount (PKR)") },
            placeholder = { Text("e.g., 2500") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cashflow_amount_input")
        )

        Text("Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PaymentMethod.entries.forEachIndexed { idx, method ->
                SegmentedButton(
                    selected = paymentMethod == method,
                    onClick = { paymentMethod = method },
                    shape = SegmentedButtonDefaults.itemShape(idx, PaymentMethod.entries.size)
                ) {
                    Text(method.label, maxLines = 1)
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note / Description") },
            placeholder = { Text("Vendor name, bill ref, or details") },
            minLines = 2,
            maxLines = 3,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cashflow_note_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onSubmit(selectedType, selectedCategory, paymentMethod, note, amt)
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("cashflow_save_button")
            ) {
                Text("Save Entry", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
