package com.example.dayowl.ui.host

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.dayowl.ui.components.DisplayNameDialog
import com.example.dayowl.ui.components.rememberElapsed
import org.koin.androidx.compose.koinViewModel

/** Why the last attempt to start hosting did not start. */
internal enum class HostError { AudioDenied, ProjectionCancelled, ServiceFailed }

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Android 13+ hides a foreground service's notification until this is granted. */
private fun Context.notificationsAllowed() =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || granted(Manifest.permission.POST_NOTIFICATIONS)

/**
 * Owns the permission and screen-capture prompts and picks setup vs. active hosting from real
 * broadcast state. Leaving this screen never stops the broadcast.
 */
@Composable
fun HostScreen(
    onNavigateBack: () -> Unit,
    viewModel: HostViewModel = koinViewModel()
) {
    val context = LocalContext.current
    var error by remember { mutableStateOf<HostError?>(null) }
    var editingName by remember { mutableStateOf(false) }
    // Duration of the session the user just stopped from this screen, for the "Session ended" note.
    var endedAfter by remember { mutableStateOf<String?>(null) }
    // Hosting began from this screen just now, so the robot celebrates on the way in.
    var startedHere by remember { mutableStateOf(false) }

    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        error = when {
            result.resultCode != Activity.RESULT_OK || data == null -> HostError.ProjectionCancelled
            !viewModel.startBroadcast(data) -> HostError.ServiceFailed
            else -> null
        }
        startedHere = error == null
    }
    val launchProjection = {
        endedAfter = null
        projectionLauncher.launch(context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
    }
    // Notifications are asked alongside audio but never block hosting: without them the service
    // still runs, the user just loses the notification and its Stop action.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.granted(Manifest.permission.RECORD_AUDIO)) {
            error = null
            launchProjection()
        } else {
            error = HostError.AudioDenied
        }
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HostViewModel.HostEvent.RequestProjection -> {
                    val needed = buildList {
                        if (!context.granted(Manifest.permission.RECORD_AUDIO)) add(Manifest.permission.RECORD_AUDIO)
                        if (!context.notificationsAllowed()) add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (needed.isEmpty()) launchProjection() else permissionLauncher.launch(needed.toTypedArray())
                }
            }
        }
    }

    val isBroadcasting by viewModel.isBroadcasting.collectAsState()
    val listeners by viewModel.listeners.collectAsState()
    val startedAt by viewModel.broadcastStartedAt.collectAsState()
    val username by viewModel.username.collectAsState()
    val network by viewModel.localNetwork.collectAsState()
    val elapsed = rememberElapsed(startedAt)

    if (editingName) {
        DisplayNameDialog(
            current = username,
            onSave = { viewModel.updateUsername(it); editingName = false },
            onDismiss = { editingName = false }
        )
    }

    Crossfade(targetState = isBroadcasting, label = "HostState") { live ->
        if (live) {
            ActiveHostingContent(
                deviceName = username.ifBlank { "This phone" },
                network = network,
                listeners = listeners,
                elapsed = elapsed,
                notificationsOff = !context.notificationsAllowed(),
                celebrate = startedHere,
                onClose = onNavigateBack,
                onStop = {
                    endedAfter = elapsed
                    viewModel.stopBroadcast()
                }
            )
        } else {
            HostSetupContent(
                username = username,
                network = network,
                error = error,
                endedAfter = endedAfter,
                onNavigateBack = onNavigateBack,
                onEditName = { editingName = true },
                onStart = { viewModel.onStartClicked() },
                onOpenAppSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    )
                }
            )
        }
    }
}
