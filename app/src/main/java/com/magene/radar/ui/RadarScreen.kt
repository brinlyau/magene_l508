package com.magene.radar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.magene.radar.ble.ConnectionState
import com.magene.radar.radar.RadarTarget
import com.magene.radar.radar.ThreatLevel

private val ThreatNone = Color(0xFF4CAF50)
private val ThreatApproaching = Color(0xFFFFC107)
private val ThreatFast = Color(0xFFF44336)

@Composable
fun RadarScreen(
    connectionState: ConnectionState,
    targets: List<RadarTarget>,
    onDisconnect: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        // Connection status bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            when (connectionState) {
                                ConnectionState.READY -> Color.Green
                                ConnectionState.CONNECTED -> Color.Yellow
                                ConnectionState.CONNECTING -> Color.Yellow
                                ConnectionState.DISCONNECTED -> Color.Red
                            }
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when (connectionState) {
                        ConnectionState.READY -> "Connected"
                        ConnectionState.CONNECTED -> "Discovering services..."
                        ConnectionState.CONNECTING -> "Connecting..."
                        ConnectionState.DISCONNECTED -> "Disconnected"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Button(onClick = onDisconnect) {
                Text("Disconnect")
            }
        }

        Spacer(Modifier.height(16.dp))

        // Vehicle count
        Text(
            "Vehicles: ${targets.size}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = when {
                targets.isEmpty() -> MaterialTheme.colorScheme.onSurface
                targets.any { it.threat == ThreatLevel.FAST } -> ThreatFast
                else -> ThreatApproaching
            },
        )

        Spacer(Modifier.height(16.dp))

        if (targets.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No vehicles detected",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(targets, key = { it.index }) { target ->
                    TargetCard(target)
                }
            }
        }
    }
}

@Composable
private fun TargetCard(target: RadarTarget) {
    val color = when (target.threat) {
        ThreatLevel.NONE -> ThreatNone
        ThreatLevel.APPROACHING -> ThreatApproaching
        ThreatLevel.FAST -> ThreatFast
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Threat indicator dot
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(12.dp))

            // Target info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Vehicle ${target.index}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    target.threat.label.replaceFirstChar { it.uppercase() },
                    color = color,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            // Range
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "%.0f m".format(target.rangeM),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "%.0f km/h".format(target.speedKmh),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
        }
    }
}
