package com.nh.shopbillmanager.data.repository

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.dao.CategoryDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.database.ShopDatabase
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import com.nh.shopbillmanager.data.entity.StockReason
import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val database: ShopDatabase,
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val stockMovementDao: StockMovementDao
) {
    fun observeAllProducts(): Flow<List<ProductEntity>> = productDao.observeAll()

    fun observeLowStockProducts(): Flow<List<ProductEntity>> = productDao.observeLowStock()

    fun observeProductCount(): Flow<Int> = productDao.observeCount()

    fun observeProductById(id: Long): Flow<ProductEntity?> = productDao.observeById(id)

    fun observeStockMovements(productId: Long): Flow<List<StockMovementEntity>> =
        stockMovementDao.observeByProduct(productId)

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun getProductById(id: Long): ProductEntity? = productDao.getById(id)

    suspend fun addProduct(
        name: String,
        sku: String,
        categoryId: Long?,
        categoryName: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        stockMilli: Long,
        lowStockThresholdMilli: Long,
        unit: String
    ): Result<Long> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Product name is required" }
        require(purchasePricePaise >= 0L) { "Purchase price cannot be negative" }
        require(sellingPricePaise >= 0L) { "Selling price cannot be negative" }
        require(stockMilli >= 0L) { "Stock quantity cannot be negative" }

        database.withTransaction {
            val id = productDao.insert(
                ProductEntity(
                    name = cleanName,
                    sku = sku.trim(),
                    categoryId = categoryId,
                    categoryName = categoryName.ifBlank { "General" },
                    purchasePricePaise = purchasePricePaise,
                    sellingPricePaise = sellingPricePaise,
                    stockMilli = stockMilli,
                    lowStockThresholdMilli = lowStockThresholdMilli,
                    unit = unit.trim().ifBlank { "pcs" }
                )
            )
            if (stockMilli > 0L) {
                stockMovementDao.insert(
                    StockMovementEntity(
                        productId = id,
                        deltaMilli = stockMilli,
                        reason = StockReason.INITIAL_STOCK,
                        notes = "Initial stock added"
                    )
                )
            }
            id
        }
    }

    suspend fun updateProduct(product: ProductEntity): Result<Unit> = runCatching {
        require(product.name.trim().isNotEmpty()) { "Product name is required" }
        require(product.purchasePricePaise >= 0L) { "Purchase price cannot be negative" }
        require(product.sellingPricePaise >= 0L) { "Selling price cannot be negative" }
        require(product.stockMilli >= 0L) { "Stock cannot be negative" }

        database.withTransaction {
            val existing = productDao.getById(product.id)
                ?: throw IllegalStateException("Product not found")
            val delta = product.stockMilli - existing.stockMilli
            productDao.update(
                product.copy(
                    name = product.name.trim(),
                    sku = product.sku.trim(),
                    unit = product.unit.trim().ifBlank { "pcs" },
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (delta != 0L) {
                stockMovementDao.insert(
                    StockMovementEntity(
                        productId = product.id,
                        deltaMilli = delta,
                        reason = StockReason.MANUAL_ADJUSTMENT,
                        notes = "Manual stock adjustment"
                    )
                )
            }
        }
    }

    suspend fun adjustStock(productId: Long, deltaMilli: Long, notes: String): Result<Unit> = runCatching {
        if (deltaMilli == 0L) return@runCatching
        database.withTransaction {
            val product = productDao.getById(productId)
                ?: throw IllegalStateException("Product not found")
            val newStock = product.stockMilli + deltaMilli
            require(newStock >= 0L) { "Insufficient stock for adjustment" }
            productDao.adjustStock(productId, deltaMilli)
            stockMovementDao.insert(
                StockMovementEntity(
                    productId = productId,
                    deltaMilli = deltaMilli,
                    reason = StockReason.MANUAL_ADJUSTMENT,
                    notes = notes.ifBlank { "Manual stock adjustment" }
                )
            )
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> = runCatching {
        productDao.delete(product)
    }

    suspend fun addCategory(name: String, description: String = ""): Result<Long> = runCatching {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Category name is required" }
        val existing = categoryDao.getByName(clean)
        if (existing != null) throw IllegalStateException("Category '$clean' already exists")
        categoryDao.insert(CategoryEntity(name = clean, description = description.trim()))
    }

    suspend fun updateCategory(category: CategoryEntity): Result<Unit> = runCatching {
        val clean = category.name.trim()
        require(clean.isNotEmpty()) { "Category name is required" }
        categoryDao.update(category.copy(name = clean, description = category.description.trim()))
    }

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> = runCatching {
        categoryDao.delete(category)
    }
}
