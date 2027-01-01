package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ownerName: String,
    val phone: String = "",
    val address: String = "",
    val businessType: String = BusinessType.RETAIL.name,
    val currency: String = "تومان",
    val taxRatePercent: BigDecimal = BigDecimal("9"),
    val invoicePrefix: String = "FCT",
    val nextInvoiceSeq: Int = 1001,
    val logoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "stores",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId")],
)
data class StoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val code: String,
    val address: String = "",
    val managerName: String = "",
    val phone: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "factories",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId")],
)
data class FactoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val code: String,
    val address: String = "",
    val managerName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "warehouses",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId")],
)
data class WarehouseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val storeId: Long? = null,
    val name: String,
    val code: String,
    val location: String = "",
    val isDefault: Boolean = false,
)

@Entity(
    tableName = "product_categories",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId")],
)
data class ProductCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val isRawMaterial: Boolean = false,
)

@Entity(
    tableName = "products",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("code"), Index("barcode"), Index("categoryId")],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val storeId: Long? = null,
    val warehouseId: Long? = null,
    val categoryId: Long? = null,
    val name: String,
    val code: String,
    val barcode: String = "",
    val description: String = "",
    val purchasePrice: BigDecimal = BigDecimal.ZERO,
    val sellingPrice: BigDecimal = BigDecimal.ZERO,
    val quantity: BigDecimal = BigDecimal.ZERO,
    val minStock: BigDecimal = BigDecimal("5"),
    val unit: String = ProductUnit.PIECE.name,
    val customUnit: String = "",
    val variation: String = "",
    val warehouseLocation: String = "",
    val imageUri: String? = null,
    val isRawMaterial: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "customers",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("code"), Index("phone")],
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val fullName: String,
    val code: String,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val category: String = CustomerCategory.REGULAR.name,
    val balance: BigDecimal = BigDecimal.ZERO, // positive = receivable owed to business
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "invoices",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("invoiceNumber"), Index("customerId"), Index("storeId"), Index("issuedAt")],
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val storeId: Long? = null,
    val customerId: Long? = null,
    val customerName: String = "مشتری عمومی",
    val invoiceNumber: String,
    val type: String = InvoiceType.SALES.name,
    val status: String = InvoiceStatus.PENDING.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val subtotal: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val taxAmount: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = BigDecimal.ZERO,
    val paidAmount: BigDecimal = BigDecimal.ZERO,
    val remainingAmount: BigDecimal = BigDecimal.ZERO,
    val taxEnabled: Boolean = false,
    val taxRatePercent: BigDecimal = BigDecimal("9"),
    val notes: String = "",
    val issuedAt: Long = System.currentTimeMillis(),
    val dueAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [ForeignKey(entity = InvoiceEntity::class, parentColumns = ["id"], childColumns = ["invoiceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("invoiceId"), Index("productId")],
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long? = null,
    val productName: String,
    val unitLabel: String = "عدد",
    val quantity: BigDecimal = BigDecimal.ONE,
    val unitPrice: BigDecimal = BigDecimal.ZERO,
    val purchaseCostSnapshot: BigDecimal = BigDecimal.ZERO,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val lineTotal: BigDecimal = BigDecimal.ZERO,
)

@Entity(
    tableName = "payments",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("invoiceId"), Index("customerId"), Index("accountId")],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val invoiceId: Long? = null,
    val customerId: Long? = null,
    val accountId: Long? = null,
    val amount: BigDecimal = BigDecimal.ZERO,
    val method: String = PaymentMethod.CASH.name,
    val isIncoming: Boolean = true,
    val note: String = "",
    val paidAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "expenses",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("storeId"), Index("expenseAt")],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val storeId: Long? = null,
    val accountId: Long? = null,
    val title: String,
    val category: String = ExpenseCategory.OTHER.name,
    val amount: BigDecimal = BigDecimal.ZERO,
    val note: String = "",
    val expenseAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "inventory_transactions",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("productId"), Index("warehouseId"), Index("createdAt")],
)
data class InventoryTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val productId: Long,
    val productName: String,
    val warehouseId: Long? = null,
    val targetWarehouseId: Long? = null,
    val type: String,
    val quantityDelta: BigDecimal = BigDecimal.ZERO,
    val resultingQuantity: BigDecimal = BigDecimal.ZERO,
    val unitCost: BigDecimal = BigDecimal.ZERO,
    val referenceId: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "production_orders",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("factoryId"), Index("finishedProductId")],
)
data class ProductionOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val factoryId: Long? = null,
    val orderNumber: String,
    val finishedProductId: Long,
    val finishedProductName: String,
    val targetQuantity: BigDecimal = BigDecimal.ONE,
    val materialCost: BigDecimal = BigDecimal.ZERO,
    val overheadCost: BigDecimal = BigDecimal.ZERO,
    val totalCost: BigDecimal = BigDecimal.ZERO,
    val status: String = ProductionStatus.PLANNED.name,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

@Entity(
    tableName = "production_materials",
    foreignKeys = [ForeignKey(entity = ProductionOrderEntity::class, parentColumns = ["id"], childColumns = ["productionOrderId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("productionOrderId"), Index("materialProductId")],
)
data class ProductionMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productionOrderId: Long,
    val materialProductId: Long,
    val materialName: String,
    val quantityRequired: BigDecimal = BigDecimal.ZERO,
    val unitCost: BigDecimal = BigDecimal.ZERO,
    val totalCost: BigDecimal = BigDecimal.ZERO,
)

@Entity(
    tableName = "financial_accounts",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId")],
)
data class FinancialAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val type: String = AccountType.CASH.name,
    val accountNumber: String = "",
    val balance: BigDecimal = BigDecimal.ZERO,
    val isDefault: Boolean = false,
)

@Entity(
    tableName = "financial_transactions",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("accountId"), Index("occurredAt")],
)
data class FinancialTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val accountId: Long? = null,
    val type: String,
    val amount: BigDecimal = BigDecimal.ZERO,
    val isIncome: Boolean = true,
    val title: String,
    val referenceId: Long? = null,
    val occurredAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "notifications",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("createdAt")],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val kind: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "audit_logs",
    foreignKeys = [ForeignKey(entity = BusinessEntity::class, parentColumns = ["id"], childColumns = ["businessId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("businessId"), Index("createdAt")],
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val entityType: String,
    val entityId: Long? = null,
    val action: String,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis(),
)
