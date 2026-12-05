package com.nh.shopbillmanager.backup

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.database.ShopDatabase
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

data class BackupSummary(
    val exportedAt: Long,
    val customerCount: Int,
    val productCount: Int,
    val invoiceCount: Int,
    val paymentCount: Int
)

class BackupManager(
    private val database: ShopDatabase
) {
    companion object {
        private const val BACKUP_FORMAT = "NH_SHOP_BILL_MANAGER_BACKUP"
        private const val BACKUP_VERSION = 1
    }

    suspend fun exportToStream(outputStream: OutputStream): Result<BackupSummary> = runCatching {
        val customers = database.customerDao().getAllOnce()
        val categories = database.categoryDao().getAllOnce()
        val products = database.productDao().getAllOnce()
        val invoices = database.invoiceDao().getAllInvoicesOnce()
        val invoiceItems = database.invoiceDao().getAllInvoiceItemsOnce()
        val payments = database.paymentDao().getAllOnce()
        val stockMovements = database.stockMovementDao().getAllOnce()
        val settings = database.shopSettingsDao().getSettingsOnce() ?: ShopSettingsEntity()
        val now = System.currentTimeMillis()

        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("version", BACKUP_VERSION)
            put("exportedAt", now)
            put("settings", JSONObject().apply {
                put("shopName", settings.shopName)
                put("ownerName", settings.ownerName)
                put("address", settings.address)
                put("mobile", settings.mobile)
                put("email", settings.email)
                put("gstin", settings.gstin)
                put("logoPath", settings.logoPath)
                put("invoicePrefix", settings.invoicePrefix)
                put("nextInvoiceSequence", settings.nextInvoiceSequence)
                put("invoiceFooter", settings.invoiceFooter)
                put("currencySymbol", settings.currencySymbol)
                put("defaultTaxEnabled", settings.defaultTaxEnabled)
                put("defaultTaxRateBps", settings.defaultTaxRateBps)
                put("defaultReceiptFormat", settings.defaultReceiptFormat)
                put("allowPriceEditDuringBilling", settings.allowPriceEditDuringBilling)
                put("themeMode", settings.themeMode)
            })
            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("mobile", c.mobile)
                        put("address", c.address)
                        put("email", c.email)
                        put("createdAt", c.createdAt)
                    })
                }
            })
            put("categories", JSONArray().apply {
                categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("description", cat.description)
                        put("createdAt", cat.createdAt)
                    })
                }
            })
            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("sku", p.sku)
                        put("categoryId", p.categoryId ?: JSONObject.NULL)
                        put("categoryName", p.categoryName)
                        put("purchasePricePaise", p.purchasePricePaise)
                        put("sellingPricePaise", p.sellingPricePaise)
                        put("stockMilli", p.stockMilli)
                        put("lowStockThresholdMilli", p.lowStockThresholdMilli)
                        put("unit", p.unit)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("invoices", JSONArray().apply {
                invoices.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("invoiceNumber", inv.invoiceNumber)
                        put("customerId", inv.customerId ?: JSONObject.NULL)
                        put("customerName", inv.customerName)
                        put("customerMobile", inv.customerMobile)
                        put("customerAddress", inv.customerAddress)
                        put("status", inv.status)
                        put("paymentStatus", inv.paymentStatus)
                        put("subtotalPaise", inv.subtotalPaise)
                        put("itemDiscountTotalPaise", inv.itemDiscountTotalPaise)
                        put("overallDiscountPaise", inv.overallDiscountPaise)
                        put("taxRateBps", inv.taxRateBps)
                        put("taxAmountPaise", inv.taxAmountPaise)
                        put("grandTotalPaise", inv.grandTotalPaise)
                        put("paidAmountPaise", inv.paidAmountPaise)
                        put("dueAmountPaise", inv.dueAmountPaise)
                        put("estimatedProfitPaise", inv.estimatedProfitPaise)
                        put("notes", inv.notes)
                        put("createdAt", inv.createdAt)
                        put("finalizedAt", inv.finalizedAt ?: JSONObject.NULL)
                        put("updatedAt", inv.updatedAt)
                    })
                }
            })
            put("invoiceItems", JSONArray().apply {
                invoiceItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("invoiceId", item.invoiceId)
                        put("productId", item.productId ?: JSONObject.NULL)
                        put("productName", item.productName)
                        put("productSku", item.productSku)
                        put("unit", item.unit)
                        put("purchasePricePaise", item.purchasePricePaise)
                        put("unitPricePaise", item.unitPricePaise)
                        put("quantityMilli", item.quantityMilli)
                        put("discountPaise", item.discountPaise)
                        put("lineTotalPaise", item.lineTotalPaise)
                        put("lineProfitPaise", item.lineProfitPaise)
                    })
                }
            })
            put("payments", JSONArray().apply {
                payments.forEach { pay ->
                    put(JSONObject().apply {
                        put("id", pay.id)
                        put("invoiceId", pay.invoiceId)
                        put("customerId", pay.customerId ?: JSONObject.NULL)
                        put("invoiceNumber", pay.invoiceNumber)
                        put("customerName", pay.customerName)
                        put("amountPaise", pay.amountPaise)
                        put("method", pay.method)
                        put("referenceNumber", pay.referenceNumber)
                        put("notes", pay.notes)
                        put("paidAt", pay.paidAt)
                    })
                }
            })
            put("stockMovements", JSONArray().apply {
                stockMovements.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("productId", m.productId)
                        put("invoiceId", m.invoiceId ?: JSONObject.NULL)
                        put("deltaMilli", m.deltaMilli)
                        put("reason", m.reason)
                        put("notes", m.notes)
                        put("createdAt", m.createdAt)
                    })
                }
            })
        }

        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(root.toString(2))
        }

        BackupSummary(
            exportedAt = now,
            customerCount = customers.size,
            productCount = products.size,
            invoiceCount = invoices.size,
            paymentCount = payments.size
        )
    }

    fun validateBackupJson(rawJson: String): Result<BackupSummary> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("format") == BACKUP_FORMAT) {
            "Invalid backup file format"
        }
        val version = root.optInt("version", -1)
        require(version in 1..BACKUP_VERSION) {
            "Unsupported backup version: $version"
        }
        require(root.has("customers") && root.has("products") && root.has("invoices") && root.has("invoiceItems")) {
            "Backup file is missing required business data tables"
        }
        BackupSummary(
            exportedAt = root.optLong("exportedAt", 0L),
            customerCount = root.getJSONArray("customers").length(),
            productCount = root.getJSONArray("products").length(),
            invoiceCount = root.getJSONArray("invoices").length(),
            paymentCount = root.optJSONArray("payments")?.length() ?: 0
        )
    }

    fun readStreamAsString(inputStream: InputStream): String =
        inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }

    suspend fun restoreFromJson(rawJson: String): Result<BackupSummary> = runCatching {
        val summary = validateBackupJson(rawJson).getOrThrow()
        val root = JSONObject(rawJson)

        val customersArr = root.getJSONArray("customers")
        val customers = List(customersArr.length()) { i ->
            val o = customersArr.getJSONObject(i)
            CustomerEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                mobile = o.getString("mobile"),
                address = o.optString("address", ""),
                email = o.optString("email", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val categoriesArr = root.optJSONArray("categories") ?: JSONArray()
        val categories = List(categoriesArr.length()) { i ->
            val o = categoriesArr.getJSONObject(i)
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                description = o.optString("description", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val productsArr = root.getJSONArray("products")
        val products = List(productsArr.length()) { i ->
            val o = productsArr.getJSONObject(i)
            ProductEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                sku = o.optString("sku", ""),
                categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                categoryName = o.optString("categoryName", "General"),
                purchasePricePaise = o.getLong("purchasePricePaise"),
                sellingPricePaise = o.getLong("sellingPricePaise"),
                stockMilli = o.getLong("stockMilli"),
                lowStockThresholdMilli = o.optLong("lowStockThresholdMilli", 5000L),
                unit = o.optString("unit", "pcs"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val invoicesArr = root.getJSONArray("invoices")
        val invoices = List(invoicesArr.length()) { i ->
            val o = invoicesArr.getJSONObject(i)
            InvoiceEntity(
                id = o.getLong("id"),
                invoiceNumber = o.getString("invoiceNumber"),
                customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                customerName = o.optString("customerName", "Walk-in Customer"),
                customerMobile = o.optString("customerMobile", ""),
                customerAddress = o.optString("customerAddress", ""),
                status = o.getString("status"),
                paymentStatus = o.getString("paymentStatus"),
                subtotalPaise = o.getLong("subtotalPaise"),
                itemDiscountTotalPaise = o.optLong("itemDiscountTotalPaise", 0L),
                overallDiscountPaise = o.optLong("overallDiscountPaise", 0L),
                taxRateBps = o.optInt("taxRateBps", 0),
                taxAmountPaise = o.optLong("taxAmountPaise", 0L),
                grandTotalPaise = o.getLong("grandTotalPaise"),
                paidAmountPaise = o.optLong("paidAmountPaise", 0L),
                dueAmountPaise = o.optLong("dueAmountPaise", 0L),
                estimatedProfitPaise = o.optLong("estimatedProfitPaise", 0L),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                finalizedAt = if (o.isNull("finalizedAt")) null else o.getLong("finalizedAt"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val itemsArr = root.getJSONArray("invoiceItems")
        val items = List(itemsArr.length()) { i ->
            val o = itemsArr.getJSONObject(i)
            InvoiceItemEntity(
                id = o.getLong("id"),
                invoiceId = o.getLong("invoiceId"),
                productId = if (o.isNull("productId")) null else o.getLong("productId"),
                productName = o.getString("productName"),
                productSku = o.optString("productSku", ""),
                unit = o.optString("unit", "pcs"),
                purchasePricePaise = o.optLong("purchasePricePaise", 0L),
                unitPricePaise = o.getLong("unitPricePaise"),
                quantityMilli = o.getLong("quantityMilli"),
                discountPaise = o.optLong("discountPaise", 0L),
                lineTotalPaise = o.getLong("lineTotalPaise"),
                lineProfitPaise = o.optLong("lineProfitPaise", 0L)
            )
        }

        val paymentsArr = root.optJSONArray("payments") ?: JSONArray()
        val payments = List(paymentsArr.length()) { i ->
            val o = paymentsArr.getJSONObject(i)
            PaymentEntity(
                id = o.getLong("id"),
                invoiceId = o.getLong("invoiceId"),
                customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                invoiceNumber = o.optString("invoiceNumber", ""),
                customerName = o.optString("customerName", ""),
                amountPaise = o.getLong("amountPaise"),
                method = o.getString("method"),
                referenceNumber = o.optString("referenceNumber", ""),
                notes = o.optString("notes", ""),
                paidAt = o.optLong("paidAt", System.currentTimeMillis())
            )
        }

        val movementsArr = root.optJSONArray("stockMovements") ?: JSONArray()
        val movements = List(movementsArr.length()) { i ->
            val o = movementsArr.getJSONObject(i)
            StockMovementEntity(
                id = o.getLong("id"),
                productId = o.getLong("productId"),
                invoiceId = if (o.isNull("invoiceId")) null else o.getLong("invoiceId"),
                deltaMilli = o.getLong("deltaMilli"),
                reason = o.getString("reason"),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val settingsObj = root.optJSONObject("settings")
        val settings = if (settingsObj != null) {
            ShopSettingsEntity(
                id = 1L,
                shopName = settingsObj.optString("shopName", "NH Retail Store"),
                ownerName = settingsObj.optString("ownerName", ""),
                address = settingsObj.optString("address", ""),
                mobile = settingsObj.optString("mobile", ""),
                email = settingsObj.optString("email", ""),
                gstin = settingsObj.optString("gstin", ""),
                logoPath = settingsObj.optString("logoPath", ""),
                invoicePrefix = settingsObj.optString("invoicePrefix", "INV"),
                nextInvoiceSequence = settingsObj.optLong("nextInvoiceSequence", 1L),
                invoiceFooter = settingsObj.optString("invoiceFooter", "Thank you for shopping with us!"),
                currencySymbol = settingsObj.optString("currencySymbol", "₹"),
                defaultTaxEnabled = settingsObj.optBoolean("defaultTaxEnabled", false),
                defaultTaxRateBps = settingsObj.optInt("defaultTaxRateBps", 1800),
                defaultReceiptFormat = settingsObj.optString("defaultReceiptFormat", "A4"),
                allowPriceEditDuringBilling = settingsObj.optBoolean("allowPriceEditDuringBilling", true),
                themeMode = settingsObj.optString("themeMode", "SYSTEM")
            )
        } else ShopSettingsEntity()

        database.withTransaction {
            database.stockMovementDao().deleteAll()
            database.paymentDao().deleteAll()
            database.invoiceDao().deleteAllItems()
            database.invoiceDao().deleteAllInvoices()
            database.productDao().deleteAll()
            database.categoryDao().deleteAll()
            database.customerDao().deleteAll()

            database.shopSettingsDao().upsert(settings)
            if (customers.isNotEmpty()) database.customerDao().insertAll(customers)
            if (categories.isNotEmpty()) database.categoryDao().insertAll(categories)
            if (products.isNotEmpty()) database.productDao().insertAll(products)
            if (invoices.isNotEmpty()) database.invoiceDao().insertInvoices(invoices)
            if (items.isNotEmpty()) database.invoiceDao().insertItems(items)
            if (payments.isNotEmpty()) database.paymentDao().insertAll(payments)
            if (movements.isNotEmpty()) database.stockMovementDao().insertAll(movements)
        }

        summary
    }
}
