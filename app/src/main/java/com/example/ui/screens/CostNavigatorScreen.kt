package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ProcedureGuide
import com.example.data.catalog.ProcedureGuideCatalog
import com.example.data.model.InsurancePlan
import com.example.domain.CareSetting
import com.example.domain.CostNavigatorEngine
import com.example.ui.components.EgyptianDivider
import com.example.ui.components.EmptySanctumCard
import com.example.ui.components.ImhotepCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrency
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
fun CostNavigatorScreen(
    workspace: ImhotepWorkspaceState,
    viewModel: ImhotepViewModel,
    initialGuideForCost: ProcedureGuide? = null
) {
    val plans = (workspace.insurancePlans as? UiState.Success)?.data.orEmpty()
    val primaryPlan = plans.firstOrNull { it.isPrimary } ?: plans.firstOrNull()

    var selectedGuide by remember {
        mutableStateOf(initialGuideForCost ?: ProcedureGuideCatalog.guides.first())
    }
    var selectedSetting by remember { mutableStateOf(CareSetting.IN_NETWORK_ASC) }
    var customBilledInput by remember {
        mutableStateOf(
            (initialGuideForCost?.typicalBilledAmbulatory ?: ProcedureGuideCatalog.guides.first().typicalBilledAmbulatory)
                .toInt().toString()
        )
    }
    var showAddInsuranceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialGuideForCost) {
        if (initialGuideForCost != null) {
            selectedGuide = initialGuideForCost
            customBilledInput = when (selectedSetting) {
                CareSetting.IN_NETWORK_ASC -> initialGuideForCost.typicalBilledAmbulatory
                else -> initialGuideForCost.typicalBilledHospital
            }.toInt().toString()
        }
    }

    val billedAmount = customBilledInput.toDoubleOrNull() ?: 0.0
    val breakdown = remember(billedAmount, primaryPlan, selectedSetting) {
        CostNavigatorEngine.calculate(billedAmount, primaryPlan, selectedSetting)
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
                    title = "Cost Navigator & Insurance",
                    subtitle = "Procedure pricing modeled against your live benefits",
                    trailing = {
                        Button(
                            onClick = { showAddInsuranceDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PharaohGold,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_insurance_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Plan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }

            // Active Insurance Cards
            if (plans.isEmpty()) {
                item {
                    EmptySanctumCard(
                        icon = Icons.Filled.Shield,
                        title = "No Insurance Plan Linked",
                        description = "Add your PPO, HMO, HDHP, or Medicare plan details so IMHOTEP can calculate remaining deductible, coinsurance, and out-of-pocket caps.",
                        actionLabel = "Add Insurance Plan",
                        onAction = { showAddInsuranceDialog = true },
                        accent = PharaohGold
                    )
                }
            } else {
                items(plans, key = { it.id }) { plan ->
                    val dedProgress = if (plan.annualDeductible > 0) {
                        (plan.deductibleMet / plan.annualDeductible).toFloat().coerceIn(0f, 1f)
                    } else 1f
                    val oopProgress = if (plan.oopMax > 0) {
                        (plan.oopMet / plan.oopMax).toFloat().coerceIn(0f, 1f)
                    } else 1f

                    ImhotepCard(goldAccent = plan.isPrimary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${plan.carrierName} • ${plan.planName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Member ${plan.memberId} • Group ${plan.groupNumber.ifBlank { "N/A" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SandstoneMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(text = plan.networkType, color = PharaohGold)
                                IconButton(onClick = { viewModel.deleteInsurancePlan(plan.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove plan",
                                        tint = SandstoneMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Annual Deductible", style = MaterialTheme.typography.labelSmall, color = SandstoneMuted)
                            Text(
                                "${formatCurrency(plan.deductibleMet)} / ${formatCurrency(plan.annualDeductible)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PharaohGold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { dedProgress },
                            color = PharaohGold,
                            trackColor = PapyrusBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Out-of-Pocket Maximum", style = MaterialTheme.typography.labelSmall, color = SandstoneMuted)
                            Text(
                                "${formatCurrency(plan.oopMet)} / ${formatCurrency(plan.oopMax)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScarabCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { oopProgress },
                            color = ScarabCyan,
                            trackColor = PapyrusBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Coinsurance: ${plan.coinsurancePercent}% after deductible • Specialist Copay: ${formatCurrency(plan.specialistCopay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SandstoneMuted
                        )
                    }
                }
            }

            item {
                EgyptianDivider()
            }

            // Interactive Procedure Cost Estimator
            item {
                ImhotepCard(goldAccent = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = ScarabCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Procedure Cost Simulator", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Select Procedure Benchmark", style = MaterialTheme.typography.labelSmall, color = SandstoneMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProcedureGuideCatalog.guides.forEach { guide ->
                            FilterChip(
                                selected = selectedGuide.id == guide.id,
                                onClick = {
                                    selectedGuide = guide
                                    customBilledInput = when (selectedSetting) {
                                        CareSetting.IN_NETWORK_ASC -> guide.typicalBilledAmbulatory
                                        else -> guide.typicalBilledHospital
                                    }.toInt().toString()
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ScarabCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ScarabCyan
                                ),
                                label = { Text("${guide.specialty.split(" ").first()} (${guide.cptCode})") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Care Setting", style = MaterialTheme.typography.labelSmall, color = SandstoneMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareSetting.entries.forEach { setting ->
                            FilterChip(
                                selected = selectedSetting == setting,
                                onClick = {
                                    selectedSetting = setting
                                    customBilledInput = when (setting) {
                                        CareSetting.IN_NETWORK_ASC -> selectedGuide.typicalBilledAmbulatory
                                        else -> selectedGuide.typicalBilledHospital
                                    }.toInt().toString()
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PharaohGold.copy(alpha = 0.22f),
                                    selectedLabelColor = PharaohGold
                                ),
                                label = { Text(setting.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customBilledInput,
                        onValueChange = { customBilledInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Facility Billed Charge ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cost_billed_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Output Hero Box
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (primaryPlan != null) "ESTIMATED YOUR OUT-OF-POCKET" else "ESTIMATED CASH / ALLOWED RATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = PharaohGold
                            )
                            Text(
                                text = formatCurrency(breakdown.patientEstimatedTotal),
                                style = MaterialTheme.typography.displaySmall,
                                color = ScarabCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (breakdown.cappedByOopMax) {
                            StatusPill(text = "Capped by OOP Max", color = LotusEmerald)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Visual Stacked Proportion Bar
                    if (breakdown.billedCharge > 0.0) {
                        val total = breakdown.billedCharge.toFloat().coerceAtLeast(1f)
                        val discountFrac = (breakdown.networkDiscountSaved / total).toFloat().coerceIn(0f, 1f)
                        val insurerFrac = (breakdown.insuranceEstimatedCovers / total).toFloat().coerceIn(0f, 1f)
                        val patientFrac = (breakdown.patientEstimatedTotal / total).toFloat().coerceIn(0f, 1f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(PapyrusBorder)
                        ) {
                            if (discountFrac > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .weight(discountFrac)
                                        .fillMaxHeight()
                                        .background(LotusEmerald)
                                )
                            }
                            if (insurerFrac > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .weight(insurerFrac)
                                        .fillMaxHeight()
                                        .background(ScarabCyan)
                                )
                            }
                            if (patientFrac > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .weight(patientFrac)
                                        .fillMaxHeight()
                                        .background(PharaohGold)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    CostLedgerRow("Facility Billed Charge", formatCurrency(breakdown.billedCharge), SandstoneMuted)
                    CostLedgerRow("Negotiated Network Discount", "-${formatCurrency(breakdown.networkDiscountSaved)}", LotusEmerald)
                    CostLedgerRow("Contracted Allowed Amount", formatCurrency(breakdown.negotiatedAllowedAmount), MaterialTheme.colorScheme.onSurface)
                    if (primaryPlan != null) {
                        CostLedgerRow("Specialist / Facility Copay", formatCurrency(breakdown.copayApplied), PharaohGold)
                        CostLedgerRow("Remaining Deductible Applied", formatCurrency(breakdown.deductibleApplied), PharaohGold)
                        CostLedgerRow("Coinsurance (${primaryPlan.coinsurancePercent}%)", formatCurrency(breakdown.coinsuranceApplied), AmberRa)
                        CostLedgerRow("Estimated Plan Pays", formatCurrency(breakdown.insuranceEstimatedCovers), ScarabCyan)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddInsuranceDialog) {
        AddInsurancePlanDialog(
            onDismiss = { showAddInsuranceDialog = false },
            onConfirm = { carrier, planName, memberId, groupNum, network, ded, dedMet, oopMax, oopMet, coins, copay ->
                viewModel.addInsurancePlan(
                    carrierName = carrier,
                    planName = planName,
                    memberId = memberId,
                    groupNumber = groupNum,
                    networkType = network,
                    annualDeductible = ded,
                    deductibleMet = dedMet,
                    oopMax = oopMax,
                    oopMet = oopMet,
                    coinsurancePercent = coins,
                    specialistCopay = copay
                )
                showAddInsuranceDialog = false
            }
        )
    }
}

@Composable
private fun CostLedgerRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = SandstoneMuted)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AddInsurancePlanDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Double, Double, Double, Double, Long, Double) -> Unit
) {
    var carrier by remember { mutableStateOf("Aetna") }
    var planName by remember { mutableStateOf("Choice POS II") }
    var memberId by remember { mutableStateOf("") }
    var groupNum by remember { mutableStateOf("") }
    var networkType by remember { mutableStateOf("PPO") }
    var dedText by remember { mutableStateOf("2000") }
    var dedMetText by remember { mutableStateOf("650") }
    var oopMaxText by remember { mutableStateOf("6000") }
    var oopMetText by remember { mutableStateOf("1100") }
    var coinsText by remember { mutableStateOf("20") }
    var copayText by remember { mutableStateOf("40") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NileSlate,
        title = { Text("Add Insurance Plan", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("PPO", "HMO", "EPO", "HDHP", "MEDICARE").forEach { net ->
                        FilterChip(
                            selected = networkType == net,
                            onClick = { networkType = net },
                            label = { Text(net, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carrier,
                        onValueChange = { carrier = it },
                        label = { Text("Carrier") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = planName,
                        onValueChange = { planName = it },
                        label = { Text("Plan Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = memberId,
                        onValueChange = { memberId = it },
                        label = { Text("Member ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = groupNum,
                        onValueChange = { groupNum = it },
                        label = { Text("Group #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dedText,
                        onValueChange = { dedText = it.filter { c -> c.isDigit() } },
                        label = { Text("Deductible ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dedMetText,
                        onValueChange = { dedMetText = it.filter { c -> c.isDigit() } },
                        label = { Text("Ded. Met ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oopMaxText,
                        onValueChange = { oopMaxText = it.filter { c -> c.isDigit() } },
                        label = { Text("OOP Max ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = oopMetText,
                        onValueChange = { oopMetText = it.filter { c -> c.isDigit() } },
                        label = { Text("OOP Met ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coinsText,
                        onValueChange = { coinsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Coinsurance %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = copayText,
                        onValueChange = { copayText = it.filter { c -> c.isDigit() } },
                        label = { Text("Copay ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (carrier.isNotBlank() && planName.isNotBlank() && memberId.isNotBlank()) {
                        onConfirm(
                            carrier,
                            planName,
                            memberId,
                            groupNum,
                            networkType,
                            dedText.toDoubleOrNull() ?: 0.0,
                            dedMetText.toDoubleOrNull() ?: 0.0,
                            oopMaxText.toDoubleOrNull() ?: 0.0,
                            oopMetText.toDoubleOrNull() ?: 0.0,
                            (coinsText.toLongOrNull() ?: 20L).coerceIn(0L, 100L),
                            copayText.toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PharaohGold, contentColor = ObsidianVoid)
            ) {
                Text("Save Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
