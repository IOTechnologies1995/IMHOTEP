package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.WearableDevice
import com.example.data.model.WearableReading
import com.example.sensors.SamsungWatchConnectionState
import com.example.sensors.SamsungWatchManager
import com.example.ui.components.EmptySanctumCard
import com.example.ui.components.ImhotepCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmberRa
import com.example.ui.theme.LotusEmerald
import com.example.ui.theme.NileSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PharaohGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.ScarabCyan
import com.example.ui.viewmodel.ImhotepViewModel
import com.example.ui.viewmodel.ImhotepWorkspaceState
import com.example.ui.viewmodel.UiState

@Composable
fun WearablesScreen(
    workspace: ImhotepWorkspaceState,
    liveSteps: Int,
    stepSensorAvailable: Boolean,
    onActivityPermissionGranted: () -> Unit,
    samsungWatchState: SamsungWatchConnectionState,
    samsungWatchManager: SamsungWatchManager,
    viewModel: ImhotepViewModel
) {
    val context = LocalContext.current
    var showPairDeviceDialog by remember { mutableStateOf(false) }
    var showLogVitalDialog by remember { mutableStateOf(false) }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onActivityPermissionGranted()
    }

    val hasActivityPermission = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    val devices = (workspace.wearableDevices as? UiState.Success)?.data.orEmpty()
    val readings = (workspace.wearableReadings as? UiState.Success)?.data.orEmpty()
    val glucoseSeries = remember(readings) {
        readings.filter { it.metricType == "GLUCOSE" }.take(12).reversed()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Wearables & Glucose Monitors",
                    subtitle = "CGM telemetry, fitness trackers & device sensors",
                    trailing = {
                        Button(
                            onClick = { showLogVitalDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScarabCyan,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("log_vital_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Vital", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }

            // CGM Glucose Trend Canvas Card
            item {
                val latestGlucose = glucoseSeries.lastOrNull()
                val avgGlucose = if (glucoseSeries.isNotEmpty()) {
                    glucoseSeries.map { it.value }.average().toInt()
                } else null
                val inRangeCount = glucoseSeries.count { it.value in 70.0..180.0 }
                val tirPercent = if (glucoseSeries.isNotEmpty()) {
                    (inRangeCount * 100) / glucoseSeries.size
                } else null

                ImhotepCard(goldAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CONTINUOUS GLUCOSE MONITOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = PharaohGold
                            )
                            Text(
                                text = latestGlucose?.let { "${it.value.toInt()} mg/dL" } ?: "Awaiting CGM Reading",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ScarabCyan
                            )
                        }
                        if (tirPercent != null && avgGlucose != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(text = "$tirPercent% In Range", color = LotusEmerald)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Avg $avgGlucose mg/dL",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (glucoseSeries.size >= 2) {
                        GlucoseTrendCanvas(
                            readings = glucoseSeries,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Target Band: 70–180 mg/dL", style = MaterialTheme.typography.labelSmall, color = LotusEmerald)
                            Text("${glucoseSeries.size} readings", style = MaterialTheme.typography.labelSmall, color = SandstoneMuted)
                        }
                    } else {
                        Text(
                            text = "Log at least 2 glucose readings to render your interactive CGM target-range curve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted
                        )
                    }
                }
            }

            // On-Device Hardware Step Counter Sensor Card
            item {
                ImhotepCard {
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
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = PharaohGold
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Android Step Sensor", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = when {
                                        !stepSensorAvailable -> "Hardware step counter unavailable on this device"
                                        !hasActivityPermission -> "Grant activity permission to stream live steps"
                                        else -> "Live hardware step counter: $liveSteps steps"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                        }

                        if (stepSensorAvailable && !hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            OutlinedButton(
                                onClick = {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                },
                                border = BorderStroke(1.dp, ScarabCyan),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ScarabCyan)
                            ) {
                                Text("Enable", style = MaterialTheme.typography.labelMedium)
                            }
                        } else if (liveSteps > 0) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.logWearableReading(
                                        metricType = "STEPS",
                                        value = liveSteps.toDouble(),
                                        unit = "steps",
                                        contextTag = "ACTIVE",
                                        deviceName = "Android Step Sensor"
                                    )
                                },
                                border = BorderStroke(1.dp, PharaohGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PharaohGold)
                            ) {
                                Text("Save", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Samsung Galaxy Watch (Wear OS Data Layer + BLE Heart Rate GATT)
            item {
                SamsungWatchSection(
                    watchState = samsungWatchState,
                    watchManager = samsungWatchManager,
                    pairedDevices = devices,
                    onRegisterWatchDevice = { name, brand ->
                        viewModel.addWearableDevice(
                            deviceName = name,
                            deviceType = "SMARTWATCH",
                            brand = brand,
                            batteryPercent = 85L
                        )
                    },
                    onSaveHeartRateBpm = { bpm, watchName ->
                        viewModel.logWearableReading(
                            metricType = "HEART_RATE",
                            value = bpm.toDouble(),
                            unit = "bpm",
                            contextTag = "RESTING",
                            deviceName = watchName
                        )
                    }
                )
            }

            // Paired Wearables Section
            item {
                SectionHeader(
                    title = "Paired Devices",
                    subtitle = "CGMs, rings, smartwatches & fitness trackers",
                    trailing = {
                        OutlinedButton(
                            onClick = { showPairDeviceDialog = true },
                            border = BorderStroke(1.dp, PharaohGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PharaohGold),
                            modifier = Modifier.testTag("pair_wearable_button")
                        ) {
                            Icon(Icons.Filled.Sensors, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pair", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                )
            }

            if (devices.isEmpty()) {
                item {
                    EmptySanctumCard(
                        icon = Icons.Filled.Watch,
                        title = "No Wearables Paired",
                        description = "Add your Samsung Galaxy Watch, Dexcom G7, FreeStyle Libre 3, or Oura Ring to organize vitals.",
                        actionLabel = "Pair Wearable / Watch",
                        onAction = { showPairDeviceDialog = true },
                        accent = PharaohGold
                    )
                }
            } else {
                items(devices, key = { it.id }) { dev ->
                    ImhotepCard {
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
                                    imageVector = if (dev.deviceType == "CGM") {
                                        Icons.Filled.MonitorHeart
                                    } else {
                                        Icons.Filled.BluetoothConnected
                                    },
                                    contentDescription = null,
                                    tint = if (dev.connected) ScarabCyan else SandstoneMuted
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(dev.deviceName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${dev.brand} • ${dev.lastSyncLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SandstoneMuted
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.BatteryChargingFull,
                                    contentDescription = "Battery ${dev.batteryPercent}%",
                                    tint = LotusEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${dev.batteryPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LotusEmerald
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = dev.connected,
                                    onCheckedChange = { viewModel.toggleWearableDevice(dev) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = ScarabCyan)
                                )
                                IconButton(onClick = { viewModel.deleteWearableDevice(dev.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove wearable",
                                        tint = SandstoneMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Telemetry Readings
            item {
                SectionHeader(
                    title = "Telemetry Stream",
                    subtitle = "Recent glucose, heart rate, sleep & activity logs"
                )
            }

            if (readings.isEmpty()) {
                item {
                    ImhotepCard {
                        Text(
                            text = "No vitals logged yet. Tap 'Log Vital' above to record glucose, resting heart rate, sleep hours, or steps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMuted
                        )
                    }
                }
            } else {
                items(readings.take(20), key = { it.id }) { reading ->
                    val metricColor = when (reading.metricType) {
                        "GLUCOSE" -> if (reading.value in 70.0..180.0) ScarabCyan else AmberRa
                        "HEART_RATE" -> AlertCoral
                        "SLEEP_HOURS" -> PharaohGold
                        else -> LotusEmerald
                    }
                    ImhotepCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = metricColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${reading.metricType.replace("_", " ")} • ${reading.contextTag.replace("_", " ")}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${reading.deviceName} • ${formatDateTime(reading.recordedAtMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SandstoneMuted
                                    )
                                }
                            }
                            Text(
                                text = "${if (reading.value % 1.0 == 0.0) reading.value.toInt().toString() else String.format("%.1f", reading.value)} ${reading.unit}",
                                style = MaterialTheme.typography.titleMedium,
                                color = metricColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showPairDeviceDialog) {
        PairWearableDialog(
            onDismiss = { showPairDeviceDialog = false },
            onConfirm = { name, type, brand, battery ->
                viewModel.addWearableDevice(name, type, brand, battery)
                showPairDeviceDialog = false
            }
        )
    }

    if (showLogVitalDialog) {
        LogVitalDialog(
            deviceNames = devices.map { it.deviceName }.ifEmpty { listOf("Dexcom G7 CGM", "Fitness Tracker") },
            onDismiss = { showLogVitalDialog = false },
            onConfirm = { metricType, value, unit, tag, deviceName ->
                viewModel.logWearableReading(metricType, value, unit, tag, deviceName)
                showLogVitalDialog = false
            }
        )
    }
}

@Composable
private fun GlucoseTrendCanvas(
    readings: List<WearableReading>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val minVal = 50f
        val maxVal = 240f
        val span = maxVal - minVal

        fun yFor(v: Float): Float {
            val clamped = v.coerceIn(minVal, maxVal)
            return size.height - ((clamped - minVal) / span) * size.height
        }

        val bandTop = yFor(180f)
        val bandBottom = yFor(70f)

        // Target 70-180 mg/dL zone
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    LotusEmerald.copy(alpha = 0.16f),
                    ScarabCyan.copy(alpha = 0.06f)
                )
            ),
            topLeft = Offset(0f, bandTop),
            size = androidx.compose.ui.geometry.Size(size.width, bandBottom - bandTop)
        )

        val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        drawLine(
            color = PharaohGold.copy(alpha = 0.55f),
            start = Offset(0f, bandTop),
            end = Offset(size.width, bandTop),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashed
        )
        drawLine(
            color = LotusEmerald.copy(alpha = 0.55f),
            start = Offset(0f, bandBottom),
            end = Offset(size.width, bandBottom),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashed
        )

        val stepX = if (readings.size > 1) size.width / (readings.size - 1).toFloat() else size.width
        val path = Path()
        val points = readings.mapIndexed { idx, r ->
            Offset(idx * stepX, yFor(r.value.toFloat()))
        }
        points.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }

        drawPath(
            path = path,
            color = ScarabCyan,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEachIndexed { idx, pt ->
            val v = readings[idx].value
            val dotColor = when {
                v > 180.0 -> AmberRa
                v < 70.0 -> AlertCoral
                else -> ScarabCyan
            }
            drawCircle(color = ObsidianVoid, radius = 5.dp.toPx(), center = pt)
            drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun PairWearableDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Long) -> Unit
) {
    var deviceType by remember { mutableStateOf("CGM") }
    var deviceName by remember { mutableStateOf("Dexcom G7 CGM") }
    var brand by remember { mutableStateOf("Dexcom") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Pair Wearable / CGM", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("SMARTWATCH", "Galaxy Watch Ultra", "Samsung"),
                        Triple("SMARTWATCH", "Galaxy Watch 7", "Samsung"),
                        Triple("SMARTWATCH", "Galaxy Watch 6 Classic", "Samsung"),
                        Triple("CGM", "Dexcom G7 CGM", "Dexcom"),
                        Triple("CGM", "FreeStyle Libre 3", "Abbott"),
                        Triple("FITNESS_TRACKER", "Oura Ring Gen 4", "Oura"),
                        Triple("SMARTWATCH", "Pixel Watch 3", "Google")
                    ).forEach { (type, name, b) ->
                        FilterChip(
                            selected = deviceName == name,
                            onClick = {
                                deviceType = type
                                deviceName = name
                                brand = b
                            },
                            label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Device Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Manufacturer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (deviceName.isNotBlank() && brand.isNotBlank()) {
                        onConfirm(deviceName, deviceType, brand, 90L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PharaohGold, contentColor = ObsidianVoid)
            ) {
                Text("Pair Device")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LogVitalDialog(
    deviceNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, String) -> Unit
) {
    var metricType by remember { mutableStateOf("GLUCOSE") }
    var valueText by remember { mutableStateOf("110") }
    var contextTag by remember { mutableStateOf("FASTING") }
    var deviceName by remember { mutableStateOf(deviceNames.first()) }

    val unit = when (metricType) {
        "GLUCOSE" -> "mg/dL"
        "HEART_RATE" -> "bpm"
        "STEPS" -> "steps"
        "SLEEP_HOURS" -> "hrs"
        else -> "%"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Log Biometric Reading", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("GLUCOSE", "HEART_RATE", "STEPS", "SLEEP_HOURS", "SPO2").forEach { type ->
                        FilterChip(
                            selected = metricType == type,
                            onClick = {
                                metricType = type
                                contextTag = if (type == "GLUCOSE") "FASTING" else "RESTING"
                            },
                            label = { Text(type.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Value ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tags = if (metricType == "GLUCOSE") {
                        listOf("FASTING", "PRE_MEAL", "POST_MEAL", "CGM_AUTO")
                    } else {
                        listOf("RESTING", "ACTIVE")
                    }
                    tags.forEach { tag ->
                        FilterChip(
                            selected = contextTag == tag,
                            onClick = { contextTag = tag },
                            label = { Text(tag.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Source Device") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val numeric = valueText.toDoubleOrNull()
                    if (numeric != null && numeric >= 0.0 && deviceName.isNotBlank()) {
                        onConfirm(metricType, numeric, unit, contextTag, deviceName)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScarabCyan, contentColor = ObsidianVoid)
            ) {
                Text("Save Reading")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
