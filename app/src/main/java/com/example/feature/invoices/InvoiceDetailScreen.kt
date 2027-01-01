package com.example.feature.invoices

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.*
import com.example.core.designsystem.*
import com.example.feature.FactoraViewModel
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun InvoiceDetailScreen(
    invoiceId: Long,
    viewModel: FactoraViewModel,
    onBack: () -> Unit,
    onOpenNewInvoice: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val invoice by viewModel.observeInvoice(invoiceId).collectAsStateWithLifecycle(initialValue = null)
    val items by viewModel.observeInvoiceItems(invoiceId).collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.observeInvoicePayments(invoiceId).collectAsStateWithLifecycle(initialValue = emptyList())

    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var showPayDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val inv = invoice
    if (inv == null) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            FactoraTopBar(title = "جزئیات فاکتور", onBack = onBack)
            LoadingState()
        }
        return
    }

    val type = runCatching { InvoiceType.valueOf(inv.type) }.getOrDefault(InvoiceType.SALES)
    val status = runCatching { InvoiceStatus.valueOf(inv.status) }.getOrDefault(InvoiceStatus.PENDING)
    val (chipColor, chipBg) = when (status) {
        InvoiceStatus.PAID -> semantic.success to semantic.successContainer
        InvoiceStatus.PARTIALLY_PAID -> semantic.warning to semantic.warningContainer
        InvoiceStatus.OVERDUE, InvoiceStatus.CANCELLED -> semantic.danger to semantic.dangerContainer
        else -> semantic.info to semantic.infoContainer
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FactoraTopBar(
            title = "فاکتور ${inv.invoiceNumber}",
            subtitle = type.labelFa,
            onBack = onBack,
            trailingIcon = Icons.Default.PictureAsPdf,
            trailingContentDescription = "خروجی PDF فارسی",
            onTrailingClick = { viewModel.exportInvoicePdfAndShare(inv.id) },
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FactoraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(inv.customerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                JalaliDateUtils.fromMillis(inv.issuedAt).formatText(useFa),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusChip(label = status.labelFa, textColor = chipColor, backgroundColor = chipBg)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrimaryButton(
                            text = "خروجی PDF",
                            leadingIcon = Icons.Default.PictureAsPdf,
                            onClick = { viewModel.exportInvoicePdfAndShare(inv.id) },
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryButton(
                            text = "اشتراک متن",
                            leadingIcon = Icons.Default.Share,
                            onClick = {
                                val text = buildString {
                                    appendLine("فاکتورا | ${state.activeBusiness?.name ?: ""}")
                                    appendLine("${type.labelFa} شماره: ${inv.invoiceNumber}")
                                    appendLine("مشتری: ${inv.customerName}")
                                    appendLine("مبلغ نهایی: ${MoneyFormatter.format(inv.totalAmount, currency, useFa)}")
                                    appendLine("پرداخت‌شده: ${MoneyFormatter.format(inv.paidAmount, currency, useFa)}")
                                    appendLine("مانده: ${MoneyFormatter.format(inv.remainingAmount, currency, useFa)}")
                                }
                                viewModel.exporter.shareText(text, "اشتراک‌گذاری فاکتور")
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.duplicateInvoice(inv.id) { onOpenNewInvoice(it) } },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("کپی فاکتور")
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.danger),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حذف")
                        }
                    }
                }
            }

            item { SectionHeader(title = "اقلام فاکتور (${items.size})") }

            items(items, key = { it.id }) { item ->
                FactoraCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${item.quantity.stripTrailingZeros().toPlainString()} ${item.unitLabel} × ${MoneyFormatter.format(item.unitPrice, currency, useFa)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            MoneyFormatter.format(item.lineTotal, currency, useFa),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            item {
                FactoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    DetailLine("جمع جزء", MoneyFormatter.format(inv.subtotal, currency, useFa))
                    DetailLine("تخفیف", MoneyFormatter.format(inv.discountAmount, currency, useFa))
                    DetailLine("مالیات", MoneyFormatter.format(inv.taxAmount, currency, useFa))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    DetailLine("مبلغ نهایی", MoneyFormatter.format(inv.totalAmount, currency, useFa), bold = true)
                    DetailLine("پرداخت‌شده", MoneyFormatter.format(inv.paidAmount, currency, useFa), semantic.success)
                    DetailLine("مانده قابل پرداخت", MoneyFormatter.format(inv.remainingAmount, currency, useFa), semantic.danger)
                }
            }

            if (inv.remainingAmount.signum() > 0 && status != InvoiceStatus.CANCELLED) {
                item {
                    PrimaryButton(
                        text = "ثبت پرداخت جدید",
                        leadingIcon = Icons.Default.Payments,
                        onClick = { showPayDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (payments.isNotEmpty()) {
                item { SectionHeader(title = "تاریخچه پرداخت‌ها") }
                items(payments, key = { it.id }) { pay ->
                    FactoraCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    runCatching { PaymentMethod.valueOf(pay.method).labelFa }.getOrDefault(pay.method),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    JalaliDateUtils.fromMillis(pay.paidAt).formatText(useFa),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                MoneyFormatter.format(pay.amount, currency, useFa),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.success,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPayDialog) {
        var amountText by remember { mutableStateOf(inv.remainingAmount.stripTrailingZeros().toPlainString()) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("ثبت پرداخت فاکتور") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("مبلغ ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                    FilterChipRow(
                        items = PaymentMethod.entries,
                        selected = method,
                        labelProvider = { it.labelFa },
                        onSelect = { method = it },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = MoneyFormatter.parseDecimal(amountText) ?: BigDecimal.ZERO
                        viewModel.recordPayment(inv.id, amt, method)
                        showPayDialog = false
                    }
                ) { Text("ثبت پرداخت") }
            },
            dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text("انصراف") } },
        )
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "حذف فاکتور",
            message = "آیا از حذف فاکتور شماره ${inv.invoiceNumber} مطمئن هستید؟ این عمل قابل بازگشت نیست.",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteInvoice(inv, onBack)
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = valueColor)
    }
}
