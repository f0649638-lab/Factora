package com.example

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.core.database.InvoiceType
import com.example.core.designsystem.LoadingState
import com.example.core.navigation.FactoraRoutes
import com.example.feature.FactoraViewModel
import com.example.feature.accounting.AccountingScreen
import com.example.feature.customers.CustomerDetailScreen
import com.example.feature.customers.CustomersScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.factories.FactoriesScreen
import com.example.feature.inventory.InventoryScreen
import com.example.feature.invoices.CreateInvoiceScreen
import com.example.feature.invoices.InvoiceDetailScreen
import com.example.feature.invoices.InvoicesScreen
import com.example.feature.more.HelpScreen
import com.example.feature.more.MoreScreen
import com.example.feature.more.NotificationsScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.products.ProductsScreen
import com.example.feature.reports.ReportsScreen
import com.example.feature.security.PinLockScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.stores.StoresScreen
import com.example.ui.theme.FactoraTheme

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(FactoraRoutes.HOME, "خانه", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab(FactoraRoutes.INVOICES, "فاکتورها", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    BottomTab(FactoraRoutes.PRODUCTS, "محصولات", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    BottomTab(FactoraRoutes.REPORTS, "گزارش‌ها", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    BottomTab(FactoraRoutes.MORE, "بیشتر", Icons.Filled.GridView, Icons.Outlined.GridView),
)

@Composable
fun FactoraApp(viewModel: FactoraViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    FactoraTheme(
        themeMode = state.settings.themeMode,
        isRtl = state.settings.languageCode == "fa",
    ) {
        when {
            !state.isReady -> LoadingState(modifier = Modifier.fillMaxSize())
            !state.settings.onboardingCompleted || state.activeBusiness == null -> {
                OnboardingScreen(
                    onFinish = { name, owner, phone, addr, type, curr, tax ->
                        viewModel.completeOnboarding(name, owner, phone, addr, type, curr, tax)
                    }
                )
            }
            state.isLocked -> {
                PinLockScreen(onVerifyPin = { viewModel.unlockWithPin(it) })
            }
            else -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = bottomTabs.any { it.route == currentRoute }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                            ) {
                                bottomTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        modifier = Modifier.testTag("bottom_tab_${tab.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = FactoraRoutes.HOME,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable(FactoraRoutes.HOME) {
                            DashboardScreen(
                                state = state,
                                onCreateInvoice = { type -> navController.navigate(FactoraRoutes.createInvoice(type)) },
                                onNavigateProducts = { navController.navigate(FactoraRoutes.PRODUCTS) },
                                onNavigateReports = { navController.navigate(FactoraRoutes.REPORTS) },
                                onNavigateCustomers = { navController.navigate(FactoraRoutes.CUSTOMERS) },
                                onNavigateInventory = { navController.navigate(FactoraRoutes.INVENTORY) },
                                onNavigateAccounting = { navController.navigate(FactoraRoutes.ACCOUNTING) },
                                onNavigateNotifications = { navController.navigate(FactoraRoutes.NOTIFICATIONS) },
                                onNavigateSettings = { navController.navigate(FactoraRoutes.SETTINGS) },
                                onOpenInvoiceDetail = { id -> navController.navigate(FactoraRoutes.invoiceDetail(id)) },
                                onSwitchBusiness = viewModel::switchBusiness,
                                onSwitchStore = viewModel::switchStore,
                                onAddBusiness = viewModel::addBusiness,
                            )
                        }
                        composable(FactoraRoutes.INVOICES) {
                            InvoicesScreen(
                                state = state,
                                onCreateInvoice = { type -> navController.navigate(FactoraRoutes.createInvoice(type)) },
                                onOpenDetail = { id -> navController.navigate(FactoraRoutes.invoiceDetail(id)) },
                                onExportCsv = viewModel::exportInvoicesCsvAndShare,
                            )
                        }
                        composable(
                            route = FactoraRoutes.CREATE_INVOICE,
                            arguments = listOf(navArgument("type") { type = NavType.StringType; defaultValue = "SALES" }),
                        ) { entry ->
                            val typeArg = entry.arguments?.getString("type") ?: "SALES"
                            val initialType = runCatching { InvoiceType.valueOf(typeArg) }.getOrDefault(InvoiceType.SALES)
                            CreateInvoiceScreen(
                                state = state,
                                initialType = initialType,
                                onBack = { navController.popBackStack() },
                                onSave = { custId, custName, type, method, lines, disc, taxEn, taxRate, paid, isDraft, notes, dueAt ->
                                    viewModel.saveInvoice(custId, custName, type, method, lines, disc, taxEn, taxRate, paid, isDraft, notes, dueAt) { savedId ->
                                        navController.popBackStack()
                                        navController.navigate(FactoraRoutes.invoiceDetail(savedId))
                                    }
                                },
                            )
                        }
                        composable(
                            route = FactoraRoutes.INVOICE_DETAIL,
                            arguments = listOf(navArgument("invoiceId") { type = NavType.LongType }),
                        ) { entry ->
                            val id = entry.arguments?.getLong("invoiceId") ?: 0L
                            InvoiceDetailScreen(
                                invoiceId = id,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenNewInvoice = { newId ->
                                    navController.popBackStack()
                                    navController.navigate(FactoraRoutes.invoiceDetail(newId))
                                },
                            )
                        }
                        composable(FactoraRoutes.PRODUCTS) {
                            ProductsScreen(
                                state = state,
                                onSaveProduct = { entity, isNew -> viewModel.saveProduct(entity, isNew) },
                                onDeleteProduct = viewModel::deleteProduct,
                                onExportCsv = viewModel::exportProductsCsvAndShare,
                            )
                        }
                        composable(FactoraRoutes.REPORTS) {
                            ReportsScreen(
                                state = state,
                                onExportPdf = viewModel::exportReportPdfAndShare,
                                onExportCsv = viewModel::exportInvoicesCsvAndShare,
                            )
                        }
                        composable(FactoraRoutes.MORE) {
                            MoreScreen(
                                state = state,
                                onCustomers = { navController.navigate(FactoraRoutes.CUSTOMERS) },
                                onInventory = { navController.navigate(FactoraRoutes.INVENTORY) },
                                onStores = { navController.navigate(FactoraRoutes.STORES) },
                                onFactories = { navController.navigate(FactoraRoutes.FACTORIES) },
                                onAccounting = { navController.navigate(FactoraRoutes.ACCOUNTING) },
                                onNotifications = { navController.navigate(FactoraRoutes.NOTIFICATIONS) },
                                onSettings = { navController.navigate(FactoraRoutes.SETTINGS) },
                                onHelp = { navController.navigate(FactoraRoutes.HELP) },
                            )
                        }
                        composable(FactoraRoutes.CUSTOMERS) {
                            CustomersScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenDetail = { id -> navController.navigate(FactoraRoutes.customerDetail(id)) },
                                onSaveCustomer = { viewModel.saveCustomer(it) },
                                onDeleteCustomer = viewModel::deleteCustomer,
                            )
                        }
                        composable(
                            route = FactoraRoutes.CUSTOMER_DETAIL,
                            arguments = listOf(navArgument("customerId") { type = NavType.LongType }),
                        ) { entry ->
                            val id = entry.arguments?.getLong("customerId") ?: 0L
                            CustomerDetailScreen(
                                customerId = id,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenInvoice = { invId -> navController.navigate(FactoraRoutes.invoiceDetail(invId)) },
                            )
                        }
                        composable(FactoraRoutes.INVENTORY) {
                            InventoryScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onRecordMovement = { pid, t, q, w, tw, n ->
                                    viewModel.recordInventoryMovement(pid, t, q, w, tw, n)
                                },
                                onAddWarehouse = viewModel::addWarehouse,
                            )
                        }
                        composable(FactoraRoutes.STORES) {
                            StoresScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSelectStore = viewModel::switchStore,
                                onAddStore = viewModel::addStore,
                            )
                        }
                        composable(FactoraRoutes.FACTORIES) {
                            FactoriesScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onAddFactory = viewModel::addFactory,
                                onCreateOrder = { fid, pid, tq, raw, ov, n ->
                                    viewModel.createProductionOrder(fid, pid, tq, raw, ov, n)
                                },
                                onCompleteOrder = viewModel::completeProductionOrder,
                            )
                        }
                        composable(FactoraRoutes.ACCOUNTING) {
                            AccountingScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onRecordExpense = { t, c, a, n, acc -> viewModel.recordExpense(t, c, a, n, acc) },
                                onDeleteExpense = viewModel::deleteExpense,
                                onAddAccount = viewModel::addFinancialAccount,
                                onManualTx = viewModel::recordManualTx,
                            )
                        }
                        composable(FactoraRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onClearAll = viewModel::clearNotifications,
                            )
                        }
                        composable(FactoraRoutes.SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onThemeChange = viewModel::setThemeMode,
                                onLanguageChange = viewModel::setLanguage,
                                onPersianDigitsChange = viewModel::setPersianDigits,
                                onCurrencyChange = viewModel::setCurrency,
                                onTaxConfigChange = viewModel::setTaxConfig,
                                onAllowNegativeStockChange = viewModel::setAllowNegativeStock,
                                onSetPin = viewModel::setPin,
                                onDisablePin = viewModel::disablePin,
                                onBackup = { viewModel.createLocalBackup() },
                                onSync = viewModel::triggerSync,
                                onUpdateBusiness = viewModel::updateBusinessProfile,
                            )
                        }
                        composable(FactoraRoutes.HELP) {
                            HelpScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
