package com.example.dayowl.ui.debug

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.dayowl.ui.robot.LocalRobotRuntime
import com.example.dayowl.ui.robot.ROBOT_MODEL_PATH
import com.example.dayowl.ui.robot.RobotAnimationState
import com.example.dayowl.ui.robot.RobotMotion
import com.example.dayowl.ui.robot.RobotRuntimeState
import com.example.dayowl.ui.robot.motionFor3D
import com.example.dayowl.ui.robot.resolveClip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.dayowl.ui.components.DayOwlTopBar
import com.example.dayowl.ui.components.ScreenTitle
import com.example.dayowl.ui.components.StatRow
import com.example.dayowl.ui.theme.Spacing

@Composable
fun DebugScreen(onNavigateBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            DayOwlTopBar(onNavigateBack = onNavigateBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                end = Spacing.lg,
                bottom = Spacing.xxl
            )
        ) {
            item { ScreenTitle("Debug") }
            item {
                Text(
                    text = "Runtime counters live in logcat and are not read back into the UI. " +
                        "Rows stay blank until they are.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.lg)
                )
            }

            section("Capture", listOf("Capture status", "Bytes captured"))
            section("Transport", listOf("Packets sent", "Packets received", "Dropped packets"))
            section("Buffer", listOf("Average latency", "Jitter", "Buffer fill"))
            robotSection()
        }
    }
}

/** What the robot can actually do on this build and device, state by state. */
private fun LazyListScope.robotSection() {
    item { SectionHeader("Robot") }
    item {
        val runtime = LocalRobotRuntime.current
        val clips = (runtime as? RobotRuntimeState.Ready)?.runtime?.clipNames?.collectAsState()?.value
        val renderer = when (runtime) {
            RobotRuntimeState.Loading -> "Loading"
            RobotRuntimeState.ModelMissing -> "2D placeholder (no $ROBOT_MODEL_PATH)"
            RobotRuntimeState.RendererFailed -> "2D placeholder (3D engine failed to start)"
            is RobotRuntimeState.Ready -> if (clips == null) "3D, model not shown yet" else "3D, ${clips.size} clips"
        }
        Column {
            StatRow(label = "Renderer", value = renderer)
            if (clips != null) {
                RobotAnimationState.entries.forEach { state ->
                    StatRow(
                        label = state.name,
                        value = when (motionFor3D(state, clips)) {
                            RobotMotion.CLIP -> "clip “${resolveClip(state, clips)}”"
                            RobotMotion.PROCEDURAL -> "whole-body motion"
                            RobotMotion.NONE -> "not supported"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(Spacing.xs))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private fun LazyListScope.section(title: String, labels: List<String>) {
    item {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    items(labels.size) { index ->
        StatRow(label = labels[index], value = null)
    }
    item { Spacer(modifier = Modifier.height(Spacing.lg)) }
}
