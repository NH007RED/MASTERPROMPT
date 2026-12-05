package com.nh.shopbillmanager.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nh.shopbillmanager.data.dao.CategoryDao
import com.nh.shopbillmanager.data.dao.CustomerDao
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CustomerEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        PaymentEntity::class,
        ShopSettingsEntity::class,
        StockMovementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ShopDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun paymentDao(): PaymentDao
    abstract fun shopSettingsDao(): ShopSettingsDao
    abstract fun stockMovementDao(): StockMovementDao

    companion object {
        const val DATABASE_NAME = "nh_shop_bill_manager.db"

        /**
         * Explicit migration placeholder for future schema upgrades without destructive fallback.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for future non-destructive schema migrations
            }
        }

        fun build(context: Context): ShopDatabase {
            lateinit var instance: ShopDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                ShopDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            instance.shopSettingsDao().upsert(ShopSettingsEntity())
                            val existingGeneral = instance.categoryDao().getByName("General")
                            if (existingGeneral == null) {
                                instance.categoryDao().insert(
                                    CategoryEntity(
                                        name = "General",
                                        description = "Default product category"
                                    )
                                )
                            }
                        }
                    }
                })
                .build()
            return instance
        }
    }
}
