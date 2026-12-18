package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BuyerSortMode
import com.example.data.model.CustomerAnalytics
import com.example.data.model.OrderType
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.PosFormatters

@Composable
fun TopBuyersContent(
    buyers: List<CustomerAnalytics>,
    searchQuery: String,
    sortMode: BuyerSortMode,
    onSearchChange: (String) -> Unit,
    onSortChange: (BuyerSortMode) -> Unit
) {
    val context = LocalContext.current
    val extras = EnePosThemeExtras.colors

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, phone, or ENE-C ID...") },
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
                    .fillMaxWidth()
                    .testTag("buyers_search_input")
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                BuyerSortMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = sortMode == mode,
                        onClick = { onSortChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, BuyerSortMode.entries.size),
                        modifier = Modifier.testTag("buyer_sort_${mode.name.lowercase()}")
                    ) {
                        Text(mode.label, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (buyers.isEmpty()) {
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
                        imageVector = Icons.Default.PeopleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No customer analytics yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Orders & registered Users from Google Sheets are ranked here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                item {
                    val topBuyer = buyers.first()
                    Surface(
                        color = extras.amberContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = extras.amberSoft,
                                modifier = Modifier.size(32.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TOP VIP BUYER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.amberSoft
                                )
                                Text(
                                    text = topBuyer.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${topBuyer.orderCount} orders • ${PosFormatters.formatPkr(topBuyer.totalSpend)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extras.amberBright
                                )
                            }
                            Text(
                                text = "${buyers.size} buyers",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.amberSoft
                            )
                        }
                    }
                }

                items(buyers, key = { "${it.rank}_${it.customerId}_${it.phone}_${it.name}" }) { buyer ->
                    BuyerRankCard(
                        buyer = buyer,
                        onWhatsApp = {
                            val msg = PosFormatters.buildBuyerWhatsAppGreeting(buyer)
                            PosFormatters.openWhatsAppMessage(context, buyer.phone, msg)
                        },
                        onCall = {
                            PosFormatters.dialCustomerPhone(context, buyer.phone)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BuyerRankCard(
    buyer: CustomerAnalytics,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit
) {
    val extras = EnePosThemeExtras.colors
    val rankBg = when (buyer.rank) {
        1 -> Color(0xFFD97706)
        2 -> Color(0xFF64748B)
        3 -> Color(0xFF9A5B25)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val rankText = if (buyer.rank <= 3) Color.White else MaterialTheme.colorScheme.onSurface

    val prefIcon = when (buyer.preferredOrderType) {
        OrderType.DELIVERY -> Icons.Default.DeliveryDining
        OrderType.TAKEAWAY -> Icons.Default.ShoppingBag
        OrderType.DINE_IN -> Icons.Default.Restaurant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("buyer_card_${buyer.rank}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extras.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = rankBg,
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "#${buyer.rank}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = rankText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = buyer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (buyer.customerId.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = buyer.customerId,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            if (buyer.phone.isNotBlank()) append(buyer.phone) else append("No phone")
                            if (buyer.city.isNotBlank()) append(" • ").append(buyer.city)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = PosFormatters.formatPkr(buyer.totalSpend),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extras.amberBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${buyer.orderCount} order${if (buyer.orderCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.delivered
                    )
                }
            }

            // Last Order & Preferred Order Type row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = extras.skyBlueContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(prefIcon, contentDescription = null, tint = extras.skyBlue, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Prefers ${buyer.preferredOrderType.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.skyBlue
                        )
                    }
                }
                Text(
                    text = "Last: ${buyer.lastOrderTimestamp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textMuted
                )
            }

            // 1-Tap WhatsApp & Call Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onWhatsApp,
                    enabled = buyer.phone.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.whatsapp,
                        contentColor = extras.onWhatsapp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buyer_whatsapp_btn_${buyer.rank}")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCall,
                    enabled = buyer.phone.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buyer_call_btn_${buyer.rank}")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
