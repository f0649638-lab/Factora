package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        BusinessEntity::class,
        StoreEntity::class,
        FactoryEntity::class,
        WarehouseEntity::class,
        ProductCategoryEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        PaymentEntity::class,
        ExpenseEntity::class,
        InventoryTransactionEntity::class,
        ProductionOrderEntity::class,
        ProductionMaterialEntity::class,
        FinancialAccountEntity::class,
        FinancialTransactionEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class FactoraDatabase : RoomDatabase() {
    abstract fun businessDao(): BusinessDao
    abstract fun storeDao(): StoreDao
    abstract fun factoryDao(): FactoryDao
    abstract fun warehouseDao(): WarehouseDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun financeDao(): FinanceDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun productionDao(): ProductionDao
    abstract fun systemDao(): SystemDao

    companion object {
        const val DB_NAME = "factora_business.db"

        fun create(context: Context): FactoraDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                FactoraDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
