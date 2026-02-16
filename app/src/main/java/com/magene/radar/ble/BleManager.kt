@file:Suppress("MissingPermission")

package com.magene.radar.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import no.nordicsemi.android.ble.BleManager as NordicBleManager
import no.nordicsemi.android.ble.callback.DataReceivedCallback

/** Scan result exposed to the UI. */
data class ScannedDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val device: BluetoothDevice,
)

/** Connection lifecycle state. */
enum class ConnectionState { DISCONNECTED, CONNECTING, CONNECTED, READY }

// ---------------------------------------------------------------------------
// Nordic BLE Manager (handles connect / services / read / write / notify)
// ---------------------------------------------------------------------------

class RadarBleManager(context: Context) : NordicBleManager(context) {

    private var cc02Char: BluetoothGattCharacteristic? = null

    private val _radarData = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    val radarData: SharedFlow<ByteArray> = _radarData.asSharedFlow()

    private val _connState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connState: StateFlow<ConnectionState> = _connState.asStateFlow()

    // --- Nordic overrides ---

    override fun isRequiredServiceSupported(gatt: BluetoothGatt): Boolean {
        val service = gatt.getService(BleConstants.SERVICE_UUID) ?: return false
        cc02Char = service.getCharacteristic(BleConstants.CC02_CHAR_UUID)
        return cc02Char != null
    }

    override fun initialize() {
        _connState.value = ConnectionState.READY

        val callback = DataReceivedCallback { _, data ->
            data.value?.let { _radarData.tryEmit(it) }
        }
        setNotificationCallback(cc02Char).with(callback)
        enableNotifications(cc02Char)
            .done { enableRadar() }
            .enqueue()
    }

    override fun onServicesInvalidated() {
        cc02Char = null
    }

    // --- Public helpers ---

    fun enableRadar() {
        writeCharacteristic(
            cc02Char,
            BleConstants.ENABLE_RADAR_CMD,
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
        ).enqueue()
    }

    fun disableRadar() {
        writeCharacteristic(
            cc02Char,
            BleConstants.DISABLE_RADAR_CMD,
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
        ).enqueue()
    }

    fun updateConnectionState(state: ConnectionState) {
        _connState.value = state
    }
}

// ---------------------------------------------------------------------------
// Scanner + connection orchestrator (thin wrapper used by ViewModel)
// ---------------------------------------------------------------------------

@SuppressLint("MissingPermission")
class BleScanner(private val context: Context) {

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var scanner: BluetoothLeScanner? = null

    private val _scannedDevices = MutableStateFlow<List<ScannedDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedDevice>> = _scannedDevices.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: return
            val entry = ScannedDevice(name, device.address, result.rssi, device)
            val current = _scannedDevices.value.toMutableList()
            val idx = current.indexOfFirst { it.address == entry.address }
            if (idx >= 0) current[idx] = entry else current.add(entry)
            _scannedDevices.value = current
        }
    }

    fun startScan() {
        if (_scanning.value) return
        scanner = adapter?.bluetoothLeScanner ?: return
        _scannedDevices.value = emptyList()

        val filters = listOf(
            ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(BleConstants.SERVICE_UUID))
                .build()
        )
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner?.startScan(filters, settings, scanCallback)
        _scanning.value = true
    }

    fun stopScan() {
        if (!_scanning.value) return
        scanner?.stopScan(scanCallback)
        _scanning.value = false
    }
}
