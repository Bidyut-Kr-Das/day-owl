package com.example.dayowl.ui.join

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.repository.ConnectionState
import com.example.dayowl.repository.EndReason
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel

/** How long discovery runs with no answer before the screen admits nothing was found. */
private const val SEARCH_TIMEOUT_MS = 12_000L

@Composable
fun JoinScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSession: () -> Unit = {},
    viewModel: JoinViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val sessions by viewModel.discoveredSessions.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val listenerCounts by viewModel.hostListenerCounts.collectAsState()
    val network by viewModel.localNetwork.collectAsState()
    val endReason by viewModel.endReason.collectAsState()

    // Bumped by Search Again; restarts discovery and the timeout.
    var searchRound by remember { mutableIntStateOf(0) }
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(searchRound) {
        viewModel.startDiscovery()
        timedOut = false
        delay(SEARCH_TIMEOUT_MS)
        timedOut = true
    }

    var selectedName by remember { mutableStateOf<String?>(null) }
    val selected = sessions.firstOrNull { it.hostName == selectedName }
        ?: sessions.firstOrNull { it.hostName == activeSession?.hostName }
        ?: sessions.firstOrNull()

    // A join this screen started: open the session when accepted, explain it when it times out.
    var pendingJoin by remember { mutableStateOf<SessionInfo?>(null) }
    var failedJoin by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(connectionState) {
        val pending = pendingJoin ?: return@LaunchedEffect
        when (connectionState) {
            ConnectionState.CONNECTED -> {
                pendingJoin = null
                onNavigateToSession()
            }
            ConnectionState.IDLE -> {
                pendingJoin = null
                if (endReason == EndReason.JOIN_FAILED) failedJoin = pending.sessionName
            }
            ConnectionState.CONNECTING -> Unit
        }
    }

    val join = { session: SessionInfo ->
        failedJoin = null
        pendingJoin = session
        viewModel.joinSession(session)
    }
    // Android 13+: the listening notification is hidden without this. Asked, never blocking.
    var awaitingPermission by remember { mutableStateOf<SessionInfo?>(null) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        awaitingPermission?.let(join)
        awaitingPermission = null
    }
    val requestJoin = { session: SessionInfo ->
        val needsAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) {
            awaitingPermission = session
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            join(session)
        }
    }

    DiscoverContent(
        state = DiscoverState(
            sessions = sessions,
            listenerCounts = listenerCounts,
            selected = selected,
            joinedHost = activeSession?.hostName,
            // "" when the join was started before this screen was recreated: still connecting, host unknown.
            connectingHost = if (connectionState == ConnectionState.CONNECTING) pendingJoin?.hostName ?: "" else null,
            failedJoin = failedJoin,
            network = network,
            timedOut = timedOut
        ),
        onBack = onNavigateBack,
        onSelect = { selectedName = it.hostName },
        onJoin = requestJoin,
        onOpen = onNavigateToSession,
        onLeave = { viewModel.leaveSession() },
        onSearchAgain = { searchRound++ }
    )
}
