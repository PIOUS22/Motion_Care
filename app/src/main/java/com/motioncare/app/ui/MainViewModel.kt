package com.motioncare.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motioncare.app.data.UsageRepository
import com.motioncare.app.data.db.DailyUsageEntity
import com.motioncare.app.data.db.FocusSessionEntity
import com.motioncare.app.data.settings.AppState
import com.motioncare.app.data.settings.SettingsRepository
import com.motioncare.app.domain.model.PolicyConfig
import com.motioncare.app.platform.PermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val usage: UsageRepository,
    private val permissions: PermissionManager,
) : ViewModel() {

    val appState: StateFlow<AppState?> =
        settings.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val today: StateFlow<DailyUsageEntity> =
        usage.observeToday().stateIn(viewModelScope, SharingStarted.Eagerly, DailyUsageEntity(usage.todayKey()))

    val focusHistory: StateFlow<List<FocusSessionEntity>> =
        usage.focusHistory().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val now: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, System.currentTimeMillis())

    private val _a11y = MutableStateFlow(permissions.isAccessibilityEnabled())
    val accessibilityEnabled: StateFlow<Boolean> = _a11y.asStateFlow()

    fun refreshPermissions() { _a11y.value = permissions.isAccessibilityEnabled() }
    fun openAccessibilitySettings() = permissions.openAccessibilitySettings()
    fun finishOnboarding() { viewModelScope.launch { settings.setOnboardingDone() } }

    fun startFocus(minutes: Int) {
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            usage.startFocus(minutes, start)
            settings.setFocus(start, start + minutes * 60_000L)
        }
    }

    /** Safety exit: a focus session can always be ended from inside the app. */
    fun endFocus() {
        viewModelScope.launch {
            usage.endActiveFocus(System.currentTimeMillis())
            settings.setFocus(0, 0)
        }
    }

    fun updateConfig(f: (PolicyConfig) -> PolicyConfig) { viewModelScope.launch { settings.updateConfig(f) } }
    fun setYoutube(v: Boolean) { viewModelScope.launch { settings.setYoutubeEnabled(v) } }

    fun clearAllData() {
        viewModelScope.launch {
            usage.clearAll()
            settings.setFocus(0, 0)
            settings.setBypassUntil(0)
        }
    }
}
