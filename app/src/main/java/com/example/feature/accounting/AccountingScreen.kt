package com.example.feature.accounting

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
fun AccountingScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onRecordExpense: (title: String, category: ExpenseCategory, amount: BigDecimal, note: String, accountId: Long?) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onAddAccount: (name: String, type: AccountType, number: String, initialBalance: BigDecimal) -> Unit,
    onManualTx: (accountId: Long, isIncome: Boolean, title: String, amount: BigDecimal) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var selectedTab by remember { mutableIntStateOf(0) } // 0=accounts, 1=expenses, 2=ledger
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showManualTxDialog by remember { mutableStateOf(false) }

    val totalBalance = remember(state.accounts) {
        state.accounts.fold(BigDecimal.ZERO) { acc, a -> acc + a.balance }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (selectedTab == 0) showAccountDialog = true else showExpenseDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (selectedTab == 0) "حساب جدید" else "ثبت هزینه") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            FactoraTopBar(
                title = "حسابداری و امور مالی",
                subtitle = "موجودی کل حساب‌ها: ${MoneyFormatter.format(totalBalance, currency, useFa)}",
                onBack = onBack,
                trailingIcon = Icons.Default.SwapHoriz,
                trailingContentDescription = "ثبت دریافت / پرداخت دستی",
                onTrailingClick = { showManualTxDialog = true },
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FinancialCard(
                    title = "طلب‌ها (دریافتنی)",
                    value = MoneyFormatter.formatCompact(state.metrics.receivables, useFa) + " $currency",
                    icon = Icons.Default.CallReceived,
                    accentColor = semantic.success,
                    containerColor = semantic.successContainer,
                    modifier = Modifier.weight(1f),
                )
                FinancialCard(
                    title = "بدهی‌ها (پرداختنی)",
                    value = MoneyFormatter.formatCompact(state.metrics.payables, useFa) + " $currency",
                    icon = Icons.Default.CallMade,
                    accentColor = semantic.danger,
                    containerColor = semantic.dangerContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("حساب‌ها") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("هزینه‌ها") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("دفتر تراکنش") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.accounts, key = { it.id }) { acc ->
                            val accType = runCatching { AccountType.valueOf(acc.type) }.getOrDefault(AccountType.CASH)
                            FactoraCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (accType == AccountType.CASH) Icons.Default.Payments else Icons.Default.AccountBalance,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Column {
                                            Text(acc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(accType.labelFa + (if (acc.accountNumber.isNotBlank()) " • ${acc.accountNumber}" else ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text(
                                        MoneyFormatter.format(acc.balance, currency, useFa),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (acc.balance.signum() >= 0) semantic.success else semantic.danger,
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.expenses.isEmpty()) {
                        EmptyState(
                            title = "هزینه‌ای ثبت نشده است",
                            subtitle = "هزینه‌های اجاره، حقوق، حمل‌ونقل، قبوض و تبلیغات را برای محاسبه دقیق سود ثبت کنید.",
                            icon = Icons.Default.MoneyOff,
                            actionText = "ثبت هزینه جدید",
                            onAction = { showExpenseDialog = true },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.expenses, key = { it.id }) { exp ->
                                val cat = runCatching { ExpenseCategory.valueOf(exp.category).labelFa }.getOrDefault(exp.category)
                                FactoraCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("$cat • ${JalaliDateUtils.fromMillis(exp.expenseAt).formatText(useFa)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                MoneyFormatter.format(exp.amount, currency, useFa),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = semantic.danger,
                                            )
                                            IconButton(onClick = { onDeleteExpense(exp) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف هزینه", tint = semantic.danger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.financialTransactions.isEmpty()) {
                        EmptyState(title = "تراکنش مالی ثبت نشده", subtitle = "تمام دریافت‌ها و پرداخت‌های کسب‌وکار اینجا لیست می‌شوند.", icon = Icons.Default.ReceiptLong)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.financialTransactions, key = { it.id }) { tx ->
                                FactoraCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(JalaliDateUtils.fromMillis(tx.occurredAt).formatText(useFa), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = (if (tx.isIncome) "+" else "-") + MoneyFormatter.format(tx.amount, currency, useFa),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tx.isIncome) semantic.success else semantic.danger,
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

    if (showExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(ExpenseCategory.OTHER) }
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("ثبت هزینه جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان هزینه *") }, singleLine = true)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("مبلغ ($currency) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    FilterChipRow(items = ExpenseCategory.entries, selected = cat, labelProvider = { it.labelFa }, onSelect = { cat = it })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیحات") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && (MoneyFormatter.parseDecimal(amountText)?.signum() ?: 0) > 0,
                    onClick = {
                        onRecordExpense(title, cat, MoneyFormatter.parseDecimal(amountText) ?: BigDecimal.ZERO, note, state.accounts.firstOrNull()?.id)
                        showExpenseDialog = false
                    }
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("انصراف") } },
        )
    }

    if (showAccountDialog) {
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        var balText by remember { mutableStateOf("0") }
        var type by remember { mutableStateOf(AccountType.BANK) }
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("افزودن حساب مالی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام حساب / صندوق *") }, singleLine = true)
                    FilterChipRow(items = AccountType.entries, selected = type, labelProvider = { it.labelFa }, onSelect = { type = it })
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("شماره کارت / شبا") }, singleLine = true)
                    OutlinedTextField(value = balText, onValueChange = { balText = it }, label = { Text("موجودی اولیه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onAddAccount(name, type, number, MoneyFormatter.parseDecimal(balText) ?: BigDecimal.ZERO)
                        showAccountDialog = false
                    }
                ) { Text("ایجاد") }
            },
            dismissButton = { TextButton(onClick = { showAccountDialog = false }) { Text("انصراف") } },
        )
    }

    if (showManualTxDialog && state.accounts.isNotEmpty()) {
        var selectedAcc by remember { mutableStateOf(state.accounts.first()) }
        var isIncome by remember { mutableStateOf(true) }
        var title by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualTxDialog = false },
            title = { Text("ثبت دریافت / پرداخت دستی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("دریافت (+)") })
                        FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("پرداخت (-)") })
                    }
                    FilterChipRow(items = state.accounts, selected = selectedAcc, labelProvider = { it.name }, onSelect = { selectedAcc = it })
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("شرح تراکنش *") }, singleLine = true)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("مبلغ ($currency) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && (MoneyFormatter.parseDecimal(amountText)?.signum() ?: 0) > 0,
                    onClick = {
                        onManualTx(selectedAcc.id, isIncome, title, MoneyFormatter.parseDecimal(amountText) ?: BigDecimal.ZERO)
                        showManualTxDialog = false
                    }
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showManualTxDialog = false }) { Text("انصراف") } },
        )
    }
}
