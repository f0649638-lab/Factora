package com.example.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.*
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun ReportsScreen(
    state: FactoraUiState,
    onExportPdf: (title: String, rows: List<Pair<String, String>>) -> Unit,
    onExportCsv: () -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    var metricTab by remember { mutableIntStateOf(0) } // 0 = فروش, 1 = خرید, 2 = سود

    val cutoffMillis = remember(selectedPeriod) {
        selectedPeriod.days?.let { JalaliDateUtils.daysAgoMillis(it) } ?: 0L
    }

    val filteredInvoices = remember(state.invoices, cutoffMillis) {
        state.invoices.filter {
            it.status != InvoiceStatus.CANCELLED.name &&
                it.status != InvoiceStatus.DRAFT.name &&
                it.issuedAt >= cutoffMillis
        }
    }
    val filteredExpenses = remember(state.expenses, cutoffMillis) {
        state.expenses.filter { it.expenseAt >= cutoffMillis }
    }

    val salesSum = remember(filteredInvoices) {
        filteredInvoices.filter { it.type == InvoiceType.SALES.name || it.type == InvoiceType.SERVICE.name }
            .fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
    }
    val purchasesSum = remember(filteredInvoices) {
        filteredInvoices.filter { it.type == InvoiceType.PURCHASE.name }
            .fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
    }
    val expenseSum = remember(filteredExpenses) {
        filteredExpenses.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
    }
    val netProfit = remember(salesSum, purchasesSum, expenseSum) {
        salesSum.subtract(purchasesSum).subtract(expenseSum)
    }

    // 7-day trend points based on active segmented tab (matches Factora mockup!)
    val chartPoints = remember(filteredInvoices, filteredExpenses, metricTab) {
        (6 downTo 0).map { daysAgo ->
            val start = JalaliDateUtils.daysAgoMillis(daysAgo)
            val end = start + 86_400_000L
            val s = filteredInvoices.filter { (it.type == InvoiceType.SALES.name || it.type == InvoiceType.SERVICE.name) && it.issuedAt in start until end }
                .fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
            val p = filteredInvoices.filter { it.type == InvoiceType.PURCHASE.name && it.issuedAt in start until end }
                .fold(BigDecimal.ZERO) { acc, i -> acc + i.totalAmount }
            val e = filteredExpenses.filter { it.expenseAt in start until end }
                .fold(BigDecimal.ZERO) { acc, ex -> acc + ex.amount }
            val v = when (metricTab) {
                0 -> s
                1 -> p
                else -> s.subtract(p).subtract(e).max(BigDecimal.ZERO)
            }
            ChartDataPoint(label = JalaliDateUtils.shortWeekdayLabel(start), value = v)
        }
    }

    // Expense distribution donut slices
    val expenseSlices = remember(filteredExpenses) {
        filteredExpenses.groupBy { it.category }
            .map { (catKey, list) ->
                val label = runCatching { ExpenseCategory.valueOf(catKey).labelFa }.getOrDefault(catKey)
                val sum = list.fold(BigDecimal.ZERO) { acc, e -> acc + e.amount }
                ChartDataPoint(label = label, value = sum)
            }
            .sortedByDescending { it.value }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FactoraTopBar(
            title = "مدیریت کسب‌وکار و گزارش‌ها",
            subtitle = selectedPeriod.labelFa,
            trailingIcon = Icons.Default.PictureAsPdf,
            trailingContentDescription = "خروجی PDF گزارش",
            onTrailingClick = {
                onExportPdf(
                    "گزارش مالی (${selectedPeriod.labelFa})",
                    listOf(
                        "کل فروش" to MoneyFormatter.format(salesSum, currency, useFa),
                        "کل خرید" to MoneyFormatter.format(purchasesSum, currency, useFa),
                        "کل هزینه‌ها" to MoneyFormatter.format(expenseSum, currency, useFa),
                        "سود خالص" to MoneyFormatter.format(netProfit, currency, useFa),
                        "طلب‌ها" to MoneyFormatter.format(state.metrics.receivables, currency, useFa),
                        "بدهی‌ها" to MoneyFormatter.format(state.metrics.payables, currency, useFa),
                        "ارزش موجودی انبار" to MoneyFormatter.format(state.metrics.totalInventoryValue, currency, useFa),
                    )
                )
            },
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Segmented Pill Tabs (فروش / خرید / سود — matches Factora mockup!)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("فروش", "خرید", "سود").forEachIndexed { idx, label ->
                            val active = metricTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { metricTab = idx }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Period filter chips
            item {
                FilterChipRow(
                    items = ReportPeriod.entries,
                    selected = selectedPeriod,
                    labelProvider = { it.labelFa },
                    onSelect = { selectedPeriod = it },
                )
            }

            // Main Interactive Line/Area Chart Card
            item {
                val activeTotal = when (metricTab) {
                    0 -> salesSum
                    1 -> purchasesSum
                    else -> netProfit
                }
                val activeTitle = when (metricTab) {
                    0 -> "کل فروش (${selectedPeriod.labelFa})"
                    1 -> "کل خرید (${selectedPeriod.labelFa})"
                    else -> "سود خالص (${selectedPeriod.labelFa})"
                }
                val chartColor = when (metricTab) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> semantic.warning
                    else -> semantic.success
                }
                FactoraCard {
                    SmoothLineAreaChart(
                        points = chartPoints,
                        lineColor = chartColor,
                        currency = currency,
                        usePersianDigits = useFa,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(activeTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = MoneyFormatter.format(activeTotal, currency, useFa),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = chartColor,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(chartColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = chartColor)
                        }
                    }
                }
            }

            // Comparison Bar Chart
            item {
                FactoraCard {
                    SectionHeader(title = "مقایسه مالی دوره", icon = Icons.Default.Assessment)
                    Spacer(modifier = Modifier.height(10.dp))
                    BarComparisonChart(
                        points = listOf(
                            ChartDataPoint("فروش", salesSum, semantic.success),
                            ChartDataPoint("خرید", purchasesSum, semantic.info),
                            ChartDataPoint("هزینه", expenseSum, semantic.warning),
                            ChartDataPoint("سود", netProfit.max(BigDecimal.ZERO), semantic.purple),
                        ),
                        barColor = MaterialTheme.colorScheme.primary,
                        usePersianDigits = useFa,
                    )
                }
            }

            // Expense Distribution Donut Chart
            item {
                FactoraCard {
                    SectionHeader(title = "توزیع هزینه‌ها", icon = Icons.Default.PieChart)
                    Spacer(modifier = Modifier.height(10.dp))
                    DonutExpenseChart(
                        slices = expenseSlices,
                        currency = currency,
                        usePersianDigits = useFa,
                    )
                }
            }

            // Summary KPI rows + export actions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        text = "خروجی PDF",
                        leadingIcon = Icons.Default.PictureAsPdf,
                        onClick = {
                            onExportPdf(
                                "گزارش مالی (${selectedPeriod.labelFa})",
                                listOf(
                                    "کل فروش" to MoneyFormatter.format(salesSum, currency, useFa),
                                    "کل خرید" to MoneyFormatter.format(purchasesSum, currency, useFa),
                                    "کل هزینه‌ها" to MoneyFormatter.format(expenseSum, currency, useFa),
                                    "سود خالص" to MoneyFormatter.format(netProfit, currency, useFa),
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        text = "خروجی CSV",
                        leadingIcon = Icons.Default.TableChart,
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
