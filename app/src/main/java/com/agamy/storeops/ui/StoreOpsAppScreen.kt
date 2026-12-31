package com.agamy.storeops.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agamy.storeops.ui.backup.BackupScreen
import com.agamy.storeops.ui.customers.CustomersScreen
import com.agamy.storeops.ui.dashboard.DashboardScreen
import com.agamy.storeops.ui.invoices.InvoicesScreen
import com.agamy.storeops.ui.more.MoreScreen
import com.agamy.storeops.ui.pos.PosScreen
import com.agamy.storeops.ui.products.ProductsScreen
import com.agamy.storeops.ui.purchases.PurchasesScreen
import com.agamy.storeops.ui.reports.ReportsScreen

private data class Destination(
    val route: String, val label: String, val icon: ImageVector
)

private val destinations = listOf(
    Destination("dashboard", "الرئيسية", Icons.Filled.Home),
    Destination("products", "المنتجات", Icons.Filled.Inventory2),
    Destination("pos", "البيع", Icons.Filled.ShoppingCart),
    Destination("reports", "التقارير", Icons.Filled.Assessment),
    Destination("more", "المزيد", Icons.Filled.MoreHoriz)
)


@Composable
fun StoreOpsAppScreen() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(selected = currentRoute == destination.route, onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }, icon = {
                            Icon(destination.icon, contentDescription = destination.label)
                        }, label = { Text(destination.label) })
                    }
                }
            }) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "dashboard",
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("dashboard") {
                    DashboardScreen(
                        onOpenProducts = { navController.navigate("products") },
                        onOpenPos = { navController.navigate("pos") },
                        onOpenInvoices = { navController.navigate("invoices") },
                        onOpenCustomers = { navController.navigate("customers") })
                }
                composable("products") { ProductsScreen() }
                composable("pos") {
                    PosScreen(
                        onOpenInvoices = { navController.navigate("invoices") })
                }
                composable("invoices") {
                    InvoicesScreen(
                        onBack = { navController.popBackStack() })
                }
                composable("reports") { ReportsScreen() }
                composable("more") {
                    MoreScreen(
                        onOpenPurchases = { navController.navigate("purchases") },
                        onOpenInvoices = { navController.navigate("invoices") },
                        onOpenCustomers = { navController.navigate("customers") },
                        onOpenBackup = { navController.navigate("backup") })
                }

                composable("backup") {
                    BackupScreen(
                        onBack = { navController.popBackStack() })
                }
                composable("purchases") {
                    PurchasesScreen(
                        onBack = { navController.popBackStack() })
                }
                composable("customers") {
                    CustomersScreen(
                        onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
    ) {
        Text(text = title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}