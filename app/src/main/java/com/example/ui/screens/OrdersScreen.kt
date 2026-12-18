package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PosOrder
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.PosFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    orders: List<PosOrder>,
    selectedFilter: OrderStatus?,
    isRefreshing: Boolean,
    updatingOrderIds: Set<String>,
    newOrdersAlertCount: Int,
    onSelectFilter: (OrderStatus?) -> Unit,
    onRefresh: () -> Unit,
    onDismissNewOrderAlert: () -> Unit,
    onUpdateStatus: (PosOrder, OrderStatus) -> Unit,
    onOpenReceipt: (PosOrder) -> Unit
) {
    var orderPendingCancel by remember { mutableStateOf<PosOrder?>(null) }

    val filteredOrders = remember(orders, selectedFilter) {
        if (selectedFilter == null) orders else orders.filter { it.status == selectedFilter }
    }

    val statusCounts = remember(orders) {
        OrderStatus.entries.associateWith { st -> orders.count { it.status == st } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Incoming new order subtle alert bar
        AnimatedVisibility(visible = newOrdersAlertCount > 0) {
            Surface(
                onClick = {
                    onSelectFilter(OrderStatus.PENDING)
                    onDismissNewOrderAlert()
                },
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_orders_alert_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "$newOrdersAlertCount new incoming order${if (newOrdersAlertCount > 1) "s" else ""} — Tap to view Pending",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onDismissNewOrderAlert) {
                        Text("Dismiss", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }

        // Filter Pills: All | Pending | Preparing | Out for Delivery | Delivered | Cancelled
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { onSelectFilter(null) },
                    label = { Text("All (${orders.size})") },
                    modifier = Modifier.testTag("order_filter_all")
                )
            }
            items(OrderStatus.entries) { status ->
                val count = statusCounts[status] ?: 0
                val isSelected = selectedFilter == status
                val isPendingHighlight = status == OrderStatus.PENDING && count > 0 && !isSelected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFilter(status) },
                    label = {
                        Text(
                            text = "${status.label} ($count)",
                            fontWeight = if (isSelected || isPendingHighlight) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = if (isPendingHighlight) {
                        FilterChipDefaults.filterChipColors(
                            containerColor = EnePosThemeExtras.colors.pendingContainer,
                            labelColor = EnePosThemeExtras.colors.pending
                        )
                    } else {
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    },
                    modifier = Modifier.testTag("order_filter_${status.name.lowercase()}")
                )
            }
        }

        // Pull-to-Refresh Kitchen & Dispatch Board
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filteredOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = stringResource(R.string.orders_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.orders_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("orders_empty_refresh_button")
                        ) {
                            Text("Refresh Queue")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredOrders, key = { it.orderId }) { order ->
                        OrderQueueCard(
                            order = order,
                            isUpdating = updatingOrderIds.contains(order.orderId),
                            onAdvanceStatus = { next -> onUpdateStatus(order, next) },
                            onRequestCancel = { orderPendingCancel = order },
                            onOpenReceipt = { onOpenReceipt(order) }
                        )
                    }
                }
            }
        }
    }

    orderPendingCancel?.let { targetOrder ->
        AlertDialog(
            onDismissRequest = { orderPendingCancel = null },
            shape = MaterialTheme.shapes.extraLarge,
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("${stringResource(R.string.cancel_order_confirm_title)} (${targetOrder.orderId})") },
            text = {
                Text(
                    text = "Cancel ${targetOrder.customerName}'s order (${PosFormatters.formatPkr(targetOrder.amount)})? ${stringResource(R.string.cancel_order_confirm_body)}"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(targetOrder, OrderStatus.CANCELLED)
                        orderPendingCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_cancel_order_button")
                ) {
                    Text(stringResource(R.string.action_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { orderPendingCancel = null },
                    modifier = Modifier.testTag("keep_order_button")
                ) {
                    Text(stringResource(R.string.action_keep_order))
                }
            }
        )
    }
}

@Composable
private fun OrderQueueCard(
    order: PosOrder,
    isUpdating: Boolean,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onRequestCancel: () -> Unit,
    onOpenReceipt: () -> Unit
) {
    val (statusColor, statusContainer) = statusColorsFor(order.status)
    val nextStatus = order.status.nextStatus()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.orderId}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (order.status == OrderStatus.PENDING) 1.5.dp else 1.dp,
            color = if (order.status == OrderStatus.PENDING) statusColor else EnePosThemeExtras.colors.border
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Order ID, Customer ID, Status Badge, Receipt Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = order.orderId,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.customerId.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = order.customerId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = statusContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = order.status.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenReceipt,
                        modifier = Modifier.testTag("order_receipt_btn_${order.orderId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = "Open receipt and WhatsApp dispatch",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Second Row: Order Type badge + Customer Name & Phone + Timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OrderTypePill(order.orderType)
                    Column {
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (order.customerPhone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = order.customerPhone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = PosFormatters.formatDisplayTime(order.timestamp, order.sortEpochMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Items Summary Box
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = order.itemsSummary.ifBlank { "Counter Sale" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            // Payment & Grand Total Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = order.paymentModeRaw.ifBlank { order.paymentMethod.label },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = PosFormatters.formatPkr(order.amount),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = EnePosThemeExtras.colors.amberBright,
                    fontWeight = FontWeight.Bold
                )
            }

            // Action Buttons (One-tap status flow + Cancel)
            if (nextStatus != null || order.status != OrderStatus.CANCELLED) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (nextStatus != null) {
                        Button(
                            onClick = { onAdvanceStatus(nextStatus) },
                            enabled = !isUpdating,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("advance_status_${order.orderId}")
                        ) {
                            if (isUpdating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "Mark ${nextStatus.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (nextStatus == OrderStatus.DELIVERED) Icons.Default.CheckCircle else Icons.Default.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (order.status == OrderStatus.DELIVERED) {
                        OutlinedButton(
                            onClick = onOpenReceipt,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt & WhatsApp")
                        }
                    }

                    if (order.status != OrderStatus.CANCELLED && order.status != OrderStatus.DELIVERED) {
                        OutlinedButton(
                            onClick = onRequestCancel,
                            enabled = !isUpdating,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("cancel_order_btn_${order.orderId}")
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderTypePill(orderType: OrderType) {
    val extras = EnePosThemeExtras.colors
    val icon = when (orderType) {
        OrderType.DELIVERY -> Icons.Default.DeliveryDining
        OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
        OrderType.DINE_IN -> Icons.Default.Restaurant
    }
    Surface(
        color = extras.skyBlueContainer,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extras.skyBlue,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = orderType.label,
                style = MaterialTheme.typography.labelMedium,
                color = extras.skyBlue,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun statusColorsFor(status: OrderStatus): Pair<Color, Color> {
    val c = EnePosThemeExtras.colors
    return when (status) {
        OrderStatus.PENDING -> c.pending to c.pendingContainer
        OrderStatus.PREPARING -> c.preparing to c.preparingContainer
        OrderStatus.OUT_FOR_DELIVERY -> c.dispatch to c.dispatchContainer
        OrderStatus.DELIVERED -> c.delivered to c.deliveredContainer
        OrderStatus.CANCELLED -> c.cancelled to c.cancelledContainer
    }
}
