package com.example.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses ORDER BY id ASC")
    fun observeAll(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses WHERE id = :id")
    suspend fun getById(id: Long): BusinessEntity?

    @Query("SELECT * FROM businesses WHERE id = :id")
    fun observeById(id: Long): Flow<BusinessEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BusinessEntity): Long

    @Update
    suspend fun update(entity: BusinessEntity)

    @Delete
    suspend fun delete(entity: BusinessEntity)

    @Query("UPDATE businesses SET nextInvoiceSeq = nextInvoiceSeq + 1 WHERE id = :id")
    suspend fun incrementInvoiceSeq(id: Long)
}

@Dao
interface StoreDao {
    @Query("SELECT * FROM stores WHERE businessId = :businessId ORDER BY id ASC")
    fun observeByBusiness(businessId: Long): Flow<List<StoreEntity>>

    @Query("SELECT * FROM stores WHERE businessId = :businessId ORDER BY id ASC")
    suspend fun listByBusiness(businessId: Long): List<StoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: StoreEntity): Long

    @Update
    suspend fun update(entity: StoreEntity)

    @Delete
    suspend fun delete(entity: StoreEntity)
}

@Dao
interface FactoryDao {
    @Query("SELECT * FROM factories WHERE businessId = :businessId ORDER BY id ASC")
    fun observeByBusiness(businessId: Long): Flow<List<FactoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FactoryEntity): Long

    @Update
    suspend fun update(entity: FactoryEntity)

    @Delete
    suspend fun delete(entity: FactoryEntity)
}

@Dao
interface WarehouseDao {
    @Query("SELECT * FROM warehouses WHERE businessId = :businessId ORDER BY isDefault DESC, id ASC")
    fun observeByBusiness(businessId: Long): Flow<List<WarehouseEntity>>

    @Query("SELECT * FROM warehouses WHERE businessId = :businessId ORDER BY isDefault DESC, id ASC LIMIT 1")
    suspend fun getDefault(businessId: Long): WarehouseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WarehouseEntity): Long

    @Update
    suspend fun update(entity: WarehouseEntity)

    @Delete
    suspend fun delete(entity: WarehouseEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM product_categories WHERE businessId = :businessId ORDER BY name ASC")
    fun observeCategories(businessId: Long): Flow<List<ProductCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(entity: ProductCategoryEntity): Long

    @Delete
    suspend fun deleteCategory(entity: ProductCategoryEntity)

    @Query("SELECT * FROM products WHERE businessId = :businessId ORDER BY updatedAt DESC")
    fun observeProducts(businessId: Long): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE businessId = :businessId AND code = :code LIMIT 1")
    suspend fun findByCode(businessId: Long, code: String): ProductEntity?

    @Query("SELECT * FROM products WHERE businessId = :businessId ORDER BY updatedAt DESC")
    suspend fun listProducts(businessId: Long): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(entity: ProductEntity): Long

    @Update
    suspend fun updateProduct(entity: ProductEntity)

    @Delete
    suspend fun deleteProduct(entity: ProductEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE businessId = :businessId ORDER BY createdAt DESC")
    fun observeCustomers(businessId: Long): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeCustomerById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE businessId = :businessId ORDER BY createdAt DESC")
    suspend fun listCustomers(businessId: Long): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomerEntity): Long

    @Update
    suspend fun update(entity: CustomerEntity)

    @Delete
    suspend fun delete(entity: CustomerEntity)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices WHERE businessId = :businessId ORDER BY issuedAt DESC")
    fun observeInvoices(businessId: Long): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE businessId = :businessId AND (:storeId IS NULL OR storeId = :storeId) ORDER BY issuedAt DESC")
    fun observeInvoicesFiltered(businessId: Long, storeId: Long?): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE id = :id")
    fun observeInvoiceById(id: Long): Flow<InvoiceEntity?>

    @Query("SELECT * FROM invoices WHERE customerId = :customerId ORDER BY issuedAt DESC")
    fun observeByCustomer(customerId: Long): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE businessId = :businessId ORDER BY issuedAt DESC")
    suspend fun listInvoices(businessId: Long): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    fun observeItems(invoiceId: Long): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    suspend fun listItems(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoice_items WHERE productId = :productId ORDER BY id DESC")
    fun observeItemsByProduct(productId: Long): Flow<List<InvoiceItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(entity: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(entity: InvoiceEntity)

    @Delete
    suspend fun deleteInvoice(entity: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsByInvoice(invoiceId: Long)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM payments WHERE businessId = :businessId ORDER BY paidAt DESC")
    fun observePayments(businessId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paidAt DESC")
    fun observePaymentsForInvoice(invoiceId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE customerId = :customerId ORDER BY paidAt DESC")
    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(entity: PaymentEntity): Long

    @Query("SELECT * FROM expenses WHERE businessId = :businessId ORDER BY expenseAt DESC")
    fun observeExpenses(businessId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE businessId = :businessId ORDER BY expenseAt DESC")
    suspend fun listExpenses(businessId: Long): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(entity: ExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(entity: ExpenseEntity)

    @Query("SELECT * FROM financial_accounts WHERE businessId = :businessId ORDER BY isDefault DESC, id ASC")
    fun observeAccounts(businessId: Long): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): FinancialAccountEntity?

    @Query("SELECT * FROM financial_accounts WHERE businessId = :businessId ORDER BY isDefault DESC, id ASC LIMIT 1")
    suspend fun getDefaultAccount(businessId: Long): FinancialAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(entity: FinancialAccountEntity): Long

    @Update
    suspend fun updateAccount(entity: FinancialAccountEntity)

    @Delete
    suspend fun deleteAccount(entity: FinancialAccountEntity)

    @Query("SELECT * FROM financial_transactions WHERE businessId = :businessId ORDER BY occurredAt DESC")
    fun observeTransactions(businessId: Long): Flow<List<FinancialTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entity: FinancialTransactionEntity): Long
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_transactions WHERE businessId = :businessId ORDER BY createdAt DESC")
    fun observeTransactions(businessId: Long): Flow<List<InventoryTransactionEntity>>

    @Query("SELECT * FROM inventory_transactions WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeByProduct(productId: Long): Flow<List<InventoryTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: InventoryTransactionEntity): Long
}

@Dao
interface ProductionDao {
    @Query("SELECT * FROM production_orders WHERE businessId = :businessId ORDER BY createdAt DESC")
    fun observeOrders(businessId: Long): Flow<List<ProductionOrderEntity>>

    @Query("SELECT * FROM production_orders WHERE id = :id")
    suspend fun getOrderById(id: Long): ProductionOrderEntity?

    @Query("SELECT * FROM production_materials WHERE productionOrderId = :orderId")
    fun observeMaterials(orderId: Long): Flow<List<ProductionMaterialEntity>>

    @Query("SELECT * FROM production_materials WHERE productionOrderId = :orderId")
    suspend fun listMaterials(orderId: Long): List<ProductionMaterialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(entity: ProductionOrderEntity): Long

    @Update
    suspend fun updateOrder(entity: ProductionOrderEntity)

    @Delete
    suspend fun deleteOrder(entity: ProductionOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterials(items: List<ProductionMaterialEntity>)
}

@Dao
interface SystemDao {
    @Query("SELECT * FROM notifications WHERE businessId = :businessId ORDER BY createdAt DESC")
    fun observeNotifications(businessId: Long): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(entity: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE businessId = :businessId")
    suspend fun markAllRead(businessId: Long)

    @Query("DELETE FROM notifications WHERE businessId = :businessId")
    suspend fun clearNotifications(businessId: Long)

    @Query("SELECT * FROM audit_logs WHERE businessId = :businessId ORDER BY createdAt DESC LIMIT 100")
    fun observeAuditLogs(businessId: Long): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entity: AuditLogEntity): Long
}
