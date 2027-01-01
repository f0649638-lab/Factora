package com.example.feature.factories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.example.core.database.ProductionStatus
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun FactoriesScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onAddFactory: (name: String, code: String, address: String, manager: String) -> Unit,
    onCreateOrder: (factoryId: Long?, finishedProductId: Long, targetQty: BigDecimal, rawMaterials: List<Pair<Long, BigDecimal>>, overheadCost: BigDecimal, notes: String) -> Unit,
    onCompleteOrder: (Long) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var showFactoryDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }

    val finishedCandidates = state.products.filter { !it.isRawMaterial }
    val rawCandidates = state.products.filter { it.isRawMaterial }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showOrderDialog = true },
                icon = { Icon(Icons.Default.PrecisionManufacturing, contentDescription = null) },
                text = { Text("دستور تولید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            FactoraTopBar(
                title = "مدیریت کارخانه و تولید",
                subtitle = "${state.factories.size} واحد تولید • ${state.productionOrders.size} دستور تولید",
                onBack = onBack,
                trailingIcon = Icons.Default.Add,
                trailingContentDescription = "افزودن کارخانه",
                onTrailingClick = { showFactoryDialog = true },
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FinancialCard(
                            title = "مواد اولیه",
                            value = "${rawCandidates.size} قلم",
                            icon = Icons.Default.Science,
                            accentColor = semantic.warning,
                            containerColor = semantic.warningContainer,
                            modifier = Modifier.weight(1f),
                        )
                        FinancialCard(
                            title = "محصولات تکمیل‌شده",
                            value = "${state.productionOrders.count { it.status == ProductionStatus.COMPLETED.name }}",
                            icon = Icons.Default.TaskAlt,
                            accentColor = semantic.success,
                            containerColor = semantic.successContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item { SectionHeader(title = "دستورات تولید") }

                if (state.productionOrders.isEmpty()) {
                    item {
                        EmptyState(
                            title = "دستور تولیدی ثبت نشده است",
                            subtitle = "محصول نهایی، مواد اولیه مصرفی و هزینه سربار را تعریف کنید تا تولید در انبار اعمال شود.",
                            icon = Icons.Default.Factory,
                            actionText = "ایجاد دستور تولید",
                            onAction = { showOrderDialog = true },
                        )
                    }
                } else {
                    items(state.productionOrders, key = { it.id }) { order ->
                        val status = runCatching { ProductionStatus.valueOf(order.status) }.getOrDefault(ProductionStatus.PLANNED)
                        val isDone = status == ProductionStatus.COMPLETED
                        FactoraCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(order.finishedProductName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${order.orderNumber} • ${JalaliDateUtils.fromMillis(order.createdAt).formatText(useFa)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusChip(
                                    label = status.labelFa,
                                    textColor = if (isDone) semantic.success else semantic.info,
                                    backgroundColor = if (isDone) semantic.successContainer else semantic.infoContainer,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("تیراژ تولید: ${order.targetQuantity.stripTrailingZeros().toPlainString()} واحد", style = MaterialTheme.typography.bodyMedium)
                            Text("بهای تمام‌شده: ${MoneyFormatter.format(order.totalCost, currency, useFa)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            if (!isDone) {
                                Spacer(modifier = Modifier.height(10.dp))
                                PrimaryButton(
                                    text = "تکمیل تولید و ثبت در انبار",
                                    leadingIcon = Icons.Default.CheckCircle,
                                    onClick = { onCompleteOrder(order.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFactoryDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var manager by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFactoryDialog = false },
            title = { Text("افزودن کارخانه / کارگاه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام واحد *") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد") }, singleLine = true)
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("مسئول") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = { onAddFactory(name, code, "", manager); showFactoryDialog = false }) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showFactoryDialog = false }) { Text("انصراف") } },
        )
    }

    if (showOrderDialog) {
        var selectedFinished by remember { mutableStateOf(finishedCandidates.firstOrNull() ?: state.products.firstOrNull()) }
        var selectedRaw by remember { mutableStateOf(rawCandidates.firstOrNull()) }
        var targetQtyText by remember { mutableStateOf("10") }
        var rawQtyText by remember { mutableStateOf("1") }
        var overheadText by remember { mutableStateOf("0") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showOrderDialog = false },
            title = { Text("ایجاد دستور تولید") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.products.isEmpty()) {
                        Text("ابتدا محصول نهایی و مواد اولیه را در بخش کالاها تعریف کنید.")
                    } else {
                        Text("محصول نهایی:", style = MaterialTheme.typography.labelLarge)
                        FilterChipRow(items = state.products, selected = selectedFinished, labelProvider = { it?.name ?: "" }, onSelect = { selectedFinished = it })
                        OutlinedTextField(value = targetQtyText, onValueChange = { targetQtyText = it }, label = { Text("تعداد تولید") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        if (rawCandidates.isNotEmpty()) {
                            Text("ماده اولیه اصلی:", style = MaterialTheme.typography.labelLarge)
                            FilterChipRow(items = rawCandidates, selected = selectedRaw, labelProvider = { it?.name ?: "" }, onSelect = { selectedRaw = it })
                            OutlinedTextField(value = rawQtyText, onValueChange = { rawQtyText = it }, label = { Text("میزان مصرف ماده اولیه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        }
                        OutlinedTextField(value = overheadText, onValueChange = { overheadText = it }, label = { Text("هزینه سربار ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedFinished != null && (MoneyFormatter.parseDecimal(targetQtyText)?.signum() ?: 0) > 0,
                    onClick = {
                        val fin = selectedFinished ?: return@Button
                        val tQty = MoneyFormatter.parseDecimal(targetQtyText) ?: return@Button
                        val rawList = selectedRaw?.let { raw ->
                            val rQty = MoneyFormatter.parseDecimal(rawQtyText) ?: BigDecimal.ZERO
                            if (rQty.signum() > 0) listOf(raw.id to rQty) else emptyList()
                        } ?: emptyList()
                        val overhead = MoneyFormatter.parseDecimal(overheadText) ?: BigDecimal.ZERO
                        onCreateOrder(state.factories.firstOrNull()?.id, fin.id, tQty, rawList, overhead, notes)
                        showOrderDialog = false
                    }
                ) { Text("ثبت دستور") }
            },
            dismissButton = { TextButton(onClick = { showOrderDialog = false }) { Text("انصراف") } },
        )
    }
}
