package com.magene.radar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.magene.radar.ble.ConnectionState
import com.magene.radar.ui.RadarScreen
import com.magene.radar.ui.ScanScreen
import com.magene.radar.viewmodel.RadarViewModel

@Composable
fun RadarApp(viewModel: RadarViewModel) {
    val connectionState by viewModel.connectionState.collectAsState()
    val devices by viewModel.scannedDevices.collectAsState()
    val targets by viewModel.targets.collectAsState()
    val scanning by viewModel.scanning.collectAsState()

    when (connectionState) {
        ConnectionState.DISCONNECTED -> {
            ScanScreen(
                devices = devices,
                scanning = scanning,
                onStartScan = viewModel::startScan,
                onStopScan = viewModel::stopScan,
                onDeviceTap = { viewModel.connect(it.device) },
            )
        }
        else -> {
            RadarScreen(
                connectionState = connectionState,
                targets = targets,
                onDisconnect = viewModel::disconnect,
            )
        }
    }
}
