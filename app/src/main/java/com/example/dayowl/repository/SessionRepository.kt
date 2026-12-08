package com.example.dayowl.repository

import android.os.SystemClock
import com.example.dayowl.model.SessionInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * IDLE is the teardown signal. Join timeout, host lost and user leave are three roads to the same
 * destination, so they all land here and one observer (ClientService) acts on it.
 */
enum class ConnectionState { IDLE, CONNECTING, CONNECTED }

/** Why the last listen ended. Set just before IDLE is published. */
enum class EndReason { JOIN_FAILED, HOST_LOST, USER_LEFT }

class SessionRepository {
    private val _discoveredSessions = MutableStateFlow<List<SessionInfo>>(emptyList())
    val discoveredSessions: StateFlow<List<SessionInfo>> = _discoveredSessions.asStateFlow()

    private val _activeSession = MutableStateFlow<SessionInfo?>(null)
    val activeSession: StateFlow<SessionInfo?> = _activeSession.asStateFlow()

    private val _isBroadcasting = MutableStateFlow(false)
    val isBroadcasting: StateFlow<Boolean> = _isBroadcasting.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState.IDLE)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    /** Host side: "ip:port" of every joiner the host is sending to -> elapsedRealtime() last heard. */
    private val _listeners = MutableStateFlow<Map<String, Long>>(emptyMap())
    val listeners: StateFlow<Map<String, Long>> = _listeners.asStateFlow()

    /** Joiner side: host ip -> listener count that host last reported. Absent for older hosts. */
    private val _hostListenerCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val hostListenerCounts: StateFlow<Map<String, Int>> = _hostListenerCounts.asStateFlow()

    /** Joiner side: elapsedRealtime() of the host's latest JOIN_ACCEPT. */
    private val _lastHostReplyAt = MutableStateFlow<Long?>(null)
    val lastHostReplyAt: StateFlow<Long?> = _lastHostReplyAt.asStateFlow()

    private val _endReason = MutableStateFlow<EndReason?>(null)
    val endReason: StateFlow<EndReason?> = _endReason.asStateFlow()

    /** elapsedRealtime() when the broadcast / the listen began; null when not active. */
    private val _broadcastStartedAt = MutableStateFlow<Long?>(null)
    val broadcastStartedAt: StateFlow<Long?> = _broadcastStartedAt.asStateFlow()

    private val _connectedAt = MutableStateFlow<Long?>(null)
    val connectedAt: StateFlow<Long?> = _connectedAt.asStateFlow()

    fun updateDiscoveredSessions(sessions: List<SessionInfo>) {
        _discoveredSessions.value = sessions
    }

    fun setActiveSession(session: SessionInfo?) {
        _activeSession.value = session
    }

    fun setBroadcasting(broadcasting: Boolean) {
        if (broadcasting && !_isBroadcasting.value) _broadcastStartedAt.value = SystemClock.elapsedRealtime()
        if (!broadcasting) {
            _broadcastStartedAt.value = null
            _listeners.value = emptyMap()
        }
        _isBroadcasting.value = broadcasting
    }

    fun setListeners(listeners: Map<String, Long>) {
        _listeners.value = listeners
    }

    fun recordListenerCount(hostIp: String, count: Int) {
        if (_hostListenerCounts.value[hostIp] != count) {
            _hostListenerCounts.value = _hostListenerCounts.value + (hostIp to count)
        }
    }

    fun hostReplied(hostIp: String, listeners: Int?) {
        _lastHostReplyAt.value = SystemClock.elapsedRealtime()
        if (listeners != null) recordListenerCount(hostIp, listeners)
    }

    fun setEndReason(reason: EndReason?) {
        _endReason.value = reason
    }

    fun setConnectionState(state: ConnectionState) {
        // CONNECTED is re-published on every heartbeat accept; only the first one starts the clock.
        if (state == ConnectionState.CONNECTED && _connectionState.value != ConnectionState.CONNECTED) {
            _connectedAt.value = SystemClock.elapsedRealtime()
        }
        if (state != ConnectionState.CONNECTED) _connectedAt.value = null
        _connectionState.value = state
    }
}
