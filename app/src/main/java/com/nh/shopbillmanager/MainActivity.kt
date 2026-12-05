package com.nh.shopbillmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nh.shopbillmanager.navigation.Screen
import com.nh.shopbillmanager.ui.billing.BillDetailsScreen
import com.nh.shopbillmanager.ui.billing.BillEditorScreen
import com.nh.shopbillmanager.ui.billing.BillsListScreen
import com.nh.shopbillmanager.ui.billing.InvoicePreviewScreen
import com.nh.shopbillmanager.ui.customers.CustomerDetailsScreen
import com.nh.shopbillmanager.ui.customers.CustomerFormScreen
import com.nh.shopbillmanager.ui.customers.CustomerListScreen
import com.nh.shopbillmanager.ui.dashboard.DashboardScreen
import com.nh.shopbillmanager.ui.dashboard.SplashScreen
import com.nh.shopbillmanager.ui.payments.PaymentHistoryScreen
import com.nh.shopbillmanager.ui.payments.PaymentManagementScreen
import com.nh.shopbillmanager.ui.products.CategoryManagementScreen
import com.nh.shopbillmanager.ui.products.ProductDetailsScreen
import com.nh.shopbillmanager.ui.products.ProductFormScreen
import com.nh.shopbillmanager.ui.products.ProductListScreen
import com.nh.shopbillmanager.ui.reports.SalesReportsScreen
import com.nh.shopbillmanager.ui.settings.AboutScreen
import com.nh.shopbillmanager.ui.settings.AppSettingsScreen
import com.nh.shopbillmanager.ui.settings.BackupRestoreScreen
import com.nh.shopbillmanager.ui.settings.InvoiceSettingsScreen
import com.nh.shopbillmanager.ui.settings.MoreScreen
import com.nh.shopbillmanager.ui.settings.ShopSettingsScreen
import com.nh.shopbillmanager.ui.theme.NHShopBillTheme

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShopBillApp).container

        setContent {
            val settings by container.settingsRepository.observeSettings()
                .collectAsStateWithLifecycle(initialValue = com.nh.shopbillmanager.data.entity.ShopSettingsEntity())

            NHShopBillTheme(themeMode = settings.themeMode) {
                NHShopBillNavRoot()
            }
        }
    }
}

@Composable
private fun NHShopBillNavRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomTabs = listOf(
        BottomNavTab(Screen.Home.route, "Home", Icons.Default.Home),
        BottomNavTab(Screen.Bills.route, "Bills", Icons.Default.ReceiptLong),
        BottomNavTab(Screen.Customers.route, "Customers", Icons.Default.People),
        BottomNavTab(Screen.Products.route, "Products", Icons.Default.Inventory2),
        BottomNavTab(Screen.More.route, "More", Icons.Default.MoreHoriz)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Splash.route
            ) {
                // 1. Splash
                composable(Screen.Splash.route) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 2. Dashboard
                composable(Screen.Home.route) {
                    DashboardScreen(
                        onCreateBill = { navController.navigate(Screen.CreateBill.route) },
                        onOpenBills = { navController.navigate(Screen.Bills.route) },
                        onOpenBillDetails = { id -> navController.navigate(Screen.BillDetails.createRoute(id)) },
                        onOpenCustomers = { navController.navigate(Screen.Customers.route) },
                        onOpenCustomerDetails = { id -> navController.navigate(Screen.CustomerDetails.createRoute(id)) },
                        onOpenProducts = { navController.navigate(Screen.Products.route) },
                        onOpenProductDetails = { id -> navController.navigate(Screen.ProductDetails.createRoute(id)) },
                        onOpenReports = { navController.navigate(Screen.SalesReports.route) }
                    )
                }

                // 3. All Bills
                composable(Screen.Bills.route) {
                    BillsListScreen(
                        onCreateBill = { navController.navigate(Screen.CreateBill.route) },
                        onBillClick = { id -> navController.navigate(Screen.BillDetails.createRoute(id)) }
                    )
                }

                // 4. Bill Details
                composable(
                    route = Screen.BillDetails.route,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                    BillDetailsScreen(
                        invoiceId = invoiceId,
                        onBack = { navController.popBackStack() },
                        onEditDraft = { id -> navController.navigate(Screen.EditDraftBill.createRoute(id)) },
                        onPreviewInvoice = { id -> navController.navigate(Screen.InvoicePreview.createRoute(id)) }
                    )
                }

                // 5. Create Bill
                composable(Screen.CreateBill.route) {
                    BillEditorScreen(
                        existingInvoiceId = null,
                        onBack = { navController.popBackStack() },
                        onSaved = { id ->
                            navController.navigate(Screen.BillDetails.createRoute(id)) {
                                popUpTo(Screen.CreateBill.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 6. Edit Draft Bill
                composable(
                    route = Screen.EditDraftBill.route,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                    BillEditorScreen(
                        existingInvoiceId = invoiceId,
                        onBack = { navController.popBackStack() },
                        onSaved = { id ->
                            navController.navigate(Screen.BillDetails.createRoute(id)) {
                                popUpTo(Screen.EditDraftBill.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 7. Invoice Preview
                composable(
                    route = Screen.InvoicePreview.route,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { entry ->
                    val invoiceId = entry.arguments?.getLong("invoiceId") ?: 0L
                    InvoicePreviewScreen(
                        invoiceId = invoiceId,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 8. Customer List
                composable(Screen.Customers.route) {
                    CustomerListScreen(
                        onAddCustomer = { navController.navigate(Screen.AddCustomer.route) },
                        onCustomerClick = { id -> navController.navigate(Screen.CustomerDetails.createRoute(id)) }
                    )
                }

                // 9. Add Customer
                composable(Screen.AddCustomer.route) {
                    CustomerFormScreen(
                        customerId = null,
                        onBack = { navController.popBackStack() },
                        onSaved = { id ->
                            navController.navigate(Screen.CustomerDetails.createRoute(id)) {
                                popUpTo(Screen.AddCustomer.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 10. Customer Details
                composable(
                    route = Screen.CustomerDetails.route,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val customerId = entry.arguments?.getLong("customerId") ?: 0L
                    CustomerDetailsScreen(
                        customerId = customerId,
                        onBack = { navController.popBackStack() },
                        onEditCustomer = { id -> navController.navigate(Screen.EditCustomer.createRoute(id)) },
                        onOpenBillDetails = { billId -> navController.navigate(Screen.BillDetails.createRoute(billId)) }
                    )
                }

                // 11. Edit Customer
                composable(
                    route = Screen.EditCustomer.route,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { entry ->
                    val customerId = entry.arguments?.getLong("customerId") ?: 0L
                    CustomerFormScreen(
                        customerId = customerId,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 12. Product List
                composable(Screen.Products.route) {
                    ProductListScreen(
                        onAddProduct = { navController.navigate(Screen.AddProduct.route) },
                        onProductClick = { id -> navController.navigate(Screen.ProductDetails.createRoute(id)) },
                        onOpenCategories = { navController.navigate(Screen.Categories.route) }
                    )
                }

                // 13. Add Product
                composable(Screen.AddProduct.route) {
                    ProductFormScreen(
                        productId = null,
                        onBack = { navController.popBackStack() },
                        onSaved = { id ->
                            navController.navigate(Screen.ProductDetails.createRoute(id)) {
                                popUpTo(Screen.AddProduct.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 14. Product Details
                composable(
                    route = Screen.ProductDetails.route,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType })
                ) { entry ->
                    val productId = entry.arguments?.getLong("productId") ?: 0L
                    ProductDetailsScreen(
                        productId = productId,
                        onBack = { navController.popBackStack() },
                        onEditProduct = { id -> navController.navigate(Screen.EditProduct.createRoute(id)) }
                    )
                }

                // 15. Edit Product
                composable(
                    route = Screen.EditProduct.route,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType })
                ) { entry ->
                    val productId = entry.arguments?.getLong("productId") ?: 0L
                    ProductFormScreen(
                        productId = productId,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // 16. Category Management
                composable(Screen.Categories.route) {
                    CategoryManagementScreen(onBack = { navController.popBackStack() })
                }

                // More Hub
                composable(Screen.More.route) {
                    MoreScreen(
                        onOpenPayments = { navController.navigate(Screen.PaymentManagement.route) },
                        onOpenPaymentHistory = { navController.navigate(Screen.PaymentHistory.route) },
                        onOpenReports = { navController.navigate(Screen.SalesReports.route) },
                        onOpenCategories = { navController.navigate(Screen.Categories.route) },
                        onOpenShopSettings = { navController.navigate(Screen.ShopSettings.route) },
                        onOpenInvoiceSettings = { navController.navigate(Screen.InvoiceSettings.route) },
                        onOpenBackupRestore = { navController.navigate(Screen.BackupRestore.route) },
                        onOpenAppSettings = { navController.navigate(Screen.AppSettings.route) },
                        onOpenAbout = { navController.navigate(Screen.About.route) }
                    )
                }

                // 17. Payment Management
                composable(Screen.PaymentManagement.route) {
                    PaymentManagementScreen(
                        onBack = { navController.popBackStack() },
                        onOpenHistory = { navController.navigate(Screen.PaymentHistory.route) },
                        onOpenBill = { id -> navController.navigate(Screen.BillDetails.createRoute(id)) }
                    )
                }

                // 18. Payment History
                composable(Screen.PaymentHistory.route) {
                    PaymentHistoryScreen(
                        onBack = { navController.popBackStack() },
                        onOpenBill = { id -> navController.navigate(Screen.BillDetails.createRoute(id)) }
                    )
                }

                // 19. Sales Reports
                composable(Screen.SalesReports.route) {
                    SalesReportsScreen(onBack = { navController.popBackStack() })
                }

                // 20. Shop Settings
                composable(Screen.ShopSettings.route) {
                    ShopSettingsScreen(onBack = { navController.popBackStack() })
                }

                // 21. Invoice Settings
                composable(Screen.InvoiceSettings.route) {
                    InvoiceSettingsScreen(onBack = { navController.popBackStack() })
                }

                // 22. Backup and Restore
                composable(Screen.BackupRestore.route) {
                    BackupRestoreScreen(onBack = { navController.popBackStack() })
                }

                // 23. App Settings
                composable(Screen.AppSettings.route) {
                    AppSettingsScreen(onBack = { navController.popBackStack() })
                }

                // 24. About Application
                composable(Screen.About.route) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
