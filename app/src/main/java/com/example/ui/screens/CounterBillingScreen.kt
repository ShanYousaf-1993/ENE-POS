package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.model.CustomerRecord
import com.example.data.model.MenuItem
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.BillingFormState
import com.example.util.PosFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterBillingScreen(
    menuItems: List<MenuItem>,
    customers: List<CustomerRecord>,
    billingState: BillingFormState,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddItem: (MenuItem) -> Unit,
    onDecrementItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerPhoneChange: (String) -> Unit,
    onSelectCustomer: (CustomerRecord) -> Unit,
    onKitchenNoteChange: (String) -> Unit,
    onDeliveryFeeChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onSubmitSale: () -> Unit,
    onRefreshMenu: () -> Unit
) {
    var showCheckoutSheet by remember { mutableStateOf(false) }

    val categories = remember(menuItems) {
        val dynamicCats = menuItems.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
        buildList {
            add("All")
            if (menuItems.any { it.isDeal }) add("Deals")
            addAll(dynamicCats)
        }
    }

    val filteredMenu = remember(menuItems, billingState.selectedCategory, billingState.searchQuery) {
        val q = billingState.searchQuery.trim().lowercase()
        menuItems.filter { item ->
            val catMatch = when (billingState.selectedCategory) {
                "All" -> true
                "Deals" -> item.isDeal
                else -> item.category.equals(billingState.selectedCategory, ignoreCase = true)
            }
            val searchMatch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
            catMatch && searchMatch
        }
    }

    val cartQtyMap = remember(billingState.cart) {
        billingState.cart.associate { it.menuItem.id to it.quantity }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar with EXACT required placeholder: "Search food or deals..."
        OutlinedTextField(
            value = billingState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.search_food_deals_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (billingState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("billing_search_input")
        )

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { category ->
                FilterChip(
                    selected = billingState.selectedCategory == category,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category) },
                    leadingIcon = if (category == "Deals") {
                        {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier.testTag("billing_category_${category.lowercase().replace(" ", "_")}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Menu List
        if (filteredMenu.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                        text = if (menuItems.isEmpty()) "No menu items synced yet" else "No items match your filter",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (menuItems.isEmpty()) {
                        OutlinedButton(onClick = onRefreshMenu) {
                            Text("Sync Menu from Sheet")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(filteredMenu, key = { it.id }) { item ->
                    BillingMenuItemCard(
                        item = item,
                        quantityInCart = cartQtyMap[item.id] ?: 0,
                        onAdd = { onAddItem(item) },
                        onDecrement = { onDecrementItem(item.id) }
                    )
                }
            }
        }

        // Sticky Bottom Checkout Bar
        Surface(
            color = EnePosThemeExtras.colors.deepNavBg,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp
        ) {
            Column {
                HorizontalDivider(color = EnePosThemeExtras.colors.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (billingState.totalItemCount == 0) {
                                "Cart Empty"
                            } else {
                                "${billingState.totalItemCount} item${if (billingState.totalItemCount > 1) "s" else ""} • ${billingState.orderType.label}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = PosFormatters.formatPkr(billingState.grandTotal),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = EnePosThemeExtras.colors.amberBright,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { showCheckoutSheet = true },
                        enabled = billingState.cart.isNotEmpty(),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("open_checkout_sheet_button")
                    ) {
                        Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Review & Bill", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!billingState.isSubmitting) showCheckoutSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CheckoutBillSheetContent(
                billingState = billingState,
                customers = customers,
                onAddItem = onAddItem,
                onDecrementItem = onDecrementItem,
                onClearCart = {
                    onClearCart()
                    showCheckoutSheet = false
                },
                onOrderTypeChange = onOrderTypeChange,
                onPaymentMethodChange = onPaymentMethodChange,
                onCustomerNameChange = onCustomerNameChange,
                onCustomerPhoneChange = onCustomerPhoneChange,
                onSelectCustomer = onSelectCustomer,
                onKitchenNoteChange = onKitchenNoteChange,
                onDeliveryFeeChange = onDeliveryFeeChange,
                onDiscountChange = onDiscountChange,
                onSubmitSale = {
                    onSubmitSale()
                    showCheckoutSheet = false
                }
            )
        }
    }
}

@Composable
private fun BillingMenuItemCard(
    item: MenuItem,
    quantityInCart: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.inStock, onClick = onAdd)
            .testTag("billing_menu_item_${item.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (quantityInCart > 0) {
                EnePosThemeExtras.colors.amberContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (quantityInCart > 0) 1.5.dp else 1.dp,
            color = if (quantityInCart > 0) MaterialTheme.colorScheme.primary else EnePosThemeExtras.colors.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(64.dp)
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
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
                            shape = RoundedCornerShape(6.dp)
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

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = PosFormatters.formatPkr(item.price),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = EnePosThemeExtras.colors.amberBright,
                        fontWeight = FontWeight.Bold
                    )
                    if (!item.inStock) {
                        Surface(
                            color = EnePosThemeExtras.colors.cancelledContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = stringResource(R.string.status_sold_out),
                                style = MaterialTheme.typography.labelSmall,
                                color = EnePosThemeExtras.colors.cancelled,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Touch-friendly 48.dp+ stepper / add button
            if (item.inStock) {
                if (quantityInCart == 0) {
                    Surface(
                        onClick = onAdd,
                        color = MaterialTheme.colorScheme.primary,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("add_item_btn_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add ${item.name}",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDecrement,
                            modifier = Modifier.testTag("dec_item_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease ${item.name}",
                                tint = EnePosThemeExtras.colors.amberBright
                            )
                        }
                        Text(
                            text = quantityInCart.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier.testTag("inc_item_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase ${item.name}",
                                tint = EnePosThemeExtras.colors.amberBright
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutBillSheetContent(
    billingState: BillingFormState,
    customers: List<CustomerRecord>,
    onAddItem: (MenuItem) -> Unit,
    onDecrementItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerPhoneChange: (String) -> Unit,
    onSelectCustomer: (CustomerRecord) -> Unit,
    onKitchenNoteChange: (String) -> Unit,
    onDeliveryFeeChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onSubmitSale: () -> Unit
) {
    val phoneSuggestions = remember(billingState.customerPhone, customers) {
        val digits = billingState.customerPhone.filter { it.isDigit() }
        if (digits.length < 3 || billingState.matchedCustomer != null) {
            emptyList()
        } else {
            customers.filter {
                it.phone.filter { ch -> ch.isDigit() }.contains(digits) ||
                    it.name.contains(billingState.customerPhone, ignoreCase = true)
            }.take(3)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Counter Bill Summary",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = onClearCart,
                modifier = Modifier.testTag("clear_cart_button")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear")
            }
        }

        // Cart Items
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                billingState.cart.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.menuItem.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${PosFormatters.formatPkr(line.menuItem.price)} each",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onDecrementItem(line.menuItem.id) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Remove one")
                            }
                            Text(
                                text = line.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onAddItem(line.menuItem) }) {
                                Icon(Icons.Default.Add, contentDescription = "Add one")
                            }
                        }
                        Text(
                            text = PosFormatters.formatPkr(line.lineTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Order Type Selector
        Text("Order Type", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            OrderType.entries.forEachIndexed { idx, type ->
                SegmentedButton(
                    selected = billingState.orderType == type,
                    onClick = { onOrderTypeChange(type) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = OrderType.entries.size),
                    modifier = Modifier.testTag("order_type_${type.name.lowercase()}")
                ) {
                    Text(type.label, maxLines = 1)
                }
            }
        }

        // Payment Method Selector
        Text("Payment Method", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PaymentMethod.entries.forEachIndexed { idx, method ->
                SegmentedButton(
                    selected = billingState.paymentMethod == method,
                    onClick = { onPaymentMethodChange(method) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = PaymentMethod.entries.size),
                    modifier = Modifier.testTag("payment_method_${method.name.lowercase()}")
                ) {
                    Text(method.label, maxLines = 1)
                }
            }
        }

        // Customer Phone lookup (matches cached Users sheet -> ENE-C...)
        OutlinedTextField(
            value = billingState.customerPhone,
            onValueChange = onCustomerPhoneChange,
            label = { Text(stringResource(R.string.label_customer_phone)) },
            placeholder = { Text("0300-1234567") },
            leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("billing_customer_phone_input")
        )

        billingState.matchedCustomer?.let { matched ->
            Surface(
                color = EnePosThemeExtras.colors.deliveredContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EnePosThemeExtras.colors.delivered,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Matched ${matched.name} (${matched.id})",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = EnePosThemeExtras.colors.delivered
                    )
                }
            }
        }

        if (phoneSuggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                phoneSuggestions.forEach { customer ->
                    Surface(
                        onClick = { onSelectCustomer(customer) },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(customer.name, style = MaterialTheme.typography.titleSmall)
                                Text(customer.phone, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = customer.id,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = billingState.customerName,
            onValueChange = onCustomerNameChange,
            label = { Text(stringResource(R.string.label_customer_name)) },
            placeholder = { Text("Walk-in Customer") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("billing_customer_name_input")
        )

        OutlinedTextField(
            value = billingState.kitchenNote,
            onValueChange = onKitchenNoteChange,
            label = { Text(stringResource(R.string.label_kitchen_note)) },
            placeholder = { Text("Less spicy, extra raita, etc.") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("billing_kitchen_note_input")
        )

        // Delivery Fee & Discount Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (billingState.orderType == OrderType.DELIVERY) {
                OutlinedTextField(
                    value = billingState.deliveryFeeText,
                    onValueChange = onDeliveryFeeChange,
                    label = { Text("Delivery Fee (Rs.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("billing_delivery_fee_input")
                )
            }
            OutlinedTextField(
                value = billingState.discountText,
                onValueChange = onDiscountChange,
                label = { Text("Discount (Rs.)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .testTag("billing_discount_input")
            )
        }

        HorizontalDivider()

        // Totals Summary
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                Text(
                    PosFormatters.formatPkr(billingState.subtotal),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                )
            }
            if (billingState.deliveryFee > 0.0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Delivery Fee", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        PosFormatters.formatPkr(billingState.deliveryFee),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
            }
            if (billingState.discount > 0.0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Discount", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "-${PosFormatters.formatPkr(billingState.discount)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Grand Total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = PosFormatters.formatPkr(billingState.grandTotal),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = EnePosThemeExtras.colors.amberBright,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Button(
            onClick = onSubmitSale,
            enabled = !billingState.isSubmitting && billingState.cart.isNotEmpty(),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_counter_order_button")
        ) {
            if (billingState.isSubmitting) {
                CircularProgressIndicator(
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Saving to Transactions...")
            } else {
                Text(
                    text = "${stringResource(R.string.action_place_order)} • ${PosFormatters.formatPkr(billingState.grandTotal)}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
