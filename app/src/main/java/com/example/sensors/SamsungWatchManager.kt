package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class WearWatchNode(
    val id: String,
    val displayName: String,
    val isNearby: Boolean,
    val hasImhotepCompanion: Boolean = false
)

data class BluetoothWatchDevice(
    val name: String,
    val address: String,
    val isSamsungWatch: Boolean,
    val isBonded: Boolean
)

enum class BleGattStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED_STREAMING,
    ERROR
}

data class WatchVitalPayload(
    val metricType: String,
    val value: Double,
    val unit: String,
    val deviceName: String
)

data class SamsungWatchConnectionState(
    val bluetoothSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val hasConnectPermission: Boolean = false,
    val hasScanPermission: Boolean = false,
    val wearOsAvailable: Boolean = true,
    val wearNodes: List<WearWatchNode> = emptyList(),
    val bondedWatches: List<BluetoothWatchDevice> = emptyList(),
    val discoveredBleWatches: List<BluetoothWatchDevice> = emptyList(),
    val isScanning: Boolean = false,
    val bleGattStatus: BleGattStatus = BleGattStatus.DISCONNECTED,
    val connectedWatchName: String? = null,
    val connectedWatchAddress: String? = null,
    val liveHeartRateBpm: Int? = null,
    val lastWatchSyncMessage: String? = null,
    val galaxyWearableInstalled: Boolean = false,
    val samsungHealthInstalled: Boolean = false
)

object BleHeartRateParser {
    fun parseHeartRateMeasurement(bytes: ByteArray): Int? {
        if (bytes.size < 2) return null
        val flags = bytes[0].toInt() and 0xFF
        val isUint16 = (flags and 0x01) != 0
        val bpm = if (isUint16) {
            if (bytes.size < 3) return null
            (bytes[1].toInt() and 0xFF) or ((bytes[2].toInt() and 0xFF) shl 8)
        } else {
            bytes[1].toInt() and 0xFF
        }
        return bpm.takeIf { it in 20..260 }
    }

    fun isLikelySamsungOrWearable(name: String?, majorDeviceClass: Int?): Boolean {
        val normalized = name.orEmpty().trim().lowercase()
        val matchesKeyword = normalized.contains("galaxy watch") ||
            normalized.contains("samsung") ||
            normalized.contains("gear s") ||
            normalized.contains("gear fit") ||
            normalized.contains("watch")
        val isWearableClass = majorDeviceClass == BluetoothClass.Device.Major.WEARABLE
        return matchesKeyword || isWearableClass
    }

    fun parseWatchMessagePayload(rawJson: String, fallbackNodeName: String): WatchVitalPayload? {
        return try {
            val obj = JSONObject(rawJson)
            val metric = obj.optString("metricType", "").uppercase()
            val value = obj.optDouble("value", Double.NaN)
            val allowed = setOf("GLUCOSE", "HEART_RATE", "STEPS", "SLEEP_HOURS", "SPO2")
            if (metric !in allowed || value.isNaN() || value < 0.0) return null
            val defaultUnit = when (metric) {
                "GLUCOSE" -> "mg/dL"
                "HEART_RATE" -> "bpm"
                "STEPS" -> "steps"
                "SLEEP_HOURS" -> "hrs"
                else -> "%"
            }
            val unit = obj.optString("unit", defaultUnit).ifBlank { defaultUnit }
            val deviceName = obj.optString("deviceName", fallbackNodeName).ifBlank { fallbackNodeName }
            WatchVitalPayload(
                metricType = metric,
                value = value,
                unit = unit,
                deviceName = deviceName
            )
        } catch (_: Exception) {
            null
        }
    }
}

class SamsungWatchManager(
    context: Context,
    private val onCompanionVitalReceived: ((WatchVitalPayload) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(SamsungWatchConnectionState())
    val state: StateFlow<SamsungWatchConnectionState> = _state.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var scanTimeoutJob: Job? = null
    private var activeScanCallback: ScanCallback? = null
    private var messageListener: MessageClient.OnMessageReceivedListener? = null

    init {
        registerWearMessageListener()
        refreshDevices()
    }

    fun requiredBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun refreshDevices() {
        val adapter = bluetoothAdapter()
        val connectGranted = hasConnectPermission()
        val scanGranted = hasScanPermission()

        val bondedList = if (adapter != null && connectGranted) {
            readBondedWatches(adapter)
        } else {
            emptyList()
        }

        _state.update { current ->
            current.copy(
                bluetoothSupported = adapter != null,
                bluetoothEnabled = adapter?.isEnabled == true,
                hasConnectPermission = connectGranted,
                hasScanPermission = scanGranted,
                bondedWatches = bondedList,
                galaxyWearableInstalled = isPackageInstalled(PKG_GALAXY_WEARABLE),
                samsungHealthInstalled = isPackageInstalled(PKG_SAMSUNG_HEALTH)
            )
        }

        scope.launch {
            queryWearOsNodes()
        }
    }

    private suspend fun queryWearOsNodes() {
        try {
            val connectedNodes = Wearable.getNodeClient(appContext).connectedNodes.awaitResult()
            val capabilityInfo = runCatching {
                Wearable.getCapabilityClient(appContext)
                    .getCapability(CAPABILITY_IMHOTEP_WATCH, CapabilityClient.FILTER_REACHABLE)
                    .awaitResult()
            }.getOrNull()

            val capableNodeIds = capabilityInfo?.nodes?.map { it.id }?.toSet().orEmpty()
            val mapped = connectedNodes.map { node ->
                WearWatchNode(
                    id = node.id,
                    displayName = node.displayName.ifBlank { "Galaxy Watch (Wear OS)" },
                    isNearby = node.isNearby,
                    hasImhotepCompanion = node.id in capableNodeIds
                )
            }
            _state.update {
                it.copy(
                    wearOsAvailable = true,
                    wearNodes = mapped,
                    lastWatchSyncMessage = if (mapped.isNotEmpty()) {
                        "${mapped.size} Wear OS watch node(s) reachable"
                    } else {
                        it.lastWatchSyncMessage
                    }
                )
            }
        } catch (e: Exception) {
            Log.d(TAG, "Wear OS node discovery unavailable: ${e.message}")
            _state.update {
                it.copy(
                    wearOsAvailable = false,
                    wearNodes = emptyList()
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun readBondedWatches(adapter: BluetoothAdapter): List<BluetoothWatchDevice> {
        return try {
            adapter.bondedDevices.orEmpty()
                .mapNotNull { device ->
                    val name = device.name ?: return@mapNotNull null
                    val majorClass = device.bluetoothClass?.majorDeviceClass
                    val isWatch = BleHeartRateParser.isLikelySamsungOrWearable(name, majorClass)
                    if (!isWatch) return@mapNotNull null
                    BluetoothWatchDevice(
                        name = name,
                        address = device.address,
                        isSamsungWatch = name.contains("galaxy", ignoreCase = true) ||
                            name.contains("samsung", ignoreCase = true) ||
                            name.contains("gear", ignoreCase = true),
                        isBonded = true
                    )
                }
                .sortedByDescending { it.isSamsungWatch }
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing Bluetooth connect permission", se)
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startBleWatchScan() {
        val adapter = bluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(lastWatchSyncMessage = "Enable Bluetooth on this device to scan for Galaxy Watch BLE sensors.") }
            return
        }
        if (!hasScanPermission() || !hasConnectPermission()) {
            _state.update { it.copy(lastWatchSyncMessage = "Grant Bluetooth permission to scan nearby watches.") }
            return
        }
        if (_state.value.isScanning) return

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update { it.copy(lastWatchSyncMessage = "BLE scanner unavailable on this hardware.") }
            return
        }

        val discovered = LinkedHashMap<String, BluetoothWatchDevice>()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val deviceName = try {
                    device.name ?: result.scanRecord?.deviceName
                } catch (_: SecurityException) {
                    null
                } ?: return
                val hasHeartRateService = result.scanRecord?.serviceUuids
                    ?.any { it.uuid == HEART_RATE_SERVICE_UUID } == true
                val isWatch = BleHeartRateParser.isLikelySamsungOrWearable(
                    deviceName,
                    try {
                        device.bluetoothClass?.majorDeviceClass
                    } catch (_: SecurityException) {
                        null
                    }
                )
                if (!isWatch && !hasHeartRateService) return

                discovered[device.address] = BluetoothWatchDevice(
                    name = deviceName,
                    address = device.address,
                    isSamsungWatch = deviceName.contains("galaxy", ignoreCase = true) ||
                        deviceName.contains("samsung", ignoreCase = true) ||
                        deviceName.contains("gear", ignoreCase = true),
                    isBonded = try {
                        device.bondState == BluetoothDevice.BOND_BONDED
                    } catch (_: SecurityException) {
                        false
                    }
                )
                _state.update { it.copy(discoveredBleWatches = discovered.values.toList()) }
            }

            override fun onScanFailed(errorCode: Int) {
                _state.update {
                    it.copy(
                        isScanning = false,
                        lastWatchSyncMessage = "BLE scan error ($errorCode)"
                    )
                }
            }
        }

        activeScanCallback = callback
        _state.update {
            it.copy(
                isScanning = true,
                discoveredBleWatches = emptyList(),
                lastWatchSyncMessage = "Scanning for Galaxy Watch & BLE Heart Rate sensors..."
            )
        }

        try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, callback)
        } catch (e: Exception) {
            Log.w(TAG, "Failed starting BLE scan", e)
            activeScanCallback = null
            _state.update {
                it.copy(
                    isScanning = false,
                    lastWatchSyncMessage = "Could not start BLE scan: ${e.message}"
                )
            }
            return
        }

        scanTimeoutJob?.cancel()
        scanTimeoutJob = scope.launch {
            delay(BLE_SCAN_DURATION_MS)
            stopBleWatchScan()
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleWatchScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        val callback = activeScanCallback ?: return
        activeScanCallback = null
        try {
            bluetoothAdapter()?.bluetoothLeScanner?.stopScan(callback)
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping BLE scan", e)
        }
        _state.update { current ->
            current.copy(
                isScanning = false,
                lastWatchSyncMessage = if (current.discoveredBleWatches.isEmpty()) {
                    "Scan complete. No BLE Heart Rate watch broadcasting nearby."
                } else {
                    "Found ${current.discoveredBleWatches.size} BLE watch sensor(s)."
                }
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectBleHeartRate(address: String, displayName: String) {
        val adapter = bluetoothAdapter()
        if (adapter == null || !hasConnectPermission()) {
            _state.update { it.copy(lastWatchSyncMessage = "Grant Bluetooth permission before connecting.") }
            return
        }
        stopBleWatchScan()
        disconnectBleGatt()

        val device = try {
            adapter.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            _state.update { it.copy(lastWatchSyncMessage = "Invalid watch Bluetooth address") }
            return
        }

        _state.update {
            it.copy(
                bleGattStatus = BleGattStatus.CONNECTING,
                connectedWatchName = displayName,
                connectedWatchAddress = address,
                liveHeartRateBpm = null,
                lastWatchSyncMessage = "Connecting to $displayName Heart Rate GATT..."
            )
        }

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    gatt.close()
                    if (activeGatt == gatt) activeGatt = null
                    _state.update {
                        it.copy(
                            bleGattStatus = BleGattStatus.ERROR,
                            lastWatchSyncMessage = "$displayName GATT connection closed (status $status)."
                        )
                    }
                    return
                }
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    try {
                        gatt.discoverServices()
                    } catch (se: SecurityException) {
                        Log.w(TAG, "Missing permission for discoverServices", se)
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt.close()
                    if (activeGatt == gatt) activeGatt = null
                    _state.update {
                        it.copy(
                            bleGattStatus = BleGattStatus.DISCONNECTED,
                            connectedWatchName = null,
                            connectedWatchAddress = null,
                            liveHeartRateBpm = null,
                            lastWatchSyncMessage = "Disconnected from $displayName"
                        )
                    }
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _state.update {
                        it.copy(
                            bleGattStatus = BleGattStatus.ERROR,
                            lastWatchSyncMessage = "Service discovery failed on $displayName"
                        )
                    }
                    return
                }
                val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
                val hrChar = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
                if (hrChar == null) {
                    _state.update {
                        it.copy(
                            bleGattStatus = BleGattStatus.ERROR,
                            lastWatchSyncMessage = "$displayName connected, but BLE Heart Rate (0x180D) broadcasting isn't active on the watch."
                        )
                    }
                    return
                }
                try {
                    gatt.setCharacteristicNotification(hrChar, true)
                    val cccd = hrChar.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG_UUID)
                    if (cccd != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(cccd)
                        }
                    }
                    _state.update {
                        it.copy(
                            bleGattStatus = BleGattStatus.CONNECTED_STREAMING,
                            lastWatchSyncMessage = "Subscribed to live Heart Rate from $displayName"
                        )
                    }
                } catch (se: SecurityException) {
                    Log.w(TAG, "Missing permission writing HR descriptor", se)
                }
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                    BleHeartRateParser.parseHeartRateMeasurement(value)?.let { bpm ->
                        _state.update {
                            it.copy(
                                bleGattStatus = BleGattStatus.CONNECTED_STREAMING,
                                liveHeartRateBpm = bpm
                            )
                        }
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                    characteristic.uuid == HEART_RATE_MEASUREMENT_UUID
                ) {
                    @Suppress("DEPRECATION")
                    val bytes = characteristic.value ?: return
                    BleHeartRateParser.parseHeartRateMeasurement(bytes)?.let { bpm ->
                        _state.update {
                            it.copy(
                                bleGattStatus = BleGattStatus.CONNECTED_STREAMING,
                                liveHeartRateBpm = bpm
                            )
                        }
                    }
                }
            }
        }

        try {
            activeGatt = device.connectGatt(appContext, false, callback, BluetoothDevice.TRANSPORT_LE)
        } catch (se: SecurityException) {
            _state.update {
                it.copy(
                    bleGattStatus = BleGattStatus.ERROR,
                    lastWatchSyncMessage = "Permission denied connecting to $displayName"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectBleGatt() {
        val gatt = activeGatt
        activeGatt = null
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing GATT", e)
        }
        _state.update {
            it.copy(
                bleGattStatus = BleGattStatus.DISCONNECTED,
                connectedWatchName = null,
                connectedWatchAddress = null,
                liveHeartRateBpm = null
            )
        }
    }

    fun sendSyncRequestToWatch(nodeId: String, nodeName: String) {
        scope.launch {
            try {
                Wearable.getMessageClient(appContext)
                    .sendMessage(nodeId, PATH_SYNC_REQUEST, "SYNC_VITALS".toByteArray())
                    .awaitResult()
                _state.update {
                    it.copy(lastWatchSyncMessage = "Sent Wear OS telemetry sync request to $nodeName.")
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(lastWatchSyncMessage = "Unable to reach $nodeName: ${e.localizedMessage ?: "disconnected"}")
                }
            }
        }
    }

    fun openCompanionAppOrStore(packageName: String) {
        val pm = appContext.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launchIntent)
        } else {
            val storeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(storeIntent) }
        }
    }

    private fun registerWearMessageListener() {
        val listener = MessageClient.OnMessageReceivedListener { event: MessageEvent ->
            if (event.path == PATH_VITALS_PUSH) {
                val raw = event.data.toString(Charsets.UTF_8)
                val payload = BleHeartRateParser.parseWatchMessagePayload(raw, "Galaxy Watch")
                if (payload != null) {
                    _state.update {
                        it.copy(
                            liveHeartRateBpm = if (payload.metricType == "HEART_RATE") {
                                payload.value.toInt()
                            } else {
                                it.liveHeartRateBpm
                            },
                            lastWatchSyncMessage = "Received ${payload.value} ${payload.unit} from ${payload.deviceName}"
                        )
                    }
                    onCompanionVitalReceived?.invoke(payload)
                }
            }
        }
        messageListener = listener
        runCatching {
            Wearable.getMessageClient(appContext).addListener(listener)
        }
    }

    fun release() {
        stopBleWatchScan()
        disconnectBleGatt()
        messageListener?.let { listener ->
            runCatching { Wearable.getMessageClient(appContext).removeListener(listener) }
        }
        messageListener = null
        scope.cancel()
    }

    private fun bluetoothAdapter(): BluetoothAdapter? {
        val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            val pm = appContext.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { ex ->
            if (cont.isActive) cont.resumeWithException(ex)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    companion object {
        private const val TAG = "SamsungWatchMgr"
        private const val BLE_SCAN_DURATION_MS = 10_000L
        const val PKG_GALAXY_WEARABLE = "com.samsung.android.app.watchmanager"
        const val PKG_SAMSUNG_HEALTH = "com.sec.android.app.shealth"
        const val CAPABILITY_IMHOTEP_WATCH = "imhotep_watch_companion"
        const val PATH_SYNC_REQUEST = "/imhotep/sync_request"
        const val PATH_VITALS_PUSH = "/imhotep/vitals"

        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180D-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID: UUID = UUID.fromString("00002A37-0000-1000-8000-00805f9b34fb")
        val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
