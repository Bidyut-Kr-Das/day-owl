package com.example.dayowl.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dayowl.datastore.DataStoreManager
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.repository.SessionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    dataStoreManager: DataStoreManager,
    sessionRepository: SessionRepository
) : ViewModel() {
    val username: StateFlow<String> = dataStoreManager.usernameFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    /** Hosting and listening both outlive their screens, so Home shows that they are running. */
    val isBroadcasting: StateFlow<Boolean> = sessionRepository.isBroadcasting
    val activeSession: StateFlow<SessionInfo?> = sessionRepository.activeSession
}
