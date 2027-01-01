package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.factoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "factora_settings")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val activeBusinessId: Long = 0L,
    val activeStoreId: Long? = null,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val languageCode: String = "fa",
    val usePersianDigits: Boolean = true,
    val currency: String = "تومان",
    val defaultTaxEnabled: Boolean = true,
    val defaultTaxRate: String = "9",
    val allowNegativeStock: Boolean = false,
    val notifyLowStock: Boolean = true,
    val notifyOverdueInvoices: Boolean = true,
    val notifyPayments: Boolean = true,
    val notifyProduction: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val lastBackupAt: Long = 0L,
    val lastSyncAt: Long = 0L,
    val syncStatus: String = "آفلاین (آماده همگام‌سازی)",
)

class FactoraPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ACTIVE_BUSINESS_ID = longPreferencesKey("active_business_id")
        val ACTIVE_STORE_ID = longPreferencesKey("active_store_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val CURRENCY = stringPreferencesKey("currency")
        val DEFAULT_TAX_ENABLED = booleanPreferencesKey("default_tax_enabled")
        val DEFAULT_TAX_RATE = stringPreferencesKey("default_tax_rate")
        val ALLOW_NEGATIVE_STOCK = booleanPreferencesKey("allow_negative_stock")
        val NOTIFY_LOW_STOCK = booleanPreferencesKey("notify_low_stock")
        val NOTIFY_OVERDUE = booleanPreferencesKey("notify_overdue")
        val NOTIFY_PAYMENTS = booleanPreferencesKey("notify_payments")
        val NOTIFY_PRODUCTION = booleanPreferencesKey("notify_production")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val SYNC_STATUS = stringPreferencesKey("sync_status")
    }

    val settingsFlow: Flow<UserSettings> = context.factoraDataStore.data.map { prefs ->
        val storeId = prefs[Keys.ACTIVE_STORE_ID] ?: -1L
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            activeBusinessId = prefs[Keys.ACTIVE_BUSINESS_ID] ?: 0L,
            activeStoreId = if (storeId > 0L) storeId else null,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            languageCode = prefs[Keys.LANGUAGE] ?: "fa",
            usePersianDigits = prefs[Keys.PERSIAN_DIGITS] ?: true,
            currency = prefs[Keys.CURRENCY] ?: "تومان",
            defaultTaxEnabled = prefs[Keys.DEFAULT_TAX_ENABLED] ?: true,
            defaultTaxRate = prefs[Keys.DEFAULT_TAX_RATE] ?: "9",
            allowNegativeStock = prefs[Keys.ALLOW_NEGATIVE_STOCK] ?: false,
            notifyLowStock = prefs[Keys.NOTIFY_LOW_STOCK] ?: true,
            notifyOverdueInvoices = prefs[Keys.NOTIFY_OVERDUE] ?: true,
            notifyPayments = prefs[Keys.NOTIFY_PAYMENTS] ?: true,
            notifyProduction = prefs[Keys.NOTIFY_PRODUCTION] ?: true,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            syncStatus = prefs[Keys.SYNC_STATUS] ?: "آفلاین (ذخیره محلی ایمن)",
        )
    }

    suspend fun setOnboardingCompleted(businessId: Long) {
        context.factoraDataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = true
            it[Keys.ACTIVE_BUSINESS_ID] = businessId
            it[Keys.ACTIVE_STORE_ID] = -1L
        }
    }

    suspend fun setActiveBusiness(businessId: Long) {
        context.factoraDataStore.edit {
            it[Keys.ACTIVE_BUSINESS_ID] = businessId
            it[Keys.ACTIVE_STORE_ID] = -1L
        }
    }

    suspend fun setActiveStore(storeId: Long?) {
        context.factoraDataStore.edit {
            it[Keys.ACTIVE_STORE_ID] = storeId ?: -1L
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.factoraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(code: String) {
        context.factoraDataStore.edit {
            it[Keys.LANGUAGE] = code
            it[Keys.PERSIAN_DIGITS] = code == "fa"
        }
    }

    suspend fun setPersianDigits(enabled: Boolean) {
        context.factoraDataStore.edit { it[Keys.PERSIAN_DIGITS] = enabled }
    }

    suspend fun setCurrency(currency: String) {
        context.factoraDataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setTaxConfig(enabled: Boolean, rate: String) {
        context.factoraDataStore.edit {
            it[Keys.DEFAULT_TAX_ENABLED] = enabled
            it[Keys.DEFAULT_TAX_RATE] = rate
        }
    }

    suspend fun setAllowNegativeStock(allow: Boolean) {
        context.factoraDataStore.edit { it[Keys.ALLOW_NEGATIVE_STOCK] = allow }
    }

    suspend fun setNotificationPrefs(lowStock: Boolean, overdue: Boolean, payments: Boolean, production: Boolean) {
        context.factoraDataStore.edit {
            it[Keys.NOTIFY_LOW_STOCK] = lowStock
            it[Keys.NOTIFY_OVERDUE] = overdue
            it[Keys.NOTIFY_PAYMENTS] = payments
            it[Keys.NOTIFY_PRODUCTION] = production
        }
    }

    suspend fun setPin(salt: String, hash: String) {
        context.factoraDataStore.edit {
            it[Keys.PIN_ENABLED] = true
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun disablePin() {
        context.factoraDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.factoraDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun markBackup(timestamp: Long) {
        context.factoraDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    suspend fun updateSyncStatus(status: String, timestamp: Long? = null) {
        context.factoraDataStore.edit {
            it[Keys.SYNC_STATUS] = status
            if (timestamp != null) it[Keys.LAST_SYNC_AT] = timestamp
        }
    }
}
