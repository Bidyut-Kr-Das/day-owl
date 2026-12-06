package com.example.dayowl.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.dayowl.ui.theme.Spacing

val CardShape = RoundedCornerShape(20.dp)

/** The bordered graphite panel every screen is built from, with a soft shadow beneath. */
@Composable
fun DayOwlCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = if (onClick != null) pressScale(interaction) else 1f
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(10.dp, CardShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CardShape)
            .background(color)
            .border(1.dp, borderColor, CardShape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        content = content
    )
}

/** Icon, title, optional subtitle and trailing slot: settings rows, info rows. */
@Composable
fun InfoRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(Spacing.sm))
            trailing()
        }
    }
}

@Composable
fun CardDivider() = HorizontalDivider(
    modifier = Modifier.padding(horizontal = Spacing.md),
    color = MaterialTheme.colorScheme.outlineVariant
)

/** Coloured circle behind an icon. */
@Composable
fun IconBadge(icon: ImageVector, container: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(10.dp, CircleShape, ambientColor = container, spotColor = container)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
    }
}

/** One measured fact on a session card. Only ever built from real state. */
data class SessionMetric(val icon: ImageVector, val text: String, val tint: Color? = null)

/** Title, subtitle, optional status in the corner and a row of [SessionMetric]s. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionInfoCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    status: (@Composable () -> Unit)? = null,
    metrics: List<SessionMetric> = emptyList()
) {
    DayOwlCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                status?.invoke()
            }
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (metrics.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.sm + Spacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    metrics.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(m.icon, null, Modifier.size(18.dp), tint = m.tint ?: MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                m.text,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Home's "Host a Session" entry. */
@Composable
fun HostSessionCard(subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) = ActionCard(
    title = "Host a Session",
    subtitle = subtitle,
    icon = Icons.Default.Sensors,
    badge = MaterialTheme.colorScheme.tertiary,
    onBadge = MaterialTheme.colorScheme.onTertiary,
    modifier = modifier,
    onClick = onClick
)

/** Home's "Join a Session" entry. */
@Composable
fun JoinSessionCard(subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) = ActionCard(
    title = "Join a Session",
    subtitle = subtitle,
    icon = Icons.Default.Search,
    badge = MaterialTheme.colorScheme.primary,
    onBadge = MaterialTheme.colorScheme.onPrimary,
    modifier = modifier,
    onClick = onClick
)

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: Color,
    onBadge: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    DayOwlCard(modifier = modifier.heightIn(min = 164.dp), onClick = onClick) {
        Column(Modifier.padding(Spacing.md).fillMaxSize()) {
            IconBadge(icon, container = badge, content = onBadge)
            Spacer(Modifier.height(Spacing.lg))
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(Spacing.xs))
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/** A device in a session: phone glyph, name, detail and its own connection indicator. */
@Composable
fun ConnectedDeviceItem(
    name: String,
    detail: String?,
    tone: StatusTone,
    statusText: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, tone.color().copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PhoneAndroid, null, tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        ConnectionStatusIndicator(statusText, tone)
    }
}
