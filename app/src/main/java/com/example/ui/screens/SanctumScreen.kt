package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.ProcedureGuideCatalog
import com.example.data.model.Appointment
import com.example.data.model.HealthcareAccount
import com.example.data.model.InsurancePlan
import com.example.data.model.MedicalRecord
import com.example.data.model.ProcedurePlan
import com.example.data.model.WearableReading
import com.example.domain.CareSetting
import com.example.domain.CostNavigatorEngine
import com.example.ui.components.EgyptianDivider
import com.example.ui.components.ImhotepCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatDaysUntil
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmberRa
import com.example.ui.theme.AnkhGoldHairline
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.LotusEmerald
import com.example.ui.theme.NileSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PapyrusBorder
import com.example.ui.theme.PharaohGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.ScarabCyan
import com.example.ui.viewmodel.ImhotepWorkspaceState
import com.example.ui.viewmodel.UiState

@Composable
fun SanctumScreen(
    userName: String,
    workspace: ImhotepWorkspaceState,
    liveSteps: Int,
    stepSensorAvailable: Boolean,
    liveWatchHeartRate: Int? = null,
    watchNodeConnected: Boolean = false,
    isBusy: Boolean,
    onNavigateTab: (String) -> Unit,
    onToggleReminder: (Appointment) -> Unit,
    onSyncAllPortals: (List<HealthcareAccount>) -> Unit,
    onLoadSampleWorkspace: () -> Unit,
    onSignOut: () -> Unit
) {
    val accounts = (workspace.accounts as? UiState.Success)?.data.orEmpty()
    val appointments = (workspace.appointments as? UiState.Success)?.data.orEmpty()
    val records = (workspace.medicalRecords as? UiState.Success)?.data.orEmpty()
    val readings = (workspace.wearableReadings as? UiState.Success)?.data.orEmpty()
    val procedures = (workspace.procedures as? UiState.Success)?.data.orEmpty()
    val plans = (workspace.insurancePlans as? UiState.Success)?.data.orEmpty()

    val upcomingAppointments = appointments.filter { it.status == "UPCOMING" }
    val nextAppointment = upcomingAppointments.firstOrNull()
    val latestGlucose = readings.firstOrNull { it.metricType == "GLUCOSE" }
    val latestHr = readings.firstOrNull { it.metricType == "HEART_RATE" }
    val primaryPlan = plans.firstOrNull { it.isPrimary } ?: plans.firstOrNull()
    val nextProcedure = procedures.firstOrNull { it.status == "UPCOMING" }
    val flaggedRecords = records.filter { it.flagged }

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
            // Hero Sanctum Banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, AnkhGoldHairline),
                    color = BasaltSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_imhotep_hero),
                            contentDescription = "IMHOTEP sanctuary backdrop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            ObsidianVoid.copy(alpha = 0.65f),
                                            ObsidianVoid.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "IMHOTEP",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Welcome back, ${userName.ifBlank { "Member" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PharaohGold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (accounts.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSyncAllPortals(accounts) },
                                            modifier = Modifier.testTag("sync_all_portals_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Sync,
                                                contentDescription = "Sync all portals",
                                                tint = ScarabCyan
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Sign out",
                                            tint = SandstoneMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            EgyptianDivider()
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SanctumStatPill(
                                    label = "Portals",
                                    value = "${accounts.size} Linked",
                                    accent = ScarabCyan,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onNavigateTab("portals") }
                                )
                                SanctumStatPill(
                                    label = "Visits",
                                    value = "${upcomingAppointments.size} Due",
                                    accent = PharaohGold,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onNavigateTab("portals") }
                                )
                                SanctumStatPill(
                                    label = "Records",
                                    value = "${records.size} Files",
                                    accent = LotusEmerald,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onNavigateTab("portals") }
                                )
                            }
                        }
                    }
                }
            }

            // Loading or First-Launch Empty Onboarding Banner
            if (workspace.accounts is UiState.Loading) {
                item {
                    ImhotepCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = ScarabCyan,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Synchronizing your encrypted healthcare vault...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SandstoneMuted
                            )
                        }
                    }
                }
            } else if (workspace.isFullyEmpty) {
                item {
                    ImhotepCard(goldAccent = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = PharaohGold
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Initialize Your Care Vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Start by linking MyChart or MHealth portals, pairing your glucose monitor, or load a sample clinical workspace to explore IMHOTEP immediately.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigateTab("portals") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ScarabCyan,
                                    contentColor = ObsidianVoid
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_link_portal_button")
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Link Portal", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onLoadSampleWorkspace,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, PharaohGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PharaohGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("load_sample_workspace_button")
                            ) {
                                Text("Load Demo", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Next Appointment Reminder Card
            item {
                SectionHeader(
                    title = "Appointment Radar",
                    subtitle = "Synchronized reminders across linked portals",
                    trailing = {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScarabCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateTab("portals") }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                )
            }

            item {
                if (nextAppointment == null) {
                    ImhotepCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = ScarabCyan
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No upcoming appointments",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Add a visit or sync MyChart / MHealth in Portals.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                        }
                    }
                } else {
                    ImhotepCard(goldAccent = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = formatDaysUntil(nextAppointment.scheduledAtMillis),
                                color = PharaohGold
                            )
                            StatusPill(
                                text = nextAppointment.portalSource,
                                color = ScarabCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = nextAppointment.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${nextAppointment.providerName} • ${nextAppointment.specialty}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SandstoneMuted
                        )
                        Text(
                            text = "${formatDateTime(nextAppointment.scheduledAtMillis)} • ${nextAppointment.location}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ScarabCyan
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (nextAppointment.reminderEnabled) {
                                    "Reminder armed (${nextAppointment.reminderMinutesBefore}m prior)"
                                } else {
                                    "Reminder muted"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (nextAppointment.reminderEnabled) LotusEmerald else SandstoneMuted
                            )
                            IconButton(
                                onClick = { onToggleReminder(nextAppointment) },
                                modifier = Modifier.testTag("home_toggle_reminder")
                            ) {
                                Icon(
                                    imageVector = if (nextAppointment.reminderEnabled) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsOff
                                    },
                                    contentDescription = "Toggle appointment reminder",
                                    tint = if (nextAppointment.reminderEnabled) ScarabCyan else SandstoneMuted
                                )
                            }
                        }
                    }
                }
            }

            // Wearables & Glucose Strip
            item {
                SectionHeader(
                    title = "Biometric Telemetry",
                    subtitle = "Continuous glucose & wearable vitals",
                    trailing = {
                        Text(
                            text = "Open Vitals",
                            style = MaterialTheme.typography.labelMedium,
                            color = ScarabCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateTab("vitals") }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ImhotepCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab("vitals") }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MonitorHeart,
                                contentDescription = null,
                                tint = ScarabCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Glucose",
                                style = MaterialTheme.typography.labelMedium,
                                color = SandstoneMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = latestGlucose?.let { "${it.value.toInt()} mg/dL" } ?: "-- mg/dL",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ScarabCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = latestGlucose?.deviceName ?: "No CGM logged",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    ImhotepCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab("vitals") }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                tint = PharaohGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (latestHr != null) "Heart & Steps" else "Device Steps",
                                style = MaterialTheme.typography.labelMedium,
                                color = SandstoneMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                liveWatchHeartRate != null -> "$liveWatchHeartRate bpm"
                                liveSteps > 0 -> "$liveSteps steps"
                                latestHr != null -> "${latestHr.value.toInt()} bpm"
                                watchNodeConnected -> "Watch Linked"
                                stepSensorAvailable -> "Ready"
                                else -> "Manual"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = PharaohGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                liveWatchHeartRate != null -> "Live Galaxy Watch HR"
                                watchNodeConnected -> "Galaxy Watch Wear OS active"
                                latestHr != null -> "Resting HR ${latestHr.value.toInt()} bpm"
                                else -> "Tap to view wearables"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Upcoming Procedure & Cost Navigator Preview
            item {
                SectionHeader(
                    title = "Procedure & Cost Watch",
                    subtitle = "Surgical prep & estimated patient share",
                    trailing = {
                        Text(
                            text = "Cost Tool",
                            style = MaterialTheme.typography.labelMedium,
                            color = PharaohGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateTab("costs") }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                )
            }

            item {
                if (nextProcedure != null) {
                    val guide = ProcedureGuideCatalog.findById(nextProcedure.guideId)
                    val totalSteps = guide?.preOpSteps?.size?.coerceAtLeast(1) ?: 4
                    val doneSteps = nextProcedure.completedChecklistIds.size.coerceAtMost(totalSteps)
                    val progress = doneSteps.toFloat() / totalSteps.toFloat()
                    val careSetting = when (nextProcedure.facilityType) {
                        "AMBULATORY_CENTER" -> CareSetting.IN_NETWORK_ASC
                        else -> CareSetting.IN_NETWORK_HOSPITAL
                    }
                    val costEstimate = CostNavigatorEngine.calculate(
                        billedCharge = nextProcedure.estimatedBilledCost,
                        plan = primaryPlan,
                        setting = careSetting
                    )

                    ImhotepCard(
                        goldAccent = true,
                        modifier = Modifier.clickable { onNavigateTab("guides") }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = "CPT ${nextProcedure.cptCode.ifBlank { "Surgery" }}",
                                color = ScarabCyan
                            )
                            Text(
                                text = "Est. Out-of-Pocket: ${formatCurrency(costEstimate.patientEstimatedTotal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PharaohGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = nextProcedure.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${nextProcedure.surgeonName} • ${formatDaysUntil(nextProcedure.scheduledAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Pre-Op Readiness",
                                style = MaterialTheme.typography.labelSmall,
                                color = SandstoneMuted
                            )
                            Text(
                                text = "$doneSteps / $totalSteps steps",
                                style = MaterialTheme.typography.labelSmall,
                                color = LotusEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = ScarabCyan,
                            trackColor = PapyrusBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                } else {
                    ImhotepCard(
                        modifier = Modifier.clickable { onNavigateTab("guides") }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MedicalServices,
                                contentDescription = null,
                                tint = PharaohGold
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Browse Surgical Procedure Guides",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Pre-op timelines, anesthesia notes & live insurance cost estimates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                        }
                    }
                }
            }

            // Insurance & Flagged Record Alerts
            if (primaryPlan != null) {
                item {
                    val dedRatio = if (primaryPlan.annualDeductible > 0) {
                        (primaryPlan.deductibleMet / primaryPlan.annualDeductible).toFloat().coerceIn(0f, 1f)
                    } else 1f
                    ImhotepCard(modifier = Modifier.clickable { onNavigateTab("costs") }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = PharaohGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${primaryPlan.carrierName} • ${primaryPlan.planName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            StatusPill(text = primaryPlan.networkType, color = PharaohGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Deductible: ${formatCurrency(primaryPlan.deductibleMet)} / ${formatCurrency(primaryPlan.annualDeductible)} • OOP Max: ${formatCurrency(primaryPlan.oopMet)} / ${formatCurrency(primaryPlan.oopMax)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { dedRatio },
                            color = PharaohGold,
                            trackColor = PapyrusBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            if (flaggedRecords.isNotEmpty()) {
                item {
                    val firstFlagged = flaggedRecords.first()
                    ImhotepCard(modifier = Modifier.clickable { onNavigateTab("portals") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AmberRa
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Flagged Clinical Record: ${firstFlagged.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberRa
                                )
                                Text(
                                    text = "${firstFlagged.keyMetric} • ${firstFlagged.portalSource}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SanctumStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = NileSlate.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = SandstoneMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
