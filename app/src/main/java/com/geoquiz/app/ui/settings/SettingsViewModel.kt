package com.geoquiz.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoquiz.app.data.local.preferences.SettingsRepository
import com.geoquiz.app.domain.usecase.ResetAllDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Progress of "Reset all data", shown as a snackbar once finished. */
enum class ResetStatus { IDLE, IN_PROGRESS, DONE, FAILED }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val resetAllData: ResetAllDataUseCase
) : ViewModel() {

    val showTimer: StateFlow<Boolean> = settingsRepository.showTimer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showFlags: StateFlow<Boolean> = settingsRepository.showFlags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val vibration: StateFlow<Boolean> = settingsRepository.vibration
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val soundEffects: StateFlow<Boolean> = settingsRepository.soundEffects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showCountryHint: StateFlow<Boolean> = settingsRepository.showCountryHint
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _resetStatus = MutableStateFlow(ResetStatus.IDLE)
    val resetStatus: StateFlow<ResetStatus> = _resetStatus.asStateFlow()

    fun onToggleTimer(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowTimer(show)
        }
    }

    fun onToggleShowFlags(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowFlags(show)
        }
    }

    fun onToggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibration(enabled)
        }
    }

    fun onToggleSoundEffects(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEffects(enabled)
        }
    }

    fun onToggleShowCountryHint(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowCountryHint(show)
        }
    }

    fun onResetAllData() {
        if (_resetStatus.value == ResetStatus.IN_PROGRESS) return
        _resetStatus.value = ResetStatus.IN_PROGRESS
        viewModelScope.launch {
            _resetStatus.value = try {
                resetAllData()
                ResetStatus.DONE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ResetStatus.FAILED
            }
        }
    }

    /** Call once the DONE or FAILED message has been shown. */
    fun onResetMessageShown() {
        if (_resetStatus.value == ResetStatus.DONE || _resetStatus.value == ResetStatus.FAILED) {
            _resetStatus.value = ResetStatus.IDLE
        }
    }
}
