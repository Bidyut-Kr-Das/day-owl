package com.example.dayowl.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayowl.model.SessionInfo
import com.example.dayowl.ui.components.ConnectionStatusIndicator
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.HostSessionCard
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.JoinSessionCard
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.components.rememberRobotController
import com.example.dayowl.ui.components.StatusTone
import com.example.dayowl.ui.theme.Spacing
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToHost: () -> Unit,
    onNavigateToJoin: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val username by viewModel.username.collectAsState()
    val isBroadcasting by viewModel.isBroadcasting.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()
    HomeContent(username, isBroadcasting, activeSession, onNavigateToHost, onNavigateToJoin, onNavigateToSettings)
}

/** Stateless so it can be previewed. */
@Composable
internal fun HomeContent(
    username: String,
    isBroadcasting: Boolean,
    activeSession: SessionInfo?,
    onHost: () -> Unit,
    onJoin: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeHeader(onSettings)
        Spacer(Modifier.height(Spacing.md))
        HomeHeading(username)
        RobotWelcome(isBroadcasting)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HostSessionCard(
                subtitle = if (isBroadcasting) "You're hosting. Tap to manage." else "Share what's playing on your phone.",
                onClick = onHost,
                modifier = Modifier.weight(1f)
            )
            JoinSessionCard(
                subtitle = activeSession?.let { "Listening to ${it.sessionName}" } ?: "Find someone sharing nearby.",
                onClick = onJoin,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        DayOwlCard(Modifier.fillMaxWidth()) {
            InfoRow(
                icon = Icons.Default.Wifi,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "No internet needed",
                subtitle = "Just connect to the same Wi-Fi or hotspot."
            )
        }
        Spacer(Modifier.height(Spacing.lg))
    }
}

@Composable
private fun HomeHeader(onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        AppMark()
        Spacer(Modifier.width(Spacing.sm))
        Text("Day Owl", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSettings) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeHeading(username: String) {
    if (username.isNotBlank()) {
        Text("Hi, $username", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Spacing.xs))
    }
    Text(
        "Ready to\nlisten together?",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(Spacing.sm))
    Text(
        "Your sound, shared with your little circle.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun RobotWelcome(isBroadcasting: Boolean) {
    val robot = rememberRobotController(RobotEvent.HOME)
    var bubble by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1500) // once the robot has walked in and starts to wave
        bubble = true
    }
    // Bubble above, robot in its own slot, chip below: none of them overlap.
    Column(Modifier.fillMaxWidth().padding(top = Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedVisibility(
            visible = bubble,
            enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.8f),
            modifier = Modifier.align(Alignment.End).height(52.dp)
        ) {
            val shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
            Text(
                "Hey! Ready to\nlisten together?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(max = 140.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        if (!bubble) Spacer(Modifier.height(52.dp))
        RobotCompanion(robot, Modifier.fillMaxWidth().height(220.dp), size = 210.dp, notes = true)
        // Green only while this phone really is broadcasting; otherwise a plain label.
        ConnectionStatusIndicator(
            text = if (isBroadcasting) "You're hosting" else "Local audio sharing",
            tone = if (isBroadcasting) StatusTone.LIVE else StatusTone.IDLE,
            chip = true,
            modifier = Modifier.padding(vertical = Spacing.sm)
        )
    }
}

/** The robot's visor as a small logo next to the app name. */
@Composable
private fun AppMark() {
    Box(
        Modifier
            .size(width = 36.dp, height = 26.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF3B3F50))
            .padding(4.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF07080B)),
        contentAlignment = Alignment.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(2) { Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFE8F0FF))) }
        }
    }
}
