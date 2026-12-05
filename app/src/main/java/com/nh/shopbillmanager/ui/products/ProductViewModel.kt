package com.nh.shopbillmanager.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import com.nh.shopbillmanager.data.repository.ProductRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ProductViewModel(
    private val productRepository: ProductRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow<String?>("All")

    val currencySymbol: StateFlow<String> = settingsRepository.observeSettings()
        .map { it.currencySymbol.ifBlank { "₹" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "₹")

    val categories: StateFlow<List<CategoryEntity>> = productRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = combine(
        productRepository.observeAllProducts(),
        searchQuery,
        selectedCategory
    ) { list, query, cat ->
        val q = query.trim().lowercase()
        list.filter { p ->
            val matchesCat = cat == null || cat == "All" || p.categoryName.equals(cat, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.categoryName.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeProduct(id: Long): Flow<ProductEntity?> = productRepository.observeProductById(id)

    fun observeStockMovements(id: Long): Flow<List<StockMovementEntity>> =
        productRepository.observeStockMovements(id)

    suspend fun getProductOnce(id: Long): ProductEntity? = productRepository.getProductById(id)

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
    ): Result<Long> = productRepository.addProduct(
        name, sku, categoryId, categoryName, purchasePricePaise, sellingPricePaise, stockMilli, lowStockThresholdMilli, unit
    )

    suspend fun updateProduct(product: ProductEntity): Result<Unit> =
        productRepository.updateProduct(product)

    suspend fun adjustStock(productId: Long, deltaMilli: Long, notes: String): Result<Unit> =
        productRepository.adjustStock(productId, deltaMilli, notes)

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> =
        productRepository.deleteProduct(product)

    suspend fun addCategory(name: String, description: String = ""): Result<Long> =
        productRepository.addCategory(name, description)

    suspend fun updateCategory(category: CategoryEntity): Result<Unit> =
        productRepository.updateCategory(category)

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> =
        productRepository.deleteCategory(category)
}
