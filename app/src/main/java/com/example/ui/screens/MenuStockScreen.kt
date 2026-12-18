package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.InventoryItem
import com.example.data.model.MenuItem
import com.example.data.model.MenuItemDraft
import com.example.data.model.SyncStatus
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.MenuSubTab
import com.example.util.PosFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuStockScreen(
    subTab: MenuSubTab,
    menuItems: List<MenuItem>,
    inventoryItems: List<InventoryItem>,
    menuSearchQuery: String,
    inventorySearchQuery: String,
    inventoryLowStockOnly: Boolean,
    lowStockCount: Int,
    isRefreshing: Boolean,
    updatingMenuIds: Set<String>,
    onSelectSubTab: (MenuSubTab) -> Unit,
    onMenuSearchChange: (String) -> Unit,
    onInventorySearchChange: (String) -> Unit,
    onToggleLowStockFilter: () -> Unit,
    onRefresh: () -> Unit,
    onSaveMenuItem: (MenuItemDraft, Boolean) -> Unit,
    onDeleteMenuItem: (MenuItem) -> Unit,
    onToggleStockQuick: (MenuItem, Boolean) -> Unit,
    onAdjustInventory: (InventoryItem, Int, String) -> Unit,
    onEditInventory: (InventoryItem, Int, Int, Boolean) -> Unit,
    onAddStandaloneInventory: (String, String, String, Int, Int) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    var showAddMenuSheet by remember { mutableStateOf(false) }
    var editingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var deletingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var showAddRawStockDialog by remember { mutableStateOf(false) }
    var editingInventoryItem by remember { mutableStateOf<InventoryItem?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-Tab Switcher: Menu CRUD | Inventory & Stock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MenuSubTab.entries.forEachIndexed { idx, tab ->
                    val label = if (tab == MenuSubTab.INVENTORY && lowStockCount > 0) {
                        "${tab.label} ($lowStockCount)"
                    } else {
                        tab.label
                    }
                    SegmentedButton(
                        selected = subTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, MenuSubTab.entries.size),
                        modifier = Modifier.testTag("menu_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        if (subTab == MenuSubTab.MENU_CRUD) {
            MenuCrudSubView(
                menuItems = menuItems,
                searchQuery = menuSearchQuery,
                isRefreshing = isRefreshing,
                updatingMenuIds = updatingMenuIds,
                onSearchChange = onMenuSearchChange,
                onRefresh = onRefresh,
                onAddClick = { showAddMenuSheet = true },
                onEditClick = { editingMenuItem = it },
                onDeleteClick = { deletingMenuItem = it },
                onToggleStock = onToggleStockQuick
            )
        } else {
            InventorySubView(
                inventoryItems = inventoryItems,
                searchQuery = inventorySearchQuery,
                lowStockOnly = inventoryLowStockOnly,
                lowStockCount = lowStockCount,
                isRefreshing = isRefreshing,
                onSearchChange = onInventorySearchChange,
                onToggleLowStockFilter = onToggleLowStockFilter,
                onRefresh = onRefresh,
                onAddRawStockClick = { showAddRawStockDialog = true },
                onAdjustQuantity = onAdjustInventory,
                onEditClick = { editingInventoryItem = it },
                onToggleInStock = { item, checked ->
                    val qty = if (checked && item.quantity <= 0) 10 else item.quantity
                    onEditInventory(item, qty, item.lowStockThreshold, checked)
                }
            )
        }
    }

    // Add / Edit Menu Item Bottom Sheet
    if (showAddMenuSheet || editingMenuItem != null) {
        val target = editingMenuItem
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showAddMenuSheet = false
                editingMenuItem = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            MenuItemEditorSheet(
                existing = target,
                onSave = { draft ->
                    onSaveMenuItem(draft, target != null)
                    showAddMenuSheet = false
                    editingMenuItem = null
                },
                onCancel = {
                    showAddMenuSheet = false
                    editingMenuItem = null
                }
            )
        }
    }

    // Delete Confirmation Dialog
    deletingMenuItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingMenuItem = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Delete Menu Item?") },
            text = {
                Text("Remove \"${item.name}\" (${PosFormatters.formatPkr(item.price)}) from Menu and linked inventory?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMenuItem(item)
                        deletingMenuItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extras.cancelled),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("confirm_delete_menu_item")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingMenuItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Standalone Kitchen / Raw Stock Dialog
    if (showAddRawStockDialog) {
        AddStandaloneStockDialog(
            onSave = { name, category, unit, qty, threshold ->
                onAddStandaloneInventory(name, category, unit, qty, threshold)
                showAddRawStockDialog = false
            },
            onDismiss = { showAddRawStockDialog = false }
        )
    }

    // Edit Inventory Qty & Alert Threshold Dialog
    editingInventoryItem?.let { item ->
        EditInventoryDialog(
            item = item,
            onSave = { qty, threshold, inStock ->
                onEditInventory(item, qty, threshold, inStock)
                editingInventoryItem = null
            },
            onDismiss = { editingInventoryItem = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuCrudSubView(
    menuItems: List<MenuItem>,
    searchQuery: String,
    isRefreshing: Boolean,
    updatingMenuIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (MenuItem) -> Unit,
    onDeleteClick: (MenuItem) -> Unit,
    onToggleStock: (MenuItem, Boolean) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    val filtered = remember(menuItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) menuItems else menuItems.filter {
            it.name.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.description.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.menu_search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .testTag("menu_search_input")
            )

            Button(
                onClick = onAddClick,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .height(56.dp)
                    .testTag("add_menu_item_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add menu item", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fastfood,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (menuItems.isEmpty()) "No menu items loaded yet" else "No menu items match search",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(onClick = onAddClick, shape = MaterialTheme.shapes.small) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Create First Menu Item")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val stockColor = if (item.inStock) extras.delivered else extras.cancelled
                        val stockBg = if (item.inStock) extras.deliveredContainer else extras.cancelledContainer
                        val isUpdating = updatingMenuIds.contains(item.id)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_stock_card_${item.id}"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, extras.border)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.imageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = item.imageUrl,
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Fastfood,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (item.isDeal) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = MaterialTheme.shapes.extraSmall
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.badge_deal),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = item.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = PosFormatters.formatPkr(item.price),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = extras.amberBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = stockBg,
                                                shape = MaterialTheme.shapes.extraSmall
                                            ) {
                                                Text(
                                                    text = if (item.inStock) stringResource(R.string.status_in_stock) else stringResource(R.string.status_sold_out),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = stockColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isUpdating) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                    } else {
                                        Switch(
                                            checked = item.inStock,
                                            onCheckedChange = { onToggleStock(item, it) },
                                            modifier = Modifier.testTag("stock_switch_${item.id}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { onEditClick(item) },
                                        modifier = Modifier.testTag("edit_menu_btn_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(
                                        onClick = { onDeleteClick(item) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = extras.cancelled),
                                        modifier = Modifier.testTag("delete_menu_btn_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventorySubView(
    inventoryItems: List<InventoryItem>,
    searchQuery: String,
    lowStockOnly: Boolean,
    lowStockCount: Int,
    isRefreshing: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleLowStockFilter: () -> Unit,
    onRefresh: () -> Unit,
    onAddRawStockClick: () -> Unit,
    onAdjustQuantity: (InventoryItem, Int, String) -> Unit,
    onEditClick: (InventoryItem) -> Unit,
    onToggleInStock: (InventoryItem, Boolean) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    val filtered = remember(inventoryItems, searchQuery, lowStockOnly) {
        val q = searchQuery.trim().lowercase()
        inventoryItems.filter { item ->
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            val matchLow = !lowStockOnly || item.isLowStock || item.isOutOfStock
            matchQuery && matchLow
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search stock or ingredients...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .testTag("inventory_search_input")
            )
            Button(
                onClick = onAddRawStockClick,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .height(56.dp)
                    .testTag("add_raw_stock_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add kitchen stock", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("Stock", fontWeight = FontWeight.Bold)
            }
        }

        // Low-Stock Alert Filter Banner
        if (lowStockCount > 0 || lowStockOnly) {
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onToggleLowStockFilter,
                color = if (lowStockOnly) extras.cancelled else extras.amberContainer,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, if (lowStockOnly) extras.cancelled else MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("inventory_low_stock_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (lowStockOnly) MaterialTheme.colorScheme.onError else extras.amberSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$lowStockCount item(s) Low or Out of Stock",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (lowStockOnly) MaterialTheme.colorScheme.onError else extras.amberSoft,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (lowStockOnly) "Show All" else "Filter Low",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (lowStockOnly) MaterialTheme.colorScheme.onError else extras.amberBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("No inventory items to show", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { item ->
                        InventoryItemCard(
                            item = item,
                            onDeductOne = { onAdjustQuantity(item, -1, "Manual Deduct -1") },
                            onRestockFive = { onAdjustQuantity(item, 5, "Quick Restock +5") },
                            onRestockTen = { onAdjustQuantity(item, 10, "Quick Restock +10") },
                            onEdit = { onEditClick(item) },
                            onToggleInStock = { onToggleInStock(item, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    onDeductOne: () -> Unit,
    onRestockFive: () -> Unit,
    onRestockTen: () -> Unit,
    onEdit: () -> Unit,
    onToggleInStock: (Boolean) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    val (statusLabel, statusColor, statusBg) = when {
        item.isOutOfStock -> Triple("Sold Out", extras.cancelled, extras.cancelledContainer)
        item.isLowStock -> Triple("Low Stock", extras.amberSoft, extras.amberContainer)
        else -> Triple("In Stock", extras.delivered, extras.deliveredContainer)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${item.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.isOutOfStock || item.isLowStock) 1.5.dp else 1.dp,
            color = if (item.isOutOfStock) extras.cancelled else if (item.isLowStock) MaterialTheme.colorScheme.primary else extras.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(color = statusBg, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${item.category} • Alert <= ${item.lowStockThreshold} ${item.unit}" +
                            if (item.syncStatus == SyncStatus.PENDING_LOCAL) " • Queued" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = item.inStock,
                    onCheckedChange = onToggleInStock,
                    modifier = Modifier.testTag("inv_switch_${item.id}")
                )
            }

            // Stock Quantity + Quick Restock / Deduct Buttons (48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "${item.quantity} ${item.unit}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onDeductOne,
                        enabled = item.quantity > 0,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("-1", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRestockFive,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("+5", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onRestockTen,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("+10", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit stock details")
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemEditorSheet(
    existing: MenuItem?,
    onSave: (MenuItemDraft) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category.orEmpty().ifBlank { "Fast Food" }) }
    var priceText by remember(existing?.id) { mutableStateOf(existing?.price?.toInt()?.toString().orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var imageUrl by remember(existing?.id) { mutableStateOf(existing?.imageUrl.orEmpty()) }
    var isDeal by remember(existing?.id) { mutableStateOf(existing?.isDeal ?: false) }
    var inStock by remember(existing?.id) { mutableStateOf(existing?.inStock ?: true) }
    var stockQtyText by remember(existing?.id) { mutableStateOf((existing?.stockQuantity ?: 25).toString()) }
    var lowThresholdText by remember(existing?.id) { mutableStateOf((existing?.lowStockThreshold ?: 5).toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (existing == null) "Add Menu Item / Deal" else "Edit Menu Item",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Item Name *") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("menu_editor_name_input")
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Price (PKR) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .testTag("menu_editor_price_input")
            )
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            minLines = 2,
            maxLines = 3,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = imageUrl,
            onValueChange = { imageUrl = it },
            label = { Text("Image URL (optional)") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = stockQtyText,
                onValueChange = { stockQtyText = it.filter { c -> c.isDigit() } },
                label = { Text("Stock Qty") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lowThresholdText,
                onValueChange = { lowThresholdText = it.filter { c -> c.isDigit() } },
                label = { Text("Low Stock Alert") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mark as Special Deal", style = MaterialTheme.typography.titleSmall)
            Switch(checked = isDeal, onCheckedChange = { isDeal = it })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("In Stock / Available", style = MaterialTheme.typography.titleSmall)
            Switch(checked = inStock, onCheckedChange = { inStock = it })
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && price > 0.0) {
                        onSave(
                            MenuItemDraft(
                                id = existing?.id.orEmpty(),
                                name = name,
                                category = category,
                                price = price,
                                description = description,
                                imageUrl = imageUrl,
                                isDeal = isDeal,
                                inStock = inStock,
                                stockQuantity = stockQtyText.toIntOrNull() ?: 25,
                                lowStockThreshold = lowThresholdText.toIntOrNull() ?: 5
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && (priceText.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("menu_editor_save_button")
            ) {
                Text(if (existing == null) "Add Item" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AddStandaloneStockDialog(
    onSave: (String, String, String, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Kitchen Stock") }
    var unit by remember { mutableStateOf("kg") }
    var qtyText by remember { mutableStateOf("10") }
    var thresholdText by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text("Add Kitchen / Raw Stock Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name *") },
                    placeholder = { Text("e.g., Chicken, Pizza Boxes, Cheese") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it.filter { c -> c.isDigit() } },
                        label = { Text("Low Alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            category,
                            unit,
                            qtyText.toIntOrNull() ?: 0,
                            thresholdText.toIntOrNull() ?: 3
                        )
                    }
                },
                enabled = name.isNotBlank(),
                shape = MaterialTheme.shapes.small
            ) {
                Text("Add Stock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditInventoryDialog(
    item: InventoryItem,
    onSave: (Int, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember(item.id) { mutableStateOf(item.quantity.toString()) }
    var thresholdText by remember(item.id) { mutableStateOf(item.lowStockThreshold.toString()) }
    var inStock by remember(item.id) { mutableStateOf(item.inStock) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text("Adjust Stock — ${item.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Current Stock (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it.filter { c -> c.isDigit() } },
                    label = { Text("Low Stock Alert Threshold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available / In Stock", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        qtyText.toIntOrNull() ?: item.quantity,
                        thresholdText.toIntOrNull() ?: item.lowStockThreshold,
                        inStock
                    )
                },
                shape = MaterialTheme.shapes.small
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
