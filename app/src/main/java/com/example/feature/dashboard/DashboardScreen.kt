package com.example.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.JalaliDateUtils
import com.example.core.common.MoneyFormatter
import com.example.core.common.formatFa
import com.example.core.database.BusinessType
import com.example.core.database.InvoiceStatus
import com.example.core.database.InvoiceType
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun DashboardScreen(
    state: FactoraUiState,
    onCreateInvoice: (String) -> Unit,
    onNavigateProducts: () -> Unit,
    onNavigateReports: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateInventory: () -> Unit,
    onNavigateAccounting: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateSettings: () -> Unit,
    onOpenInvoiceDetail: (Long) -> Unit,
    onSwitchBusiness: (Long) -> Unit,
    onSwitchStore: (Long?) -> Unit,
    onAddBusiness: (name: String, owner: String, phone: String, address: String, type: BusinessType, currency: String) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val currency = state.activeBusiness?.currency ?: state.settings.currency
    val useFa = state.settings.usePersianDigits
    var showBusinessSheet by remember { mutableStateOf(false) }
    var showNewBizDialog by remember { mutableStateOf(false) }

    // 7-day real sales trend from actual Room database records
    val weeklyPoints = remember(state.invoices) {
        (6 downTo 0).map { daysAgo ->
            val start = JalaliDateUtils.daysAgoMillis(daysAgo)
            val end = start + 86_400_000L
            val dayTotal = state.invoices
                .filter {
                    it.status != InvoiceStatus.CANCELLED.name &&
                        it.status != InvoiceStatus.DRAFT.name &&
                        (it.type == InvoiceType.SALES.name || it.type == InvoiceType.SERVICE.name) &&
                        it.issuedAt in start until end
                }
                .fold(BigDecimal.ZERO) { acc, inv -> acc + inv.totalAmount }
            ChartDataPoint(
                label = JalaliDateUtils.shortWeekdayLabel(start),
                value = dayTotal,
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp),
    ) {
        // Brand Royal Blue Curved Header (matches Factora mockup)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(semantic.headerGradientStart, semantic.headerGradientEnd)
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Brand badge + name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showBusinessSheet = true }
                            .padding(end = 6.dp)
                            .testTag("dashboard_business_switcher"),
                    ) {
                        val previewLogo = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.ic_factora_launcher_1798833998135)
                        } else null
                        AsyncImage(
                            model = R.drawable.ic_factora_launcher_1798833998135,
                            contentDescription = "فاکتورا",
                            placeholder = previewLogo,
                            error = previewLogo,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "فاکتورا",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "تغییر کسب‌وکار",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = state.activeBusiness?.name ?: "Factora",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Bell + Profile/Settings
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (state.unreadNotificationCount > 0) {
                                        Badge(containerColor = Color(0xFFFF4D4F)) {
                                            Text(
                                                text = state.unreadNotificationCount.formatFa(useFa),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "اعلان‌ها",
                                    tint = Color.White,
                                )
                            }
                        }
                        IconButton(
                            onClick = onNavigateSettings,
                            modifier = Modifier.testTag("dashboard_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "پروفایل و تنظیمات",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }

        // Welcome Banner Card with 3D Storefront Illustration
        item {
            Spacer(modifier = Modifier.height(14.dp))
            val previewStore = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_store_welcome_1798833999483)
            } else null

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "خوش آمدید!",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = state.activeStore?.name?.let { "${state.activeBusiness?.name} • $it" }
                                ?: (state.activeBusiness?.ownerName?.ifBlank { state.activeBusiness.name } ?: "کسب‌وکار شما"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = JalaliDateUtils.formatTodayWithWeekday(usePersianDigits = useFa),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    AsyncImage(
                        model = R.drawable.img_store_welcome_1798833999483,
                        contentDescription = "تصویر فروشگاه",
                        placeholder = previewStore,
                        error = previewStore,
                        modifier = Modifier
                            .width(108.dp)
                            .height(84.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }

        // Low stock alert banner if any
        if (state.metrics.lowStockCount > 0) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateInventory),
                    color = semantic.warningContainer,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = semantic.warning,
                        )
                        Text(
                            text = "${state.metrics.lowStockCount.formatFa(useFa)} کالا در آستانه اتمام موجودی است",
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.warning,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "مشاهده",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = semantic.warning,
                        )
                    }
                }
            }
        }

        // 2x2 Signature Quick Action Pastel Cards
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        title = "فاکتور جدید",
                        icon = Icons.Default.ReceiptLong,
                        accent = semantic.success,
                        container = semantic.successContainer,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_new_invoice",
                        onClick = { onCreateInvoice(InvoiceType.SALES.name) },
                    )
                    QuickActionTile(
                        title = "مدیریت کالاها",
                        icon = Icons.Default.Inventory2,
                        accent = semantic.info,
                        container = semantic.infoContainer,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_products",
                        onClick = onNavigateProducts,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        title = "گزارش‌ها",
                        icon = Icons.Default.BarChart,
                        accent = semantic.purple,
                        container = semantic.purpleContainer,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_reports",
                        onClick = onNavigateReports,
                    )
                    QuickActionTile(
                        title = "مشتریان",
                        icon = Icons.Default.Groups,
                        accent = semantic.warning,
                        container = semantic.warningContainer,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_customers",
                        onClick = onNavigateCustomers,
                    )
                }

                // Secondary quick pills (Record Purchase, Record Expense, Inventory)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { onCreateInvoice(InvoiceType.PURCHASE.name) },
                        label = { Text("ثبت خرید") },
                        leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp),
                    )
                    AssistChip(
                        onClick = onNavigateAccounting,
                        label = { Text("ثبت هزینه") },
                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp),
                    )
                    AssistChip(
                        onClick = onNavigateInventory,
                        label = { Text("مدیریت انبار") },
                        leadingIcon = { Icon(Icons.Default.Warehouse, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }

        // Today's Summary 3-column pastel KPI cards
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(
                title = "خلاصه امروز",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TodayKpiPill(
                    title = "فروش امروز",
                    value = MoneyFormatter.formatCompact(state.metrics.todaySales, useFa),
                    unit = currency,
                    icon = Icons.Default.ShoppingBag,
                    accent = semantic.success,
                    container = semantic.successContainer,
                    modifier = Modifier.weight(1f),
                )
                TodayKpiPill(
                    title = "تعداد فاکتور",
                    value = state.metrics.todayInvoiceCount.formatFa(useFa),
                    unit = "عدد",
                    icon = Icons.Default.Description,
                    accent = semantic.info,
                    container = semantic.infoContainer,
                    modifier = Modifier.weight(1f),
                )
                TodayKpiPill(
                    title = "سود تقریبی",
                    value = MoneyFormatter.formatCompact(state.metrics.todayProfit, useFa),
                    unit = currency,
                    icon = Icons.Default.MonetizationOn,
                    accent = semantic.purple,
                    container = semantic.purpleContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Total Financial Overview grid (real DB totals)
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(
                title = "نمای کلی مالی",
                icon = Icons.Default.AccountBalance,
                actionText = "حسابداری",
                onActionClick = onNavigateAccounting,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinancialCard(
                        title = "کل فروش",
                        value = MoneyFormatter.format(state.metrics.totalSales, currency, useFa),
                        icon = Icons.Default.PointOfSale,
                        accentColor = semantic.success,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    FinancialCard(
                        title = "کل خرید",
                        value = MoneyFormatter.format(state.metrics.totalPurchases, currency, useFa),
                        icon = Icons.Default.ShoppingCart,
                        accentColor = semantic.info,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinancialCard(
                        title = "کل هزینه‌ها",
                        value = MoneyFormatter.format(state.metrics.totalExpenses, currency, useFa),
                        icon = Icons.Default.MoneyOff,
                        accentColor = semantic.warning,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    FinancialCard(
                        title = "سود خالص",
                        value = MoneyFormatter.format(state.metrics.netProfit, currency, useFa),
                        icon = Icons.Default.Savings,
                        accentColor = if (state.metrics.netProfit.signum() >= 0) semantic.purple else semantic.danger,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinancialCard(
                        title = "طلب‌ها (دریافتنی)",
                        value = MoneyFormatter.format(state.metrics.receivables, currency, useFa),
                        icon = Icons.Default.CallReceived,
                        accentColor = semantic.success,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                    FinancialCard(
                        title = "بدهی‌ها (پرداختنی)",
                        value = MoneyFormatter.format(state.metrics.payables, currency, useFa),
                        icon = Icons.Default.CallMade,
                        accentColor = semantic.danger,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Weekly Sales Trend Chart (live from Room!)
        item {
            Spacer(modifier = Modifier.height(18.dp))
            FactoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                SectionHeader(
                    title = "روند فروش ۷ روز اخیر",
                    icon = Icons.Default.ShowChart,
                    actionText = "گزارش کامل",
                    onActionClick = onNavigateReports,
                )
                Spacer(modifier = Modifier.height(10.dp))
                SmoothLineAreaChart(
                    points = weeklyPoints,
                    lineColor = MaterialTheme.colorScheme.primary,
                    currency = currency,
                    usePersianDigits = useFa,
                )
            }
        }

        // Recent Activity
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(
                title = "فعالیت‌های اخیر",
                icon = Icons.Default.History,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (state.invoices.isEmpty() && state.expenses.isEmpty()) {
            item {
                FactoraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    EmptyState(
                        title = "هنوز فعالیتی ثبت نشده است",
                        subtitle = "با ثبت اولین محصول یا فاکتور، آمار و فعالیت‌های زنده اینجا نمایش داده می‌شوند.",
                        icon = Icons.Default.ReceiptLong,
                        actionText = "ثبت اولین فاکتور",
                        onAction = { onCreateInvoice(InvoiceType.SALES.name) },
                    )
                }
            }
        } else {
            items(state.invoices.take(5), key = { "inv_${it.id}" }) { inv ->
                val type = runCatching { InvoiceType.valueOf(inv.type) }.getOrDefault(InvoiceType.SALES)
                val status = runCatching { InvoiceStatus.valueOf(inv.status) }.getOrDefault(InvoiceStatus.PENDING)
                val (chipTextColor, chipBg) = when (status) {
                    InvoiceStatus.PAID -> semantic.success to semantic.successContainer
                    InvoiceStatus.PARTIALLY_PAID -> semantic.warning to semantic.warningContainer
                    InvoiceStatus.OVERDUE, InvoiceStatus.CANCELLED -> semantic.danger to semantic.dangerContainer
                    else -> semantic.info to semantic.infoContainer
                }
                FactoraCard(
                    onClick = { onOpenInvoiceDetail(inv.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(semantic.infoContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = semantic.info,
                                )
                            }
                            Column {
                                Text(
                                    text = "${type.shortFa} #${inv.invoiceNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${inv.customerName} • ${JalaliDateUtils.fromMillis(inv.issuedAt).formatDayMonth(useFa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoneyFormatter.format(inv.totalAmount, currency, useFa),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusChip(label = status.labelFa, textColor = chipTextColor, backgroundColor = chipBg)
                        }
                    }
                }
            }
        }
    }

    if (showBusinessSheet) {
        BusinessSwitcherSheet(
            state = state,
            onDismiss = { showBusinessSheet = false },
            onSelectBusiness = {
                onSwitchBusiness(it)
                showBusinessSheet = false
            },
            onSelectStore = {
                onSwitchStore(it)
                showBusinessSheet = false
            },
            onAddBusinessClick = {
                showBusinessSheet = false
                showNewBizDialog = true
            },
        )
    }

    if (showNewBizDialog) {
        NewBusinessDialog(
            onDismiss = { showNewBizDialog = false },
            onCreate = { name, owner, phone, address, type, curr ->
                onAddBusiness(name, owner, phone, address, type, curr)
                showNewBizDialog = false
            },
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Surface(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = container,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TodayKpiPill(
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = container,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessSwitcherSheet(
    state: FactoraUiState,
    onDismiss: () -> Unit,
    onSelectBusiness: (Long) -> Unit,
    onSelectStore: (Long?) -> Unit,
    onAddBusinessClick: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "کسب‌وکارها و شعب",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            state.businesses.forEach { biz ->
                val active = biz.id == state.activeBusiness?.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectBusiness(biz.id) },
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(biz.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                runCatching { BusinessType.valueOf(biz.businessType).labelFa }.getOrDefault(""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (active) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (state.stores.size > 1) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("فیلتر شعبه فعال", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.activeStore == null,
                        onClick = { onSelectStore(null) },
                        label = { Text("همه شعب (تجمیعی)") },
                    )
                    state.stores.forEach { store ->
                        FilterChip(
                            selected = state.activeStore?.id == store.id,
                            onClick = { onSelectStore(store.id) },
                            label = { Text(store.name) },
                        )
                    }
                }
            }

            PrimaryButton(
                text = "افزودن کسب‌وکار جدید",
                onClick = onAddBusinessClick,
                leadingIcon = Icons.Default.AddBusiness,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NewBusinessDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, BusinessType, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(BusinessType.RETAIL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن کسب‌وکار جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کسب‌وکار *") }, singleLine = true)
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("نام مدیر") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BusinessType.RETAIL, BusinessType.WHOLESALE, BusinessType.FACTORY).forEach { t ->
                        FilterChip(selected = t == type, onClick = { type = t }, label = { Text(t.labelFa) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, owner, phone, "", type, "تومان") }
            ) { Text("ایجاد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
