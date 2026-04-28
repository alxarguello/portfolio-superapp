package com.demo.superapp.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.demo.lib.flags.FeatureFlag
import com.demo.lib.navigation.AppRoute
import com.demo.lib.storage.BottomNavConfig

data class NavItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val flagKey: String,
)

fun resolveNavItem(path: String): NavItem? = when (path) {
    AppRoute.SendMoney.path -> NavItem(AppRoute.SendMoney, "Send", Icons.AutoMirrored.Filled.Send, "vertical.sendmoney")
    AppRoute.Payment.path -> NavItem(AppRoute.Payment, "Pay", Icons.Default.Home, "vertical.payment")
    AppRoute.Shop.path -> NavItem(AppRoute.Shop, "Shop", Icons.Default.ShoppingCart, "vertical.shop")
    AppRoute.Contacts.path -> NavItem(AppRoute.Contacts, "Contacts", Icons.Default.AccountCircle, "vertical.contacts")
    AppRoute.Trading.path -> NavItem(AppRoute.Trading, "Trade", Icons.Default.Star, "vertical.trading")
    else -> null
}

private val settingsItem = NavItem(AppRoute.Settings, "Settings", Icons.Default.Settings, "vertical.settings")

@Composable
fun BottomNavBar(
    config: BottomNavConfig,
    currentRoute: String?,
    featureFlag: FeatureFlag,
    onItemSelected: (AppRoute) -> Unit,
) {
    val items = listOfNotNull(
        resolveNavItem(config.quickLeftVertical),
        resolveNavItem(config.mainVertical),
        resolveNavItem(config.quickRightVertical),
        settingsItem,
    )

    NavigationBar {
        items.forEach { item ->
            val enabled = featureFlag.isEnabled(item.flagKey, default = true)
            val selected = currentRoute == item.route.path

            NavigationBarItem(
                selected = selected,
                onClick = { if (enabled) onItemSelected(item.route) },
                icon = {
                    if (!enabled) {
                        BadgedBox(badge = { Badge { Text("!") } }) {
                            Icon(item.icon, contentDescription = item.label)
                        }
                    } else {
                        Icon(item.icon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label) },
                enabled = enabled,
            )
        }
    }
}
