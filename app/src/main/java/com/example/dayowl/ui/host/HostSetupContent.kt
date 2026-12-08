package com.example.dayowl.ui.host

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.ui.components.CardDivider
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.DayOwlTopBar
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.PrimaryActionButton
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.components.ScreenTitle
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.components.rememberRobotController
import com.example.dayowl.ui.components.StatusDot
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.theme.Live
import com.example.dayowl.ui.theme.Spacing

internal data class NetworkLabel(val title: String, val subtitle: String?, val tone: StatusTone, val icon: ImageVector)

internal fun networkLabel(network: LocalNetwork?) = when (network) {
    LocalNetwork.WIFI -> NetworkLabel("Connected to local Wi-Fi", null, StatusTone.LIVE, Icons.Default.Wifi)
    LocalNetwork.OTHER -> NetworkLabel("Local network ready", "Hotspot or another local link", StatusTone.LIVE, Icons.Default.Wifi)
    LocalNetwork.NONE -> NetworkLabel("No Wi-Fi or hotspot", "Join Wi-Fi or turn on your hotspot", StatusTone.ERROR, Icons.Default.WifiOff)
    null -> NetworkLabel("Checking network…", null, StatusTone.PENDING, Icons.Default.Wifi)
}

@Composable
internal fun HostSetupContent(
    username: String,
    network: LocalNetwork?,
    error: HostError?,
    endedAfter: String?,
    onNavigateBack: () -> Unit,
    onEditName: () -> Unit,
    onStart: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            DayOwlTopBar(onNavigateBack = onNavigateBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenTitle("Start listening together", subtitle = "Let's get your little listening circle ready.")
            RobotCompanion(
                rememberRobotController(RobotEvent.HOST_SETUP),
                Modifier.fillMaxWidth().height(210.dp),
                prop = RobotProp.TRANSMITTER,
                size = 210.dp
            )
            Spacer(Modifier.height(Spacing.sm))
            if (endedAfter != null) {
                SessionEndedNote(endedAfter)
                Spacer(Modifier.height(12.dp))
            }
            DeviceNameCard(username, onEditName)
            Spacer(Modifier.height(12.dp))
            ReadinessCard(network)
            Spacer(Modifier.height(Spacing.md))
            Text(
                "Your phone's audio will be shared with nearby devices. Apps that block capture arrive silent.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (error != null) {
                Spacer(Modifier.height(Spacing.md))
                HostErrorCard(error, onOpenAppSettings)
            }
            Spacer(Modifier.height(Spacing.md))
            PrimaryActionButton(
                text = "Start Hosting",
                onClick = onStart,
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
            Spacer(Modifier.height(12.dp))
            FootNote(Icons.Default.Info, "Android will ask to capture your screen. That's how it allows audio capture.")
            Spacer(Modifier.height(Spacing.lg))
        }
    }
}

@Composable
private fun DeviceNameCard(username: String, onEdit: () -> Unit) {
    DayOwlCard(Modifier.fillMaxWidth(), onClick = onEdit) {
        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Device name", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Text(username.ifBlank { "Not set" }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (username.isNotBlank()) {
                    Text(
                        "Friends will see “$username Session”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(Icons.Default.Edit, contentDescription = "Edit device name", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReadinessCard(network: LocalNetwork?) {
    val label = networkLabel(network)
    DayOwlCard(Modifier.fillMaxWidth()) {
        // There is no enforced cap; this is the group size the stream is tuned for.
        InfoRow(Icons.Default.Group, "Best with up to 5 listeners")
        CardDivider()
        InfoRow(label.icon, label.title, subtitle = label.subtitle, trailing = { StatusDot(label.tone) })
    }
}

@Composable
private fun SessionEndedNote(duration: String) {
    DayOwlCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        InfoRow(Icons.Default.CheckCircle, "Session ended", subtitle = "You shared for $duration", iconTint = Live)
    }
}

@Composable
internal fun HostErrorCard(error: HostError, onOpenAppSettings: () -> Unit) {
    val (title, message) = when (error) {
        HostError.AudioDenied -> "Permission required" to
            "Day Owl needs the microphone permission to share audio. Android requires it to capture " +
            "what other apps play. Day Owl never records your microphone."
        HostError.ProjectionCancelled -> "Screen capture needed" to
            "Sharing needs Android's screen-capture prompt. That's how Android lets an app capture " +
            "audio. Tap Start Hosting to try again."
        HostError.ServiceFailed -> "Couldn't start sharing" to
            "Android didn't let sharing start. Keep Day Owl open on screen and try again."
    }
    DayOwlCard(
        Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
    ) {
        Row(Modifier.padding(Spacing.md)) {
            Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(Modifier.height(2.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                if (error == HostError.AudioDenied) {
                    TextButton(onClick = onOpenAppSettings, contentPadding = PaddingValues(0.dp)) {
                        Text("Open app settings", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FootNote(icon: ImageVector, text: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(Spacing.sm))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
