package com.magene.radar.viewmodel

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.magene.radar.ble.BleScanner
import com.magene.radar.ble.ConnectionState
import com.magene.radar.ble.RadarBleManager
import com.magene.radar.ble.ScannedDevice
import com.magene.radar.radar.RadarParser
import com.magene.radar.radar.RadarTarget
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RadarViewModel(application: Application) : AndroidViewModel(application) {

    private val bleScanner = BleScanner(application)
    private val bleManager = RadarBleManager(application)

    val scannedDevices: StateFlow<List<ScannedDevice>> = bleScanner.scannedDevices
    val connectionState: StateFlow<ConnectionState> = bleManager.connState
    val scanning: StateFlow<Boolean> = bleScanner.scanning

    /** Combined active target list from the most recent group-A and group-B frames. */
    private val _targets = MutableStateFlow<List<RadarTarget>>(emptyList())
    val targets: StateFlow<List<RadarTarget>> = _targets.asStateFlow()

    private var groupA: List<RadarTarget> = emptyList()
    private var groupB: List<RadarTarget> = emptyList()

    init {
        // Parse incoming radar notifications into targets.
        viewModelScope.launch {
            bleManager.radarData.collect { data ->
                val frame = RadarParser.parseFrame(data) ?: return@collect
                if (frame.group == 0x30) groupA = frame.targets else groupB = frame.targets
                _targets.value = (groupA + groupB).filter { it.active }
            }
        }

        // Clear targets on disconnect.
        viewModelScope.launch {
            bleManager.connState.collect { state ->
                if (state == ConnectionState.DISCONNECTED) {
                    groupA = emptyList()
                    groupB = emptyList()
                    _targets.value = emptyList()
                }
            }
        }
    }

    fun startScan() = bleScanner.startScan()
    fun stopScan() = bleScanner.stopScan()

    @Suppress("MissingPermission")
    fun connect(device: BluetoothDevice) {
        bleScanner.stopScan()
        bleManager.updateConnectionState(ConnectionState.CONNECTING)
        bleManager.connect(device)
            .retry(3, 200)
            .useAutoConnect(false)
            .enqueue()
    }

    fun disconnect() {
        bleManager.disableRadar()
        bleManager.disconnect().enqueue()
    }
}
