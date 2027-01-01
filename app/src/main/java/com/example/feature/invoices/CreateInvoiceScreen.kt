package com.example.feature.invoices

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.example.core.database.*
import com.example.core.designsystem.*
import com.example.domain.InvoiceCalculator
import com.example.domain.InvoiceLineDraft
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(
    state: FactoraUiState,
    initialType: InvoiceType = InvoiceType.SALES,
    onBack: () -> Unit,
    onSave: (
        customerId: Long?,
        customerName: String,
        type: InvoiceType,
        method: PaymentMethod,
        lines: List<InvoiceLineDraft>,
        extraDiscount: BigDecimal,
        taxEnabled: Boolean,
        taxRate: BigDecimal,
        paidAmount: BigDecimal,
        isDraft: Boolean,
        notes: String,
        dueAt: Long?,
    ) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits

    var invoiceType by remember { mutableStateOf(initialType) }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var customCustomerName by remember { mutableStateOf("مشتری عمومی") }
    var customerMenuExpanded by remember { mutableStateOf(false) }

    var lines by remember { mutableStateOf<List<InvoiceLineDraft>>(emptyList()) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }

    var extraDiscountInput by remember { mutableStateOf("") }
    var taxEnabled by remember { mutableStateOf(state.settings.defaultTaxEnabled) }
    var taxRateInput by remember { mutableStateOf(state.activeBusiness?.taxRatePercent?.toPlainString() ?: state.settings.defaultTaxRate) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidInput by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val extraDiscount = remember(extraDiscountInput) {
        MoneyFormatter.parseDecimal(extraDiscountInput)?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    }
    val taxRate = remember(taxRateInput) {
        MoneyFormatter.parseDecimal(taxRateInput)?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    }
    val totalsPrePaid = remember(lines, extraDiscount, taxEnabled, taxRate) {
        InvoiceCalculator.calculate(lines, extraDiscount, taxEnabled, taxRate, BigDecimal.ZERO)
    }
    val paidAmount = remember(paidInput, totalsPrePaid.finalAmount) {
        MoneyFormatter.parseDecimal(paidInput)?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
    }
    val finalTotals = remember(lines, extraDiscount, taxEnabled, taxRate, paidAmount) {
        InvoiceCalculator.calculate(lines, extraDiscount, taxEnabled, taxRate, paidAmount)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        FactoraTopBar(
            title = "ثبت ${invoiceType.labelFa}",
            onBack = onBack,
            trailingIcon = Icons.Default.ReceiptLong,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Invoice type chips
            item {
                FilterChipRow(
                    items = InvoiceType.entries,
                    selected = invoiceType,
                    labelProvider = { it.shortFa },
                    onSelect = { invoiceType = it },
                )
            }

            // Customer selector (matches Factora mockup!)
            item {
                Text("مشتری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                ExposedDropdownMenuBox(
                    expanded = customerMenuExpanded,
                    onExpandedChange = { customerMenuExpanded = !customerMenuExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedCustomer?.fullName ?: customCustomerName,
                        onValueChange = {
                            selectedCustomer = null
                            customCustomerName = it
                        },
                        leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded) },
                        placeholder = { Text("انتخاب مشتری...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true)
                            .testTag("invoice_customer_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                    ExposedDropdownMenu(
                        expanded = customerMenuExpanded,
                        onDismissRequest = { customerMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("مشتری عمومی") },
                            onClick = {
                                selectedCustomer = null
                                customCustomerName = "مشتری عمومی"
                                customerMenuExpanded = false
                            }
                        )
                        state.customers.forEach { customer ->
                            DropdownMenuItem(
                                text = { Text("${customer.fullName} (${customer.phone.ifBlank { customer.code }})") },
                                onClick = {
                                    selectedCustomer = customer
                                    customCustomerName = customer.fullName
                                    customerMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Products header + CTA buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("محصولات و خدمات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showCustomItemDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text("آیتم آزاد")
                        }
                        Button(
                            onClick = { showProductPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("invoice_add_product_button"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("افزودن کالا")
                        }
                    }
                }
            }

            if (lines.isEmpty()) {
                item {
                    FactoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                        EmptyState(
                            title = "هنوز قلمی اضافه نشده است",
                            subtitle = "روی دکمه «+ افزودن کالا» بزنید تا کالا یا خدمت به فاکتور اضافه شود.",
                            icon = Icons.Default.AddShoppingCart,
                        )
                    }
                }
            } else {
                itemsIndexed(lines, key = { idx, item -> "${item.productId ?: "c"}_$idx" }) { idx, line ->
                    FactoraCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${MoneyFormatter.format(line.unitPrice, currency, useFa)} × ${line.quantity.stripTrailingZeros().toPlainString()} ${line.unitLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "جمع: ${MoneyFormatter.format(line.lineTotal, currency, useFa)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (line.quantity > BigDecimal.ONE) {
                                            lines = lines.toMutableList().apply {
                                                set(idx, line.copy(quantity = line.quantity.subtract(BigDecimal.ONE)))
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "کاهش تعداد")
                                }
                                Text(
                                    text = line.quantity.stripTrailingZeros().toPlainString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = {
                                        lines = lines.toMutableList().apply {
                                            set(idx, line.copy(quantity = line.quantity.add(BigDecimal.ONE)))
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "افزایش تعداد", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { lines = lines.toMutableList().apply { removeAt(idx) } }
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف قلم", tint = semantic.danger)
                                }
                            }
                        }
                    }
                }
            }

            // Discount, Tax, Payment Settings Card
            item {
                FactoraCard(verticalSpace = true) {
                    OutlinedTextField(
                        value = extraDiscountInput,
                        onValueChange = { extraDiscountInput = it },
                        label = { Text("تخفیف کل ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("اعمال مالیات بر ارزش افزوده", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
                    }
                    if (taxEnabled) {
                        OutlinedTextField(
                            value = taxRateInput,
                            onValueChange = { taxRateInput = it },
                            label = { Text("نرخ مالیات (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("روش پرداخت", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    FilterChipRow(
                        items = PaymentMethod.entries,
                        selected = paymentMethod,
                        labelProvider = { it.labelFa },
                        onSelect = { paymentMethod = it },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = paidInput,
                            onValueChange = { paidInput = it },
                            label = { Text("مبلغ پرداخت‌شده ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { paidInput = totalsPrePaid.finalAmount.stripTrailingZeros().toPlainString() },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("تسویه کامل")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("توضیحات فاکتور") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Live Totals Breakdown
            item {
                FactoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    SummaryRow("جمع جزء", MoneyFormatter.format(finalTotals.subtotal, currency, useFa))
                    SummaryRow("تخفیف", MoneyFormatter.format(finalTotals.discountTotal, currency, useFa))
                    if (taxEnabled) {
                        SummaryRow("مالیات ($taxRateInput%)", MoneyFormatter.format(finalTotals.taxAmount, currency, useFa))
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("جمع کل:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = MoneyFormatter.format(finalTotals.finalAmount, currency, useFa),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (finalTotals.remainingAmount.signum() > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SummaryRow("مانده پرداخت‌نشده", MoneyFormatter.format(finalTotals.remainingAmount, currency, useFa), semantic.danger)
                    }
                }
            }
        }

        // Bottom Sticky Save Bar (matches Factora mockup!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton(
                    text = "پیش‌نویس",
                    onClick = {
                        onSave(
                            selectedCustomer?.id, customCustomerName, invoiceType, paymentMethod,
                            lines, extraDiscount, taxEnabled, taxRate, paidAmount, true, notes, null
                        )
                    },
                    enabled = lines.isNotEmpty(),
                    modifier = Modifier.weight(0.38f),
                )
                PrimaryButton(
                    text = "ثبت فاکتور",
                    leadingIcon = Icons.Default.Check,
                    onClick = {
                        onSave(
                            selectedCustomer?.id, customCustomerName, invoiceType, paymentMethod,
                            lines, extraDiscount, taxEnabled, taxRate, paidAmount, false, notes, null
                        )
                    },
                    enabled = lines.isNotEmpty(),
                    modifier = Modifier.weight(0.62f),
                    testTag = "submit_invoice_button",
                )
            }
        }
    }

    if (showProductPicker) {
        ModalBottomSheet(onDismissRequest = { showProductPicker = false }) {
            var pickQuery by remember { mutableStateOf("") }
            val candidates = state.products.filter {
                pickQuery.isBlank() || it.name.contains(pickQuery, true) || it.code.contains(pickQuery, true)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("انتخاب کالا از لیست", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                SearchField(query = pickQuery, onQueryChange = { pickQuery = it }, placeholder = "جستجو کالا...")
                if (candidates.isEmpty()) {
                    EmptyState(
                        title = "کالایی موجود نیست",
                        subtitle = "می‌توانید از گزینه «آیتم آزاد» استفاده کنید یا ابتدا کالا تعریف کنید.",
                        icon = Icons.Default.Inventory2,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.id }) { prod ->
                            val unitLabel = runCatching { ProductUnit.valueOf(prod.unit).labelFa }.getOrDefault("عدد")
                            val defaultPrice = if (invoiceType == InvoiceType.PURCHASE) prod.purchasePrice else prod.sellingPrice
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        lines = lines + InvoiceLineDraft(
                                            productId = prod.id,
                                            productName = prod.name,
                                            unitLabel = prod.customUnit.ifBlank { unitLabel },
                                            quantity = BigDecimal.ONE,
                                            unitPrice = defaultPrice,
                                            purchaseCost = prod.purchasePrice,
                                        )
                                        showProductPicker = false
                                    },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "موجودی: ${prod.quantity.stripTrailingZeros().toPlainString()} $unitLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        MoneyFormatter.format(defaultPrice, currency, useFa),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomItemDialog) {
        var itemName by remember { mutableStateOf("") }
        var qtyText by remember { mutableStateOf("1") }
        var priceText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomItemDialog = false },
            title = { Text("افزودن کالا / خدمت آزاد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("نام کالا یا خدمت *") }, singleLine = true)
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("تعداد") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("قیمت واحد ($currency) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = itemName.isNotBlank() && (MoneyFormatter.parseDecimal(priceText)?.signum() ?: 0) > 0,
                    onClick = {
                        val qty = MoneyFormatter.parseDecimal(qtyText)?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
                        val price = MoneyFormatter.parseDecimal(priceText) ?: BigDecimal.ZERO
                        lines = lines + InvoiceLineDraft(
                            productId = null,
                            productName = itemName.trim(),
                            unitLabel = "عدد",
                            quantity = qty,
                            unitPrice = price,
                        )
                        showCustomItemDialog = false
                    }
                ) { Text("افزودن") }
            },
            dismissButton = { TextButton(onClick = { showCustomItemDialog = false }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun FactoraCard(verticalSpace: Boolean, content: @Composable ColumnScope.() -> Unit) {
    com.example.core.designsystem.FactoraCard(content = content)
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
