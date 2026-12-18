package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.ApiConfig
import com.example.data.model.AppUpdateConfig
import com.example.ui.theme.EnePosThemeExtras
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.PosTab
import com.example.util.PosFormatters

@Composable
fun PosTopHeader(
    staffEmail: String,
    lastSyncMs: Long,
    isRefreshing: Boolean,
    isDarkTheme: Boolean,
    soundAlertsEnabled: Boolean,
    pendingSyncCount: Int,
    onRefresh: () -> Unit,
    onToggleSoundAlerts: () -> Unit,
    onToggleTheme: () -> Unit,
    onRetrySyncQueue: () -> Unit,
    onLockTerminal: () -> Unit,
    onSwitchStaff: () -> Unit
) {
    var showLockMenu by remember { mutableStateOf(false) }
    val extras = EnePosThemeExtras.colors

    Surface(
        color = extras.deepNavBg,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color(0xFF0B101B),
                            shape = MaterialTheme.shapes.extraSmall,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.size(width = 42.dp, height = 28.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ene_official_logo),
                                contentDescription = "ENE Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ENE POS",
                                style = MaterialTheme.typography.titleSmall,
                                color = extras.amberBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = PosFormatters.formatSyncClock(lastSyncMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.textMuted,
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSoundAlerts,
                            modifier = Modifier.testTag("header_sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (soundAlertsEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = if (soundAlertsEnabled) "New order alerts on" else "New order alerts muted",
                                tint = if (soundAlertsEnabled) extras.delivered else extras.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                            modifier = Modifier.testTag("header_refresh_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("header_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = stringResource(R.string.action_toggle_theme),
                                tint = extras.amberBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Surface(
                            onClick = { showLockMenu = true },
                            color = extras.amberContainer,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("header_lock_switch_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = stringResource(R.string.action_lock_switch),
                                    tint = extras.amberSoft,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Lock",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.amberSoft,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            DropdownMenu(
                                expanded = showLockMenu,
                                onDismissRequest = { showLockMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "Active Staff",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = staffEmail.ifBlank { "Admin" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = { showLockMenu = false }
                                )
                                if (pendingSyncCount > 0) {
                                    DropdownMenuItem(
                                        text = { Text("Retry $pendingSyncCount Queued Admin Sync(s)") },
                                        onClick = {
                                            showLockMenu = false
                                            onRetrySyncQueue()
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Lock Terminal (Quick Resume)") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    onClick = {
                                        showLockMenu = false
                                        onLockTerminal()
                                    },
                                    modifier = Modifier.testTag("menu_lock_terminal")
                                )
                                DropdownMenuItem(
                                    text = { Text("Switch Staff Account") },
                                    onClick = {
                                        showLockMenu = false
                                        onSwitchStaff()
                                    },
                                    modifier = Modifier.testTag("menu_switch_staff")
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(5.dp))

                // Exact "Samundri Road, Hari Singh Pul" without truncation
                Text(
                    text = ApiConfig.BRANCH_HEADER,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    softWrap = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("header_branch_address")
                )
            }
            HorizontalDivider(color = extras.border, thickness = 1.dp)
        }
    }
}

@Composable
fun OfflineStatusBanner(
    detail: String,
    onRetry: () -> Unit
) {
    val extras = EnePosThemeExtras.colors
    Surface(
        color = extras.cancelledContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = extras.cancelled,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.offline_banner_message),
                    style = MaterialTheme.typography.labelLarge,
                    color = extras.errorText
                )
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.errorText.copy(alpha = 0.85f),
                        maxLines = 2
                    )
                }
            }
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("offline_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.action_retry),
                    color = extras.errorText,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PosBottomBar(
    selectedTab: PosTab,
    pendingOrdersCount: Int,
    cartItemCount: Int,
    lowStockCount: Int,
    onSelectTab: (PosTab) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    Column {
        HorizontalDivider(color = extras.border, thickness = 1.dp)
        NavigationBar(
            containerColor = extras.deepNavBg,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            PosTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val badgeCount = when (tab) {
                    PosTab.ORDERS -> pendingOrdersCount
                    PosTab.NEW_BILL -> cartItemCount
                    PosTab.MENU_STOCK -> lowStockCount
                    else -> 0
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                    icon = {
                        PosTabIcon(tab = tab, selected = selected, badgeCount = badgeCount)
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = extras.amberBright,
                        selectedTextColor = extras.amberBright,
                        indicatorColor = extras.amberContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
fun PosSideNavigationRail(
    selectedTab: PosTab,
    pendingOrdersCount: Int,
    cartItemCount: Int,
    lowStockCount: Int,
    onSelectTab: (PosTab) -> Unit
) {
    val extras = EnePosThemeExtras.colors
    NavigationRail(
        containerColor = extras.deepNavBg
    ) {
        Spacer(Modifier.height(12.dp))
        PosTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val badgeCount = when (tab) {
                PosTab.ORDERS -> pendingOrdersCount
                PosTab.NEW_BILL -> cartItemCount
                PosTab.MENU_STOCK -> lowStockCount
                else -> 0
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                icon = {
                    PosTabIcon(tab = tab, selected = selected, badgeCount = badgeCount)
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = extras.amberBright,
                    selectedTextColor = extras.amberBright,
                    indicatorColor = extras.amberContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun PosTabIcon(tab: PosTab, selected: Boolean, badgeCount: Int) {
    val icon = when (tab) {
        PosTab.ORDERS -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
        PosTab.NEW_BILL -> if (selected) Icons.Filled.PointOfSale else Icons.Outlined.PointOfSale
        PosTab.CASHFLOW -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
        PosTab.MENU_STOCK -> if (selected) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu
        PosTab.REPORTS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
    }

    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (tab == PosTab.MENU_STOCK) EnePosThemeExtras.colors.cancelled else MaterialTheme.colorScheme.primary,
                    contentColor = if (tab == PosTab.MENU_STOCK) Color.White else MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}

@Composable
fun AppUpdateDialog(
    config: AppUpdateConfig,
    onUpdateNow: (String) -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!config.forceUpdate) onLater()
        },
        shape = MaterialTheme.shapes.extraLarge,
        properties = DialogProperties(
            dismissOnBackPress = !config.forceUpdate,
            dismissOnClickOutside = !config.forceUpdate
        ),
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (config.forceUpdate) {
                    stringResource(R.string.update_required_title)
                } else {
                    stringResource(R.string.update_available_title)
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "New version ${config.versionName} (code ${config.latestVersionCode}) is ready. Installed: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (config.releaseNotes.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = config.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpdateNow(config.apkDownloadUrl) },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("update_now_button")
            ) {
                Text(stringResource(R.string.action_update_now), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (!config.forceUpdate) {
            {
                TextButton(
                    onClick = onLater,
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text(stringResource(R.string.action_later))
                }
            }
        } else {
            null
        }
    )
}
