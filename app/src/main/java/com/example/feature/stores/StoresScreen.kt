package com.example.feature.stores

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyFormatter
import com.example.core.database.InvoiceStatus
import com.example.core.database.InvoiceType
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun StoresScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onSelectStore: (Long?) -> Unit,
    onAddStore: (name: String, code: String, address: String, manager: String, phone: String) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.AddBusiness, contentDescription = null) },
                text = { Text("فروشگاه جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            FactoraTopBar(
                title = "مدیریت فروشگاه‌ها و شعب",
                subtitle = "${state.stores.size} شعبه فعال",
                onBack = onBack,
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    FactoraCard(
                        onClick = { onSelectStore(null) },
                        containerColor = if (state.activeStore == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("گزارش تجمیعی همه شعب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("نمایش فروش و هزینه‌های کل کسب‌وکار", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (state.activeStore == null) StatusChip("فعال", semantic.info, MaterialTheme.colorScheme.surface)
                        }
                    }
                }

                items(state.stores, key = { it.id }) { store ->
                    val isSelected = state.activeStore?.id == store.id
                    val storeSales = state.invoices
                        .filter { it.storeId == store.id && it.type == InvoiceType.SALES.name && it.status != InvoiceStatus.CANCELLED.name }
                        .fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
                    val storeExp = state.expenses
                        .filter { it.storeId == store.id }
                        .fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }

                    FactoraCard(
                        onClick = { onSelectStore(store.id) },
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(store.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("کد: ${store.code} • مدیر: ${store.managerName.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (isSelected) StatusChip("انتخاب شده", semantic.success, semantic.successContainer)
                        }
                        if (store.address.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("نشانی: ${store.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("فروش: ${MoneyFormatter.format(storeSales, currency, useFa)}", style = MaterialTheme.typography.labelMedium, color = semantic.success, fontWeight = FontWeight.SemiBold)
                            Text("هزینه: ${MoneyFormatter.format(storeExp, currency, useFa)}", style = MaterialTheme.typography.labelMedium, color = semantic.warning, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var manager by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("افزودن فروشگاه / شعبه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام فروشگاه *") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد شعبه") }, singleLine = true)
                    OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("نام مدیر") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = { onAddStore(name, code, address, manager, phone); showAddDialog = false }) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف") } },
        )
    }
}
