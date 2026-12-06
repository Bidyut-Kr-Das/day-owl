package com.example.dayowl.ui.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayowl.audio.StreamQuality
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.EndReason
import com.example.dayowl.ui.components.AudioWaveform
import com.example.dayowl.ui.components.ConnectionStatusIndicator
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.EmptyStateView
import com.example.dayowl.ui.components.PrimaryActionButton
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.components.rememberRobotController
import androidx.compose.runtime.LaunchedEffect
import com.example.dayowl.ui.components.SessionInfoCard
import com.example.dayowl.ui.components.SessionMetric
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.theme.Live
import com.example.dayowl.ui.theme.Spacing

/** Everything the listener screen shows, all from real state. */
internal data class ListenerState(
    val hostName: String?,
    val connection: ConnectionState,
    val endReason: EndReason?,
    /** As reported by the host; null for hosts on older builds. */
    val listeners: Int?,
    /** Null until there is a second of play-out to judge. */
    val quality: StreamQuality?,
    val audioArriving: Boolean,
    val elapsed: String,
    val reconnecting: Boolean
)

@Composable
internal fun ListenerContent(
    state: ListenerState,
    onBack: () -> Unit,
    onDebug: () -> Unit,
    onLeave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ListenerHeader(state, onBack, onDebug)
        if (state.connection == ConnectionState.IDLE) {
            Spacer(Modifier.height(Spacing.xl))
            EndedState(state.endReason, onBack)
            return@Column
        }

        val robot = rememberRobotController(RobotEvent.IDLE)
        val connected = state.connection == ConnectionState.CONNECTED
        LaunchedEffect(connected, state.reconnecting) {
            when {
                state.reconnecting -> robot.onEvent(RobotEvent.RECONNECTING)
                connected -> robot.onEvent(RobotEvent.CONNECTED)
            }
        }
        RobotCompanion(
            robot,
            Modifier.fillMaxWidth().height(230.dp),
            prop = RobotProp.HEADPHONES,
            size = 230.dp,
            notes = state.audioArriving && !state.reconnecting
        )
        SessionInfoCard(
            title = "Listening together",
            subtitle = state.hostName ?: "Waiting for the host to accept…",
            metrics = if (state.connection == ConnectionState.CONNECTED) metricsOf(state) else emptyList()
        )
        Spacer(Modifier.height(12.dp))
        WaveformCard(active = state.audioArriving && !state.reconnecting)
        Spacer(Modifier.height(Spacing.lg))
        PrimaryActionButton(
            "Leave Session",
            onClick = onLeave,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary
        )
        Spacer(Modifier.height(Spacing.lg))
    }
}

@Composable
private fun ListenerHeader(state: ListenerState, onBack: () -> Unit, onDebug: () -> Unit) {
    val (text, tone) = when {
        state.connection == ConnectionState.IDLE -> "Disconnected" to StatusTone.ERROR
        state.connection == ConnectionState.CONNECTING -> "Connecting…" to StatusTone.PENDING
        state.reconnecting -> "Reconnecting…" to StatusTone.WARNING
        else -> "Connected" to StatusTone.LIVE
    }
    Box(Modifier.fillMaxWidth().padding(top = Spacing.xs)) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        ConnectionStatusIndicator(text, tone, Modifier.align(Alignment.Center))
        IconButton(onClick = onDebug, modifier = Modifier.align(Alignment.CenterEnd)) {
            Icon(Icons.Default.BugReport, contentDescription = "Debug", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun metricsOf(state: ListenerState): List<SessionMetric> = buildList {
    state.listeners?.let { add(SessionMetric(Icons.Default.Group, if (it == 1) "1 listener" else "$it listeners")) }
    state.quality?.let { q ->
        val (label, tint) = when (q) {
            StreamQuality.STABLE -> "Stable" to Live
            StreamQuality.FAIR -> "Fair" to MaterialTheme.colorScheme.tertiary
            StreamQuality.POOR -> "Poor" to MaterialTheme.colorScheme.error
            StreamQuality.NO_AUDIO -> "No audio" to MaterialTheme.colorScheme.onSurfaceVariant
        }
        add(SessionMetric(Icons.Default.SignalCellularAlt, label, tint))
    }
    add(SessionMetric(Icons.Default.Schedule, state.elapsed))
}

@Composable
private fun WaveformCard(active: Boolean) {
    DayOwlCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
            // Decorative: animates on its own, only settling flat when no audio is arriving.
            AudioWaveform(Modifier.fillMaxWidth().height(40.dp), active = active)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                if (active) "Audio is playing from the host device." else "Waiting for audio from the host…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EndedState(reason: EndReason?, onBack: () -> Unit) {
    val (title, message) = when (reason) {
        EndReason.HOST_LOST -> "Host disconnected" to "The host stopped sharing or the network dropped."
        EndReason.JOIN_FAILED -> "Couldn't connect" to "The host didn't answer. Make sure you're on the same network."
        EndReason.USER_LEFT, null -> "Session ended" to "You left the session."
    }
    EmptyStateView(
        title = title,
        message = message,
        robotEvent = if (reason == EndReason.USER_LEFT || reason == null) RobotEvent.SESSION_ENDED else RobotEvent.DISCONNECTED,
        actionLabel = "Find sessions",
        onAction = onBack
    )
}
