package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.CustomerDao
import com.nh.shopbillmanager.data.dao.CustomerSummaryRow
import com.nh.shopbillmanager.data.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

class CustomerRepository(
    private val customerDao: CustomerDao
) {
    fun observeAll(): Flow<List<CustomerEntity>> = customerDao.observeAll()

    fun observeSummaries(): Flow<List<CustomerSummaryRow>> = customerDao.observeCustomerSummaries()

    fun observeRecent(limit: Int = 5): Flow<List<CustomerEntity>> = customerDao.observeRecent(limit)

    fun observeCount(): Flow<Int> = customerDao.observeCount()

    fun observeById(id: Long): Flow<CustomerEntity?> = customerDao.observeById(id)

    suspend fun getById(id: Long): CustomerEntity? = customerDao.getById(id)

    suspend fun addCustomer(
        name: String,
        mobile: String,
        address: String,
        email: String
    ): Result<Long> = runCatching {
        val cleanName = name.trim()
        val cleanMobile = mobile.trim()
        require(cleanName.isNotEmpty()) { "Customer name is required" }
        require(cleanMobile.length >= 10) { "Enter a valid mobile number (at least 10 digits)" }

        val duplicate = customerDao.getByMobile(cleanMobile)
        if (duplicate != null) {
            throw IllegalStateException("Customer with mobile $cleanMobile already exists (${duplicate.name})")
        }

        customerDao.insert(
            CustomerEntity(
                name = cleanName,
                mobile = cleanMobile,
                address = address.trim(),
                email = email.trim()
            )
        )
    }

    suspend fun updateCustomer(customer: CustomerEntity): Result<Unit> = runCatching {
        val cleanName = customer.name.trim()
        val cleanMobile = customer.mobile.trim()
        require(cleanName.isNotEmpty()) { "Customer name is required" }
        require(cleanMobile.length >= 10) { "Enter a valid mobile number" }

        val duplicate = customerDao.getByMobile(cleanMobile)
        if (duplicate != null && duplicate.id != customer.id) {
            throw IllegalStateException("Another customer (${duplicate.name}) already uses mobile $cleanMobile")
        }

        customerDao.update(
            customer.copy(
                name = cleanName,
                mobile = cleanMobile,
                address = customer.address.trim(),
                email = customer.email.trim()
            )
        )
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> = runCatching {
        customerDao.delete(customer)
    }
}
