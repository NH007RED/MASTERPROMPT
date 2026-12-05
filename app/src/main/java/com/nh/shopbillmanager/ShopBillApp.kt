package com.nh.shopbillmanager

import android.app.Application
import com.nh.shopbillmanager.backup.BackupManager
import com.nh.shopbillmanager.data.database.ShopDatabase
import com.nh.shopbillmanager.data.repository.CustomerRepository
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.PaymentRepository
import com.nh.shopbillmanager.data.repository.ProductRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository

class AppContainer(application: Application) {
    val database: ShopDatabase = ShopDatabase.build(application)
    val customerRepository = CustomerRepository(database.customerDao())
    val productRepository = ProductRepository(
        database = database,
        productDao = database.productDao(),
        categoryDao = database.categoryDao(),
        stockMovementDao = database.stockMovementDao()
    )
    val invoiceRepository = InvoiceRepository(
        database = database,
        invoiceDao = database.invoiceDao(),
        productDao = database.productDao(),
        paymentDao = database.paymentDao(),
        stockMovementDao = database.stockMovementDao(),
        shopSettingsDao = database.shopSettingsDao()
    )
    val paymentRepository = PaymentRepository(
        database = database,
        paymentDao = database.paymentDao(),
        invoiceDao = database.invoiceDao()
    )
    val settingsRepository = SettingsRepository(database.shopSettingsDao())
    val backupManager = BackupManager(database)
}

class ShopBillApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
