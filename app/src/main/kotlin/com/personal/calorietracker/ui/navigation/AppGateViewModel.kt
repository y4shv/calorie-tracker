package com.personal.calorietracker.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decides whether the app opens on onboarding or on Today. Null means still loading. */
@HiltViewModel
class AppGateViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _profileIsSet = MutableStateFlow<Boolean?>(null)
    val profileIsSet: StateFlow<Boolean?> = _profileIsSet.asStateFlow()

    init {
        viewModelScope.launch {
            _profileIsSet.value = settingsRepository.profile.first().isSet
        }
    }
}
