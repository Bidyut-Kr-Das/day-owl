package com.example.dayowl.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.dayowl.ui.robot.RobotEvent
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayowl.ui.theme.Spacing

/**
 * Robot, headline, explanation and up to two actions. Every "nothing here" and "something went
 * wrong" screen uses this: no sessions, no network, host disconnected, permission required.
 */
@Composable
fun EmptyStateView(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    /** What the robot reacts to: puzzled for failures, waving goodbye for an ended session. */
    robotEvent: RobotEvent = RobotEvent.NOTHING_FOUND,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RobotCompanion(rememberRobotController(robotEvent), Modifier.fillMaxWidth().height(210.dp), size = 200.dp)
        Spacer(Modifier.height(Spacing.lg))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            PrimaryActionButton(actionLabel, onAction, Modifier.padding(horizontal = Spacing.lg))
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(Spacing.sm))
            SecondaryActionButton(secondaryLabel, onSecondary, Modifier.padding(horizontal = Spacing.lg))
        }
    }
}
