package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.common.JalaliDateUtils
import com.example.core.database.BusinessEntity
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens
import com.example.ui.theme.ThemeMode
import java.math.BigDecimal

@Composable
fun SettingsScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit,
    onPersianDigitsChange: (Boolean) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onTaxConfigChange: (Boolean, String) -> Unit,
    onAllowNegativeStockChange: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onBackup: () -> Unit,
    onSync: () -> Unit,
    onUpdateBusiness: (BusinessEntity) -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val settings = state.settings
    var showThemeDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showBizDialog by remember { mutableStateOf(false) }
    var showTaxDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FactoraTopBar(
            title = "تنظیمات",
            onBack = onBack,
            trailingIcon = Icons.Default.Settings,
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // App Identity Card (matches Factora Settings mockup!)
            item {
                FactoraCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_factora_launcher_1798833998135) else null
                        AsyncImage(
                            model = R.drawable.ic_factora_launcher_1798833998135,
                            contentDescription = "فاکتورا",
                            placeholder = previewLogo,
                            error = previewLogo,
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Text("فاکتورا | Factora", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("نسخه ۱.۰.۰ — ${state.activeBusiness?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("«همه کسب‌وکارت، یک‌جا»", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                FactoraCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Default.Business,
                        title = "پروفایل کسب‌وکار",
                        value = state.activeBusiness?.name ?: "-",
                        onClick = { showBizDialog = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.DarkMode,
                        title = "ظاهر برنامه",
                        value = when (settings.themeMode) {
                            ThemeMode.LIGHT -> "حالت روشن"
                            ThemeMode.DARK -> "حالت تاریک"
                            ThemeMode.SYSTEM -> "پیش‌فرض سیستم"
                        },
                        onClick = { showThemeDialog = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Language,
                        title = "زبان و جهت نمایش",
                        value = if (settings.languageCode == "fa") "فارسی (RTL)" else "English (LTR)",
                        onClick = { onLanguageChange(if (settings.languageCode == "fa") "en" else "fa") },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.Pin,
                        title = "ارقام فارسی",
                        checked = settings.usePersianDigits,
                        onCheckedChange = onPersianDigitsChange,
                    )
                }
            }

            item {
                FactoraCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Default.AttachMoney,
                        title = "واحد پول",
                        value = settings.currency,
                        onClick = { showCurrencyDialog = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Percent,
                        title = "مالیات بر ارزش افزوده",
                        value = if (settings.defaultTaxEnabled) "فعال (${settings.defaultTaxRate}%)" else "غیرفعال",
                        onClick = { showTaxDialog = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.Inventory,
                        title = "اجازه فروش با موجودی منفی",
                        checked = settings.allowNegativeStock,
                        onCheckedChange = onAllowNegativeStockChange,
                    )
                }
            }

            item {
                FactoraCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    SettingsRow(
                        icon = Icons.Default.Security,
                        title = "امنیت و رمز عبور (PIN)",
                        value = if (settings.pinEnabled) "فعال" else "غیرفعال",
                        onClick = { showPinDialog = true },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Backup,
                        title = "تهیه نسخه پشتیبان محلی",
                        value = if (settings.lastBackupAt > 0L) JalaliDateUtils.fromMillis(settings.lastBackupAt).formatText(settings.usePersianDigits) else "انجام نشده",
                        onClick = onBackup,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Sync,
                        title = "همگام‌سازی ابری (آماده اتصال)",
                        value = settings.syncStatus,
                        onClick = onSync,
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("انتخاب ظاهر برنامه") },
            text = {
                Column {
                    listOf(
                        ThemeMode.LIGHT to "حالت روشن",
                        ThemeMode.DARK to "حالت تاریک",
                        ThemeMode.SYSTEM to "پیروی از سیستم",
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onThemeChange(mode); showThemeDialog = false }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = settings.themeMode == mode, onClick = { onThemeChange(mode); showThemeDialog = false })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("بستن") } },
        )
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("واحد پول") },
            text = {
                Column {
                    listOf("تومان", "ریال", "دلار", "یورو").forEach { curr ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onCurrencyChange(curr)
                                state.activeBusiness?.let { onUpdateBusiness(it.copy(currency = curr)) }
                                showCurrencyDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = settings.currency == curr, onClick = { onCurrencyChange(curr); showCurrencyDialog = false })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(curr)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCurrencyDialog = false }) { Text("بستن") } },
        )
    }

    if (showTaxDialog) {
        var enabled by remember { mutableStateOf(settings.defaultTaxEnabled) }
        var rate by remember { mutableStateOf(settings.defaultTaxRate) }
        AlertDialog(
            onDismissRequest = { showTaxDialog = false },
            title = { Text("تنظیمات مالیات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("فعال بودن مالیات پیش‌فرض")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("درصد مالیات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onTaxConfigChange(enabled, rate)
                    state.activeBusiness?.let { onUpdateBusiness(it.copy(taxRatePercent = rate.toBigDecimalOrNull() ?: BigDecimal("9"))) }
                    showTaxDialog = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showTaxDialog = false }) { Text("انصراف") } },
        )
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("مدیریت رمز عبور (PIN)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 8) newPin = it },
                        label = { Text("رمز ۴ تا ۸ رقمی جدید") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                    if (settings.pinEnabled) {
                        TextButton(onClick = { onDisablePin(); showPinDialog = false }) {
                            Text("غیرفعال کردن رمز عبور", color = semantic.danger)
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = newPin.length >= 4, onClick = { onSetPin(newPin); showPinDialog = false }) { Text("فعال‌سازی") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("انصراف") } },
        )
    }

    if (showBizDialog && state.activeBusiness != null) {
        val biz = state.activeBusiness
        var name by remember { mutableStateOf(biz.name) }
        var owner by remember { mutableStateOf(biz.ownerName) }
        var phone by remember { mutableStateOf(biz.phone) }
        var addr by remember { mutableStateOf(biz.address) }
        var prefix by remember { mutableStateOf(biz.invoicePrefix) }
        AlertDialog(
            onDismissRequest = { showBizDialog = false },
            title = { Text("ویرایش پروفایل کسب‌وکار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کسب‌وکار") }, singleLine = true)
                    OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("نام مدیر") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن") }, singleLine = true)
                    OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("نشانی") }, maxLines = 2)
                    OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("پیشوند شماره فاکتور") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onUpdateBusiness(biz.copy(name = name.trim(), ownerName = owner.trim(), phone = phone.trim(), address = addr.trim(), invoicePrefix = prefix.trim().ifBlank { "FCT" }))
                    showBizDialog = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showBizDialog = false }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
