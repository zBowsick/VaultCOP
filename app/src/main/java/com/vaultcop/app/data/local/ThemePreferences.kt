package com.vaultcop.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vaultcop.app.domain.usecase.ThousandsSeparator
import com.vaultcop.app.presentation.theme.CustomTheme
import com.vaultcop.app.presentation.theme.VaultThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

enum class LockGracePeriod(val millis: Long, val label: String) {
    IMMEDIATE(0L, "Inmediato"),
    SEC_15(15_000L, "15 s"),
    MIN_1(60_000L, "1 min")
}

private val Context.dataStore by preferencesDataStore(name = "vaultcop_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_style")
    private val hideBalancesKey = booleanPreferencesKey("hide_balances")
    private val thousandsSeparatorKey = stringPreferencesKey("thousands_separator")
    private val tax4x1000EnabledKey = booleanPreferencesKey("tax_4x1000_enabled")
    private val tax4x1000RecordKey = booleanPreferencesKey("tax_4x1000_record_as_tx")
    private val appLockEnabledKey = booleanPreferencesKey("app_lock_enabled")
    private val biometricEnabledKey = booleanPreferencesKey("biometric_enabled")
    private val lockGraceKey = stringPreferencesKey("lock_grace_period")
    private val pinHashKey = stringPreferencesKey("pin_hash")
    private val customThemesKey = stringPreferencesKey("custom_themes_string")
    private val deletedDefaultsKey = stringPreferencesKey("deleted_defaults_string")

    val themeStyleKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[themeKey] ?: VaultThemeStyle.BANCA_PRIVADA.name
    }

    val customThemes: Flow<List<CustomTheme>> = context.dataStore.data.map { prefs ->
        val raw = prefs[customThemesKey] ?: ""
        if (raw.isBlank()) emptyList()
        else raw.split("||").mapNotNull { CustomTheme.deserialize(it) }
    }

    val deletedDefaults: Flow<Set<VaultThemeStyle>> = context.dataStore.data.map { prefs ->
        val raw = prefs[deletedDefaultsKey] ?: ""
        if (raw.isBlank()) emptySet()
        else raw.split(",").mapNotNull { name ->
            runCatching { VaultThemeStyle.valueOf(name) }.getOrNull()
        }.toSet()
    }

    val hideBalances: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[hideBalancesKey] ?: false
    }

    val thousandsSeparator: Flow<ThousandsSeparator> = context.dataStore.data.map { prefs ->
        val raw = prefs[thousandsSeparatorKey] ?: ThousandsSeparator.DOT.name
        runCatching { ThousandsSeparator.valueOf(raw) }.getOrDefault(ThousandsSeparator.DOT)
    }

    val tax4x1000Enabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[tax4x1000EnabledKey] ?: false
    }

    val tax4x1000RecordAsTransaction: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[tax4x1000RecordKey] ?: true
    }

    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[appLockEnabledKey] ?: false
    }

    val biometricEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[biometricEnabledKey] ?: true
    }

    val lockGracePeriod: Flow<LockGracePeriod> = context.dataStore.data.map { prefs ->
        val raw = prefs[lockGraceKey] ?: LockGracePeriod.IMMEDIATE.name
        runCatching { LockGracePeriod.valueOf(raw) }.getOrDefault(LockGracePeriod.IMMEDIATE)
    }

    val pinHash: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[pinHashKey] ?: ""
    }

    suspend fun setThemeStyle(styleName: String) {
        context.dataStore.edit { it[themeKey] = styleName }
    }

    suspend fun setThemeStyle(style: VaultThemeStyle) {
        context.dataStore.edit { it[themeKey] = style.name }
    }

    suspend fun saveCustomTheme(theme: CustomTheme) {
        context.dataStore.edit { prefs ->
            val raw = prefs[customThemesKey] ?: ""
            val list = if (raw.isBlank()) mutableListOf() else raw.split("||").mapNotNull { CustomTheme.deserialize(it) }.toMutableList()
            val existingIdx = list.indexOfFirst { it.id == theme.id }
            if (existingIdx >= 0) {
                list[existingIdx] = theme
            } else {
                list.add(theme)
            }
            prefs[customThemesKey] = list.joinToString("||") { it.serialize() }
        }
    }

    suspend fun deleteCustomTheme(id: String) {
        context.dataStore.edit { prefs ->
            val raw = prefs[customThemesKey] ?: ""
            if (raw.isNotBlank()) {
                val list = raw.split("||").mapNotNull { CustomTheme.deserialize(it) }.filter { it.id != id }
                prefs[customThemesKey] = list.joinToString("||") { it.serialize() }
            }
        }
    }

    suspend fun hideDefaultStyle(style: VaultThemeStyle) {
        context.dataStore.edit { prefs ->
            val raw = prefs[deletedDefaultsKey] ?: ""
            val set = if (raw.isBlank()) mutableSetOf() else raw.split(",").toMutableSet()
            set.add(style.name)
            prefs[deletedDefaultsKey] = set.joinToString(",")
        }
    }

    suspend fun restoreAllThemes() {
        context.dataStore.edit { prefs ->
            prefs.remove(customThemesKey)
            prefs.remove(deletedDefaultsKey)
            prefs[themeKey] = VaultThemeStyle.BANCA_PRIVADA.name
        }
    }

    suspend fun setHideBalances(hidden: Boolean) {
        context.dataStore.edit { it[hideBalancesKey] = hidden }
    }

    suspend fun setThousandsSeparator(separator: ThousandsSeparator) {
        context.dataStore.edit { it[thousandsSeparatorKey] = separator.name }
    }

    suspend fun setTax4x1000Enabled(enabled: Boolean) {
        context.dataStore.edit { it[tax4x1000EnabledKey] = enabled }
    }

    suspend fun setTax4x1000RecordAsTransaction(record: Boolean) {
        context.dataStore.edit { it[tax4x1000RecordKey] = record }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[appLockEnabledKey] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[biometricEnabledKey] = enabled }
    }

    suspend fun setLockGracePeriod(grace: LockGracePeriod) {
        context.dataStore.edit { it[lockGraceKey] = grace.name }
    }

    suspend fun setPin(pin: String) {
        context.dataStore.edit { it[pinHashKey] = if (pin.isBlank()) "" else hashPin(pin) }
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest("vaultcop:$pin".toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
