package com.example.dayowl.ui.session

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.dayowl.audio.quality
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.ui.components.rememberElapsed
import com.example.dayowl.ui.components.rememberNow
import com.example.dayowl.ui.join.JoinViewModel

/** The host answers every 2 s; one missed answer means we are re-sending and waiting. */
private const val HOST_LATE_MS = 3500L

@Composable
fun SessionScreen(
    viewModel: JoinViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDebug: () -> Unit
) {
    val activeSession by viewModel.activeSession.collectAsState()
    val connection by viewModel.connectionState.collectAsState()
    val connectedAt by viewModel.connectedAt.collectAsState()
    val lastReply by viewModel.lastHostReplyAt.collectAsState()
    val counts by viewModel.hostListenerCounts.collectAsState()
    val endReason by viewModel.endReason.collectAsState()
    val stats by viewModel.streamStats.collectAsState()
    val now = rememberNow(500)

    val reply = lastReply
    ListenerContent(
        state = ListenerState(
            hostName = activeSession?.sessionName,
            connection = connection,
            endReason = endReason,
            listeners = activeSession?.let { counts[it.ipAddress] },
            quality = stats?.quality(),
            audioArriving = stats?.let { it.frames > 0 && it.silentMs < 2000 } == true,
            elapsed = rememberElapsed(connectedAt),
            reconnecting = connection == ConnectionState.CONNECTED && reply != null && now - reply > HOST_LATE_MS
        ),
        onBack = onNavigateBack,
        onDebug = onNavigateToDebug,
        onLeave = {
            viewModel.leaveSession()
            onNavigateBack()
        }
    )
}
