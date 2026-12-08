package com.example.dayowl.ui.join

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dayowl.audio.AudioPlayer
import com.example.dayowl.audio.StreamStats
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.network.DiscoveryManager
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.network.SessionManager
import com.example.dayowl.network.WifiNetwork
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.EndReason
import com.example.dayowl.repository.SessionRepository
import com.example.dayowl.service.ClientService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class JoinViewModel(
    private val context: Context,
    private val discoveryManager: DiscoveryManager,
    private val sessionManager: SessionManager,
    private val sessionRepository: SessionRepository,
    audioPlayer: AudioPlayer
) : ViewModel() {

    val discoveredSessions: StateFlow<List<SessionInfo>> = sessionRepository.discoveredSessions
    val activeSession: StateFlow<SessionInfo?> = sessionRepository.activeSession
    val connectionState: StateFlow<ConnectionState> = sessionRepository.connectionState
    val connectedAt: StateFlow<Long?> = sessionRepository.connectedAt

    /** host ip -> listeners that host reports; missing for hosts on older builds. */
    val hostListenerCounts: StateFlow<Map<String, Int>> = sessionRepository.hostListenerCounts
    val lastHostReplyAt: StateFlow<Long?> = sessionRepository.lastHostReplyAt
    val endReason: StateFlow<EndReason?> = sessionRepository.endReason

    /** Play-out counters from the jitter buffer, once a second while listening. */
    val streamStats: StateFlow<StreamStats?> = audioPlayer.stats

    /** Null until the first check completes. */
    val localNetwork: StateFlow<LocalNetwork?> = WifiNetwork.localNetwork
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun startDiscovery() {
        discoveryManager.startDiscovery()
    }

    fun stopDiscovery() {
        discoveryManager.stopDiscovery()
    }

    fun joinSession(session: SessionInfo) {
        // Sets CONNECTING synchronously; only a real JOIN_ACCEPT sets activeSession. Claiming the
        // session here is what made the UI say "Connected" to a host that never replied.
        sessionManager.joinSession(session)

        val intent = Intent(context, ClientService::class.java).apply {
            action = ClientService.ACTION_START_LISTEN
        }
        context.startForegroundService(intent)
    }

    fun leaveSession() {
        // Teardown clears activeSession and publishes IDLE; ClientService stops itself on that.
        sessionManager.leaveSession()
    }

    override fun onCleared() {
        stopDiscovery()
    }
}
