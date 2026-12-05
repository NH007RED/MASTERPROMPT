package com.nh.shopbillmanager.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nh.shopbillmanager.data.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

data class CustomerSummaryRow(
    val id: Long,
    val name: String,
    val mobile: String,
    val address: String,
    val email: String,
    val createdAt: Long,
    val totalPurchasePaise: Long,
    val totalPaidPaise: Long,
    val totalDuePaise: Long,
    val invoiceCount: Int
)

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query(
        """
        SELECT c.*,
               COALESCE(SUM(CASE WHEN i.status = 'FINALIZED' THEN i.grandTotalPaise ELSE 0 END), 0) AS totalPurchasePaise,
               COALESCE(SUM(CASE WHEN i.status = 'FINALIZED' THEN i.paidAmountPaise ELSE 0 END), 0) AS totalPaidPaise,
               COALESCE(SUM(CASE WHEN i.status = 'FINALIZED' THEN i.dueAmountPaise ELSE 0 END), 0) AS totalDuePaise,
               COALESCE(SUM(CASE WHEN i.status = 'FINALIZED' THEN 1 ELSE 0 END), 0) AS invoiceCount
        FROM customers c
        LEFT JOIN invoices i ON c.id = i.customerId
        GROUP BY c.id
        ORDER BY c.createdAt DESC
        """
    )
    fun observeCustomerSummaries(): Flow<List<CustomerSummaryRow>>

    @Query("SELECT * FROM customers ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<CustomerEntity>>

    @Query("SELECT COUNT(*) FROM customers")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE mobile = :mobile LIMIT 1")
    suspend fun getByMobile(mobile: String): CustomerEntity?

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllOnce(): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<CustomerEntity>)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}
