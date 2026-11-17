package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Appointment
import com.example.data.model.HealthcareAccount
import com.example.data.model.InsurancePlan
import com.example.data.model.MedicalRecord
import com.example.data.model.ProcedurePlan
import com.example.data.model.WearableDevice
import com.example.data.model.WearableReading
import com.example.data.repository.ImhotepRepository
import com.example.data.repository.unwrapFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ImhotepWorkspaceState(
    val accounts: UiState<List<HealthcareAccount>> = UiState.Loading,
    val appointments: UiState<List<Appointment>> = UiState.Loading,
    val medicalRecords: UiState<List<MedicalRecord>> = UiState.Loading,
    val wearableDevices: UiState<List<WearableDevice>> = UiState.Loading,
    val wearableReadings: UiState<List<WearableReading>> = UiState.Loading,
    val procedures: UiState<List<ProcedurePlan>> = UiState.Loading,
    val insurancePlans: UiState<List<InsurancePlan>> = UiState.Loading
) {
    val isFullyEmpty: Boolean
        get() = (accounts as? UiState.Success)?.data.orEmpty().isEmpty() &&
            (appointments as? UiState.Success)?.data.orEmpty().isEmpty() &&
            (medicalRecords as? UiState.Success)?.data.orEmpty().isEmpty() &&
            (wearableDevices as? UiState.Success)?.data.orEmpty().isEmpty() &&
            (procedures as? UiState.Success)?.data.orEmpty().isEmpty() &&
            (insurancePlans as? UiState.Success)?.data.orEmpty().isEmpty()
}

class ImhotepViewModel(
    private val repository: ImhotepRepository,
    val currentUserId: String,
    userDisplayName: String,
    userEmail: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.ensureUserProfile(userDisplayName, userEmail)
            } catch (e: Exception) {
                Log.w(TAG, "Profile sync warning: ${e.message}")
            }
        }
    }

    private fun <T> Flow<List<T>>.toUiStateFlow(label: String): Flow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = error.unwrapFirestoreException()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync $label"))
            }

    private val accountsFlow = repository.observeAccounts(currentUserId).toUiStateFlow("healthcareAccounts")
    private val appointmentsFlow = repository.observeAppointments(currentUserId).toUiStateFlow("appointments")
    private val recordsFlow = repository.observeMedicalRecords(currentUserId).toUiStateFlow("medicalRecords")
    private val devicesFlow = repository.observeWearableDevices(currentUserId).toUiStateFlow("wearableDevices")
    private val readingsFlow = repository.observeWearableReadings(currentUserId).toUiStateFlow("wearableReadings")
    private val proceduresFlow = repository.observeProcedures(currentUserId).toUiStateFlow("procedures")
    private val insuranceFlow = repository.observeInsurancePlans(currentUserId).toUiStateFlow("insurancePlans")

    val workspaceState: StateFlow<ImhotepWorkspaceState> = combine(
        combine(accountsFlow, appointmentsFlow, recordsFlow) { a, b, c -> Triple(a, b, c) },
        combine(devicesFlow, readingsFlow, proceduresFlow, insuranceFlow) { d, e, f, g ->
            listOf(d, e, f, g)
        }
    ) { firstThree, rest ->
        @Suppress("UNCHECKED_CAST")
        ImhotepWorkspaceState(
            accounts = firstThree.first,
            appointments = firstThree.second,
            medicalRecords = firstThree.third,
            wearableDevices = rest[0] as UiState<List<WearableDevice>>,
            wearableReadings = rest[1] as UiState<List<WearableReading>>,
            procedures = rest[2] as UiState<List<ProcedurePlan>>,
            insurancePlans = rest[3] as UiState<List<InsurancePlan>>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ImhotepWorkspaceState()
    )

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private fun launchAction(successMessage: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
                if (successMessage != null) _actionMessage.value = successMessage
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Action failed", e)
                _actionMessage.value = e.localizedMessage ?: "Operation failed"
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun linkAccount(
        providerName: String,
        portalType: String,
        organization: String,
        memberHandle: String,
        syncAppointments: Boolean,
        syncRecords: Boolean,
        syncBilling: Boolean
    ) {
        launchAction("Linked $providerName") {
            repository.addHealthcareAccount(
                HealthcareAccount(
                    providerName = providerName,
                    portalType = portalType,
                    organization = organization,
                    memberHandle = memberHandle,
                    status = "CONNECTED",
                    syncAppointments = syncAppointments,
                    syncRecords = syncRecords,
                    syncBilling = syncBilling,
                    lastSyncedLabel = "Just now"
                )
            )
        }
    }

    fun syncAccount(account: HealthcareAccount) {
        launchAction("${account.providerName} synced") {
            repository.syncHealthcareAccount(account, "Just now")
        }
    }

    fun updateAccountScopes(
        accountId: String,
        syncAppointments: Boolean,
        syncRecords: Boolean,
        syncBilling: Boolean
    ) {
        launchAction("Updated portal sync scopes") {
            repository.updateHealthcareAccountScopes(accountId, syncAppointments, syncRecords, syncBilling)
        }
    }

    fun unlinkAccount(accountId: String) {
        launchAction("Portal unlinked") {
            repository.deleteDocument("healthcareAccounts", accountId)
        }
    }

    fun addAppointment(
        title: String,
        providerName: String,
        specialty: String,
        location: String,
        portalSource: String,
        scheduledAtMillis: Long,
        reminderEnabled: Boolean,
        reminderMinutesBefore: Long,
        notes: String
    ) {
        launchAction("Appointment saved") {
            repository.addAppointment(
                Appointment(
                    title = title,
                    providerName = providerName,
                    specialty = specialty,
                    location = location,
                    portalSource = portalSource,
                    scheduledAtMillis = scheduledAtMillis,
                    reminderEnabled = reminderEnabled,
                    reminderMinutesBefore = reminderMinutesBefore,
                    notes = notes,
                    status = "UPCOMING"
                )
            )
        }
    }

    fun toggleAppointmentReminder(appointment: Appointment) {
        if (appointment.status != "UPCOMING") return
        val next = !appointment.reminderEnabled
        launchAction(if (next) "Reminder enabled" else "Reminder paused") {
            repository.updateAppointmentReminder(
                appointmentId = appointment.id,
                enabled = next,
                minutesBefore = appointment.reminderMinutesBefore
            )
        }
    }

    fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
        launchAction("Appointment marked ${newStatus.lowercase()}") {
            repository.markAppointmentStatus(appointmentId, newStatus)
        }
    }

    fun deleteAppointment(appointmentId: String) {
        launchAction("Appointment removed") {
            repository.deleteDocument("appointments", appointmentId)
        }
    }

    fun addMedicalRecord(
        title: String,
        category: String,
        portalSource: String,
        providerName: String,
        recordedDateLabel: String,
        summary: String,
        keyMetric: String,
        flagged: Boolean
    ) {
        launchAction("Record added to vault") {
            repository.addMedicalRecord(
                MedicalRecord(
                    title = title,
                    category = category,
                    portalSource = portalSource,
                    providerName = providerName,
                    recordedDateLabel = recordedDateLabel,
                    recordedAtMillis = System.currentTimeMillis(),
                    summary = summary,
                    keyMetric = keyMetric,
                    flagged = flagged
                )
            )
        }
    }

    fun deleteMedicalRecord(recordId: String) {
        launchAction("Record deleted") {
            repository.deleteDocument("medicalRecords", recordId)
        }
    }

    fun addWearableDevice(
        deviceName: String,
        deviceType: String,
        brand: String,
        batteryPercent: Long
    ) {
        launchAction("Paired $deviceName") {
            repository.addWearableDevice(
                WearableDevice(
                    deviceName = deviceName,
                    deviceType = deviceType,
                    brand = brand,
                    batteryPercent = batteryPercent,
                    connected = true,
                    lastSyncLabel = "Live"
                )
            )
        }
    }

    fun toggleWearableDevice(device: WearableDevice) {
        launchAction(if (!device.connected) "${device.deviceName} reconnected" else "${device.deviceName} paused") {
            repository.toggleWearableConnection(device)
        }
    }

    fun deleteWearableDevice(deviceId: String) {
        launchAction("Device unpaired") {
            repository.deleteDocument("wearableDevices", deviceId)
        }
    }

    fun logWearableReading(
        metricType: String,
        value: Double,
        unit: String,
        contextTag: String,
        deviceName: String
    ) {
        launchAction("Logged $value $unit") {
            repository.addWearableReading(
                WearableReading(
                    metricType = metricType,
                    value = value,
                    unit = unit,
                    contextTag = contextTag,
                    deviceName = deviceName,
                    recordedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun addProcedurePlan(
        guideId: String,
        title: String,
        cptCode: String,
        surgeonName: String,
        facilityName: String,
        facilityType: String,
        scheduledAtMillis: Long,
        estimatedBilledCost: Double,
        notes: String
    ) {
        launchAction("Procedure added to guide tracker") {
            repository.addProcedurePlan(
                ProcedurePlan(
                    guideId = guideId,
                    title = title,
                    cptCode = cptCode,
                    surgeonName = surgeonName,
                    facilityName = facilityName,
                    facilityType = facilityType,
                    scheduledAtMillis = scheduledAtMillis,
                    estimatedBilledCost = estimatedBilledCost,
                    completedChecklistIds = emptyList(),
                    notes = notes,
                    status = "UPCOMING"
                )
            )
        }
    }

    fun toggleProcedureChecklistStep(procedure: ProcedurePlan, stepId: String) {
        if (procedure.status != "UPCOMING") return
        val updated = if (procedure.completedChecklistIds.contains(stepId)) {
            procedure.completedChecklistIds - stepId
        } else {
            procedure.completedChecklistIds + stepId
        }
        launchAction {
            repository.updateProcedureChecklist(procedure.id, updated)
        }
    }

    fun markProcedureCompleted(procedureId: String) {
        launchAction("Procedure marked completed") {
            repository.completeProcedure(procedureId)
        }
    }

    fun deleteProcedure(procedureId: String) {
        launchAction("Procedure removed") {
            repository.deleteDocument("procedures", procedureId)
        }
    }

    fun addInsurancePlan(
        carrierName: String,
        planName: String,
        memberId: String,
        groupNumber: String,
        networkType: String,
        annualDeductible: Double,
        deductibleMet: Double,
        oopMax: Double,
        oopMet: Double,
        coinsurancePercent: Long,
        specialistCopay: Double
    ) {
        launchAction("Insurance plan saved") {
            repository.addInsurancePlan(
                InsurancePlan(
                    carrierName = carrierName,
                    planName = planName,
                    memberId = memberId,
                    groupNumber = groupNumber,
                    networkType = networkType,
                    annualDeductible = annualDeductible,
                    deductibleMet = deductibleMet,
                    oopMax = oopMax,
                    oopMet = oopMet,
                    coinsurancePercent = coinsurancePercent,
                    specialistCopay = specialistCopay,
                    isPrimary = true
                )
            )
        }
    }

    fun updateInsuranceSpend(planId: String, deductibleMet: Double, oopMet: Double) {
        launchAction("Updated YTD deductible & OOP progress") {
            repository.updateInsuranceProgress(planId, deductibleMet, oopMet)
        }
    }

    fun deleteInsurancePlan(planId: String) {
        launchAction("Insurance plan removed") {
            repository.deleteDocument("insurancePlans", planId)
        }
    }

    fun loadSampleWorkspace() {
        launchAction("Sample health workspace loaded") {
            repository.loadSampleWorkspace()
        }
    }

    private companion object {
        const val TAG = "ImhotepVM"
    }
}
