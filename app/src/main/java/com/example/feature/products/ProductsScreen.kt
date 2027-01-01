package com.example.feature.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyFormatter
import com.example.core.database.ProductEntity
import com.example.core.database.ProductUnit
import com.example.core.designsystem.*
import com.example.domain.InvoiceCalculator
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun ProductsScreen(
    state: FactoraUiState,
    onSaveProduct: (ProductEntity, Boolean) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onExportCsv: () -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var query by remember { mutableStateOf("") }
    var onlyLowStock by remember { mutableStateOf(false) }
    var onlyRawMaterials by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val filtered = remember(state.products, query, onlyLowStock, onlyRawMaterials) {
        state.products.filter { p ->
            val qOk = query.isBlank() || p.name.contains(query, true) || p.code.contains(query, true) || p.barcode.contains(query, true)
            val lOk = !onlyLowStock || p.quantity <= p.minStock
            val rOk = !onlyRawMaterials || p.isRawMaterial
            qOk && lOk && rOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProduct = null
                    showFormDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("کالای جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("products_fab_add"),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            FactoraTopBar(
                title = "مدیریت کالاها",
                subtitle = "${state.products.size} کالا • ارزش انبار: ${MoneyFormatter.formatCompact(state.metrics.totalInventoryValue, useFa)} $currency",
                trailingIcon = Icons.Default.FileDownload,
                trailingContentDescription = "خروجی CSV محصولات",
                onTrailingClick = onExportCsv,
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(query = query, onQueryChange = { query = it }, placeholder = "جستجو نام، کد یا بارکد...")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyLowStock && !onlyRawMaterials,
                        onClick = { onlyLowStock = false; onlyRawMaterials = false },
                        label = { Text("همه") },
                    )
                    FilterChip(
                        selected = onlyLowStock,
                        onClick = { onlyLowStock = !onlyLowStock },
                        label = { Text("موجودی کم (${state.metrics.lowStockCount})") },
                    )
                    FilterChip(
                        selected = onlyRawMaterials,
                        onClick = { onlyRawMaterials = !onlyRawMaterials },
                        label = { Text("مواد اولیه") },
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    title = "کالایی ثبت نشده است",
                    subtitle = "محصولات، قیمت خرید و فروش و حداقل موجودی را تعریف کنید تا در فاکتور و انبار استفاده شوند.",
                    icon = Icons.Default.Inventory2,
                    actionText = "افزودن اولین کالا",
                    onAction = { editingProduct = null; showFormDialog = true },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val isLow = prod.quantity <= prod.minStock
                        val unitLabel = runCatching { ProductUnit.valueOf(prod.unit).labelFa }.getOrDefault("عدد")
                        val margin = InvoiceCalculator.calculateProfitMarginPercent(prod.purchasePrice, prod.sellingPrice)

                        FactoraCard(
                            onClick = {
                                editingProduct = prod
                                showFormDialog = true
                            },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isLow) semantic.dangerContainer else semantic.infoContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (prod.isRawMaterial) Icons.Default.Science else Icons.Default.Inventory2,
                                            contentDescription = null,
                                            tint = if (isLow) semantic.danger else semantic.info,
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "کد: ${prod.code}" + (if (prod.barcode.isNotBlank()) " • بارکد: ${prod.barcode}" else ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusChip(
                                                label = "موجودی: ${prod.quantity.stripTrailingZeros().toPlainString()} $unitLabel",
                                                textColor = if (isLow) semantic.danger else semantic.success,
                                                backgroundColor = if (isLow) semantic.dangerContainer else semantic.successContainer,
                                            )
                                            if (margin.signum() > 0) {
                                                StatusChip(
                                                    label = "سود ${margin}%",
                                                    textColor = semantic.purple,
                                                    backgroundColor = semantic.purpleContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        MoneyFormatter.format(prod.sellingPrice, currency, useFa),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    IconButton(onClick = { deletingProduct = prod }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کالا", tint = semantic.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        ProductFormDialog(
            businessId = state.activeBusiness?.id ?: 0L,
            existing = editingProduct,
            currency = currency,
            onDismiss = { showFormDialog = false },
            onSave = { entity, isNew ->
                onSaveProduct(entity, isNew)
                showFormDialog = false
            },
        )
    }

    deletingProduct?.let { prod ->
        ConfirmationDialog(
            title = "حذف کالا",
            message = "آیا از حذف «${prod.name}» مطمئن هستید؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                onDeleteProduct(prod)
                deletingProduct = null
            },
            onDismiss = { deletingProduct = null },
        )
    }
}

@Composable
private fun ProductFormDialog(
    businessId: Long,
    existing: ProductEntity?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (ProductEntity, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "P-${System.currentTimeMillis() % 10000}") }
    var barcode by remember { mutableStateOf(existing?.barcode ?: "") }
    var purchasePrice by remember { mutableStateOf(existing?.purchasePrice?.stripTrailingZeros()?.toPlainString() ?: "") }
    var sellingPrice by remember { mutableStateOf(existing?.sellingPrice?.stripTrailingZeros()?.toPlainString() ?: "") }
    var quantity by remember { mutableStateOf(existing?.quantity?.stripTrailingZeros()?.toPlainString() ?: "0") }
    var minStock by remember { mutableStateOf(existing?.minStock?.stripTrailingZeros()?.toPlainString() ?: "5") }
    var unit by remember { mutableStateOf(runCatching { ProductUnit.valueOf(existing?.unit ?: "") }.getOrDefault(ProductUnit.PIECE)) }
    var location by remember { mutableStateOf(existing?.warehouseLocation ?: "") }
    var isRaw by remember { mutableStateOf(existing?.isRawMaterial ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "افزودن کالای جدید" else "ویرایش کالا") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کالا *") }, singleLine = true)
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد کالا *") }, singleLine = true)
                OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("بارکد") }, singleLine = true)
                OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("قیمت خرید ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = sellingPrice, onValueChange = { sellingPrice = it }, label = { Text("قیمت فروش ($currency) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("موجودی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = minStock, onValueChange = { minStock = it }, label = { Text("حداقل موجودی (هشدار)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل قفسه / انبار") }, singleLine = true)
                Text("واحد اندازه‌گیری", style = MaterialTheme.typography.labelMedium)
                FilterChipRow(items = ProductUnit.entries, selected = unit, labelProvider = { it.labelFa }, onSelect = { unit = it })
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("ماده اولیه (تولید کارخانه)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isRaw, onCheckedChange = { isRaw = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && code.isNotBlank(),
                onClick = {
                    val entity = (existing ?: ProductEntity(businessId = businessId, name = name, code = code)).copy(
                        name = name.trim(),
                        code = code.trim(),
                        barcode = barcode.trim(),
                        purchasePrice = MoneyFormatter.parseDecimal(purchasePrice) ?: BigDecimal.ZERO,
                        sellingPrice = MoneyFormatter.parseDecimal(sellingPrice) ?: BigDecimal.ZERO,
                        quantity = MoneyFormatter.parseDecimal(quantity) ?: BigDecimal.ZERO,
                        minStock = MoneyFormatter.parseDecimal(minStock) ?: BigDecimal("5"),
                        unit = unit.name,
                        warehouseLocation = location.trim(),
                        isRawMaterial = isRaw,
                    )
                    onSave(entity, existing == null)
                }
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
