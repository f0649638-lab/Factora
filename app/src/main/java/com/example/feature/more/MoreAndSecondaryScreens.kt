package com.example.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.JalaliDateUtils
import com.example.core.designsystem.*
import com.example.feature.FactoraUiState
import com.example.ui.theme.FactoraThemeTokens

@Composable
fun MoreScreen(
    state: FactoraUiState,
    onCustomers: () -> Unit,
    onInventory: () -> Unit,
    onStores: () -> Unit,
    onFactories: () -> Unit,
    onAccounting: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit,
) {
    val semantic = FactoraThemeTokens.semantic
    val items = listOf(
        MoreMenuEntry("مشتریان (CRM)", "مدیریت حساب، سوابق خرید و بدهی مشتریان", Icons.Default.Groups, semantic.warning, semantic.warningContainer, onCustomers, "more_customers"),
        MoreMenuEntry("مدیریت انبار", "چند انباره، ورود، خروج، انتقال و هشدار کمبود", Icons.Default.Warehouse, semantic.info, semantic.infoContainer, onInventory, "more_inventory"),
        MoreMenuEntry("فروشگاه‌ها و شعب", "مدیریت شعب و گزارش تجمیعی", Icons.Default.Storefront, semantic.success, semantic.successContainer, onStores, "more_stores"),
        MoreMenuEntry("کارخانه و تولید", "مواد اولیه، دستورات تولید و بهای تمام‌شده", Icons.Default.Factory, semantic.purple, semantic.purpleContainer, onFactories, "more_factories"),
        MoreMenuEntry("حسابداری و امور مالی", "صندوق‌ها، بانک‌ها، هزینه‌ها و دفتر تراکنش", Icons.Default.AccountBalance, semantic.info, semantic.infoContainer, onAccounting, "more_accounting"),
        MoreMenuEntry("اعلان‌ها و هشدارها", "${state.unreadNotificationCount} اعلان خوانده‌نشده", Icons.Default.Notifications, semantic.danger, semantic.dangerContainer, onNotifications, "more_notifications"),
        MoreMenuEntry("تنظیمات و امنیت", "ظاهر، زبان، رمز عبور، مالیات و پشتیبان‌گیری", Icons.Default.Settings, semantic.info, semantic.infoContainer, onSettings, "more_settings"),
        MoreMenuEntry("راهنما و پشتیبانی", "آشنایی با امکانات و کلیدهای فاکتورا", Icons.Default.HelpOutline, semantic.success, semantic.successContainer, onHelp, "more_help"),
    )

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FactoraTopBar(
            title = "امکانات بیشتر",
            subtitle = state.activeBusiness?.name ?: "فاکتورا | Factora",
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items) { entry ->
                FactoraCard(
                    onClick = entry.onClick,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag(entry.tag),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(entry.container),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(entry.icon, contentDescription = null, tint = entry.accent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class MoreMenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val container: Color,
    val onClick: () -> Unit,
    val tag: String,
)

@Composable
fun NotificationsScreen(
    state: FactoraUiState,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onClearAll: () -> Unit,
) {
    val useFa = state.settings.usePersianDigits
    val semantic = FactoraThemeTokens.semantic
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FactoraTopBar(
            title = "اعلان‌ها و هشدارها",
            onBack = onBack,
            trailingIcon = Icons.Default.DoneAll,
            trailingContentDescription = "علامت‌گذاری همه به‌عنوان خوانده‌شده",
            onTrailingClick = onMarkAllRead,
        )
        if (state.notifications.isEmpty()) {
            EmptyState(
                title = "اعلانی وجود ندارد",
                subtitle = "هشدارهای کمبود موجودی، پرداخت‌ها، تولید و پشتیبان‌گیری اینجا نمایش داده می‌شوند.",
                icon = Icons.Default.NotificationsNone,
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onClearAll) { Text("پاک کردن همه", color = semantic.danger) }
                    }
                }
                items(state.notifications, key = { it.id }) { n ->
                    FactoraCard(
                        containerColor = if (n.isRead) MaterialTheme.colorScheme.surface else semantic.infoContainer.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(n.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(JalaliDateUtils.fromMillis(n.createdAt).formatText(useFa), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FactoraTopBar(title = "راهنما و درباره فاکتورا", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                FactoraCard {
                    Text("فاکتورا | Factora", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("همه کسب‌وکارت، یک‌جا", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "این اپلیکیشن به‌صورت کاملاً آفلاین‌محور طراحی شده است؛ تمامی فاکتورها، کالاها، مشتریان، انبار، حسابداری و دستورات تولید با دقت کامل عددی (BigDecimal) در پایگاه داده محلی ذخیره می‌شوند.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            item {
                FactoraCard {
                    Text("راهنمای سریع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("۱. ابتدا کالاها یا خدمات خود را در بخش «محصولات» تعریف کنید.", style = MaterialTheme.typography.bodyMedium)
                    Text("۲. از دکمه «فاکتور جدید» در خانه یا تب فاکتورها، فروش یا خرید ثبت کنید.", style = MaterialTheme.typography.bodyMedium)
                    Text("۳. در صفحه جزئیات فاکتور، با یک لمس خروجی PDF فارسی بگیرید و به اشتراک بگذارید.", style = MaterialTheme.typography.bodyMedium)
                    Text("۴. برای امنیت بیشتر، از بخش تنظیمات رمز عبور (PIN) برنامه را فعال کنید.", style = MaterialTheme.typography.bodyMedium)
                    Text("۵. مرتباً از بخش تنظیمات نسخه پشتیبان محلی تهیه کنید.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
