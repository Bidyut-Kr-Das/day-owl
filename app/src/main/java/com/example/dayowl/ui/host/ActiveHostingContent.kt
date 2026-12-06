package com.example.dayowl.ui.host

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.ui.components.CardDivider
import com.example.dayowl.ui.components.ConnectedDeviceItem
import com.example.dayowl.ui.components.ConnectionStatusIndicator
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.PrimaryActionButton
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.components.rememberRobotController
import com.example.dayowl.ui.components.SessionInfoCard
import com.example.dayowl.ui.components.SessionMetric
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.components.rememberNow
import com.example.dayowl.ui.theme.Spacing

/** A listener re-sends JOIN_REQUEST every 2 s; past this it has missed one and may be leaving. */
private const val LISTENER_LATE_MS = 3500L

@Composable
internal fun ActiveHostingContent(
    deviceName: String,
    network: LocalNetwork?,
    /** "ip:port" -> elapsedRealtime() last heard. */
    listeners: Map<String, Long>,
    elapsed: String,
    notificationsOff: Boolean,
    /** True right after the user started hosting here: a short celebration before settling. */
    celebrate: Boolean,
    onClose: () -> Unit,
    onStop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            ConnectionStatusIndicator("You're hosting", StatusTone.LIVE)
            Spacer(Modifier.weight(1f))
            Text(elapsed, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
            // Closing leaves the broadcast running; it is the back action, not Stop.
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close. Sharing continues") }
        }

        RobotCompanion(
            rememberRobotController(if (celebrate) RobotEvent.HOSTING_STARTED else RobotEvent.HOSTING),
            Modifier.fillMaxWidth().height(230.dp),
            prop = RobotProp.SPEAKER,
            size = 230.dp,
            notes = true
        )

        val net = networkLabel(network)
        SessionInfoCard(
            title = deviceName,
            subtitle = null,
            status = { ListenerCount(listeners.size) },
            metrics = listOf(SessionMetric(net.icon, net.title))
        )

        Spacer(Modifier.height(Spacing.md))
        Text("Listening with you", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(Spacing.sm))
        ListenerList(listeners)

        if (notificationsOff) {
            Spacer(Modifier.height(12.dp))
            FootNote(Icons.Default.NotificationsOff, "Notifications are off, so there's no hosting notification. Come back here to stop sharing.")
        }
        Spacer(Modifier.height(Spacing.lg))
        PrimaryActionButton(
            text = "Stop Sharing",
            onClick = onStop,
            icon = Icons.Default.Stop,
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
        Spacer(Modifier.height(12.dp))
        FootNote(Icons.Default.Shield, "Your audio stays on your local network.")
        Spacer(Modifier.height(Spacing.lg))
    }
}

@Composable
private fun ListenerCount(count: Int) {
    Column(horizontalAlignment = Alignment.End) {
        Text("$count", style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
        Text(if (count == 1) "listener" else "listeners", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ListenerList(listeners: Map<String, Long>) {
    val now = rememberNow()
    DayOwlCard(Modifier.fillMaxWidth()) {
        if (listeners.isEmpty()) {
            InfoRow(
                icon = Icons.Default.HourglassEmpty,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "Waiting for listeners",
                subtitle = "Friends open Day Owl, tap Join a Session and pick this phone."
            )
            return@DayOwlCard
        }
        // The protocol carries no device names; the address is what the host really knows.
        listeners.entries.sortedBy { it.key }.forEachIndexed { i, (key, lastSeen) ->
            if (i > 0) CardDivider()
            val late = now - lastSeen > LISTENER_LATE_MS
            ConnectedDeviceItem(
                name = "Listener ${i + 1}",
                detail = key.substringBeforeLast(':'),
                tone = if (late) StatusTone.WARNING else StatusTone.LIVE,
                statusText = if (late) "Waiting" else "Connected"
            )
        }
    }
}
