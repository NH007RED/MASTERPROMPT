package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(
    private val shopSettingsDao: ShopSettingsDao
) {
    fun observeSettings(): Flow<ShopSettingsEntity> =
        shopSettingsDao.observeSettings().map { it ?: ShopSettingsEntity() }

    suspend fun getSettingsOnce(): ShopSettingsEntity =
        shopSettingsDao.getSettingsOnce() ?: ShopSettingsEntity().also {
            shopSettingsDao.upsert(it)
        }

    suspend fun updateSettings(settings: ShopSettingsEntity): Result<Unit> = runCatching {
        require(settings.shopName.trim().isNotEmpty()) { "Shop name cannot be empty" }
        require(settings.invoicePrefix.trim().isNotEmpty()) { "Invoice prefix cannot be empty" }
        shopSettingsDao.upsert(
            settings.copy(
                id = 1L,
                shopName = settings.shopName.trim(),
                ownerName = settings.ownerName.trim(),
                address = settings.address.trim(),
                mobile = settings.mobile.trim(),
                email = settings.email.trim(),
                gstin = settings.gstin.trim().uppercase(),
                invoicePrefix = settings.invoicePrefix.trim().uppercase(),
                invoiceFooter = settings.invoiceFooter.trim()
            )
        )
    }
}
