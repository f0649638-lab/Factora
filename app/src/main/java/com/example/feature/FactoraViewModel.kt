package com.example.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppContainer
import com.example.core.common.JalaliDateUtils
import com.example.core.common.SecurityUtils
import com.example.core.database.*
import com.example.core.datastore.UserSettings
import com.example.data.RepoResult
import com.example.domain.InvoiceCalculator
import com.example.domain.InvoiceLineDraft
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal

data class DashboardMetrics(
    val todaySales: BigDecimal = BigDecimal.ZERO,
    val todayInvoiceCount: Int = 0,
    val todayProfit: BigDecimal = BigDecimal.ZERO,
    val totalSales: BigDecimal = BigDecimal.ZERO,
    val totalPurchases: BigDecimal = BigDecimal.ZERO,
    val totalExpenses: BigDecimal = BigDecimal.ZERO,
    val netProfit: BigDecimal = BigDecimal.ZERO,
    val receivables: BigDecimal = BigDecimal.ZERO,
    val payables: BigDecimal = BigDecimal.ZERO,
    val lowStockCount: Int = 0,
    val totalInventoryValue: BigDecimal = BigDecimal.ZERO,
)

data class FactoraUiState(
    val isReady: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val businesses: List<BusinessEntity> = emptyList(),
    val activeBusiness: BusinessEntity? = null,
    val stores: List<StoreEntity> = emptyList(),
    val activeStore: StoreEntity? = null,
    val factories: List<FactoryEntity> = emptyList(),
    val warehouses: List<WarehouseEntity> = emptyList(),
    val categories: List<ProductCategoryEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val invoices: List<InvoiceEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val accounts: List<FinancialAccountEntity> = emptyList(),
    val financialTransactions: List<FinancialTransactionEntity> = emptyList(),
    val inventoryTransactions: List<InventoryTransactionEntity> = emptyList(),
    val productionOrders: List<ProductionOrderEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val metrics: DashboardMetrics = DashboardMetrics(),
    val isLocked: Boolean = false,
    val snackbarMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FactoraViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val repo = container.repository
    private val prefs = container.preferences
    val exporter = container.exporter

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _isUnlockedSession = MutableStateFlow(false)

    val uiState: StateFlow<FactoraUiState> = prefs.settingsFlow
        .flatMapLatest { settings ->
            repo.observeBusinesses().flatMapLatest { businesses ->
                val activeBiz = businesses.find { it.id == settings.activeBusinessId } ?: businesses.firstOrNull()
                if (activeBiz == null) {
                    flowOf(
                        FactoraUiState(
                            isReady = true,
                            settings = settings,
                            businesses = businesses,
                            isLocked = false,
                        )
                    )
                } else {
                    val bizId = activeBiz.id
                    val coreFlow = combine(
                        repo.observeStores(bizId),
                        repo.observeFactories(bizId),
                        repo.observeWarehouses(bizId),
                        repo.observeCategories(bizId),
                        repo.observeProducts(bizId),
                    ) { stores, factories, warehouses, categories, products ->
                        CoreBundle(stores, factories, warehouses, categories, products)
                    }

                    val salesFlow = combine(
                        repo.observeCustomers(bizId),
                        repo.observeInvoices(bizId, settings.activeStoreId),
                        repo.observeExpenses(bizId),
                        repo.observePayments(bizId),
                        repo.observeAccounts(bizId),
                    ) { customers, invoices, expenses, payments, accounts ->
                        SalesBundle(customers, invoices, expenses, payments, accounts)
                    }

                    val opsFlow = combine(
                        repo.observeFinancialTransactions(bizId),
                        repo.observeInventoryTransactions(bizId),
                        repo.observeProductionOrders(bizId),
                        repo.observeNotifications(bizId),
                        repo.observeAuditLogs(bizId),
                    ) { finTx, invTx, prodOrders, notifs, logs ->
                        OpsBundle(finTx, invTx, prodOrders, notifs, logs)
                    }

                    combine(coreFlow, salesFlow, opsFlow, _snackbarMessage, _isUnlockedSession) { core, sales, ops, msg, unlocked ->
                        val activeStore = core.stores.find { it.id == settings.activeStoreId }
                        val metrics = computeMetrics(sales.invoices, sales.expenses, core.products)
                        val locked = settings.pinEnabled && !unlocked
                        FactoraUiState(
                            isReady = true,
                            settings = settings,
                            businesses = businesses,
                            activeBusiness = activeBiz,
                            stores = core.stores,
                            activeStore = activeStore,
                            factories = core.factories,
                            warehouses = core.warehouses,
                            categories = core.categories,
                            products = core.products,
                            customers = sales.customers,
                            invoices = sales.invoices,
                            expenses = sales.expenses,
                            payments = sales.payments,
                            accounts = sales.accounts,
                            financialTransactions = ops.finTx,
                            inventoryTransactions = ops.invTx,
                            productionOrders = ops.prodOrders,
                            notifications = ops.notifs,
                            auditLogs = ops.logs,
                            unreadNotificationCount = ops.notifs.count { !it.isRead },
                            metrics = metrics,
                            isLocked = locked,
                            snackbarMessage = msg,
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FactoraUiState(isReady = false),
        )

    private data class CoreBundle(
        val stores: List<StoreEntity>,
        val factories: List<FactoryEntity>,
        val warehouses: List<WarehouseEntity>,
        val categories: List<ProductCategoryEntity>,
        val products: List<ProductEntity>,
    )

    private data class SalesBundle(
        val customers: List<CustomerEntity>,
        val invoices: List<InvoiceEntity>,
        val expenses: List<ExpenseEntity>,
        val payments: List<PaymentEntity>,
        val accounts: List<FinancialAccountEntity>,
    )

    private data class OpsBundle(
        val finTx: List<FinancialTransactionEntity>,
        val invTx: List<InventoryTransactionEntity>,
        val prodOrders: List<ProductionOrderEntity>,
        val notifs: List<NotificationEntity>,
        val logs: List<AuditLogEntity>,
    )

    private fun computeMetrics(
        invoices: List<InvoiceEntity>,
        expenses: List<ExpenseEntity>,
        products: List<ProductEntity>,
    ): DashboardMetrics {
        val startOfToday = JalaliDateUtils.startOfDayMillis()
        val activeInvoices = invoices.filter { it.status != InvoiceStatus.CANCELLED.name && it.status != InvoiceStatus.DRAFT.name }
        val salesInvoices = activeInvoices.filter { it.type == InvoiceType.SALES.name || it.type == InvoiceType.SERVICE.name }
        val purchaseInvoices = activeInvoices.filter { it.type == InvoiceType.PURCHASE.name }

        val todaySalesInvoices = salesInvoices.filter { it.issuedAt >= startOfToday }
        val todaySales = todaySalesInvoices.fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
        val todayExpenses = expenses.filter { it.expenseAt >= startOfToday }.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
        val todayPurchases = purchaseInvoices.filter { it.issuedAt >= startOfToday }.fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
        val todayProfit = todaySales.subtract(todayExpenses).subtract(todayPurchases)

        val totalSales = salesInvoices.fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
        val totalPurchases = purchaseInvoices.fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
        val totalExpenses = expenses.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
        val netProfit = totalSales.subtract(totalPurchases).subtract(totalExpenses)

        val receivables = salesInvoices.fold(BigDecimal.ZERO) { acc, i -> acc + i.remainingAmount }
        val payables = purchaseInvoices.fold(BigDecimal.ZERO) { acc, i -> acc + i.remainingAmount }

        val lowStockCount = products.count { it.quantity <= it.minStock }
        val invValue = InvoiceCalculator.calculateInventoryValuation(products.map { it.quantity to it.purchasePrice })

        return DashboardMetrics(
            todaySales = todaySales,
            todayInvoiceCount = activeInvoices.count { it.issuedAt >= startOfToday },
            todayProfit = todayProfit,
            totalSales = totalSales,
            totalPurchases = totalPurchases,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            receivables = receivables,
            payables = payables,
            lowStockCount = lowStockCount,
            totalInventoryValue = invValue,
        )
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    // Security / PIN
    fun unlockWithPin(pin: String): Boolean {
        val settings = uiState.value.settings
        val ok = SecurityUtils.verifyPin(pin, settings.pinSalt, settings.pinHash)
        if (ok) {
            _isUnlockedSession.value = true
        }
        return ok
    }

    fun setPin(pin: String) {
        if (pin.length < 4) {
            showMessage("رمز عبور باید حداقل ۴ رقم باشد")
            return
        }
        viewModelScope.launch {
            val salt = SecurityUtils.generateSaltHex()
            val hash = SecurityUtils.hashPin(pin, salt)
            prefs.setPin(salt, hash)
            _isUnlockedSession.value = true
            showMessage("رمز امنیتی برنامه فعال شد")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            prefs.disablePin()
            _isUnlockedSession.value = true
            showMessage("رمز امنیتی برنامه غیرفعال شد")
        }
    }

    // Onboarding & Business Switching
    fun completeOnboarding(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        businessType: BusinessType,
        currency: String,
        taxRate: BigDecimal,
    ) {
        viewModelScope.launch {
            val id = repo.createBusinessWithDefaults(
                name = businessName,
                ownerName = ownerName,
                phone = phone,
                address = address,
                type = businessType,
                currency = currency,
                taxRate = taxRate,
            )
            prefs.setCurrency(currency)
            prefs.setTaxConfig(taxRate.signum() > 0, taxRate.toPlainString())
            prefs.setOnboardingCompleted(id)
            showMessage("کسب‌وکار «$businessName» با موفقیت ایجاد شد")
        }
    }

    fun addBusiness(
        name: String,
        ownerName: String,
        phone: String,
        address: String,
        type: BusinessType,
        currency: String,
    ) {
        viewModelScope.launch {
            val id = repo.createBusinessWithDefaults(name, ownerName, phone, address, type, currency, BigDecimal("9"))
            prefs.setActiveBusiness(id)
            showMessage("کسب‌وکار جدید فعال شد")
        }
    }

    fun switchBusiness(businessId: Long) {
        viewModelScope.launch {
            prefs.setActiveBusiness(businessId)
            showMessage("کسب‌وکار تغییر کرد")
        }
    }

    fun switchStore(storeId: Long?) {
        viewModelScope.launch { prefs.setActiveStore(storeId) }
    }

    fun updateBusinessProfile(entity: BusinessEntity) {
        viewModelScope.launch {
            repo.updateBusiness(entity)
            showMessage("مشخصات کسب‌وکار بروزرسانی شد")
        }
    }

    // Products
    fun saveProduct(entity: ProductEntity, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.saveProduct(entity, isNew)) {
                is RepoResult.Success -> {
                    showMessage(if (isNew) "کالای جدید ثبت شد" else "کالا ویرایش شد")
                    onSuccess()
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun deleteProduct(entity: ProductEntity) {
        viewModelScope.launch {
            repo.deleteProduct(entity)
            showMessage("کالا حذف شد")
        }
    }

    fun addCategory(name: String, isRaw: Boolean = false) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveCategory(bizId, name, isRaw)
            showMessage("دسته‌بندی اضافه شد")
        }
    }

    // Customers
    fun saveCustomer(entity: CustomerEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.saveCustomer(entity)) {
                is RepoResult.Success -> {
                    showMessage("مشتری ذخیره شد")
                    onSuccess()
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun deleteCustomer(entity: CustomerEntity) {
        viewModelScope.launch {
            repo.deleteCustomer(entity)
            showMessage("مشتری حذف شد")
        }
    }

    // Invoices
    fun observeInvoice(id: Long): Flow<InvoiceEntity?> = repo.observeInvoice(id)
    fun observeInvoiceItems(id: Long): Flow<List<InvoiceItemEntity>> = repo.observeInvoiceItems(id)
    fun observeInvoicePayments(id: Long): Flow<List<PaymentEntity>> = repo.observeInvoicePayments(id)
    fun observeCustomer(id: Long): Flow<CustomerEntity?> = repo.observeCustomer(id)
    fun observeCustomerInvoices(id: Long): Flow<List<InvoiceEntity>> = repo.observeCustomerInvoices(id)
    fun observeCustomerPayments(id: Long): Flow<List<PaymentEntity>> = repo.observeCustomerPayments(id)
    fun observeProductionMaterials(orderId: Long): Flow<List<ProductionMaterialEntity>> = repo.observeProductionMaterials(orderId)

    fun saveInvoice(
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
        dueAt: Long? = null,
        accountId: Long? = null,
        onSaved: (Long) -> Unit,
    ) {
        val state = uiState.value
        val bizId = state.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.createInvoiceAtomic(
                businessId = bizId,
                storeId = state.activeStore?.id,
                customerId = customerId,
                customerName = customerName,
                type = type,
                paymentMethod = paymentMethod,
                lines = lines,
                extraDiscount = extraDiscount,
                taxEnabled = taxEnabled,
                taxRatePercent = taxRatePercent,
                paidAmount = paidAmount,
                isDraft = isDraft,
                notes = notes,
                dueAt = dueAt,
                allowNegativeStock = state.settings.allowNegativeStock,
                accountId = accountId,
            )) {
                is RepoResult.Success -> {
                    showMessage(if (isDraft) "پیش‌نویس فاکتور ذخیره شد" else "فاکتور با موفقیت ثبت شد")
                    onSaved(res.value)
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun recordPayment(invoiceId: Long, amount: BigDecimal, method: PaymentMethod, note: String = "") {
        viewModelScope.launch {
            when (val res = repo.recordInvoicePayment(invoiceId, amount, method, note = note)) {
                is RepoResult.Success -> showMessage("پرداخت ثبت شد")
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun duplicateInvoice(invoiceId: Long, onCreated: (Long) -> Unit) {
        val allowNeg = uiState.value.settings.allowNegativeStock
        viewModelScope.launch {
            when (val res = repo.duplicateInvoice(invoiceId, allowNeg)) {
                is RepoResult.Success -> {
                    showMessage("نسخه کپی فاکتور به عنوان پیش‌نویس ایجاد شد")
                    onCreated(res.value)
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun deleteInvoice(invoice: InvoiceEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteInvoice(invoice)
            showMessage("فاکتور حذف شد")
            onDone()
        }
    }

    // Inventory
    fun recordInventoryMovement(
        productId: Long,
        txType: InventoryTxType,
        quantity: BigDecimal,
        warehouseId: Long?,
        targetWarehouseId: Long? = null,
        note: String = "",
        onDone: () -> Unit = {},
    ) {
        val state = uiState.value
        val bizId = state.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.recordInventoryMovement(
                businessId = bizId,
                productId = productId,
                txType = txType,
                quantity = quantity,
                warehouseId = warehouseId,
                targetWarehouseId = targetWarehouseId,
                note = note,
                allowNegativeStock = state.settings.allowNegativeStock,
            )) {
                is RepoResult.Success -> {
                    showMessage("تراکنش انبار ثبت شد")
                    onDone()
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun addWarehouse(name: String, code: String, location: String) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveWarehouse(
                WarehouseEntity(
                    businessId = bizId,
                    name = name.trim(),
                    code = code.ifBlank { "WH-${System.currentTimeMillis() % 1000}" },
                    location = location.trim(),
                )
            )
            showMessage("انبار جدید اضافه شد")
        }
    }

    // Stores & Factories
    fun addStore(name: String, code: String, address: String, manager: String, phone: String) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveStore(
                StoreEntity(
                    businessId = bizId,
                    name = name.trim(),
                    code = code.ifBlank { "ST-${System.currentTimeMillis() % 1000}" },
                    address = address.trim(),
                    managerName = manager.trim(),
                    phone = phone.trim(),
                )
            )
            showMessage("فروشگاه جدید ثبت شد")
        }
    }

    fun addFactory(name: String, code: String, address: String, manager: String) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveFactory(
                FactoryEntity(
                    businessId = bizId,
                    name = name.trim(),
                    code = code.ifBlank { "FC-${System.currentTimeMillis() % 1000}" },
                    address = address.trim(),
                    managerName = manager.trim(),
                )
            )
            showMessage("واحد تولیدی جدید ثبت شد")
        }
    }

    fun createProductionOrder(
        factoryId: Long?,
        finishedProductId: Long,
        targetQty: BigDecimal,
        rawMaterials: List<Pair<Long, BigDecimal>>,
        overheadCost: BigDecimal,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.createProductionOrder(bizId, factoryId, finishedProductId, targetQty, rawMaterials, overheadCost, notes)) {
                is RepoResult.Success -> {
                    showMessage("دستور تولید ایجاد شد")
                    onDone()
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun completeProductionOrder(orderId: Long) {
        val allowNeg = uiState.value.settings.allowNegativeStock
        viewModelScope.launch {
            when (val res = repo.completeProductionOrder(orderId, allowNeg)) {
                is RepoResult.Success -> showMessage("تولید تکمیل و موجودی‌ها بروزرسانی شدند")
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    // Accounting
    fun recordExpense(
        title: String,
        category: ExpenseCategory,
        amount: BigDecimal,
        note: String,
        accountId: Long? = null,
        onDone: () -> Unit = {},
    ) {
        val state = uiState.value
        val bizId = state.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.recordExpense(bizId, state.activeStore?.id, accountId, title, category, amount, note)) {
                is RepoResult.Success -> {
                    showMessage("هزینه با موفقیت ثبت شد")
                    onDone()
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.deleteExpense(expense)
            showMessage("هزینه حذف شد")
        }
    }

    fun addFinancialAccount(name: String, type: AccountType, number: String, initialBalance: BigDecimal) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.saveAccount(
                FinancialAccountEntity(
                    businessId = bizId,
                    name = name.trim(),
                    type = type.name,
                    accountNumber = number.trim(),
                    balance = initialBalance,
                )
            )
            showMessage("حساب مالی ایجاد شد")
        }
    }

    fun recordManualTx(accountId: Long, isIncome: Boolean, title: String, amount: BigDecimal) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.recordManualFinancialTx(bizId, accountId, isIncome, title, amount)) {
                is RepoResult.Success -> showMessage("تراکنش مالی ثبت شد")
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    // Notifications
    fun markAllNotificationsRead() {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(bizId) }
    }

    fun clearNotifications() {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch { repo.clearNotifications(bizId) }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { prefs.setThemeMode(mode) } }
    fun setLanguage(code: String) { viewModelScope.launch { prefs.setLanguage(code) } }
    fun setPersianDigits(enabled: Boolean) { viewModelScope.launch { prefs.setPersianDigits(enabled) } }
    fun setCurrency(currency: String) { viewModelScope.launch { prefs.setCurrency(currency) } }
    fun setTaxConfig(enabled: Boolean, rate: String) { viewModelScope.launch { prefs.setTaxConfig(enabled, rate) } }
    fun setAllowNegativeStock(allow: Boolean) { viewModelScope.launch { prefs.setAllowNegativeStock(allow) } }
    fun setNotificationPrefs(low: Boolean, overdue: Boolean, pay: Boolean, prod: Boolean) {
        viewModelScope.launch { prefs.setNotificationPrefs(low, overdue, pay, prod) }
    }

    // Backup & Sync
    fun createLocalBackup(onShareReady: ((File) -> Unit)? = null) {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.createLocalBackup(bizId)) {
                is RepoResult.Success -> {
                    prefs.markBackup(System.currentTimeMillis())
                    showMessage("نسخه پشتیبان محلی ذخیره شد")
                    onShareReady?.invoke(res.value)
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun triggerSync() {
        val bizId = uiState.value.activeBusiness?.id ?: return
        viewModelScope.launch {
            when (val res = repo.triggerSync(bizId)) {
                is RepoResult.Success -> {
                    prefs.updateSyncStatus(res.value, System.currentTimeMillis())
                    showMessage(res.value)
                }
                is RepoResult.Error -> {
                    prefs.updateSyncStatus("خطا: ${res.message}")
                    showMessage(res.message)
                }
            }
        }
    }

    // Exports
    fun exportInvoicePdfAndShare(invoiceId: Long) {
        val state = uiState.value
        val biz = state.activeBusiness ?: return
        viewModelScope.launch {
            val invoice = repo.observeInvoice(invoiceId).firstOrNull() ?: return@launch
            val items = repo.observeInvoiceItems(invoiceId).firstOrNull() ?: emptyList()
            runCatching {
                val file = exporter.generateInvoicePdf(biz, invoice, items, state.settings.usePersianDigits)
                exporter.shareFile(file, "application/pdf", "اشتراک‌گذاری فاکتور PDF")
            }.onFailure {
                showMessage("خطا در تولید فایل PDF: ${it.message}")
            }
        }
    }

    fun exportProductsCsvAndShare() {
        val products = uiState.value.products
        if (products.isEmpty()) {
            showMessage("کالایی برای خروجی CSV وجود ندارد")
            return
        }
        runCatching {
            val file = exporter.exportProductsCsv(products)
            exporter.shareFile(file, "text/csv", "خروجی CSV محصولات")
        }.onFailure {
            showMessage("خطا در خروجی CSV")
        }
    }

    fun exportInvoicesCsvAndShare() {
        val invoices = uiState.value.invoices
        if (invoices.isEmpty()) {
            showMessage("فاکتوری برای خروجی CSV وجود ندارد")
            return
        }
        runCatching {
            val file = exporter.exportInvoicesCsv(invoices)
            exporter.shareFile(file, "text/csv", "خروجی CSV فاکتورها")
        }.onFailure {
            showMessage("خطا در خروجی CSV")
        }
    }

    fun exportReportPdfAndShare(title: String, rows: List<Pair<String, String>>) {
        val bizName = uiState.value.activeBusiness?.name ?: "فاکتورا"
        runCatching {
            val file = exporter.generateReportPdf(bizName, title, rows)
            exporter.shareFile(file, "application/pdf", "خروجی گزارش PDF")
        }.onFailure {
            showMessage("خطا در ساخت PDF گزارش")
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FactoraViewModel(container) as T
        }
    }
}
