package com.example.feature.invoices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.InvoiceStatus
import com.example.core.database.InvoiceType
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens

@Composable
fun InvoicesScreen(
    state: FactoraUiState,
    onCreateInvoice: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onExportCsv: () -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<InvoiceType?>(null) }
    var sortByAmount by remember { mutableStateOf(false) }

    val filtered = remember(state.invoices, query, selectedType, sortByAmount) {
        state.invoices
            .filter { inv ->
                val matchesType = selectedType == null || inv.type == selectedType?.name
                val matchesQuery = query.isBlank() ||
                    inv.invoiceNumber.contains(query, ignoreCase = true) ||
                    inv.customerName.contains(query, ignoreCase = true)
                matchesType && matchesQuery
            }
            .let { list ->
                if (sortByAmount) list.sortedByDescending { it.totalAmount }
                else list.sortedByDescending { it.issuedAt }
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onCreateInvoice((selectedType ?: InvoiceType.SALES).name) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("فاکتور جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("invoices_fab_create"),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            FactoraTopBar(
                title = "مدیریت فاکتورها",
                subtitle = "${filtered.size} فاکتور ثبت شده",
                trailingIcon = Icons.Default.FileDownload,
                trailingContentDescription = "خروجی CSV فاکتورها",
                onTrailingClick = onExportCsv,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "جستجو شماره فاکتور یا مشتری...",
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { sortByAmount = !sortByAmount },
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (sortByAmount) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "مرتب‌سازی",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                val types: List<InvoiceType?> = listOf(null) + InvoiceType.entries
                FilterChipRow(
                    items = types,
                    selected = selectedType,
                    labelProvider = { it?.shortFa ?: "همه" },
                    onSelect = { selectedType = it },
                )
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    title = "فاکتوری یافت نشد",
                    subtitle = "برای صدور اولین فاکتور فروش، خرید یا پیش‌فاکتور دکمه «فاکتور جدید» را بزنید.",
                    icon = Icons.Default.ReceiptLong,
                    actionText = "صدور فاکتور جدید",
                    onAction = { onCreateInvoice(InvoiceType.SALES.name) },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { inv ->
                        val type = runCatching { InvoiceType.valueOf(inv.type) }.getOrDefault(InvoiceType.SALES)
                        val status = runCatching { InvoiceStatus.valueOf(inv.status) }.getOrDefault(InvoiceStatus.PENDING)
                        val (chipColor, chipBg) = when (status) {
                            InvoiceStatus.PAID -> semantic.success to semantic.successContainer
                            InvoiceStatus.PARTIALLY_PAID -> semantic.warning to semantic.warningContainer
                            InvoiceStatus.OVERDUE, InvoiceStatus.CANCELLED -> semantic.danger to semantic.dangerContainer
                            else -> semantic.info to semantic.infoContainer
                        }
                        FactoraCard(
                            onClick = { onOpenDetail(inv.id) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = inv.invoiceNumber,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        StatusChip(
                                            label = type.shortFa,
                                            textColor = semantic.purple,
                                            backgroundColor = semantic.purpleContainer,
                                        )
                                    }
                                    Text(
                                        text = inv.customerName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = JalaliDateUtils.fromMillis(inv.issuedAt).formatText(useFa),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = MoneyFormatter.format(inv.totalAmount, currency, useFa),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    StatusChip(label = status.labelFa, textColor = chipColor, backgroundColor = chipBg)
                                    if (inv.remainingAmount.signum() > 0 && status != InvoiceStatus.CANCELLED) {
                                        Text(
                                            text = "مانده: ${MoneyFormatter.formatCompact(inv.remainingAmount, useFa)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.danger,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
