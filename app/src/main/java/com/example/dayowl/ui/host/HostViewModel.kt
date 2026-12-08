package com.example.dayowl.ui.host

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dayowl.datastore.DataStoreManager
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.network.SessionManager
import com.example.dayowl.network.WifiNetwork
import com.example.dayowl.repository.SessionRepository
import com.example.dayowl.service.HostService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The broadcast belongs to HostService, not to this ViewModel. Leaving the Host screen clears this
 * ViewModel but must not end the stream: only [stopBroadcast] (Stop Sharing, or the notification's
 * Stop action) does. That is why there is no onCleared() here.
 */
class HostViewModel(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val sessionRepository: SessionRepository,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _events = MutableSharedFlow<HostEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    val isBroadcasting: StateFlow<Boolean> = sessionRepository.isBroadcasting
    /** "ip:port" -> elapsedRealtime() the host last heard from that listener. */
    val listeners: StateFlow<Map<String, Long>> = sessionRepository.listeners
    val broadcastStartedAt: StateFlow<Long?> = sessionRepository.broadcastStartedAt

    val username: StateFlow<String> = dataStoreManager.usernameFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    /** Null until the first check completes. */
    val localNetwork: StateFlow<LocalNetwork?> = WifiNetwork.localNetwork
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun onStartClicked() {
        // Trigger projection request in UI
        viewModelScope.launch {
            _events.emit(HostEvent.RequestProjection)
        }
    }

    sealed class HostEvent {
        object RequestProjection : HostEvent()
    }

    fun updateUsername(name: String) {
        viewModelScope.launch { dataStoreManager.saveUsername(name) }
    }

    /** Called with the screen-capture grant. False if Android refused to start the service. */
    fun startBroadcast(projectionData: Intent): Boolean {
        val intent = Intent(context, HostService::class.java).apply {
            action = HostService.ACTION_START_BROADCAST
            putExtra(HostService.EXTRA_RESULT_DATA, projectionData)
        }
        return try {
            context.startForegroundService(intent)
            true
        } catch (e: Exception) {
            Log.e("HostViewModel", "Failed to startForegroundService", e)
            false
        }
    }

    fun stopBroadcast() {
        val intent = Intent(context, HostService::class.java).apply {
            action = HostService.ACTION_STOP_BROADCAST
        }
        context.startService(intent)
        sessionManager.stop()
    }
}
