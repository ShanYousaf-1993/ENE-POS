package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ApiConfig
import com.example.data.model.DispatchTemplate
import com.example.data.model.ReceiptData
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.PosFormatters

@Composable
fun ReceiptModal(
    receipt: ReceiptData,
    onCloseNewOrder: () -> Unit
) {
    val context = LocalContext.current
    var showDispatchTemplates by remember { mutableStateOf(false) }
    val extras = EnePosThemeExtras.colors

    Dialog(
        onDismissRequest = { /* Keep modal locked against accidental outside taps; use Close / New Order */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        // Full-screen dark backdrop so underlying tabs cannot be accidentally tapped
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* intentionally consume backdrop taps */ }
                )
                .systemBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Authentic Thermal Paper Receipt Card (Constant across Light & Dark themes)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("order_receipt_modal"),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = extras.thermalPaper),
                border = BorderStroke(1.dp, extras.thermalDivider),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Compact Official Thermal Header
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ene_official_logo),
                            contentDescription = "Eat N Earn Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 76.dp, height = 48.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                        )
                        Text(
                            text = ApiConfig.RESTAURANT_BRAND,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = extras.thermalInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = ApiConfig.BRANCH_FULL_ADDRESS,
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.thermalMuted,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Phone/WhatsApp: ${ApiConfig.BRANCH_PHONE}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extras.thermalMuted
                        )
                    }

                    HorizontalDivider(color = extras.thermalDivider, thickness = 1.dp)

                    // Order & Customer Details (JetBrains Mono for IDs & phone)
                    Surface(
                        color = Color(0xFFF6EFE0),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, extras.thermalDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ThermalMetaRow("Order ID", receipt.orderId, monospaceValue = true, highlight = true)
                            if (receipt.customerId.isNotBlank()) {
                                ThermalMetaRow("Customer ID", receipt.customerId, monospaceValue = true)
                            }
                            ThermalMetaRow("Customer", receipt.customerName)
                            if (receipt.customerPhone.isNotBlank()) {
                                ThermalMetaRow("Phone", receipt.customerPhone, monospaceValue = true)
                            }
                            ThermalMetaRow("Type / Pay", "${receipt.orderType.label} • ${receipt.paymentMethod.label}")
                            ThermalMetaRow("Time", receipt.timestamp, monospaceValue = true)
                        }
                    }

                    // Itemized List
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "ITEMS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extras.thermalMuted,
                            fontWeight = FontWeight.Bold
                        )
                        if (receipt.items.isNotEmpty()) {
                            receipt.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "${item.quantity}x ${item.name}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = extras.thermalInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = PosFormatters.formatPkr(item.lineTotal),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = extras.thermalInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = receipt.itemsSummaryFallback.ifBlank { "Counter Order" },
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = extras.thermalInk
                            )
                        }

                        if (receipt.kitchenNote.isNotBlank()) {
                            Text(
                                text = "Note: ${receipt.kitchenNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.thermalMuted
                            )
                        }
                    }

                    HorizontalDivider(color = extras.thermalDivider, thickness = 1.dp)

                    // Totals — NO extra taglines below Grand Total!
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ThermalAmountRow("Subtotal", PosFormatters.formatPkr(receipt.subtotal))
                        if (receipt.deliveryFee > 0.0) {
                            ThermalAmountRow("Delivery Fee", PosFormatters.formatPkr(receipt.deliveryFee))
                        }
                        if (receipt.discount > 0.0) {
                            ThermalAmountRow("Discount", "-${PosFormatters.formatPkr(receipt.discount)}")
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Grand Total",
                                style = MaterialTheme.typography.titleLarge,
                                color = extras.thermalInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = PosFormatters.formatPkr(receipt.grandTotal),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = BrandAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("receipt_grand_total")
                            )
                        }
                    }

                    // Compact Action Buttons — ALL fit cleanly inside viewport
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val text = PosFormatters.buildReceiptWhatsAppText(receipt)
                                PosFormatters.openWhatsAppMessage(context, receipt.customerPhone, text)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.whatsapp,
                                contentColor = extras.onWhatsapp
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("receipt_share_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_share_whatsapp), fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDispatchTemplates = true },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.2.dp, BrandAmber),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.thermalInk),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("receipt_dispatch_update_button")
                            ) {
                                Icon(
                                    Icons.Default.LocalShipping,
                                    contentDescription = null,
                                    tint = BrandAmber,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.action_dispatch_update),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    PosFormatters.dialCustomerPhone(context, receipt.customerPhone)
                                },
                                enabled = receipt.customerPhone.isNotBlank(),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, extras.thermalDivider),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = extras.thermalInk),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("receipt_call_customer_button")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.action_call_customer),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = onCloseNewOrder,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.thermalInk,
                                contentColor = extras.thermalPaper
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("receipt_close_new_order_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_close_new_order), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDispatchTemplates) {
        AlertDialog(
            onDismissRequest = { showDispatchTemplates = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Send WhatsApp Dispatch Update") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DispatchTemplate.entries.forEach { template ->
                        Surface(
                            onClick = {
                                showDispatchTemplates = false
                                val msg = PosFormatters.buildDispatchTemplateMessage(receipt, template)
                                PosFormatters.openWhatsAppMessage(context, receipt.customerPhone, msg)
                            },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extras.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dispatch_template_${template.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = template.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extras.amberBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = template.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDispatchTemplates = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ThermalMetaRow(
    label: String,
    value: String,
    monospaceValue: Boolean = false,
    highlight: Boolean = false
) {
    val extras = EnePosThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = extras.thermalMuted
        )
        Text(
            text = value,
            style = if (monospaceValue) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
            } else {
                MaterialTheme.typography.bodySmall
            },
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) BrandAmber else extras.thermalInk
        )
    }
}

@Composable
private fun ThermalAmountRow(label: String, amountText: String) {
    val extras = EnePosThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = extras.thermalMuted
        )
        Text(
            text = amountText,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = extras.thermalInk,
            fontWeight = FontWeight.SemiBold
        )
    }
}
