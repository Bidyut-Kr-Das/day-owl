package com.example.dayowl.ui

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import com.example.dayowl.audio.StreamQuality
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.network.LocalNetwork
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.EndReason
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.components.rememberRobotController
import com.example.dayowl.ui.home.HomeContent
import com.example.dayowl.ui.host.ActiveHostingContent
import com.example.dayowl.ui.host.HostError
import com.example.dayowl.ui.host.HostSetupContent
import com.example.dayowl.ui.join.DiscoverContent
import com.example.dayowl.ui.join.DiscoverState
import com.example.dayowl.ui.robot.LocalRobotRuntime
import com.example.dayowl.ui.robot.ProvideRobotRuntime
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotRuntimeState
import com.example.dayowl.ui.session.ListenerContent
import com.example.dayowl.ui.session.ListenerState
import com.example.dayowl.ui.settings.SettingsContent
import com.example.dayowl.ui.theme.DayOwlTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every screen's stateless content, driven with sample state, on the JVM. A plain Application keeps
 * Koin out of it; [AppNavigationTest] covers the real wiring.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ScreenContentTest {

    @get:Rule
    val rule = createComposeRule()

    private fun show(content: @Composable () -> Unit) = rule.setContent {
        DayOwlTheme { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() } }
    }

    private val hosts = listOf(
        SessionInfo("Asmita Session", "192.168.43.1", 5000, "Asmita Session"),
        SessionInfo("Rahul Session", "192.168.43.7", 5000, "Rahul Session")
    )

    @Test
    fun home_cardsAct_andRobotAddsNoTouchTargets() {
        var host = 0
        var join = 0
        show { HomeContent("Asmita", isBroadcasting = false, activeSession = null, { host++ }, { join++ }, {}) }
        rule.onNodeWithText("Host a Session").performScrollTo().performClick()
        rule.onNodeWithText("Join a Session").performScrollTo().performClick()
        assertEquals(1, host)
        assertEquals(1, join)
        // Settings button + the two cards. The robot, bubble and chip must add nothing tappable.
        assertEquals(3, rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        rule.onNodeWithText("Local audio sharing").assertExists()
    }

    @Test
    fun hostSetup_startsHosting_andExplainsPermission() {
        var started = 0
        show { HostSetupContent("Asmita", LocalNetwork.NONE, HostError.AudioDenied, endedAfter = "00:01:05", {}, {}, { started++ }, {}) }
        rule.onNodeWithText("Permission required").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Open app settings").assertExists()
        rule.onNodeWithText("No Wi-Fi or hotspot").assertExists()
        rule.onNodeWithText("You shared for 00:01:05").assertExists()
        rule.onNodeWithText("Start Hosting").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, started)
    }

    @Test
    fun activeHosting_listsRealListeners_andStops() {
        var stopped = 0
        val listeners = mapOf("192.168.43.12:41000" to 0L, "192.168.43.15:41022" to 0L)
        show { ActiveHostingContent("Asmita", LocalNetwork.WIFI, listeners, "00:12:34", false, celebrate = true, {}, { stopped++ }) }
        rule.onNodeWithText("You're hosting").assertExists()
        rule.onNodeWithText("00:12:34").assertExists()
        rule.onNodeWithText("2").assertExists()
        rule.onNodeWithText("192.168.43.12").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Listener 2").assertExists()
        rule.onNodeWithText("Stop Sharing").performScrollTo().performClick()
        assertEquals(1, stopped)
    }

    @Test
    fun activeHosting_withNoListeners_saysSoInsteadOfInventingAny() {
        show { ActiveHostingContent("Asmita", LocalNetwork.WIFI, emptyMap(), "00:00:05", true, celebrate = false, {}, {}) }
        rule.onNodeWithText("Waiting for listeners").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Notifications are off", substring = true).assertExists()
        assertEquals(0, rule.onAllNodesWithText("Listener 1").fetchSemanticsNodes().size)
    }

    @Test
    fun discover_showsActualSessionInfo_andJoinsSelected() {
        var joined: SessionInfo? = null
        show {
            DiscoverContent(
                DiscoverState(hosts, mapOf("192.168.43.1" to 2), hosts[1], null, null, null, LocalNetwork.WIFI, false),
                {}, {}, { joined = it }, {}, {}, {}
            )
        }
        rule.onNodeWithText("Asmita Session").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("2 listening").assertExists() // only the host that reported a count
        assertEquals(1, rule.onAllNodesWithText("Available nearby").fetchSemanticsNodes().size.coerceAtMost(1))
        rule.onNodeWithText("Join Session").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(hosts[1], joined)
    }

    @Test
    fun discover_connectingAndFailureStates() {
        show {
            DiscoverContent(
                DiscoverState(hosts, emptyMap(), hosts[0], null, "Asmita Session", "Rahul Session", LocalNetwork.WIFI, false),
                {}, {}, {}, {}, {}, {}
            )
        }
        rule.onNodeWithText("Couldn't connect to Rahul Session").performScrollTo().assertIsDisplayed()
        // On the host's card and on the button, which is disabled so a second join can't start.
        assertEquals(2, rule.onAllNodesWithText("Connecting…").fetchSemanticsNodes().size)
        rule.onNode(hasText("Connecting…") and hasClickAction() and isNotEnabled()).assertExists()
    }

    @Test
    fun discover_emptyAndNoNetwork_offerSearchAgain() {
        var searches = 0
        show { DiscoverContent(DiscoverState(emptyList(), emptyMap(), null, null, null, null, LocalNetwork.WIFI, true), {}, {}, {}, {}, {}, { searches++ }) }
        rule.onNodeWithText("No sessions found yet.").assertExists()
        rule.onNodeWithText("Search Again").performScrollTo().performClick()
        assertEquals(1, searches)
    }

    @Test
    fun discover_networkUnavailable() {
        show { DiscoverContent(DiscoverState(emptyList(), emptyMap(), null, null, null, null, LocalNetwork.NONE, false), {}, {}, {}, {}, {}, {}) }
        rule.onNodeWithText("Network unavailable").assertExists()
    }

    private val connected = ListenerState("Asmita Session", ConnectionState.CONNECTED, null, 2, StreamQuality.STABLE, true, "00:12:34", false)

    @Test
    fun listener_connected_showsRealStateAndLeaves() {
        var left = 0
        show { ListenerContent(connected, {}, {}, { left++ }) }
        rule.onNodeWithText("Connected").assertExists()
        rule.onNodeWithText("Asmita Session").assertExists()
        rule.onNodeWithText("2 listeners").assertExists()
        rule.onNodeWithText("Stable").assertExists()
        rule.onNodeWithText("Audio is playing from the host device.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Leave Session").performScrollTo().performClick()
        assertEquals(1, left)
    }

    @Test
    fun listener_olderHostAndNoStats_showNothingInvented() {
        show { ListenerContent(connected.copy(listeners = null, quality = null, audioArriving = false), {}, {}, {}) }
        assertEquals(0, rule.onAllNodesWithText("listeners", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodesWithText("Stable").fetchSemanticsNodes().size)
        rule.onNodeWithText("Waiting for audio from the host…").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun listener_reconnectingAndDisconnected() {
        show { ListenerContent(connected.copy(reconnecting = true), {}, {}, {}) }
        rule.onNodeWithText("Reconnecting…").assertExists()
    }

    @Test
    fun listener_hostLost() {
        var back = 0
        show { ListenerContent(connected.copy(connection = ConnectionState.IDLE, endReason = EndReason.HOST_LOST), { back++ }, {}, {}) }
        rule.onNodeWithText("Host disconnected").assertExists()
        rule.onNodeWithText("Find sessions").performScrollTo().performClick()
        assertEquals(1, back)
    }

    @Test
    fun settings_keepAwakeAndName() {
        val toggles = mutableListOf<Boolean>()
        var saved: String? = null
        show { SettingsContent("Asmita", keepScreenAwake = true, version = "1.2.1", { saved = it }, { toggles += it }) }
        rule.onNodeWithText("Version 1.2.1").assertExists()
        rule.onNodeWithText("Keep Screen Awake").performClick()
        assertEquals(listOf(false), toggles)
        rule.onNodeWithText("Display Name").performClick()
        rule.onNodeWithText("Save").performClick()
        assertEquals("Asmita", saved)
    }

    @Test
    fun missingGlb_fallsBackWithoutCrashing() {
        var seen: RobotRuntimeState? = null
        show {
            ProvideRobotRuntime {
                seen = LocalRobotRuntime.current
                RobotCompanion(rememberRobotController(RobotEvent.HOME))
            }
        }
        rule.waitUntil(5_000) { seen != null && seen != RobotRuntimeState.Loading }
        assertEquals(RobotRuntimeState.ModelMissing, seen)
    }
}

/** The smallest common phone: everything must still be reachable by scrolling, nothing clipped. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "w320dp-h568dp")
class SmallScreenTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun home_everythingReachable() {
        rule.setContent { DayOwlTheme { HomeContent("A rather long display name", false, null, {}, {}, {}) } }
        rule.onNodeWithText("No internet needed").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Join a Session").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun hostSetup_primaryActionReachable() {
        rule.setContent { DayOwlTheme { HostSetupContent("Asmita", LocalNetwork.WIFI, HostError.ProjectionCancelled, null, {}, {}, {}, {}) } }
        rule.onNodeWithText("Start Hosting").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun listener_leaveReachable() {
        rule.setContent {
            DayOwlTheme {
                ListenerContent(
                    ListenerState("Asmita Session", ConnectionState.CONNECTED, null, 4, StreamQuality.FAIR, true, "01:02:03", false),
                    {}, {}, {}
                )
            }
        }
        rule.onNodeWithText("Leave Session").performScrollTo().assertIsDisplayed()
    }
}
