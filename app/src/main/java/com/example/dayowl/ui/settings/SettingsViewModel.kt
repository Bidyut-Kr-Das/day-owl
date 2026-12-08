package com.example.dayowl.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dayowl.datastore.DataStoreManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val dataStoreManager: DataStoreManager) : ViewModel() {
    val username: StateFlow<String> = dataStoreManager.usernameFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    val keepScreenAwake: StateFlow<Boolean> = dataStoreManager.keepScreenAwakeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun updateUsername(newName: String) {
        viewModelScope.launch {
            dataStoreManager.saveUsername(newName)
        }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { dataStoreManager.saveKeepScreenAwake(enabled) }
    }
}
