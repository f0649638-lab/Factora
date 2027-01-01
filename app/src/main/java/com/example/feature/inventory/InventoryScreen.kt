package com.example.feature.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.*
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun InventoryScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onRecordMovement: (productId: Long, txType: InventoryTxType, qty: BigDecimal, warehouseId: Long?, targetWarehouseId: Long?, note: String) -> Unit,
    onAddWarehouse: (name: String, code: String, location: String) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var showMoveDialog by remember { mutableStateOf(false) }
    var showWarehouseDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=history, 1=warehouses, 2=low stock

    val lowStockProducts = remember(state.products) { state.products.filter { it.quantity <= it.minStock } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showMoveDialog = true },
                icon = { Icon(Icons.Default.SyncAlt, contentDescription = null) },
                text = { Text("تراکنش انبار") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            FactoraTopBar(
                title = "مدیریت انبار",
                subtitle = "${state.warehouses.size} انبار • ارزش: ${MoneyFormatter.formatCompact(state.metrics.totalInventoryValue, useFa)} $currency",
                onBack = onBack,
                trailingIcon = Icons.Default.AddBusiness,
                trailingContentDescription = "افزودن انبار جدید",
                onTrailingClick = { showWarehouseDialog = true },
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FinancialCard(
                    title = "ارزش موجودی",
                    value = MoneyFormatter.formatCompact(state.metrics.totalInventoryValue, useFa) + " $currency",
                    icon = Icons.Default.Inventory,
                    accentColor = semantic.info,
                    containerColor = semantic.infoContainer,
                    modifier = Modifier.weight(1f),
                )
                FinancialCard(
                    title = "کالاهای کم‌موجود",
                    value = "${lowStockProducts.size}",
                    icon = Icons.Default.WarningAmber,
                    accentColor = semantic.warning,
                    containerColor = semantic.warningContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("تاریخچه") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("انبارها") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("هشدار موجودی") })
            }

            when (selectedTab) {
                0 -> {
                    if (state.inventoryTransactions.isEmpty()) {
                        EmptyState(
                            title = "تراکنش انباری ثبت نشده",
                            subtitle = "ورود، خروج، انتقال و اصلاح موجودی به‌صورت کامل و قابل ردیابی ثبت می‌شوند.",
                            icon = Icons.Default.Warehouse,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.inventoryTransactions, key = { it.id }) { tx ->
                                val txType = runCatching { InventoryTxType.valueOf(tx.type) }.getOrDefault(InventoryTxType.ADJUSTMENT)
                                val isPositive = tx.quantityDelta.signum() >= 0
                                FactoraCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${txType.labelFa} • ${JalaliDateUtils.fromMillis(tx.createdAt).formatText(useFa)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (tx.note.isNotBlank()) Text(tx.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = (if (isPositive) "+" else "") + tx.quantityDelta.stripTrailingZeros().toPlainString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPositive) semantic.success else semantic.danger,
                                            )
                                            Text(
                                                text = "مانده: ${tx.resultingQuantity.stripTrailingZeros().toPlainString()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.warehouses, key = { it.id }) { wh ->
                            FactoraCard(contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(wh.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("کد: ${wh.code} ${if (wh.location.isNotBlank()) "• ${wh.location}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (wh.isDefault) {
                                        StatusChip("پیش‌فرض", semantic.info, semantic.infoContainer)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (lowStockProducts.isEmpty()) {
                        EmptyState(
                            title = "همه کالاها موجودی کافی دارند",
                            subtitle = "هیچ کالایی به حداقل مجاز نرسیده است.",
                            icon = Icons.Default.Verified,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(lowStockProducts, key = { it.id }) { p ->
                                FactoraCard(containerColor = semantic.warningContainer.copy(alpha = 0.5f), contentPadding = PaddingValues(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("حداقل مجاز: ${p.minStock.stripTrailingZeros().toPlainString()}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text("موجود: ${p.quantity.stripTrailingZeros().toPlainString()}", color = semantic.danger, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoveDialog) {
        var selectedProduct by remember { mutableStateOf(state.products.firstOrNull()) }
        var txType by remember { mutableStateOf(InventoryTxType.STOCK_IN) }
        var qtyText by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        var selectedWh by remember { mutableStateOf(state.warehouses.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("ثبت تراکنش انبار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.products.isEmpty()) {
                        Text("ابتدا حداقل یک کالا تعریف کنید.")
                    } else {
                        FilterChipRow(
                            items = listOf(InventoryTxType.STOCK_IN, InventoryTxType.STOCK_OUT, InventoryTxType.ADJUSTMENT, InventoryTxType.TRANSFER),
                            selected = txType,
                            labelProvider = { it.labelFa },
                            onSelect = { txType = it },
                        )
                        Text("کالا: ${selectedProduct?.name ?: "-"}", style = MaterialTheme.typography.labelLarge)
                        FilterChipRow(
                            items = state.products,
                            selected = selectedProduct,
                            labelProvider = { it?.name ?: "" },
                            onSelect = { selectedProduct = it },
                        )
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text(if (txType == InventoryTxType.ADJUSTMENT) "موجودی جدید" else "تعداد") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                        )
                        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedProduct != null && (MoneyFormatter.parseDecimal(qtyText)?.signum() ?: 0) > 0,
                    onClick = {
                        val pid = selectedProduct?.id ?: return@Button
                        val qty = MoneyFormatter.parseDecimal(qtyText) ?: return@Button
                        onRecordMovement(pid, txType, qty, selectedWh?.id, null, note)
                        showMoveDialog = false
                    }
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showMoveDialog = false }) { Text("انصراف") } },
        )
    }

    if (showWarehouseDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWarehouseDialog = false },
            title = { Text("انبار جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام انبار *") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد انبار") }, singleLine = true)
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("موقعیت") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = { onAddWarehouse(name, code, loc); showWarehouseDialog = false }) { Text("ایجاد") }
            },
            dismissButton = { TextButton(onClick = { showWarehouseDialog = false }) { Text("انصراف") } },
        )
    }
}
