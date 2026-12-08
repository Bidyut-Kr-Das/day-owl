package com.example.dayowl.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.dayowl.MainActivity
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.SessionRepository
import com.example.dayowl.service.ClientService
import com.example.dayowl.service.HostService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import android.app.Application

/**
 * The real app: DayOwlApplication's Koin graph, real ViewModels, the real NavGraph. Services are not
 * run under Robolectric, so these stop at the boundary: the exact intents the UI sends them.
 */
@RunWith(RobolectricTestRunner::class)
class AppNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val repository: SessionRepository get() = GlobalContext.get().get()

    @After
    fun tearDown() = stopKoin()

    private fun back() = rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun nextService(): Intent? = shadowOf(app).nextStartedService

    @Test
    fun tabsAndBackStack() {
        rule.onNodeWithText("listen together?", substring = true).assertExists()
        rule.onNodeWithText("Host a Session").performScrollTo().performClick()
        rule.onNodeWithText("Start listening together").assertIsDisplayed()
        back()
        rule.onNodeWithText("Host a Session").assertExists()

        rule.onNodeWithText("Sessions").performClick()
        rule.onNodeWithText("Find your people").assertIsDisplayed()
        rule.onNodeWithText("Settings").performClick()
        rule.onNodeWithText("Keep Screen Awake").assertExists()
        rule.onNodeWithText("Home").performClick()
        rule.onNodeWithText("Host a Session").assertExists()
    }

    @Test
    fun hostFlow_startSendsHostServiceStart_andStopSendsStop() {
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        rule.onNodeWithText("Host a Session").performScrollTo().performClick()
        rule.onNodeWithText("Start Hosting").performScrollTo().performClick()
        rule.waitForIdle()

        // Permissions held, so the next thing is Android's screen-capture consent.
        val activity = rule.activity
        val consent = shadowOf(activity).nextStartedActivityForResult
        assertNotNull("screen-capture consent was not requested", consent)

        // Declining it explains why, without starting anything.
        shadowOf(activity).receiveResult(consent.intent, Activity.RESULT_CANCELED, null)
        rule.onNodeWithText("Screen capture needed").performScrollTo().assertIsDisplayed()

        // Accepting it starts the existing HostService with the grant.
        rule.onNodeWithText("Start Hosting").performScrollTo().performClick()
        rule.waitForIdle()
        val again = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(again.intent, Activity.RESULT_OK, Intent())
        rule.waitForIdle()
        val start = nextService()
        assertEquals(HostService::class.java.name, start?.component?.className)
        assertEquals(HostService.ACTION_START_BROADCAST, start?.action)

        // The service reports broadcasting through the repository; the screen follows real state.
        rule.runOnUiThread { repository.setBroadcasting(true) }
        rule.runOnUiThread { repository.setListeners(mapOf("192.168.43.12:41000" to android.os.SystemClock.elapsedRealtime())) }
        rule.onNodeWithText("You're hosting").assertExists()
        rule.onNodeWithText("192.168.43.12").performScrollTo().assertIsDisplayed()

        // Leaving the screen must not stop hosting.
        back()
        rule.waitForIdle()
        assertEquals(null, nextService())
        rule.onNodeWithText("You're hosting. Tap to manage.").assertExists()

        rule.onNodeWithText("Host a Session").performScrollTo().performClick()
        rule.onNodeWithText("Stop Sharing").performScrollTo().performClick()
        val stop = nextService()
        assertEquals(HostService.ACTION_STOP_BROADCAST, stop?.action)
        rule.runOnUiThread { repository.setBroadcasting(false) }
        rule.onNodeWithText("Session ended").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun joinFlow_joinStartsClientService_connectOpensSession_leaveReturns() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        rule.onNodeWithText("Join a Session").performScrollTo().performClick()
        rule.onNodeWithText("Looking for nearby listening sessions…").assertExists()

        // What DiscoveryManager publishes when a host answers. TEST-NET address: nothing will reply.
        val host = SessionInfo("Asmita Session", "192.0.2.1", 5000, "Asmita Session")
        rule.runOnUiThread {
            repository.updateDiscoveredSessions(listOf(host))
            repository.recordListenerCount(host.ipAddress, 1)
        }
        rule.onNodeWithText("Asmita Session").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("1 listening").assertExists()

        rule.onNodeWithText("Join Session").performScrollTo().performClick()
        rule.waitForIdle()
        val listen = nextService()
        assertEquals(ClientService::class.java.name, listen?.component?.className)
        assertEquals(ClientService.ACTION_START_LISTEN, listen?.action)
        assertEquals(ConnectionState.CONNECTING, repository.connectionState.value)

        // What SessionManager does on the host's JOIN_ACCEPT.
        rule.runOnUiThread {
            repository.setActiveSession(host)
            repository.setConnectionState(ConnectionState.CONNECTED)
        }
        rule.onNodeWithText("Listening together").assertExists()
        rule.onNodeWithText("Leave Session").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(ConnectionState.IDLE, repository.connectionState.value)
        rule.onNodeWithText("Find your people").assertExists()
    }
}
