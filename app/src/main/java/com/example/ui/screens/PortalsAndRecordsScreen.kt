package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.HealthcareAccount
import com.example.data.model.MedicalRecord
import com.example.notifications.AppointmentReminderHelper
import com.example.ui.components.EmptySanctumCard
import com.example.ui.components.ImhotepCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatDaysUntil
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmberRa
import com.example.ui.theme.LotusEmerald
import com.example.ui.theme.NileSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PapyrusBorder
import com.example.ui.theme.PharaohGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.ScarabCyan
import com.example.ui.viewmodel.ImhotepViewModel
import com.example.ui.viewmodel.ImhotepWorkspaceState
import com.example.ui.viewmodel.UiState

@Composable
fun PortalsAndRecordsScreen(
    workspace: ImhotepWorkspaceState,
    viewModel: ImhotepViewModel
) {
    val context = LocalContext.current
    var selectedSegment by remember { mutableIntStateOf(0) }
    var showLinkPortalDialog by remember { mutableStateOf(false) }
    var showAddAppointmentDialog by remember { mutableStateOf(false) }
    var showAddRecordDialog by remember { mutableStateOf(false) }

    var pendingNotificationAppt by remember { mutableStateOf<Appointment?>(null) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val appt = pendingNotificationAppt
        pendingNotificationAppt = null
        if (granted && appt != null) {
            AppointmentReminderHelper.sendReminderConfirmation(
                context = context,
                title = appt.title,
                subtitle = formatDateTime(appt.scheduledAtMillis)
            )
        }
    }

    val accounts = (workspace.accounts as? UiState.Success)?.data.orEmpty()
    val appointments = (workspace.appointments as? UiState.Success)?.data.orEmpty()
    val records = (workspace.medicalRecords as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                listOf("Portals", "Appointments", "Records").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSegment == idx,
                        onClick = { selectedSegment = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ScarabCyan.copy(alpha = 0.2f),
                            activeContentColor = ScarabCyan,
                            inactiveContainerColor = NileSlate,
                            inactiveContentColor = SandstoneMuted
                        ),
                        modifier = Modifier.testTag("portals_segment_$idx")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            when (selectedSegment) {
                0 -> PortalsListPane(
                    accounts = accounts,
                    onLinkClick = { showLinkPortalDialog = true },
                    onSync = { viewModel.syncAccount(it) },
                    onUpdateScopes = { id, appt, rec, bill ->
                        viewModel.updateAccountScopes(id, appt, rec, bill)
                    },
                    onUnlink = { viewModel.unlinkAccount(it) }
                )

                1 -> AppointmentsListPane(
                    appointments = appointments,
                    onAddClick = { showAddAppointmentDialog = true },
                    onToggleReminder = { appt ->
                        val turningOn = !appt.reminderEnabled
                        viewModel.toggleAppointmentReminder(appt)
                        if (turningOn) {
                            if (AppointmentReminderHelper.hasNotificationPermission(context)) {
                                AppointmentReminderHelper.sendReminderConfirmation(
                                    context,
                                    appt.title,
                                    formatDateTime(appt.scheduledAtMillis)
                                )
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotificationAppt = appt
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    },
                    onComplete = { viewModel.updateAppointmentStatus(it.id, "COMPLETED") },
                    onDelete = { viewModel.deleteAppointment(it.id) }
                )

                else -> RecordsListPane(
                    records = records,
                    onAddClick = { showAddRecordDialog = true },
                    onDelete = { viewModel.deleteMedicalRecord(it.id) }
                )
            }
        }
    }

    if (showLinkPortalDialog) {
        LinkPortalDialog(
            onDismiss = { showLinkPortalDialog = false },
            onConfirm = { provider, type, org, handle, appt, rec, bill ->
                viewModel.linkAccount(provider, type, org, handle, appt, rec, bill)
                showLinkPortalDialog = false
            }
        )
    }

    if (showAddAppointmentDialog) {
        AddAppointmentDialog(
            portalOptions = accounts.map { it.providerName }.ifEmpty { listOf("MyChart • Epic", "MHealth") },
            onDismiss = { showAddAppointmentDialog = false },
            onConfirm = { title, doctor, specialty, location, portal, daysAhead, reminderMins, notes ->
                val targetMillis = System.currentTimeMillis() + daysAhead * 86_400_000L
                viewModel.addAppointment(
                    title = title,
                    providerName = doctor,
                    specialty = specialty,
                    location = location,
                    portalSource = portal,
                    scheduledAtMillis = targetMillis,
                    reminderEnabled = true,
                    reminderMinutesBefore = reminderMins,
                    notes = notes
                )
                showAddAppointmentDialog = false
            }
        )
    }

    if (showAddRecordDialog) {
        AddRecordDialog(
            portalOptions = accounts.map { it.providerName }.ifEmpty { listOf("MyChart • Epic", "MHealth", "Quest Diagnostics") },
            onDismiss = { showAddRecordDialog = false },
            onConfirm = { title, cat, portal, doctor, dateLabel, summary, metric, flagged ->
                viewModel.addMedicalRecord(title, cat, portal, doctor, dateLabel, summary, metric, flagged)
                showAddRecordDialog = false
            }
        )
    }
}

@Composable
private fun PortalsListPane(
    accounts: List<HealthcareAccount>,
    onLinkClick: () -> Unit,
    onSync: (HealthcareAccount) -> Unit,
    onUpdateScopes: (String, Boolean, Boolean, Boolean) -> Unit,
    onUnlink: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Connected Health Portals",
                subtitle = "MyChart, MHealth, LabCorp & Quest vaults",
                trailing = {
                    Button(
                        onClick = onLinkClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScarabCyan,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("link_portal_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Link", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        if (accounts.isEmpty()) {
            item {
                EmptySanctumCard(
                    icon = Icons.Filled.Link,
                    title = "No Healthcare Portals Linked",
                    description = "Connect your MyChart, MHealth, Quest Diagnostics, or LabCorp accounts to centralize schedules and clinical records.",
                    actionLabel = "Link MyChart / MHealth",
                    onAction = onLinkClick
                )
            }
        } else {
            items(accounts, key = { it.id }) { account ->
                ImhotepCard(goldAccent = account.portalType == "MYCHART" || account.portalType == "MHEALTH") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.providerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${account.organization} • ${account.memberHandle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SandstoneMuted
                            )
                        }
                        StatusPill(
                            text = account.status,
                            color = LotusEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Last synced: ${account.lastSyncedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ScarabCyan
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = account.syncAppointments,
                            onClick = {
                                onUpdateScopes(
                                    account.id,
                                    !account.syncAppointments,
                                    account.syncRecords,
                                    account.syncBilling
                                )
                            },
                            label = { Text("Visits", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = account.syncRecords,
                            onClick = {
                                onUpdateScopes(
                                    account.id,
                                    account.syncAppointments,
                                    !account.syncRecords,
                                    account.syncBilling
                                )
                            },
                            label = { Text("Records", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = account.syncBilling,
                            onClick = {
                                onUpdateScopes(
                                    account.id,
                                    account.syncAppointments,
                                    account.syncRecords,
                                    !account.syncBilling
                                )
                            },
                            label = { Text("Billing", style = MaterialTheme.typography.labelSmall) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { onSync(account) },
                            border = BorderStroke(1.dp, ScarabCyan.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ScarabCyan)
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Now", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { onUnlink(account.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Unlink portal",
                                tint = SandstoneMuted
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AppointmentsListPane(
    appointments: List<Appointment>,
    onAddClick: () -> Unit,
    onToggleReminder: (Appointment) -> Unit,
    onComplete: (Appointment) -> Unit,
    onDelete: (Appointment) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Appointment Reminders",
                subtitle = "Unified visit timeline across portals",
                trailing = {
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScarabCyan,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_appointment_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Schedule", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        if (appointments.isEmpty()) {
            item {
                EmptySanctumCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = "No Appointments Scheduled",
                    description = "Track upcoming consults, lab draws, and follow-ups with configurable reminders.",
                    actionLabel = "Add Appointment",
                    onAction = onAddClick
                )
            }
        } else {
            items(appointments, key = { it.id }) { appt ->
                val isUpcoming = appt.status == "UPCOMING"
                ImhotepCard(goldAccent = isUpcoming) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (isUpcoming) formatDaysUntil(appt.scheduledAtMillis) else appt.status,
                            color = if (isUpcoming) PharaohGold else LotusEmerald
                        )
                        StatusPill(text = appt.portalSource, color = ScarabCyan)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = appt.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${appt.providerName} • ${appt.specialty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SandstoneMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatDateTime(appt.scheduledAtMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ScarabCyan
                    )
                    Text(
                        text = appt.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = SandstoneMuted
                    )
                    if (appt.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = appt.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isUpcoming) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleReminder(appt) }) {
                                    Icon(
                                        imageVector = if (appt.reminderEnabled) {
                                            Icons.Filled.NotificationsActive
                                        } else {
                                            Icons.Filled.NotificationsOff
                                        },
                                        contentDescription = "Toggle reminder",
                                        tint = if (appt.reminderEnabled) ScarabCyan else SandstoneMuted
                                    )
                                }
                                Text(
                                    text = if (appt.reminderEnabled) "${appt.reminderMinutesBefore}m alert" else "Muted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SandstoneMuted
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Row {
                            if (isUpcoming) {
                                IconButton(onClick = { onComplete(appt) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Mark visit completed",
                                        tint = LotusEmerald
                                    )
                                }
                            }
                            IconButton(onClick = { onDelete(appt) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete appointment",
                                    tint = SandstoneMuted
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RecordsListPane(
    records: List<MedicalRecord>,
    onAddClick: () -> Unit,
    onDelete: (MedicalRecord) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val filtered = remember(records, searchQuery, selectedCategory) {
        records.filter { rec ->
            val catMatch = selectedCategory == "ALL" || rec.category == selectedCategory
            val q = searchQuery.trim()
            val queryMatch = q.isEmpty() ||
                rec.title.contains(q, ignoreCase = true) ||
                rec.summary.contains(q, ignoreCase = true) ||
                rec.portalSource.contains(q, ignoreCase = true) ||
                rec.keyMetric.contains(q, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Medical Records Vault",
                subtitle = "Labs, imaging, meds & clinical summaries",
                trailing = {
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PharaohGold,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_record_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search labs, imaging, portals, biomarkers...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ScarabCyan) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("records_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All",
                    "LABS" to "Labs",
                    "IMAGING" to "Imaging",
                    "MEDICATIONS" to "Meds",
                    "IMMUNIZATIONS" to "Vaccines",
                    "VISIT_NOTES" to "Notes"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScarabCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ScarabCyan
                        ),
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptySanctumCard(
                    icon = Icons.Filled.Description,
                    title = if (records.isEmpty()) "No Records Imported Yet" else "No Matching Records",
                    description = if (records.isEmpty()) {
                        "Import lab panels, MRI/CT reports, or prescriptions from your linked portals."
                    } else {
                        "Try adjusting your search query or category filter."
                    },
                    actionLabel = "Add Clinical Record",
                    onAction = onAddClick,
                    accent = PharaohGold
                )
            }
        } else {
            items(filtered, key = { it.id }) { rec ->
                ImhotepCard(goldAccent = rec.flagged) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = rec.category.replace("_", " "), color = PharaohGold)
                            StatusPill(text = rec.portalSource, color = ScarabCyan)
                        }
                        if (rec.flagged) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Flagged finding",
                                tint = AmberRa,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = rec.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${rec.recordedDateLabel} • ${rec.providerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SandstoneMuted
                    )
                    if (rec.keyMetric.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusPill(
                            text = rec.keyMetric,
                            color = if (rec.flagged) AmberRa else LotusEmerald
                        )
                    }
                    if (rec.summary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = rec.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { onDelete(rec) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete record",
                                tint = SandstoneMuted
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LinkPortalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Boolean, Boolean, Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf("MYCHART") }
    var providerName by remember { mutableStateOf("MyChart • Epic") }
    var organization by remember { mutableStateOf("") }
    var memberHandle by remember { mutableStateOf("") }
    var syncAppts by remember { mutableStateOf(true) }
    var syncRecords by remember { mutableStateOf(true) }
    var syncBilling by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Link Healthcare Account", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Portal Ecosystem", style = MaterialTheme.typography.labelMedium, color = PharaohGold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("MYCHART", "MyChart • Epic", "Johns Hopkins Medicine"),
                        Triple("MHEALTH", "MHealth Fairview", "MHealth Clinics"),
                        Triple("QUEST", "Quest Diagnostics", "Quest Patient Portal"),
                        Triple("LABCORP", "LabCorp Patient", "LabCorp Diagnostics")
                    ).forEach { (type, name, defaultOrg) ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                providerName = name
                                if (organization.isBlank()) organization = defaultOrg
                            },
                            label = { Text(type) }
                        )
                    }
                }
                OutlinedTextField(
                    value = providerName,
                    onValueChange = { providerName = it },
                    label = { Text("Portal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = organization,
                    onValueChange = { organization = it },
                    label = { Text("Hospital / Health System") },
                    placeholder = { Text("e.g., Mayo Clinic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memberHandle,
                    onValueChange = { memberHandle = it },
                    label = { Text("Portal Username or MRN") },
                    placeholder = { Text("e.g., MRN-•••4821") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = syncAppts,
                        onCheckedChange = { syncAppts = it },
                        colors = CheckboxDefaults.colors(checkedColor = ScarabCyan)
                    )
                    Text("Appointments", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(8.dp))
                    Checkbox(
                        checked = syncRecords,
                        onCheckedChange = { syncRecords = it },
                        colors = CheckboxDefaults.colors(checkedColor = ScarabCyan)
                    )
                    Text("Records", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (providerName.isNotBlank() && organization.isNotBlank() && memberHandle.isNotBlank()) {
                        onConfirm(providerName, selectedType, organization, memberHandle, syncAppts, syncRecords, syncBilling)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScarabCyan, contentColor = ObsidianVoid)
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddAppointmentDialog(
    portalOptions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Long, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var doctor by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("Primary Care") }
    var location by remember { mutableStateOf("") }
    var portal by remember { mutableStateOf(portalOptions.first()) }
    var daysAheadText by remember { mutableStateOf("3") }
    var reminderMins by remember { mutableStateOf(60L) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Schedule Appointment", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Visit Title") },
                    placeholder = { Text("e.g., Pre-Op Anesthesiology") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text("Clinician Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = specialty,
                        onValueChange = { specialty = it },
                        label = { Text("Specialty") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = daysAheadText,
                        onValueChange = { daysAheadText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Days Out") },
                        singleLine = true,
                        modifier = Modifier.width(96.dp)
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Clinic / Pavilion") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Prep Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = (daysAheadText.toLongOrNull() ?: 3L).coerceIn(0L, 365L)
                    if (title.isNotBlank() && doctor.isNotBlank() && location.isNotBlank()) {
                        onConfirm(title, doctor, specialty.ifBlank { "General" }, location, portal, days, reminderMins, notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScarabCyan, contentColor = ObsidianVoid)
            ) {
                Text("Save Visit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddRecordDialog(
    portalOptions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LABS") }
    var portal by remember { mutableStateOf(portalOptions.first()) }
    var provider by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("Nov 13, 2026") }
    var keyMetric by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var flagged by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Add Medical Record", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("LABS", "IMAGING", "MEDICATIONS", "IMMUNIZATIONS", "VISIT_NOTES").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Record Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    label = { Text("Ordering Clinician") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyMetric,
                    onValueChange = { keyMetric = it },
                    label = { Text("Key Finding / Value") },
                    placeholder = { Text("e.g., HbA1c 5.8% or LDL 96 mg/dL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Clinical Summary") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Flag for follow-up", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = flagged,
                        onCheckedChange = { flagged = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = AmberRa)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && provider.isNotBlank()) {
                        onConfirm(title, category, portal, provider, dateLabel, summary, keyMetric, flagged)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PharaohGold, contentColor = ObsidianVoid)
            ) {
                Text("Save Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
