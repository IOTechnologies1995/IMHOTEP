package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.WearableDevice
import com.example.sensors.BleGattStatus
import com.example.sensors.BluetoothWatchDevice
import com.example.sensors.SamsungWatchConnectionState
import com.example.sensors.SamsungWatchManager
import com.example.sensors.WearWatchNode
import com.example.ui.components.ImhotepCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmberRa
import com.example.ui.theme.LotusEmerald
import com.example.ui.theme.NileSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PapyrusBorder
import com.example.ui.theme.PharaohGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.ScarabCyan

@Composable
fun SamsungWatchSection(
    watchState: SamsungWatchConnectionState,
    watchManager: SamsungWatchManager,
    pairedDevices: List<WearableDevice>,
    onRegisterWatchDevice: (name: String, brand: String) -> Unit,
    onSaveHeartRateBpm: (bpm: Int, watchName: String) -> Unit
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        watchManager.refreshDevices()
    }

    val pairedNames = remember(pairedDevices) {
        pairedDevices.map { it.deviceName.lowercase() }.toSet()
    }

    val combinedBtWatches = remember(watchState.bondedWatches, watchState.discoveredBleWatches) {
        val map = LinkedHashMap<String, BluetoothWatchDevice>()
        watchState.bondedWatches.forEach { map[it.address] = it }
        watchState.discoveredBleWatches.forEach { map.putIfAbsent(it.address, it) }
        map.values.toList()
    }

    val statusText: String
    val statusColor = when {
        watchState.bleGattStatus == BleGattStatus.CONNECTED_STREAMING -> {
            statusText = "Streaming HR"
            LotusEmerald
        }
        watchState.wearNodes.isNotEmpty() -> {
            statusText = "${watchState.wearNodes.size} Watch Node"
            LotusEmerald
        }
        !watchState.hasConnectPermission -> {
            statusText = "BT Permission"
            AmberRa
        }
        !watchState.bluetoothSupported -> {
            statusText = "Companion Mode"
            PharaohGold
        }
        else -> {
            statusText = "Ready"
            ScarabCyan
        }
    }

    ImhotepCard(goldAccent = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Watch,
                    contentDescription = null,
                    tint = PharaohGold
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(id = R.string.samsung_watch_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(id = R.string.samsung_watch_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = SandstoneMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = statusText, color = statusColor)
                IconButton(
                    onClick = { watchManager.refreshDevices() },
                    modifier = Modifier.testTag("refresh_samsung_watch_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Samsung Watch connection",
                        tint = ScarabCyan
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live BLE Heart Rate Banner if connecting or streaming
        if (watchState.bleGattStatus != BleGattStatus.DISCONNECTED || watchState.liveHeartRateBpm != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NileSlate,
                border = BorderStroke(1.dp, ScarabCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = AlertCoral
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = watchState.connectedWatchName ?: "Galaxy Watch HR",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (watchState.bleGattStatus) {
                                    BleGattStatus.CONNECTING -> "Connecting BLE GATT (0x180D)..."
                                    BleGattStatus.CONNECTED_STREAMING ->
                                        watchState.liveHeartRateBpm?.let { "Live Heart Rate: $it bpm" }
                                            ?: "Connected • waiting for BPM packet"
                                    BleGattStatus.ERROR -> "BLE GATT unavailable"
                                    BleGattStatus.DISCONNECTED -> "Idle"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (watchState.liveHeartRateBpm != null) ScarabCyan else SandstoneMuted
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        watchState.liveHeartRateBpm?.let { bpm ->
                            Button(
                                onClick = {
                                    val name = watchState.connectedWatchName ?: "Samsung Galaxy Watch"
                                    if (!pairedNames.contains(name.lowercase())) {
                                        onRegisterWatchDevice(name, "Samsung")
                                    }
                                    onSaveHeartRateBpm(bpm, name)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScarabCyan,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("save_samsung_hr_button")
                            ) {
                                Text("Save BPM", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = { watchManager.disconnectBleGatt() },
                            border = BorderStroke(1.dp, PapyrusBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("disconnect_samsung_hr_button")
                        ) {
                            Text("Stop", style = MaterialTheme.typography.labelMedium, color = SandstoneMuted)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Permission or Scan Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!watchState.hasConnectPermission || !watchState.hasScanPermission) {
                Button(
                    onClick = {
                        permissionLauncher.launch(watchManager.requiredBluetoothPermissions())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PharaohGold,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_samsung_watch_permission_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enable Watch Bluetooth", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Button(
                    onClick = {
                        if (watchState.isScanning) {
                            watchManager.stopBleWatchScan()
                        } else {
                            watchManager.startBleWatchScan()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScarabCyan,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_samsung_watch_button")
                ) {
                    if (watchState.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianVoid
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning...", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Galaxy Watch", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        watchState.lastWatchSyncMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = ScarabCyan
            )
        }

        // Wear OS Data Layer Nodes
        if (watchState.wearNodes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "WEAR OS DATA LAYER NODES",
                style = MaterialTheme.typography.labelSmall,
                color = PharaohGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                watchState.wearNodes.forEach { node ->
                    WearOsNodeRow(
                        node = node,
                        alreadyPaired = pairedNames.contains(node.displayName.lowercase()),
                        onSync = { watchManager.sendSyncRequestToWatch(node.id, node.displayName) },
                        onRegister = { onRegisterWatchDevice(node.displayName, "Samsung") }
                    )
                }
            }
        }

        // Bonded / Discovered Bluetooth Watches
        if (combinedBtWatches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "BLUETOOTH & BLE HEART RATE WATCHES",
                style = MaterialTheme.typography.labelSmall,
                color = PharaohGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                combinedBtWatches.forEach { btWatch ->
                    val isCurrent = watchState.connectedWatchAddress == btWatch.address &&
                        watchState.bleGattStatus != BleGattStatus.DISCONNECTED
                    BluetoothWatchRow(
                        watch = btWatch,
                        isCurrentGatt = isCurrent,
                        alreadyPaired = pairedNames.contains(btWatch.name.lowercase()),
                        onConnectHr = { watchManager.connectBleHeartRate(btWatch.address, btWatch.name) },
                        onRegister = {
                            val brand = if (btWatch.isSamsungWatch) "Samsung" else "Wear OS"
                            onRegisterWatchDevice(btWatch.name, brand)
                        }
                    )
                }
            }
        } else if (watchState.wearNodes.isEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (!watchState.bluetoothSupported) {
                    "Bluetooth hardware is unavailable on this emulator/device. Use Galaxy Wearable / Samsung Health links below or Pair a Samsung Galaxy Watch model in Paired Devices."
                } else {
                    "No paired Wear OS node or BLE Heart Rate watch detected yet. Pair your Galaxy Watch in phone Bluetooth settings or Galaxy Wearable, or tap Pair below to register it."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SandstoneMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Samsung Companion App Links (Zero-Permission Targeted <queries>)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { watchManager.openCompanionAppOrStore(SamsungWatchManager.PKG_GALAXY_WEARABLE) },
                border = BorderStroke(1.dp, PharaohGold.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PharaohGold),
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_galaxy_wearable_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (watchState.galaxyWearableInstalled) "Galaxy Wearable" else "Get Wearable",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = { watchManager.openCompanionAppOrStore(SamsungWatchManager.PKG_SAMSUNG_HEALTH) },
                border = BorderStroke(1.dp, ScarabCyan.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ScarabCyan),
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_samsung_health_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (watchState.samsungHealthInstalled) "Samsung Health" else "Get S Health",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WearOsNodeRow(
    node: WearWatchNode,
    alreadyPaired: Boolean,
    onSync: () -> Unit,
    onRegister: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NileSlate.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, PapyrusBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(if (node.isNearby) "Nearby Wear OS" else "Cloud / Paired Node")
                        if (node.hasImhotepCompanion) append(" • Companion Active")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (node.isNearby) LotusEmerald else SandstoneMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onSync,
                    border = BorderStroke(1.dp, ScarabCyan),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(15.dp), tint = ScarabCyan)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync", style = MaterialTheme.typography.labelSmall, color = ScarabCyan)
                }
                if (!alreadyPaired) {
                    OutlinedButton(
                        onClick = onRegister,
                        border = BorderStroke(1.dp, PharaohGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelSmall, color = PharaohGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothWatchRow(
    watch: BluetoothWatchDevice,
    isCurrentGatt: Boolean,
    alreadyPaired: Boolean,
    onConnectHr: () -> Unit,
    onRegister: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NileSlate.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (watch.isSamsungWatch) PharaohGold.copy(alpha = 0.45f) else PapyrusBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = watch.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (watch.isSamsungWatch) {
                        StatusPill(text = "Samsung", color = PharaohGold)
                    }
                }
                Text(
                    text = if (watch.isBonded) "Paired Bluetooth • ${watch.address}" else "BLE Sensor • ${watch.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SandstoneMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onConnectHr,
                    enabled = !isCurrentGatt,
                    border = BorderStroke(1.dp, if (isCurrentGatt) LotusEmerald else ScarabCyan),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isCurrentGatt) "Active" else "HR Stream",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrentGatt) LotusEmerald else ScarabCyan
                    )
                }
                if (!alreadyPaired) {
                    OutlinedButton(
                        onClick = onRegister,
                        border = BorderStroke(1.dp, PharaohGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelSmall, color = PharaohGold)
                    }
                }
            }
        }
    }
}
