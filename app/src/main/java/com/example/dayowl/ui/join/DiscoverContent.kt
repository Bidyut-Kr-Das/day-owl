package com.example.dayowl.ui.join

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.ui.components.CardShape
import com.example.dayowl.ui.components.ConnectionStatusIndicator
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.DayOwlTopBar
import com.example.dayowl.ui.components.EmptyStateView
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.PrimaryActionButton
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.components.rememberRobotController
import androidx.compose.runtime.LaunchedEffect
import com.example.dayowl.ui.components.SecondaryActionButton
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.theme.Spacing

/** Everything the Discover screen draws, all of it from real state. */
internal data class DiscoverState(
    val sessions: List<SessionInfo>,
    /** host ip -> listeners it reports; absent for hosts on older builds. */
    val listenerCounts: Map<String, Int>,
    val selected: SessionInfo?,
    val joinedHost: String?,
    val connectingHost: String?,
    val failedJoin: String?,
    val network: LocalNetwork?,
    val timedOut: Boolean
)

private enum class DiscoverMode { NoNetwork, NothingFound, Searching }

@Composable
internal fun DiscoverContent(
    state: DiscoverState,
    onBack: () -> Unit,
    onSelect: (SessionInfo) -> Unit,
    onJoin: (SessionInfo) -> Unit,
    onOpen: () -> Unit,
    onLeave: () -> Unit,
    onSearchAgain: () -> Unit
) {
    val mode = when {
        state.sessions.isNotEmpty() -> DiscoverMode.Searching
        state.network == LocalNetwork.NONE -> DiscoverMode.NoNetwork
        state.timedOut -> DiscoverMode.NothingFound
        else -> DiscoverMode.Searching
    }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            DayOwlTopBar(
                title = "Find your people",
                subtitle = "Looking for nearby listening sessions…",
                onNavigateBack = onBack
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "DiscoverMode",
            modifier = Modifier.padding(padding)
        ) { m ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (m) {
                    DiscoverMode.NoNetwork -> {
                        Spacer(Modifier.height(Spacing.xl))
                        EmptyStateView(
                            title = "Network unavailable",
                            message = "Connect to Wi-Fi or your friend's hotspot, then search again.",
                            actionLabel = "Search Again",
                            onAction = onSearchAgain
                        )
                    }
                    DiscoverMode.NothingFound -> {
                        Spacer(Modifier.height(Spacing.xl))
                        EmptyStateView(
                            title = "No sessions found yet.",
                            message = "Make sure you're on the same Wi-Fi or hotspot as your friend.",
                            actionLabel = "Search Again",
                            onAction = onSearchAgain
                        )
                    }
                    DiscoverMode.Searching -> SearchingBody(state, onSelect, onJoin, onOpen, onLeave)
                }
            }
        }
    }
}

@Composable
private fun SearchingBody(
    state: DiscoverState,
    onSelect: (SessionInfo) -> Unit,
    onJoin: (SessionInfo) -> Unit,
    onOpen: () -> Unit,
    onLeave: () -> Unit
) {
    val robot = rememberRobotController(RobotEvent.DISCOVERY)
    val found = state.sessions.isNotEmpty()
    LaunchedEffect(found) { if (found) robot.onEvent(RobotEvent.HOST_FOUND) }
    RadarSearchingView(baseSize = 250.dp) {
        RobotCompanion(robot, Modifier.size(170.dp), prop = RobotProp.BINOCULARS, size = 170.dp)
    }
    SearchingPill()

    state.failedJoin?.let {
        Spacer(Modifier.height(12.dp))
        DayOwlCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.errorContainer) {
            InfoRow(
                icon = Icons.Default.ErrorOutline,
                iconTint = MaterialTheme.colorScheme.onErrorContainer,
                title = "Couldn't connect to $it",
                subtitle = "Make sure you're both on the same network, then try again."
            )
        }
    }

    if (state.sessions.isEmpty()) {
        Spacer(Modifier.height(Spacing.md))
        Text(
            "Both phones need to be on the same Wi-Fi network.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        return
    }

    Spacer(Modifier.height(12.dp))
    state.sessions.forEach { session ->
        NearbyHostCard(
            session = session,
            listeners = state.listenerCounts[session.ipAddress],
            selected = session == state.selected,
            status = when (session.hostName) {
                state.joinedHost -> "Connected"
                state.connectingHost -> "Connecting…"
                else -> "Available nearby"
            },
            onClick = { onSelect(session) }
        )
        Spacer(Modifier.height(Spacing.sm))
    }
    Spacer(Modifier.height(Spacing.sm))
    JoinActions(state, onJoin, onOpen, onLeave)
    Spacer(Modifier.height(Spacing.lg))
}

@Composable
private fun SearchingPill() {
    DayOwlCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(Spacing.md),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text("Searching…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun JoinActions(state: DiscoverState, onJoin: (SessionInfo) -> Unit, onOpen: () -> Unit, onLeave: () -> Unit) {
    val selected = state.selected
    when {
        selected != null && state.joinedHost == selected.hostName -> {
            PrimaryActionButton("Open Session", onClick = onOpen)
            Spacer(Modifier.height(Spacing.sm))
            SecondaryActionButton("Leave Session", onClick = onLeave, contentColor = MaterialTheme.colorScheme.error)
        }
        state.connectingHost != null -> PrimaryActionButton("Connecting…", onClick = {}, loading = true)
        else -> PrimaryActionButton("Join Session", onClick = { selected?.let(onJoin) }, enabled = selected != null)
    }
}

/** A host that answered discovery. Hosts only answer while broadcasting, so a listed host is live. */
@Composable
private fun NearbyHostCard(session: SessionInfo, listeners: Int?, selected: Boolean, status: String, onClick: () -> Unit) {
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "HostCardBorder"
    )
    DayOwlCard(Modifier.fillMaxWidth().border(1.5.dp, border, CardShape), onClick = onClick) {
        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ConnectionStatusIndicator("Live", StatusTone.LIVE)
                Spacer(Modifier.height(Spacing.xs))
                Text(session.sessionName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(Spacing.xs))
                if (listeners != null) {
                    Fact(Icons.Default.Group, if (listeners == 1) "1 listening" else "$listeners listening")
                }
                Fact(Icons.Default.Wifi, status, highlight = status == "Connected")
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String, highlight: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 1.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
