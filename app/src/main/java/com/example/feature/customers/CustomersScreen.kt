package com.example.feature.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.database.CustomerCategory
import com.example.core.database.CustomerEntity
import com.example.core.database.InvoiceStatus
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.feature.FactoraViewModel
import com.example.ui.theme.FactoraThemeTokens

@Composable
fun CustomersScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<CustomerCategory?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }
    var deleting by remember { mutableStateOf<CustomerEntity?>(null) }

    val filtered = remember(state.customers, query, selectedCat) {
        state.customers.filter { c ->
            val qOk = query.isBlank() || c.fullName.contains(query, true) || c.phone.contains(query, true) || c.code.contains(query, true)
            val cOk = selectedCat == null || c.category == selectedCat?.name
            qOk && cOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("مشتری جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("customers_fab_add"),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            FactoraTopBar(
                title = "مدیریت مشتریان (CRM)",
                subtitle = "${state.customers.size} مشتری ثبت‌شده",
                onBack = onBack,
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(query = query, onQueryChange = { query = it }, placeholder = "جستجو نام، تلفن یا کد مشتری...")
                FilterChipRow(
                    items = listOf(null) + CustomerCategory.entries,
                    selected = selectedCat,
                    labelProvider = { it?.labelFa ?: "همه" },
                    onSelect = { selectedCat = it },
                )
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    title = "مشتری یافت نشد",
                    subtitle = "مشتریان خود را اضافه کنید تا سوابق خرید، فاکتورها و مانده حسابشان را پیگیری کنید.",
                    icon = Icons.Default.Groups,
                    actionText = "افزودن مشتری",
                    onAction = { editing = null; showDialog = true },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { cust ->
                        val cat = runCatching { CustomerCategory.valueOf(cust.category) }.getOrDefault(CustomerCategory.REGULAR)
                        FactoraCard(
                            onClick = { onOpenDetail(cust.id) },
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
                                            .clip(CircleShape)
                                            .background(semantic.warningContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = cust.fullName.take(1),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = semantic.warning,
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(cust.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            cust.phone.ifBlank { cust.code },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        StatusChip(label = cat.labelFa, textColor = semantic.info, backgroundColor = semantic.infoContainer)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val balColor = when {
                                        cust.balance.signum() > 0 -> semantic.danger
                                        cust.balance.signum() < 0 -> semantic.success
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = when {
                                            cust.balance.signum() > 0 -> "بدهکار"
                                            cust.balance.signum() < 0 -> "بستانکار"
                                            else -> "تسویه"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = balColor,
                                    )
                                    Text(
                                        text = MoneyFormatter.formatCompact(cust.balance.abs(), useFa) + " $currency",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = balColor,
                                    )
                                    Row {
                                        IconButton(onClick = { editing = cust; showDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "ویرایش", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleting = cust }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = semantic.danger, modifier = Modifier.size(18.dp))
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

    if (showDialog) {
        CustomerFormDialog(
            businessId = state.activeBusiness?.id ?: 0L,
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = {
                onSaveCustomer(it)
                showDialog = false
            },
        )
    }

    deleting?.let { c ->
        ConfirmationDialog(
            title = "حذف مشتری",
            message = "آیا از حذف «${c.fullName}» مطمئن هستید؟",
            confirmText = "حذف",
            isDestructive = true,
            onConfirm = {
                onDeleteCustomer(c)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
fun CustomerDetailScreen(
    customerId: Long,
    viewModel: FactoraViewModel,
    onBack: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val customer by viewModel.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
    val invoices by viewModel.observeCustomerInvoices(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.observeCustomerPayments(customerId).collectAsStateWithLifecycle(initialValue = emptyList())

    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    val cust = customer
    if (cust == null) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            FactoraTopBar(title = "پرونده مشتری", onBack = onBack)
            LoadingState()
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FactoraTopBar(title = cust.fullName, subtitle = cust.code, onBack = onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FactoraCard {
                    Text("اطلاعات تماس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (cust.phone.isNotBlank()) Text("تلفن: ${cust.phone}", style = MaterialTheme.typography.bodyMedium)
                    if (cust.email.isNotBlank()) Text("ایمیل: ${cust.email}", style = MaterialTheme.typography.bodyMedium)
                    if (cust.address.isNotBlank()) Text("نشانی: ${cust.address}", style = MaterialTheme.typography.bodyMedium)
                    if (cust.notes.isNotBlank()) Text("یادداشت: ${cust.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "مانده حساب: ${MoneyFormatter.format(cust.balance, currency, useFa)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (cust.balance.signum() > 0) semantic.danger else semantic.success,
                    )
                }
            }
            item { SectionHeader(title = "فاکتورها (${invoices.size})") }
            if (invoices.isEmpty()) {
                item { Text("فاکتوری برای این مشتری ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(invoices, key = { it.id }) { inv ->
                    val status = runCatching { InvoiceStatus.valueOf(inv.status) }.getOrDefault(InvoiceStatus.PENDING)
                    FactoraCard(onClick = { onOpenInvoice(inv.id) }, contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(JalaliDateUtils.fromMillis(inv.issuedAt).formatText(useFa), style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(MoneyFormatter.format(inv.totalAmount, currency, useFa), fontWeight = FontWeight.Bold)
                                Text(status.labelFa, style = MaterialTheme.typography.labelSmall, color = semantic.info)
                            }
                        }
                    }
                }
            }
            if (payments.isNotEmpty()) {
                item { SectionHeader(title = "پرداخت‌ها (${payments.size})") }
                items(payments, key = { it.id }) { pay ->
                    FactoraCard(contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pay.note.ifBlank { "پرداخت" }, style = MaterialTheme.typography.bodyMedium)
                            Text(MoneyFormatter.format(pay.amount, currency, useFa), color = semantic.success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerFormDialog(
    businessId: Long,
    existing: CustomerEntity?,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.fullName ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "C-${System.currentTimeMillis() % 10000}") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var category by remember { mutableStateOf(runCatching { CustomerCategory.valueOf(existing?.category ?: "") }.getOrDefault(CustomerCategory.REGULAR)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "مشتری جدید" else "ویرایش مشتری") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کامل *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("ایمیل") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("نشانی") }, maxLines = 2)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("یادداشت") }, maxLines = 2)
                FilterChipRow(items = CustomerCategory.entries, selected = category, labelProvider = { it.labelFa }, onSelect = { category = it })
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val entity = (existing ?: CustomerEntity(businessId = businessId, fullName = name, code = code)).copy(
                        fullName = name.trim(),
                        code = code.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        notes = notes.trim(),
                        category = category.name,
                    )
                    onSave(entity)
                }
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
