package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey
    val id: Long = 1L,
    val shopName: String = "NH Retail Store",
    val ownerName: String = "",
    val address: String = "",
    val mobile: String = "",
    val email: String = "",
    val gstin: String = "",
    val logoPath: String = "",
    val invoicePrefix: String = "INV",
    val nextInvoiceSequence: Long = 1L,
    val invoiceFooter: String = "Thank you for shopping with us!",
    val currencySymbol: String = "₹",
    val defaultTaxEnabled: Boolean = false,
    val defaultTaxRateBps: Int = 1800,
    val defaultReceiptFormat: String = ReceiptFormat.A4,
    val allowPriceEditDuringBilling: Boolean = true,
    val themeMode: String = ThemeMode.SYSTEM
)

object ReceiptFormat {
    const val A4 = "A4"
    const val THERMAL_58 = "THERMAL_58"
    const val THERMAL_80 = "THERMAL_80"
}

object ThemeMode {
    const val SYSTEM = "SYSTEM"
    const val LIGHT = "LIGHT"
    const val DARK = "DARK"
}
