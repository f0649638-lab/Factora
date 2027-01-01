package com.example.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.MoneyFormatter
import com.example.core.database.BusinessType
import com.example.core.designsystem.PrimaryButton
import com.example.core.designsystem.SecondaryButton
import com.example.ui.theme.FactoraThemeTokens
import java.math.BigDecimal

@Composable
fun OnboardingScreen(
    onFinish: (
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        businessType: BusinessType,
        currency: String,
        taxRate: BigDecimal,
    ) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedType by remember { mutableStateOf(BusinessType.RETAIL) }
    var businessName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("تومان") }
    var taxRateInput by remember { mutableStateOf("9") }
    var nameError by remember { mutableStateOf<String?>(null) }

    val semantic = FactoraThemeTokens.semantic

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // Step progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(6) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(
                            if (idx <= step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = step, label = "onboarding_step") { current ->
                when (current) {
                    0 -> IntroStepCard(
                        title = "به فاکتورا خوش آمدید",
                        subtitle = "Factora — مدیریت حرفه‌ای کسب‌وکار شما",
                        description = "همه کسب‌وکارت، یک‌جا! از صدور فاکتورهای حرفه‌ای PDF تا مدیریت انبار، فروشگاه‌ها، کارخانه، مشتریان و حسابداری کاملاً آفلاین و امن.",
                        icon = null,
                        showLogo = true,
                        accentColor = MaterialTheme.colorScheme.primary,
                        bgColor = semantic.infoContainer,
                    )
                    1 -> IntroStepCard(
                        title = "مدیریت هوشمند کسب‌وکار",
                        subtitle = "داشبورد زنده و گزارش‌های دقیق مالی",
                        description = "فروش روزانه، سود خالص، بدهی و طلب مشتریان و موجودی کالاها را با نمودارهای شفاف و محاسبات دقیق ریالی در یک نگاه ببینید.",
                        icon = Icons.Default.DashboardCustomize,
                        accentColor = semantic.info,
                        bgColor = semantic.infoContainer,
                    )
                    2 -> IntroStepCard(
                        title = "صدور سریع فاکتور حرفه‌ای",
                        subtitle = "۵ نوع فاکتور با خروجی PDF فارسی",
                        description = "فاکتور فروش، خرید، پیش‌فاکتور، مرجوعی و خدمات بسازید. تخفیف، مالیات، پرداخت جزئی و وضعیت تسویه به‌صورت خودکار محاسبه می‌شوند.",
                        icon = Icons.Default.ReceiptLong,
                        accentColor = semantic.success,
                        bgColor = semantic.successContainer,
                    )
                    3 -> IntroStepCard(
                        title = "کنترل کامل انبار و تولید",
                        subtitle = "چند انباره، چند فروشگاهی و کارخانه",
                        description = "ورود، خروج، انتقال و اصلاح موجودی با تاریخچه قابل ردیابی. هشدار کمبود کالا و مدیریت دستورات تولید و مصرف مواد اولیه.",
                        icon = Icons.Default.Inventory2,
                        accentColor = semantic.purple,
                        bgColor = semantic.purpleContainer,
                    )
                    4 -> BusinessTypeStep(
                        selected = selectedType,
                        onSelect = { selectedType = it },
                    )
                    else -> BusinessProfileStep(
                        businessName = businessName,
                        onBusinessNameChange = {
                            businessName = it
                            if (it.isNotBlank()) nameError = null
                        },
                        nameError = nameError,
                        ownerName = ownerName,
                        onOwnerNameChange = { ownerName = it },
                        phone = phone,
                        onPhoneChange = { phone = it },
                        address = address,
                        onAddressChange = { address = it },
                        currency = currency,
                        onCurrencyChange = { currency = it },
                        taxRate = taxRateInput,
                        onTaxRateChange = { taxRateInput = it },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                SecondaryButton(
                    text = "قبلی",
                    onClick = { step-- },
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                    modifier = Modifier.weight(0.4f),
                    testTag = "onboarding_prev_button",
                )
            } else {
                TextButton(
                    onClick = { step = 4 },
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text("رد شدن")
                }
            }

            PrimaryButton(
                text = if (step == 5) "شروع کار با فاکتورا" else "ادامه",
                onClick = {
                    if (step < 5) {
                        step++
                    } else {
                        if (businessName.isBlank()) {
                            nameError = "نام کسب‌وکار الزامی است"
                        } else {
                            val tax = MoneyFormatter.parseDecimal(taxRateInput)?.coerceAtLeast(BigDecimal.ZERO)
                                ?: BigDecimal("9")
                            onFinish(
                                businessName.trim(),
                                ownerName.trim().ifBlank { "مدیر کسب‌وکار" },
                                phone.trim(),
                                address.trim(),
                                selectedType,
                                currency,
                                tax,
                            )
                        }
                    }
                },
                leadingIcon = if (step == 5) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier.weight(if (step > 0) 0.6f else 1f),
                testTag = "onboarding_next_button",
            )
        }
    }
}

@Composable
private fun IntroStepCard(
    title: String,
    subtitle: String,
    description: String,
    icon: ImageVector?,
    accentColor: Color,
    bgColor: Color,
    showLogo: Boolean = false,
) {
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_factora_launcher_1798833998135) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (showLogo) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                        )
                    )
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.ic_factora_launcher_1798833998135,
                    contentDescription = "لوگوی فاکتورا",
                    placeholder = previewLogo,
                    error = previewLogo,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
        } else if (icon != null) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(64.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun BusinessTypeStep(
    selected: BusinessType,
    onSelect: (BusinessType) -> Unit,
) {
    val icons = mapOf(
        BusinessType.RETAIL to Icons.Default.Storefront,
        BusinessType.WHOLESALE to Icons.Default.Warehouse,
        BusinessType.FACTORY to Icons.Default.Factory,
        BusinessType.COMPANY to Icons.Default.Business,
        BusinessType.WORKSHOP to Icons.Default.Handyman,
        BusinessType.DISTRIBUTOR to Icons.Default.LocalShipping,
        BusinessType.OTHER to Icons.Default.Category,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "نوع کسب‌وکار خود را انتخاب کنید",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "ساختار پیش‌فرض فروشگاه، انبار و دسته‌بندی‌ها متناسب با کسب‌وکار شما آماده می‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(BusinessType.entries) { type ->
                val isSelected = type == selected
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(type) }
                        .testTag("business_type_${type.name}"),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icons[type] ?: Icons.Default.Business,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = type.labelFa,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessProfileStep(
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    nameError: String?,
    ownerName: String,
    onOwnerNameChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    currency: String,
    onCurrencyChange: (String) -> Unit,
    taxRate: String,
    onTaxRateChange: (String) -> Unit,
) {
    val currencies = listOf("تومان", "ریال", "دلار", "یورو")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "اطلاعات کسب‌وکار شما",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "این اطلاعات در فاکتورهای PDF و گزارش‌ها نمایش داده می‌شود.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            label = { Text("نام کسب‌وکار / فروشگاه *") },
            leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_business_name"),
        )

        OutlinedTextField(
            value = ownerName,
            onValueChange = onOwnerNameChange,
            label = { Text("نام مالک / مدیر") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = { Text("شماره تماس") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = address,
            onValueChange = onAddressChange,
            label = { Text("نشانی کسب‌وکار") },
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
            maxLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = "واحد پول پیش‌فرض",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            currencies.forEach { curr ->
                val active = curr == currency
                FilterChip(
                    selected = active,
                    onClick = { onCurrencyChange(curr) },
                    label = { Text(curr) },
                    shape = RoundedCornerShape(50.dp),
                )
            }
        }

        OutlinedTextField(
            value = taxRate,
            onValueChange = onTaxRateChange,
            label = { Text("نرخ مالیات پیش‌فرض (درصد)") },
            leadingIcon = { Icon(Icons.Default.Percent, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
