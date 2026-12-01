package io.appfactory.keepbill.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.keepbill.domain.model.ThemeMode
import io.appfactory.keepbill.domain.model.VaultSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultPrefsStore by preferencesDataStore(name = "keepbill_settings")

class UserPreferencesRepository(
    private val context: Context,
) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val currencyKey = stringPreferencesKey("default_currency")
    private val alerts30dKey = booleanPreferencesKey("alerts_30d")
    private val alerts7dKey = booleanPreferencesKey("alerts_7d")
    private val hapticsKey = booleanPreferencesKey("haptic_feedback")
    private val lastSyncMsKey = longPreferencesKey("last_sync_ms")
    private val lastSyncTargetKey = stringPreferencesKey("last_sync_target")

    val settingsFlow: Flow<VaultSettings> =
        context.vaultPrefsStore.data.map { prefs ->
            VaultSettings(
                themeMode =
                runCatching { ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM),
                dynamicColor = prefs[dynamicColorKey] ?: false,
                defaultCurrency = prefs[currencyKey] ?: "USD",
                alerts30dEnabled = prefs[alerts30dKey] ?: true,
                alerts7dEnabled = prefs[alerts7dKey] ?: true,
                hapticFeedbackEnabled = prefs[hapticsKey] ?: true,
            )
        }

    val lastSyncInfoFlow: Flow<Pair<Long?, String?>> =
        context.vaultPrefsStore.data.map { prefs ->
            prefs[lastSyncMsKey] to prefs[lastSyncTargetKey]
        }

    suspend fun getSettingsSync(): VaultSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultPrefsStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.vaultPrefsStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setDefaultCurrency(currency: String) {
        context.vaultPrefsStore.edit { it[currencyKey] = currency.uppercase() }
    }

    suspend fun setAlerts30d(enabled: Boolean) {
        context.vaultPrefsStore.edit { it[alerts30dKey] = enabled }
    }

    suspend fun setAlerts7d(enabled: Boolean) {
        context.vaultPrefsStore.edit { it[alerts7dKey] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.vaultPrefsStore.edit { it[hapticsKey] = enabled }
    }

    suspend fun recordSyncOutcome(
        syncedAtMs: Long,
        targetLabel: String,
    ) {
        context.vaultPrefsStore.edit {
            it[lastSyncMsKey] = syncedAtMs
            it[lastSyncTargetKey] = targetLabel
        }
    }

    suspend fun clearSyncOutcome() {
        context.vaultPrefsStore.edit {
            it.remove(lastSyncMsKey)
            it.remove(lastSyncTargetKey)
        }
    }
}
