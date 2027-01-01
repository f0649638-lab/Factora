package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.core.database.*
import com.example.core.network.SyncGateway
import com.example.core.network.SyncSnapshotDto
import com.example.domain.InvoiceCalculator
import com.example.domain.InvoiceLineDraft
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal

sealed class RepoResult<out T> {
    data class Success<T>(val value: T) : RepoResult<T>()
    data class Error(val message: String) : RepoResult<Nothing>()
}

class FactoraRepository(
    private val context: Context,
    private val db: FactoraDatabase,
    private val syncGateway: SyncGateway,
) {
    private val businessDao = db.businessDao()
    private val storeDao = db.storeDao()
    private val factoryDao = db.factoryDao()
    private val warehouseDao = db.warehouseDao()
    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val invoiceDao = db.invoiceDao()
    private val financeDao = db.financeDao()
    private val inventoryDao = db.inventoryDao()
    private val productionDao = db.productionDao()
    private val systemDao = db.systemDao()

    // Reactive streams
    fun observeBusinesses(): Flow<List<BusinessEntity>> = businessDao.observeAll()
    fun observeBusiness(id: Long): Flow<BusinessEntity?> = businessDao.observeById(id)
    fun observeStores(businessId: Long): Flow<List<StoreEntity>> = storeDao.observeByBusiness(businessId)
    fun observeFactories(businessId: Long): Flow<List<FactoryEntity>> = factoryDao.observeByBusiness(businessId)
    fun observeWarehouses(businessId: Long): Flow<List<WarehouseEntity>> = warehouseDao.observeByBusiness(businessId)
    fun observeCategories(businessId: Long): Flow<List<ProductCategoryEntity>> = productDao.observeCategories(businessId)
    fun observeProducts(businessId: Long): Flow<List<ProductEntity>> = productDao.observeProducts(businessId)
    fun observeCustomers(businessId: Long): Flow<List<CustomerEntity>> = customerDao.observeCustomers(businessId)
    fun observeCustomer(id: Long): Flow<CustomerEntity?> = customerDao.observeCustomerById(id)
    fun observeInvoices(businessId: Long, storeId: Long? = null): Flow<List<InvoiceEntity>> =
        invoiceDao.observeInvoicesFiltered(businessId, storeId)
    fun observeInvoice(id: Long): Flow<InvoiceEntity?> = invoiceDao.observeInvoiceById(id)
    fun observeInvoiceItems(invoiceId: Long): Flow<List<InvoiceItemEntity>> = invoiceDao.observeItems(invoiceId)
    fun observeCustomerInvoices(customerId: Long): Flow<List<InvoiceEntity>> = invoiceDao.observeByCustomer(customerId)
    fun observePayments(businessId: Long): Flow<List<PaymentEntity>> = financeDao.observePayments(businessId)
    fun observeInvoicePayments(invoiceId: Long): Flow<List<PaymentEntity>> = financeDao.observePaymentsForInvoice(invoiceId)
    fun observeCustomerPayments(customerId: Long): Flow<List<PaymentEntity>> = financeDao.observePaymentsForCustomer(customerId)
    fun observeExpenses(businessId: Long): Flow<List<ExpenseEntity>> = financeDao.observeExpenses(businessId)
    fun observeAccounts(businessId: Long): Flow<List<FinancialAccountEntity>> = financeDao.observeAccounts(businessId)
    fun observeFinancialTransactions(businessId: Long): Flow<List<FinancialTransactionEntity>> = financeDao.observeTransactions(businessId)
    fun observeInventoryTransactions(businessId: Long): Flow<List<InventoryTransactionEntity>> = inventoryDao.observeTransactions(businessId)
    fun observeProductMovements(productId: Long): Flow<List<InventoryTransactionEntity>> = inventoryDao.observeByProduct(productId)
    fun observeProductionOrders(businessId: Long): Flow<List<ProductionOrderEntity>> = productionDao.observeOrders(businessId)
    fun observeProductionMaterials(orderId: Long): Flow<List<ProductionMaterialEntity>> = productionDao.observeMaterials(orderId)
    fun observeNotifications(businessId: Long): Flow<List<NotificationEntity>> = systemDao.observeNotifications(businessId)
    fun observeAuditLogs(businessId: Long): Flow<List<AuditLogEntity>> = systemDao.observeAuditLogs(businessId)

    // Business provisioning
    suspend fun createBusinessWithDefaults(
        name: String,
        ownerName: String,
        phone: String,
        address: String,
        type: BusinessType,
        currency: String,
        taxRate: BigDecimal,
    ): Long = db.withTransaction {
        val bizId = businessDao.insert(
            BusinessEntity(
                name = name.trim(),
                ownerName = ownerName.trim(),
                phone = phone.trim(),
                address = address.trim(),
                businessType = type.name,
                currency = currency,
                taxRatePercent = taxRate,
            )
        )
        val storeId = storeDao.insert(
            StoreEntity(
                businessId = bizId,
                name = "شعبه اصلی",
                code = "ST-01",
                address = address.trim(),
                managerName = ownerName.trim(),
                phone = phone.trim(),
            )
        )
        warehouseDao.insert(
            WarehouseEntity(
                businessId = bizId,
                storeId = storeId,
                name = "انبار مرکزی",
                code = "WH-01",
                location = address.trim(),
                isDefault = true,
            )
        )
        if (type == BusinessType.FACTORY || type == BusinessType.WORKSHOP) {
            factoryDao.insert(
                FactoryEntity(
                    businessId = bizId,
                    name = "واحد تولید اصلی",
                    code = "FC-01",
                    address = address.trim(),
                    managerName = ownerName.trim(),
                )
            )
        }
        financeDao.insertAccount(
            FinancialAccountEntity(
                businessId = bizId,
                name = "صندوق اصلی",
                type = AccountType.CASH.name,
                balance = BigDecimal.ZERO,
                isDefault = true,
            )
        )
        financeDao.insertAccount(
            FinancialAccountEntity(
                businessId = bizId,
                name = "حساب بانکی اصلی",
                type = AccountType.BANK.name,
                balance = BigDecimal.ZERO,
                isDefault = false,
            )
        )
        listOf("عمومی", "پرفروش", "خدمات", "مواد اولیه").forEachIndexed { idx, cat ->
            productDao.insertCategory(
                ProductCategoryEntity(
                    businessId = bizId,
                    name = cat,
                    isRawMaterial = idx == 3,
                )
            )
        }
        systemDao.insertAuditLog(
            AuditLogEntity(
                businessId = bizId,
                entityType = "BUSINESS",
                entityId = bizId,
                action = "CREATE",
                summary = "ایجاد کسب‌وکار «$name»",
            )
        )
        bizId
    }

    suspend fun updateBusiness(entity: BusinessEntity) = businessDao.update(entity)

    // Store & Factory
    suspend fun saveStore(entity: StoreEntity): Long = storeDao.insert(entity)
    suspend fun deleteStore(entity: StoreEntity) = storeDao.delete(entity)
    suspend fun saveFactory(entity: FactoryEntity): Long = factoryDao.insert(entity)
    suspend fun deleteFactory(entity: FactoryEntity) = factoryDao.delete(entity)
    suspend fun saveWarehouse(entity: WarehouseEntity): Long = warehouseDao.insert(entity)
    suspend fun saveCategory(businessId: Long, name: String, isRaw: Boolean = false) =
        productDao.insertCategory(ProductCategoryEntity(businessId = businessId, name = name.trim(), isRawMaterial = isRaw))

    // Products
    suspend fun saveProduct(entity: ProductEntity, isNew: Boolean): RepoResult<Long> {
        if (entity.name.isBlank()) return RepoResult.Error("نام کالا نمی‌تواند خالی باشد")
        if (entity.code.isBlank()) return RepoResult.Error("کد کالا الزامی است")
        if (entity.purchasePrice.signum() < 0 || entity.sellingPrice.signum() < 0) {
            return RepoResult.Error("قیمت نمی‌تواند منفی باشد")
        }
        val existing = productDao.findByCode(entity.businessId, entity.code.trim())
        if (existing != null && existing.id != entity.id) {
            return RepoResult.Error("این کد کالا قبلاً ثبت شده است")
        }
        return try {
            val id = db.withTransaction {
                val savedId = productDao.insertProduct(entity.copy(updatedAt = System.currentTimeMillis()))
                if (isNew && entity.quantity.signum() > 0) {
                    val defaultWh = warehouseDao.getDefault(entity.businessId)
                    inventoryDao.insert(
                        InventoryTransactionEntity(
                            businessId = entity.businessId,
                            productId = savedId,
                            productName = entity.name,
                            warehouseId = entity.warehouseId ?: defaultWh?.id,
                            type = InventoryTxType.STOCK_IN.name,
                            quantityDelta = entity.quantity,
                            resultingQuantity = entity.quantity,
                            unitCost = entity.purchasePrice,
                            note = "موجودی اولیه هنگام تعریف کالا",
                        )
                    )
                }
                savedId
            }
            RepoResult.Success(id)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ذخیره کالا")
        }
    }

    suspend fun deleteProduct(entity: ProductEntity) = productDao.deleteProduct(entity)

    // Customers
    suspend fun saveCustomer(entity: CustomerEntity): RepoResult<Long> {
        if (entity.fullName.isBlank()) return RepoResult.Error("نام مشتری نمی‌تواند خالی باشد")
        return try {
            val id = customerDao.insert(entity)
            RepoResult.Success(id)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ذخیره مشتری")
        }
    }

    suspend fun deleteCustomer(entity: CustomerEntity) = customerDao.delete(entity)

    // Atomic Invoice Creation
    suspend fun createInvoiceAtomic(
        businessId: Long,
        storeId: Long?,
        customerId: Long?,
        customerName: String,
        type: InvoiceType,
        paymentMethod: PaymentMethod,
        lines: List<InvoiceLineDraft>,
        extraDiscount: BigDecimal,
        taxEnabled: Boolean,
        taxRatePercent: BigDecimal,
        paidAmount: BigDecimal,
        isDraft: Boolean,
        notes: String,
        dueAt: Long?,
        allowNegativeStock: Boolean,
        accountId: Long? = null,
    ): RepoResult<Long> {
        if (lines.isEmpty()) return RepoResult.Error("حداقل یک کالا یا خدمت به فاکتور اضافه کنید")
        if (lines.any { it.quantity.signum() <= 0 }) return RepoResult.Error("تعداد همه اقلام باید بیشتر از صفر باشد")

        return try {
            val invoiceId = db.withTransaction {
                val business = businessDao.getById(businessId) ?: throw IllegalStateException("کسب‌وکار یافت نشد")
                val defaultWh = warehouseDao.getDefault(businessId)
                val targetAccount = accountId?.let { financeDao.getAccountById(it) } ?: financeDao.getDefaultAccount(businessId)

                // Stock check before saving
                if (!isDraft && type.affectsStockOut && !allowNegativeStock) {
                    for (line in lines) {
                        val pid = line.productId ?: continue
                        val prod = productDao.getProductById(pid) ?: continue
                        if (prod.quantity < line.quantity) {
                            throw IllegalStateException("موجودی «${prod.name}» کافی نیست (موجود: ${prod.quantity.stripTrailingZeros().toPlainString()})")
                        }
                    }
                }

                val totals = InvoiceCalculator.calculate(
                    lines = lines,
                    extraDiscount = extraDiscount,
                    taxEnabled = taxEnabled,
                    taxRatePercent = taxRatePercent,
                    paidAmount = paidAmount,
                    isDraft = isDraft,
                    dueAt = dueAt,
                )

                val invNumber = "${business.invoicePrefix}-${business.nextInvoiceSeq}"
                businessDao.incrementInvoiceSeq(businessId)

                val savedInvoiceId = invoiceDao.insertInvoice(
                    InvoiceEntity(
                        businessId = businessId,
                        storeId = storeId,
                        customerId = customerId,
                        customerName = customerName.ifBlank { "مشتری عمومی" },
                        invoiceNumber = invNumber,
                        type = type.name,
                        status = totals.resolvedStatus.name,
                        paymentMethod = paymentMethod.name,
                        subtotal = totals.subtotal,
                        discountAmount = totals.discountTotal,
                        taxAmount = totals.taxAmount,
                        totalAmount = totals.finalAmount,
                        paidAmount = totals.paidAmount,
                        remainingAmount = totals.remainingAmount,
                        taxEnabled = taxEnabled,
                        taxRatePercent = taxRatePercent,
                        notes = notes.trim(),
                        dueAt = dueAt,
                    )
                )

                invoiceDao.insertItems(
                    lines.map { line ->
                        InvoiceItemEntity(
                            invoiceId = savedInvoiceId,
                            productId = line.productId,
                            productName = line.productName,
                            unitLabel = line.unitLabel,
                            quantity = line.quantity,
                            unitPrice = line.unitPrice,
                            purchaseCostSnapshot = line.purchaseCost,
                            discountAmount = line.discountAmount,
                            lineTotal = line.lineTotal,
                        )
                    }
                )

                // Inventory updates for non-draft invoices
                if (!isDraft && (type.affectsStockOut || type.affectsStockIn)) {
                    for (line in lines) {
                        val pid = line.productId ?: continue
                        val prod = productDao.getProductById(pid) ?: continue
                        val delta = if (type.affectsStockOut) line.quantity.negate() else line.quantity
                        val newQty = prod.quantity.add(delta)
                        productDao.updateProduct(prod.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))

                        val txType = when (type) {
                            InvoiceType.SALES -> InventoryTxType.SALE
                            InvoiceType.PURCHASE -> InventoryTxType.PURCHASE
                            InvoiceType.RETURN -> InventoryTxType.RETURN
                            else -> InventoryTxType.ADJUSTMENT
                        }
                        inventoryDao.insert(
                            InventoryTransactionEntity(
                                businessId = businessId,
                                productId = prod.id,
                                productName = prod.name,
                                warehouseId = prod.warehouseId ?: defaultWh?.id,
                                type = txType.name,
                                quantityDelta = delta,
                                resultingQuantity = newQty,
                                unitCost = if (type == InvoiceType.PURCHASE) line.unitPrice else prod.purchasePrice,
                                referenceId = savedInvoiceId,
                                note = "${type.labelFa} شماره $invNumber",
                            )
                        )
                        if (type.affectsStockOut && newQty <= prod.minStock) {
                            systemDao.insertNotification(
                                NotificationEntity(
                                    businessId = businessId,
                                    kind = NotificationKind.LOW_STOCK.name,
                                    title = "هشدار کمبود موجودی",
                                    message = "موجودی کالای «${prod.name}» به ${newQty.stripTrailingZeros().toPlainString()} رسید.",
                                )
                            )
                        }
                    }
                }

                // Customer balance update
                if (!isDraft && customerId != null && (type == InvoiceType.SALES || type == InvoiceType.SERVICE || type == InvoiceType.PURCHASE || type == InvoiceType.RETURN)) {
                    val customer = customerDao.getCustomerById(customerId)
                    if (customer != null) {
                        val balanceDelta = when (type) {
                            InvoiceType.SALES, InvoiceType.SERVICE -> totals.remainingAmount
                            InvoiceType.PURCHASE -> totals.remainingAmount.negate()
                            InvoiceType.RETURN -> totals.finalAmount.negate()
                            else -> BigDecimal.ZERO
                        }
                        customerDao.update(customer.copy(balance = customer.balance.add(balanceDelta)))
                    }
                }

                // Record payment + financial transaction if paidAmount > 0
                if (!isDraft && totals.paidAmount.signum() > 0) {
                    val isIncoming = type == InvoiceType.SALES || type == InvoiceType.SERVICE
                    financeDao.insertPayment(
                        PaymentEntity(
                            businessId = businessId,
                            invoiceId = savedInvoiceId,
                            customerId = customerId,
                            accountId = targetAccount?.id,
                            amount = totals.paidAmount,
                            method = paymentMethod.name,
                            isIncoming = isIncoming,
                            note = "پرداخت ${type.labelFa} $invNumber",
                        )
                    )
                    if (targetAccount != null) {
                        val newBal = if (isIncoming) {
                            targetAccount.balance.add(totals.paidAmount)
                        } else {
                            targetAccount.balance.subtract(totals.paidAmount)
                        }
                        financeDao.updateAccount(targetAccount.copy(balance = newBal))
                    }
                    financeDao.insertTransaction(
                        FinancialTransactionEntity(
                            businessId = businessId,
                            accountId = targetAccount?.id,
                            type = if (isIncoming) FinancialTxType.SALE_INCOME.name else FinancialTxType.PURCHASE_OUTCOME.name,
                            amount = totals.paidAmount,
                            isIncome = isIncoming,
                            title = "${type.labelFa} $invNumber - $customerName",
                            referenceId = savedInvoiceId,
                        )
                    )
                    systemDao.insertNotification(
                        NotificationEntity(
                            businessId = businessId,
                            kind = NotificationKind.PAYMENT.name,
                            title = if (isIncoming) "دریافت وجه ثبت شد" else "پرداخت وجه ثبت شد",
                            message = "${type.labelFa} شماره $invNumber ثبت شد.",
                        )
                    )
                }

                systemDao.insertAuditLog(
                    AuditLogEntity(
                        businessId = businessId,
                        entityType = "INVOICE",
                        entityId = savedInvoiceId,
                        action = "CREATE",
                        summary = "ثبت ${type.labelFa} شماره $invNumber",
                    )
                )
                savedInvoiceId
            }
            RepoResult.Success(invoiceId)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت فاکتور")
        }
    }

    suspend fun recordInvoicePayment(
        invoiceId: Long,
        amount: BigDecimal,
        method: PaymentMethod,
        accountId: Long? = null,
        note: String = "",
    ): RepoResult<Unit> {
        if (amount.signum() <= 0) return RepoResult.Error("مبلغ پرداخت باید بیشتر از صفر باشد")
        return try {
            db.withTransaction {
                val invoice = invoiceDao.getInvoiceById(invoiceId) ?: throw IllegalStateException("فاکتور یافت نشد")
                val safeAmount = amount.min(invoice.remainingAmount)
                if (safeAmount.signum() <= 0) throw IllegalStateException("این فاکتور قبلاً تسویه شده است")

                val type = runCatching { InvoiceType.valueOf(invoice.type) }.getOrDefault(InvoiceType.SALES)
                val isIncoming = type == InvoiceType.SALES || type == InvoiceType.SERVICE
                val account = accountId?.let { financeDao.getAccountById(it) } ?: financeDao.getDefaultAccount(invoice.businessId)

                val newPaid = invoice.paidAmount.add(safeAmount)
                val newRem = invoice.totalAmount.subtract(newPaid).max(BigDecimal.ZERO)
                val newStatus = if (newRem.signum() == 0) InvoiceStatus.PAID else InvoiceStatus.PARTIALLY_PAID

                invoiceDao.updateInvoice(
                    invoice.copy(
                        paidAmount = newPaid,
                        remainingAmount = newRem,
                        status = newStatus.name,
                        updatedAt = System.currentTimeMillis(),
                    )
                )

                financeDao.insertPayment(
                    PaymentEntity(
                        businessId = invoice.businessId,
                        invoiceId = invoice.id,
                        customerId = invoice.customerId,
                        accountId = account?.id,
                        amount = safeAmount,
                        method = method.name,
                        isIncoming = isIncoming,
                        note = note.ifBlank { "پرداخت فاکتور ${invoice.invoiceNumber}" },
                    )
                )

                if (account != null) {
                    val bal = if (isIncoming) account.balance.add(safeAmount) else account.balance.subtract(safeAmount)
                    financeDao.updateAccount(account.copy(balance = bal))
                }

                if (invoice.customerId != null) {
                    val customer = customerDao.getCustomerById(invoice.customerId)
                    if (customer != null) {
                        val delta = if (isIncoming) safeAmount.negate() else safeAmount
                        customerDao.update(customer.copy(balance = customer.balance.add(delta)))
                    }
                }

                financeDao.insertTransaction(
                    FinancialTransactionEntity(
                        businessId = invoice.businessId,
                        accountId = account?.id,
                        type = if (isIncoming) FinancialTxType.PAYMENT_RECEIVED.name else FinancialTxType.PURCHASE_OUTCOME.name,
                        amount = safeAmount,
                        isIncome = isIncoming,
                        title = "پرداخت فاکتور ${invoice.invoiceNumber}",
                        referenceId = invoice.id,
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت پرداخت")
        }
    }

    suspend fun duplicateInvoice(invoiceId: Long, allowNegativeStock: Boolean): RepoResult<Long> {
        val orig = invoiceDao.getInvoiceById(invoiceId) ?: return RepoResult.Error("فاکتور یافت نشد")
        val items = invoiceDao.listItems(invoiceId)
        val type = runCatching { InvoiceType.valueOf(orig.type) }.getOrDefault(InvoiceType.SALES)
        val method = runCatching { PaymentMethod.valueOf(orig.paymentMethod) }.getOrDefault(PaymentMethod.CASH)
        return createInvoiceAtomic(
            businessId = orig.businessId,
            storeId = orig.storeId,
            customerId = orig.customerId,
            customerName = orig.customerName,
            type = type,
            paymentMethod = method,
            lines = items.map {
                InvoiceLineDraft(
                    productId = it.productId,
                    productName = it.productName,
                    unitLabel = it.unitLabel,
                    quantity = it.quantity,
                    unitPrice = it.unitPrice,
                    purchaseCost = it.purchaseCostSnapshot,
                    discountAmount = it.discountAmount,
                )
            },
            extraDiscount = BigDecimal.ZERO,
            taxEnabled = orig.taxEnabled,
            taxRatePercent = orig.taxRatePercent,
            paidAmount = BigDecimal.ZERO,
            isDraft = true,
            notes = "کپی شده از ${orig.invoiceNumber}",
            dueAt = orig.dueAt,
            allowNegativeStock = allowNegativeStock,
        )
    }

    suspend fun deleteInvoice(invoice: InvoiceEntity) = db.withTransaction {
        invoiceDao.deleteInvoice(invoice)
        systemDao.insertAuditLog(
            AuditLogEntity(
                businessId = invoice.businessId,
                entityType = "INVOICE",
                entityId = invoice.id,
                action = "DELETE",
                summary = "حذف فاکتور ${invoice.invoiceNumber}",
            )
        )
    }

    // Inventory transactions
    suspend fun recordInventoryMovement(
        businessId: Long,
        productId: Long,
        txType: InventoryTxType,
        quantity: BigDecimal,
        warehouseId: Long?,
        targetWarehouseId: Long? = null,
        note: String = "",
        allowNegativeStock: Boolean = false,
    ): RepoResult<Unit> {
        if (quantity.signum() <= 0) return RepoResult.Error("مقدار باید بیشتر از صفر باشد")
        return try {
            db.withTransaction {
                val product = productDao.getProductById(productId) ?: throw IllegalStateException("کالا یافت نشد")
                val delta = when (txType) {
                    InventoryTxType.STOCK_OUT, InventoryTxType.SALE, InventoryTxType.PRODUCTION_CONSUME -> quantity.negate()
                    InventoryTxType.TRANSFER -> BigDecimal.ZERO // moves between warehouses, total unchanged
                    else -> quantity
                }
                val newQty = if (txType == InventoryTxType.ADJUSTMENT) quantity else product.quantity.add(delta)
                if (!allowNegativeStock && newQty.signum() < 0) {
                    throw IllegalStateException("موجودی کالا برای این عملیات کافی نیست")
                }
                productDao.updateProduct(
                    product.copy(
                        quantity = newQty,
                        warehouseId = if (txType == InventoryTxType.TRANSFER && targetWarehouseId != null) targetWarehouseId else product.warehouseId,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
                inventoryDao.insert(
                    InventoryTransactionEntity(
                        businessId = businessId,
                        productId = product.id,
                        productName = product.name,
                        warehouseId = warehouseId ?: product.warehouseId,
                        targetWarehouseId = targetWarehouseId,
                        type = txType.name,
                        quantityDelta = if (txType == InventoryTxType.ADJUSTMENT) newQty.subtract(product.quantity) else delta,
                        resultingQuantity = newQty,
                        unitCost = product.purchasePrice,
                        note = note.trim(),
                    )
                )
                if (newQty <= product.minStock) {
                    systemDao.insertNotification(
                        NotificationEntity(
                            businessId = businessId,
                            kind = NotificationKind.LOW_STOCK.name,
                            title = "هشدار کمبود موجودی",
                            message = "موجودی «${product.name}» کمتر یا مساوی حداقل مجاز است.",
                        )
                    )
                }
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت تراکنش انبار")
        }
    }

    // Expenses & Accounting
    suspend fun recordExpense(
        businessId: Long,
        storeId: Long?,
        accountId: Long?,
        title: String,
        category: ExpenseCategory,
        amount: BigDecimal,
        note: String,
    ): RepoResult<Long> {
        if (title.isBlank()) return RepoResult.Error("عنوان هزینه الزامی است")
        if (amount.signum() <= 0) return RepoResult.Error("مبلغ هزینه باید بیشتر از صفر باشد")
        return try {
            val id = db.withTransaction {
                val account = accountId?.let { financeDao.getAccountById(it) } ?: financeDao.getDefaultAccount(businessId)
                val expenseId = financeDao.insertExpense(
                    ExpenseEntity(
                        businessId = businessId,
                        storeId = storeId,
                        accountId = account?.id,
                        title = title.trim(),
                        category = category.name,
                        amount = amount,
                        note = note.trim(),
                    )
                )
                if (account != null) {
                    financeDao.updateAccount(account.copy(balance = account.balance.subtract(amount)))
                }
                financeDao.insertTransaction(
                    FinancialTransactionEntity(
                        businessId = businessId,
                        accountId = account?.id,
                        type = FinancialTxType.EXPENSE.name,
                        amount = amount,
                        isIncome = false,
                        title = title.trim(),
                        referenceId = expenseId,
                    )
                )
                expenseId
            }
            RepoResult.Success(id)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت هزینه")
        }
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = financeDao.deleteExpense(expense)

    suspend fun saveAccount(account: FinancialAccountEntity): Long = financeDao.insertAccount(account)

    suspend fun recordManualFinancialTx(
        businessId: Long,
        accountId: Long,
        isIncome: Boolean,
        title: String,
        amount: BigDecimal,
    ): RepoResult<Unit> {
        if (title.isBlank() || amount.signum() <= 0) return RepoResult.Error("عنوان و مبلغ معتبر وارد کنید")
        return try {
            db.withTransaction {
                val account = financeDao.getAccountById(accountId) ?: throw IllegalStateException("حساب یافت نشد")
                val newBal = if (isIncome) account.balance.add(amount) else account.balance.subtract(amount)
                financeDao.updateAccount(account.copy(balance = newBal))
                financeDao.insertTransaction(
                    FinancialTransactionEntity(
                        businessId = businessId,
                        accountId = accountId,
                        type = if (isIncome) FinancialTxType.MANUAL_INCOME.name else FinancialTxType.MANUAL_OUTCOME.name,
                        amount = amount,
                        isIncome = isIncome,
                        title = title.trim(),
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت تراکنش")
        }
    }

    // Factory Production Orders
    suspend fun createProductionOrder(
        businessId: Long,
        factoryId: Long?,
        finishedProductId: Long,
        targetQuantity: BigDecimal,
        rawMaterials: List<Pair<Long, BigDecimal>>, // (productId, qtyRequired)
        overheadCost: BigDecimal,
        notes: String,
    ): RepoResult<Long> {
        if (targetQuantity.signum() <= 0) return RepoResult.Error("تعداد تولید باید بیشتر از صفر باشد")
        return try {
            val id = db.withTransaction {
                val finished = productDao.getProductById(finishedProductId)
                    ?: throw IllegalStateException("محصول نهایی یافت نشد")
                val matEntities = mutableListOf<ProductionMaterialEntity>()
                var materialCost = BigDecimal.ZERO
                for ((matId, reqQty) in rawMaterials) {
                    val mat = productDao.getProductById(matId) ?: continue
                    val lineCost = mat.purchasePrice.multiply(reqQty)
                    materialCost = materialCost.add(lineCost)
                    matEntities += ProductionMaterialEntity(
                        productionOrderId = 0,
                        materialProductId = mat.id,
                        materialName = mat.name,
                        quantityRequired = reqQty,
                        unitCost = mat.purchasePrice,
                        totalCost = lineCost,
                    )
                }
                val totalCost = materialCost.add(overheadCost.max(BigDecimal.ZERO))
                val orderNum = "PRD-${System.currentTimeMillis() % 100000}"
                val orderId = productionDao.insertOrder(
                    ProductionOrderEntity(
                        businessId = businessId,
                        factoryId = factoryId,
                        orderNumber = orderNum,
                        finishedProductId = finished.id,
                        finishedProductName = finished.name,
                        targetQuantity = targetQuantity,
                        materialCost = materialCost,
                        overheadCost = overheadCost.max(BigDecimal.ZERO),
                        totalCost = totalCost,
                        status = ProductionStatus.PLANNED.name,
                        notes = notes.trim(),
                    )
                )
                if (matEntities.isNotEmpty()) {
                    productionDao.insertMaterials(matEntities.map { it.copy(productionOrderId = orderId) })
                }
                orderId
            }
            RepoResult.Success(id)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در ثبت دستور تولید")
        }
    }

    suspend fun completeProductionOrder(orderId: Long, allowNegativeStock: Boolean): RepoResult<Unit> {
        return try {
            db.withTransaction {
                val order = productionDao.getOrderById(orderId) ?: throw IllegalStateException("دستور تولید یافت نشد")
                if (order.status == ProductionStatus.COMPLETED.name) {
                    throw IllegalStateException("این سفارش قبلاً تکمیل شده است")
                }
                val materials = productionDao.listMaterials(orderId)
                // Consume raw materials
                for (mat in materials) {
                    val prod = productDao.getProductById(mat.materialProductId) ?: continue
                    val newQty = prod.quantity.subtract(mat.quantityRequired)
                    if (!allowNegativeStock && newQty.signum() < 0) {
                        throw IllegalStateException("موجودی ماده اولیه «${prod.name}» کافی نیست")
                    }
                    productDao.updateProduct(prod.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
                    inventoryDao.insert(
                        InventoryTransactionEntity(
                            businessId = order.businessId,
                            productId = prod.id,
                            productName = prod.name,
                            warehouseId = prod.warehouseId,
                            type = InventoryTxType.PRODUCTION_CONSUME.name,
                            quantityDelta = mat.quantityRequired.negate(),
                            resultingQuantity = newQty,
                            unitCost = prod.purchasePrice,
                            referenceId = order.id,
                            note = "مصرف برای دستور تولید ${order.orderNumber}",
                        )
                    )
                }
                // Add finished product to inventory
                val finished = productDao.getProductById(order.finishedProductId)
                    ?: throw IllegalStateException("محصول نهایی یافت نشد")
                val outQty = finished.quantity.add(order.targetQuantity)
                productDao.updateProduct(finished.copy(quantity = outQty, updatedAt = System.currentTimeMillis()))
                inventoryDao.insert(
                    InventoryTransactionEntity(
                        businessId = order.businessId,
                        productId = finished.id,
                        productName = finished.name,
                        warehouseId = finished.warehouseId,
                        type = InventoryTxType.PRODUCTION_OUTPUT.name,
                        quantityDelta = order.targetQuantity,
                        resultingQuantity = outQty,
                        unitCost = order.totalCost,
                        referenceId = order.id,
                        note = "تولید تکمیل شده ${order.orderNumber}",
                    )
                )
                // Record overhead expense if > 0
                if (order.overheadCost.signum() > 0) {
                    financeDao.insertExpense(
                        ExpenseEntity(
                            businessId = order.businessId,
                            title = "سربار تولید ${order.orderNumber}",
                            category = ExpenseCategory.PRODUCTION.name,
                            amount = order.overheadCost,
                            note = order.finishedProductName,
                        )
                    )
                    financeDao.insertTransaction(
                        FinancialTransactionEntity(
                            businessId = order.businessId,
                            type = FinancialTxType.PRODUCTION_COST.name,
                            amount = order.overheadCost,
                            isIncome = false,
                            title = "هزینه تولید ${order.orderNumber}",
                            referenceId = order.id,
                        )
                    )
                }
                productionDao.updateOrder(
                    order.copy(
                        status = ProductionStatus.COMPLETED.name,
                        completedAt = System.currentTimeMillis(),
                    )
                )
                systemDao.insertNotification(
                    NotificationEntity(
                        businessId = order.businessId,
                        kind = NotificationKind.PRODUCTION.name,
                        title = "تکمیل دستور تولید",
                        message = "تولید ${order.targetQuantity.stripTrailingZeros().toPlainString()} واحد از «${order.finishedProductName}» تکمیل شد.",
                    )
                )
            }
            RepoResult.Success(Unit)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در تکمیل تولید")
        }
    }

    // Notifications
    suspend fun markAllNotificationsRead(businessId: Long) = systemDao.markAllRead(businessId)
    suspend fun clearNotifications(businessId: Long) = systemDao.clearNotifications(businessId)

    // Local JSON Backup & Sync
    suspend fun createLocalBackup(businessId: Long): RepoResult<File> {
        return try {
            val biz = businessDao.getById(businessId) ?: return RepoResult.Error("کسب‌وکار یافت نشد")
            val products = productDao.listProducts(businessId)
            val customers = customerDao.listCustomers(businessId)
            val invoices = invoiceDao.listInvoices(businessId)
            val expenses = financeDao.listExpenses(businessId)

            val json = JSONObject().apply {
                put("version", 1)
                put("createdAt", System.currentTimeMillis())
                put("businessName", biz.name)
                put("currency", biz.currency)
                put("products", JSONArray().apply {
                    products.forEach { p ->
                        put(JSONObject().apply {
                            put("code", p.code); put("name", p.name)
                            put("purchasePrice", p.purchasePrice.toPlainString())
                            put("sellingPrice", p.sellingPrice.toPlainString())
                            put("quantity", p.quantity.toPlainString())
                        })
                    }
                })
                put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(JSONObject().apply {
                            put("code", c.code); put("fullName", c.fullName)
                            put("phone", c.phone); put("balance", c.balance.toPlainString())
                        })
                    }
                })
                put("invoicesCount", invoices.size)
                put("expensesCount", expenses.size)
            }
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val file = File(dir, "factora_backup_${biz.id}_${System.currentTimeMillis()}.json")
            file.writeText(json.toString(2), Charsets.UTF_8)
            systemDao.insertNotification(
                NotificationEntity(
                    businessId = businessId,
                    kind = NotificationKind.BACKUP.name,
                    title = "پشتیبان‌گیری انجام شد",
                    message = "فایل پشتیبان محلی با موفقیت ذخیره شد (${products.size} کالا، ${customers.size} مشتری، ${invoices.size} فاکتور).",
                )
            )
            RepoResult.Success(file)
        } catch (e: Exception) {
            RepoResult.Error(e.message ?: "خطا در تهیه نسخه پشتیبان")
        }
    }

    suspend fun triggerSync(businessId: Long): RepoResult<String> {
        val products = productDao.listProducts(businessId)
        val customers = customerDao.listCustomers(businessId)
        val invoices = invoiceDao.listInvoices(businessId)
        val result = syncGateway.syncBusiness(
            SyncSnapshotDto(
                businessId = businessId,
                clientTimestamp = System.currentTimeMillis(),
                invoicesCount = invoices.size,
                productsCount = products.size,
                customersCount = customers.size,
            )
        )
        return result.fold(
            onSuccess = {
                RepoResult.Success(
                    if (it.status == "LOCAL_ONLY") "همگام‌سازی آفلاین تأیید شد (آماده اتصال سرور)" else "همگام‌سازی موفق"
                )
            },
            onFailure = { RepoResult.Error(it.message ?: "خطا در همگام‌سازی") }
        )
    }
}
