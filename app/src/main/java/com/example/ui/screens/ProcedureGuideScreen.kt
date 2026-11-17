package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ProcedureGuide
import com.example.data.catalog.ProcedureGuideCatalog
import com.example.data.model.ProcedurePlan
import com.example.domain.CareSetting
import com.example.domain.CostNavigatorEngine
import com.example.ui.components.EgyptianDivider
import com.example.ui.components.EmptySanctumCard
import com.example.ui.components.ImhotepCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatDateShort
import com.example.ui.components.formatDaysUntil
import com.example.ui.theme.AlertCoral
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
fun ProcedureGuideScreen(
    workspace: ImhotepWorkspaceState,
    viewModel: ImhotepViewModel,
    onEstimateCostForGuide: (ProcedureGuide) -> Unit
) {
    val procedures = (workspace.procedures as? UiState.Success)?.data.orEmpty()
    val plans = (workspace.insurancePlans as? UiState.Success)?.data.orEmpty()
    val primaryPlan = plans.firstOrNull { it.isPrimary } ?: plans.firstOrNull()

    var expandedGuideId by remember { mutableStateOf<String?>(ProcedureGuideCatalog.guides.first().id) }
    var dialogGuide by remember { mutableStateOf<ProcedureGuide?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }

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
                    title = "Upcoming Surgeries",
                    subtitle = "Interactive pre-op readiness & day-of checklists",
                    trailing = {
                        Button(
                            onClick = { showCustomDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScarabCyan,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_procedure_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Track", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }

            if (procedures.isEmpty()) {
                item {
                    EmptySanctumCard(
                        icon = Icons.Filled.MedicalServices,
                        title = "No Upcoming Surgeries Tracked",
                        description = "Select any clinical guide below or add a custom procedure to track pre-op fasting, meds, and insurance cost.",
                        actionLabel = "Track Upcoming Procedure",
                        onAction = { showCustomDialog = true }
                    )
                }
            } else {
                items(procedures, key = { it.id }) { proc ->
                    val linkedGuide = ProcedureGuideCatalog.findById(proc.guideId)
                    val setting = when (proc.facilityType) {
                        "AMBULATORY_CENTER" -> CareSetting.IN_NETWORK_ASC
                        else -> CareSetting.IN_NETWORK_HOSPITAL
                    }
                    val est = CostNavigatorEngine.calculate(proc.estimatedBilledCost, primaryPlan, setting)
                    val isUpcoming = proc.status == "UPCOMING"

                    ImhotepCard(goldAccent = isUpcoming) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (isUpcoming) formatDaysUntil(proc.scheduledAtMillis) else "COMPLETED",
                                color = if (isUpcoming) PharaohGold else LotusEmerald
                            )
                            StatusPill(
                                text = "Est. Share ${formatCurrency(est.patientEstimatedTotal)}",
                                color = ScarabCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(proc.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${proc.surgeonName} • ${proc.facilityName} • ${formatDateShort(proc.scheduledAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted
                        )
                        if (proc.cptCode.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "CPT ${proc.cptCode} • Billed ${formatCurrency(proc.estimatedBilledCost)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PharaohGold
                            )
                        }

                        if (linkedGuide != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "PRE-OP CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScarabCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            linkedGuide.preOpSteps.forEach { step ->
                                val checked = proc.completedChecklistIds.contains(step.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = isUpcoming) {
                                            viewModel.toggleProcedureChecklistStep(proc, step.id)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        enabled = isUpcoming,
                                        onCheckedChange = {
                                            viewModel.toggleProcedureChecklistStep(proc, step.id)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = ScarabCyan)
                                    )
                                    Column(modifier = Modifier.padding(top = 6.dp)) {
                                        Text(
                                            text = "${step.title} (${step.timeframe})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (checked) LotusEmerald else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = step.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SandstoneMuted
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (isUpcoming) {
                                OutlinedButton(
                                    onClick = { viewModel.markProcedureCompleted(proc.id) },
                                    border = BorderStroke(1.dp, LotusEmerald.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LotusEmerald)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Complete", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = { viewModel.deleteProcedure(proc.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete procedure",
                                    tint = SandstoneMuted
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                EgyptianDivider()
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Surgical Procedure Guides",
                    subtitle = "Evidence-based preparation, anesthesia & recovery pathways"
                )
            }

            items(ProcedureGuideCatalog.guides, key = { it.id }) { guide ->
                val isExpanded = expandedGuideId == guide.id
                ImhotepCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGuideId = if (isExpanded) null else guide.id },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(text = guide.specialty, color = PharaohGold)
                                StatusPill(text = "CPT ${guide.cptCode}", color = ScarabCyan)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(guide.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${guide.typicalDuration} • ${guide.recoveryWindow}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SandstoneMuted
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse guide" else "Expand guide",
                            tint = ScarabCyan
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Text(
                                text = guide.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Anesthesia: ${guide.anesthesiaType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ScarabCyan
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "PRE-OPERATIVE TIMELINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = PharaohGold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            guide.preOpSteps.forEach { step ->
                                Text(
                                    text = "• ${step.timeframe}: ${step.title} — ${step.detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "DAY-OF CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScarabCyan
                            )
                            guide.dayOfChecklist.forEach { item ->
                                Text(
                                    text = "✓ $item",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = AlertCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "CALL CARE TEAM IMMEDIATELY IF:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlertCoral
                                )
                            }
                            guide.redFlags.forEach { flag ->
                                Text(
                                    text = "• $flag",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AlertCoral.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { dialogGuide = guide },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ScarabCyan,
                                        contentColor = ObsidianVoid
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Track Surgery", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onEstimateCostForGuide(guide) },
                                    border = BorderStroke(1.dp, PharaohGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PharaohGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Price w/ Plan", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    val activeGuide = dialogGuide
    if (activeGuide != null || showCustomDialog) {
        TrackProcedureDialog(
            prefillGuide = activeGuide,
            onDismiss = {
                dialogGuide = null
                showCustomDialog = false
            },
            onConfirm = { guideId, title, cpt, surgeon, facility, facilityType, daysAhead, billed, notes ->
                viewModel.addProcedurePlan(
                    guideId = guideId,
                    title = title,
                    cptCode = cpt,
                    surgeonName = surgeon,
                    facilityName = facility,
                    facilityType = facilityType,
                    scheduledAtMillis = System.currentTimeMillis() + daysAhead * 86_400_000L,
                    estimatedBilledCost = billed,
                    notes = notes
                )
                dialogGuide = null
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun TrackProcedureDialog(
    prefillGuide: ProcedureGuide?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String, Long, Double, String) -> Unit
) {
    var title by remember { mutableStateOf(prefillGuide?.title ?: "") }
    var cpt by remember { mutableStateOf(prefillGuide?.cptCode ?: "") }
    var surgeon by remember { mutableStateOf("") }
    var facility by remember { mutableStateOf("") }
    var facilityType by remember { mutableStateOf("AMBULATORY_CENTER") }
    var daysOut by remember { mutableStateOf("14") }
    var billedText by remember {
        mutableStateOf((prefillGuide?.typicalBilledAmbulatory ?: 7500.0).toInt().toString())
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Track Upcoming Surgery", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Procedure Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cpt,
                        onValueChange = { cpt = it },
                        label = { Text("CPT Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = daysOut,
                        onValueChange = { daysOut = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Days Out") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = surgeon,
                    onValueChange = { surgeon = it },
                    label = { Text("Surgeon") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = facility,
                    onValueChange = { facility = it },
                    label = { Text("Surgery Center / Hospital") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = billedText,
                    onValueChange = { billedText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Estimated Billed Charge ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Authorization / Prep Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = (daysOut.toLongOrNull() ?: 14L).coerceIn(0L, 730L)
                    val billed = billedText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && surgeon.isNotBlank() && facility.isNotBlank()) {
                        onConfirm(
                            prefillGuide?.id ?: "custom",
                            title,
                            cpt,
                            surgeon,
                            facility,
                            facilityType,
                            days,
                            billed,
                            notes
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ScarabCyan, contentColor = ObsidianVoid)
            ) {
                Text("Save Procedure")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
