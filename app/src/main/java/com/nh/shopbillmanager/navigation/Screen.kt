package com.nh.shopbillmanager.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Home : Screen("home")
    data object Bills : Screen("bills")
    data object Customers : Screen("customers")
    data object Products : Screen("products")
    data object More : Screen("more")

    data object CreateBill : Screen("create_bill")
    data object EditDraftBill : Screen("edit_bill/{invoiceId}") {
        fun createRoute(invoiceId: Long) = "edit_bill/$invoiceId"
    }
    data object BillDetails : Screen("bill_details/{invoiceId}") {
        fun createRoute(invoiceId: Long) = "bill_details/$invoiceId"
    }
    data object InvoicePreview : Screen("invoice_preview/{invoiceId}") {
        fun createRoute(invoiceId: Long) = "invoice_preview/$invoiceId"
    }

    data object AddCustomer : Screen("add_customer")
    data object EditCustomer : Screen("edit_customer/{customerId}") {
        fun createRoute(customerId: Long) = "edit_customer/$customerId"
    }
    data object CustomerDetails : Screen("customer_details/{customerId}") {
        fun createRoute(customerId: Long) = "customer_details/$customerId"
    }

    data object AddProduct : Screen("add_product")
    data object EditProduct : Screen("edit_product/{productId}") {
        fun createRoute(productId: Long) = "edit_product/$productId"
    }
    data object ProductDetails : Screen("product_details/{productId}") {
        fun createRoute(productId: Long) = "product_details/$productId"
    }
    data object Categories : Screen("categories")

    data object PaymentManagement : Screen("payments")
    data object PaymentHistory : Screen("payment_history")
    data object SalesReports : Screen("reports")

    data object ShopSettings : Screen("shop_settings")
    data object InvoiceSettings : Screen("invoice_settings")
    data object BackupRestore : Screen("backup_restore")
    data object AppSettings : Screen("app_settings")
    data object About : Screen("about")
}
