package com.example.dayowl.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dayowl.audio.StreamQuality
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.EndReason
import com.example.dayowl.ui.components.AudioWaveform
import com.example.dayowl.ui.components.ConnectedDeviceItem
import com.example.dayowl.ui.components.ConnectionStatusIndicator
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.PrimaryActionButton
import com.example.dayowl.ui.components.SecondaryActionButton
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.debug.DebugScreen
import com.example.dayowl.ui.home.HomeContent
import com.example.dayowl.ui.host.ActiveHostingContent
import com.example.dayowl.ui.host.HostError
import com.example.dayowl.ui.host.HostSetupContent
import com.example.dayowl.ui.join.DiscoverContent
import com.example.dayowl.ui.join.DiscoverState
import com.example.dayowl.ui.session.ListenerContent
import com.example.dayowl.ui.session.ListenerState
import com.example.dayowl.ui.settings.SettingsContent
import com.example.dayowl.ui.theme.DayOwlTheme
import com.example.dayowl.ui.theme.Spacing

// SAMPLE DATA: previews only. Production screens take every value from app state.
private val sampleHosts = listOf(
    SessionInfo("Asmita Session", "192.168.43.1", 5000, "Asmita Session"),
    SessionInfo("Rahul Session", "192.168.43.7", 5000, "Rahul Session")
)
private val sampleListeners = mapOf("192.168.43.12:41000" to 0L, "192.168.43.15:41022" to 0L)

@Composable
private fun Screen(dark: Boolean = true, content: @Composable () -> Unit) = DayOwlTheme(darkTheme = dark) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
}

@Preview(name = "1 Home", heightDp = 860)
@Composable
private fun HomePreview() = Screen { HomeContent("Asmita", isBroadcasting = false, activeSession = null, {}, {}, {}) }

@Preview(name = "2 Host setup", heightDp = 900)
@Composable
private fun HostSetupPreview() = Screen {
    HostSetupContent("Asmita", LocalNetwork.WIFI, error = null, endedAfter = null, {}, {}, {}, {})
}

@Preview(name = "2b Host setup, permission required", heightDp = 1000)
@Composable
private fun HostPermissionPreview() = Screen {
    HostSetupContent("Asmita", LocalNetwork.NONE, HostError.AudioDenied, endedAfter = "00:12:34", {}, {}, {}, {})
}

@Preview(name = "3 Active hosting", heightDp = 960)
@Composable
private fun ActiveHostingPreview() = Screen {
    ActiveHostingContent("Asmita", LocalNetwork.WIFI, sampleListeners, "00:12:34", notificationsOff = false, celebrate = false, {}, {})
}

@Preview(name = "4 Discover", heightDp = 960)
@Composable
private fun DiscoverPreview() = Screen {
    DiscoverContent(
        DiscoverState(sampleHosts, mapOf("192.168.43.1" to 2), sampleHosts[0], null, null, null, LocalNetwork.WIFI, false),
        {}, {}, {}, {}, {}, {}
    )
}

@Preview(name = "4b Discover, nothing found", heightDp = 800)
@Composable
private fun DiscoverEmptyPreview() = Screen {
    DiscoverContent(DiscoverState(emptyList(), emptyMap(), null, null, null, null, LocalNetwork.WIFI, true), {}, {}, {}, {}, {}, {})
}

@Preview(name = "4c Discover, no network", heightDp = 800)
@Composable
private fun DiscoverNoNetworkPreview() = Screen {
    DiscoverContent(DiscoverState(emptyList(), emptyMap(), null, null, null, null, LocalNetwork.NONE, false), {}, {}, {}, {}, {}, {})
}

private val connected = ListenerState("Asmita Session", ConnectionState.CONNECTED, null, 2, StreamQuality.STABLE, true, "00:12:34", false)

@Preview(name = "5 Listener connected", heightDp = 860)
@Composable
private fun ListenerPreview() = Screen { ListenerContent(connected, {}, {}, {}) }

@Preview(name = "5b Listener reconnecting", heightDp = 860)
@Composable
private fun ListenerReconnectingPreview() = Screen {
    ListenerContent(connected.copy(reconnecting = true, quality = StreamQuality.NO_AUDIO, audioArriving = false), {}, {}, {})
}

@Preview(name = "5c Host disconnected", heightDp = 760)
@Composable
private fun ListenerLostPreview() = Screen {
    ListenerContent(connected.copy(connection = ConnectionState.IDLE, endReason = EndReason.HOST_LOST), {}, {}, {})
}

@Preview(name = "6 Settings", heightDp = 900)
@Composable
private fun SettingsPreview() = Screen { SettingsContent("Asmita", keepScreenAwake = true, version = "1.2.1", {}, {}) }

@Preview(name = "Debug", heightDp = 700)
@Composable
private fun DebugPreview() = Screen { DebugScreen(onNavigateBack = {}) }

@Preview(name = "Components dark", heightDp = 700)
@Composable
private fun ComponentsDarkPreview() = Screen(dark = true) { ComponentSheet() }

@Preview(name = "Components light", heightDp = 700)
@Composable
private fun ComponentsLightPreview() = Screen(dark = false) { ComponentSheet() }

@Composable
private fun ComponentSheet() {
    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ConnectionStatusIndicator("You're hosting", StatusTone.LIVE)
        ConnectionStatusIndicator("Reconnecting…", StatusTone.WARNING)
        ConnectionStatusIndicator("Local audio sharing", StatusTone.IDLE, chip = true)
        DayOwlCard(Modifier.fillMaxWidth()) {
            InfoRow(Icons.Default.Wifi, "No internet needed", subtitle = "Just connect to the same Wi-Fi or hotspot.")
            ConnectedDeviceItem("Listener 1", "192.168.43.12", StatusTone.LIVE, "Connected")
        }
        AudioWaveform(Modifier.fillMaxWidth().height(32.dp))
        PrimaryActionButton("Start Hosting", {}, containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary)
        SecondaryActionButton("Leave Session", {})
    }
}
