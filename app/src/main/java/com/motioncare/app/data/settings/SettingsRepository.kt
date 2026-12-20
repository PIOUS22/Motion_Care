package com.motioncare.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.motioncare.app.domain.model.PolicyConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "motion_care_settings")

data class AppState(
    val config: PolicyConfig = PolicyConfig(),
    val focusStartMs: Long = 0,
    val focusEndMs: Long = 0,
    val bypassUntilMs: Long = 0,
    val lastWarningMs: Long = 0,
    val youtubeEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
)

private object K {
    val ALLOW = intPreferencesKey("allowance_min")
    val GRACE = intPreferencesKey("grace_sec")
    val BYPASS_MIN = intPreferencesKey("bypass_min")
    val MAX_BYPASS = intPreferencesKey("max_bypasses")
    val COOLDOWN = intPreferencesKey("cooldown_sec")
    val STRICT = booleanPreferencesKey("strict")
    val FOCUS_START = longPreferencesKey("focus_start")
    val FOCUS_END = longPreferencesKey("focus_end")
    val BYPASS_UNTIL = longPreferencesKey("bypass_until")
    val LAST_WARN = longPreferencesKey("last_warning")
    val YOUTUBE = booleanPreferencesKey("youtube_enabled")
    val ONBOARDED = booleanPreferencesKey("onboarded")
}

private fun Preferences.toConfig(): PolicyConfig {
    val d = PolicyConfig()
    return PolicyConfig(
        dailyAllowanceMin = this[K.ALLOW] ?: d.dailyAllowanceMin,
        graceSec = this[K.GRACE] ?: d.graceSec,
        bypassMin = this[K.BYPASS_MIN] ?: d.bypassMin,
        maxBypassesPerDay = this[K.MAX_BYPASS] ?: d.maxBypassesPerDay,
        cooldownSec = this[K.COOLDOWN] ?: d.cooldownSec,
        strictMode = this[K.STRICT] ?: d.strictMode,
    )
}

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val ds = context.dataStore

    val state: Flow<AppState> = ds.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            AppState(
                config = p.toConfig(),
                focusStartMs = p[K.FOCUS_START] ?: 0,
                focusEndMs = p[K.FOCUS_END] ?: 0,
                bypassUntilMs = p[K.BYPASS_UNTIL] ?: 0,
                lastWarningMs = p[K.LAST_WARN] ?: 0,
                youtubeEnabled = p[K.YOUTUBE] ?: true,
                onboardingDone = p[K.ONBOARDED] ?: false,
            )
        }

    suspend fun updateConfig(f: (PolicyConfig) -> PolicyConfig) {
        ds.edit { p ->
            val c = f(p.toConfig())
            p[K.ALLOW] = c.dailyAllowanceMin
            p[K.GRACE] = c.graceSec
            p[K.BYPASS_MIN] = c.bypassMin
            p[K.MAX_BYPASS] = c.maxBypassesPerDay
            p[K.COOLDOWN] = c.cooldownSec
            p[K.STRICT] = c.strictMode
        }
    }

    suspend fun setYoutubeEnabled(v: Boolean) { ds.edit { it[K.YOUTUBE] = v } }
    suspend fun setOnboardingDone() { ds.edit { it[K.ONBOARDED] = true } }
    suspend fun setFocus(startMs: Long, endMs: Long) {
        ds.edit { it[K.FOCUS_START] = startMs; it[K.FOCUS_END] = endMs }
    }
    suspend fun setBypassUntil(ms: Long) { ds.edit { it[K.BYPASS_UNTIL] = ms } }
    suspend fun setLastWarning(ms: Long) { ds.edit { it[K.LAST_WARN] = ms } }
    suspend fun resetAll() { ds.edit { it.clear() } }
}
