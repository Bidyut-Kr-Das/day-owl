package com.example.dayowl.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.dayowl.audio.AudioConfig
import com.example.dayowl.ui.components.CardDivider
import com.example.dayowl.ui.components.CardShape
import com.example.dayowl.ui.components.DayOwlCard
import com.example.dayowl.ui.components.DisplayNameDialog
import com.example.dayowl.ui.components.InfoRow
import com.example.dayowl.ui.components.RobotCompanion
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.components.rememberRobotController
import com.example.dayowl.ui.theme.Spacing

/** Read from the encoder's own constants so this row cannot drift from what is actually sent. */
private val AUDIO_QUALITY =
    "Opus · ${AudioConfig.SAMPLE_RATE / 1000} kHz " +
        (if (AudioConfig.CHANNELS == 2) "stereo" else "mono") +
        " · ${AudioConfig.OPUS_BITRATE / 1000} kbps"

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val username by viewModel.username.collectAsState()
    val keepAwake by viewModel.keepScreenAwake.collectAsState()
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }
    SettingsContent(
        username = username,
        keepScreenAwake = keepAwake,
        version = version,
        onSaveName = viewModel::updateUsername,
        onKeepScreenAwake = viewModel::setKeepScreenAwake
    )
}

@Composable
internal fun SettingsContent(
    username: String,
    keepScreenAwake: Boolean,
    version: String?,
    onSaveName: (String) -> Unit,
    onKeepScreenAwake: (Boolean) -> Unit
) {
    var editingName by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    if (editingName) DisplayNameDialog(username, onSave = { onSaveName(it); editingName = false }, onDismiss = { editingName = false })
    if (showPrivacy) PrivacyDialog { showPrivacy = false }

    val chevron: @Composable () -> Unit = {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.md)
    ) {
        Spacer(Modifier.height(Spacing.lg))
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(Spacing.md))

        DayOwlCard(Modifier.fillMaxWidth()) {
            InfoRow(Icons.Default.GraphicEq, "Audio Quality", subtitle = AUDIO_QUALITY, iconTint = MaterialTheme.colorScheme.primary)
            CardDivider()
            InfoRow(Icons.Default.Person, "Display Name", subtitle = username.ifBlank { "Not set" }, onClick = { editingName = true }, trailing = chevron)
            CardDivider()
            // Not a choice: discovery always probes every local subnet. Shown so it is not a mystery.
            InfoRow(Icons.Default.Wifi, "Discovery", subtitle = "Automatic · Wi-Fi & hotspot")
            CardDivider()
            InfoRow(
                Icons.Default.ScreenLockPortrait,
                "Keep Screen Awake",
                subtitle = "While hosting or listening",
                onClick = { onKeepScreenAwake(!keepScreenAwake) },
                trailing = {
                    Switch(
                        checked = keepScreenAwake,
                        onCheckedChange = onKeepScreenAwake,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            "Your display name is what nearby phones see. Keeping the screen on gives the steadiest sound while hosting.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs)
        )

        Spacer(Modifier.height(Spacing.md))
        DayOwlCard(Modifier.fillMaxWidth()) {
            InfoRow(Icons.Default.Info, "About Day Owl", subtitle = version?.let { "Version $it" })
            CardDivider()
            InfoRow(Icons.Default.PrivacyTip, "Privacy Information", onClick = { showPrivacy = true }, trailing = chevron)
        }

        Spacer(Modifier.height(Spacing.md))
        RobotCompanion(rememberRobotController(RobotEvent.IDLE), Modifier.size(120.dp), size = 110.dp)
    }
}

@Composable
private fun PrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = CardShape,
        title = { Text("Privacy") },
        text = {
            Text(
                "Day Owl has no account and no server. Audio goes only to phones on your local " +
                    "network that join you, and is never recorded. The app keeps two things on this " +
                    "phone: your display name and the Keep Screen Awake setting."
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
    )
}
