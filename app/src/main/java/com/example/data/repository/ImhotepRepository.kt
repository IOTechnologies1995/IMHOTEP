package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Appointment
import com.example.data.model.HealthcareAccount
import com.example.data.model.InsurancePlan
import com.example.data.model.MedicalRecord
import com.example.data.model.ProcedurePlan
import com.example.data.model.UserProfile
import com.example.data.model.WearableDevice
import com.example.data.model.WearableReading
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ImhotepRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        uid: String,
        collectionName: String,
        queryTransform: (Query) -> Query = { it }
    ): Flow<List<T>> {
        val baseCollection = userDoc(uid).collection(collectionName)
        val path = "users/$uid/$collectionName"
        return queryTransform(baseCollection)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(T::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = error.unwrapFirestoreException()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAccounts(userId: String): Flow<List<HealthcareAccount>> =
        observeSubcollection(userId, "healthcareAccounts")

    fun observeAppointments(userId: String): Flow<List<Appointment>> =
        observeSubcollection(userId, "appointments") {
            it.orderBy("scheduledAtMillis", Query.Direction.ASCENDING)
        }

    fun observeMedicalRecords(userId: String): Flow<List<MedicalRecord>> =
        observeSubcollection(userId, "medicalRecords") {
            it.orderBy("recordedAtMillis", Query.Direction.DESCENDING)
        }

    fun observeWearableDevices(userId: String): Flow<List<WearableDevice>> =
        observeSubcollection(userId, "wearableDevices")

    fun observeWearableReadings(userId: String): Flow<List<WearableReading>> =
        observeSubcollection(userId, "wearableReadings") {
            it.orderBy("recordedAtMillis", Query.Direction.DESCENDING)
        }

    fun observeProcedures(userId: String): Flow<List<ProcedurePlan>> =
        observeSubcollection(userId, "procedures") {
            it.orderBy("scheduledAtMillis", Query.Direction.ASCENDING)
        }

    fun observeInsurancePlans(userId: String): Flow<List<InsurancePlan>> =
        observeSubcollection(userId, "insurancePlans")

    suspend fun ensureUserProfile(displayName: String, email: String) {
        val uid = requireUserId()
        val ref = userDoc(uid)
        try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Imhotep Member" }.take(100),
                    "email" to email.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to displayName.ifBlank { "Imhotep Member" }.take(100),
                        "email" to email.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun getUserProfile(userId: String): UserProfile? {
        val ref = userDoc(userId)
        return try {
            ref.get().await().toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, ref.path)
            throw e
        }
    }

    suspend fun addHealthcareAccount(account: HealthcareAccount): String {
        val uid = requireUserId()
        val docId = "acc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("healthcareAccounts").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "providerName" to account.providerName.trim().take(100),
            "portalType" to account.portalType,
            "organization" to account.organization.trim().take(120),
            "memberHandle" to account.memberHandle.trim().take(100),
            "status" to account.status,
            "syncAppointments" to account.syncAppointments,
            "syncRecords" to account.syncRecords,
            "syncBilling" to account.syncBilling,
            "lastSyncedLabel" to account.lastSyncedLabel.take(64),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun syncHealthcareAccount(account: HealthcareAccount, label: String = "Just now") {
        val uid = requireUserId()
        require(account.id.isNotBlank())
        val ref = userDoc(uid).collection("healthcareAccounts").document(account.id)
        try {
            ref.update(
                mapOf(
                    "status" to "CONNECTED",
                    "lastSyncedLabel" to label.take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun updateHealthcareAccountScopes(
        accountId: String,
        syncAppointments: Boolean,
        syncRecords: Boolean,
        syncBilling: Boolean
    ) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("healthcareAccounts").document(accountId)
        try {
            ref.update(
                mapOf(
                    "syncAppointments" to syncAppointments,
                    "syncRecords" to syncRecords,
                    "syncBilling" to syncBilling,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteDocument(collectionName: String, docId: String) {
        val uid = requireUserId()
        require(docId.isNotBlank())
        val ref = userDoc(uid).collection(collectionName).document(docId)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun addAppointment(appointment: Appointment): String {
        val uid = requireUserId()
        val docId = "appt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("appointments").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "title" to appointment.title.trim().take(140),
            "providerName" to appointment.providerName.trim().take(100),
            "specialty" to appointment.specialty.trim().take(80),
            "location" to appointment.location.trim().take(160),
            "portalSource" to appointment.portalSource.trim().take(80),
            "scheduledAtMillis" to appointment.scheduledAtMillis,
            "reminderEnabled" to appointment.reminderEnabled,
            "reminderMinutesBefore" to appointment.reminderMinutesBefore,
            "notes" to appointment.notes.trim().take(600),
            "status" to appointment.status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun updateAppointmentReminder(appointmentId: String, enabled: Boolean, minutesBefore: Long) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("appointments").document(appointmentId)
        try {
            ref.update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "reminderMinutesBefore" to minutesBefore,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun markAppointmentStatus(appointmentId: String, status: String) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("appointments").document(appointmentId)
        try {
            ref.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun addMedicalRecord(record: MedicalRecord): String {
        val uid = requireUserId()
        val docId = "rec_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("medicalRecords").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "title" to record.title.trim().take(140),
            "category" to record.category,
            "portalSource" to record.portalSource.trim().take(80),
            "providerName" to record.providerName.trim().take(100),
            "recordedDateLabel" to record.recordedDateLabel.trim().take(64),
            "recordedAtMillis" to record.recordedAtMillis,
            "summary" to record.summary.trim().take(1000),
            "keyMetric" to record.keyMetric.trim().take(120),
            "flagged" to record.flagged,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun addWearableDevice(device: WearableDevice): String {
        val uid = requireUserId()
        val docId = "dev_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("wearableDevices").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "deviceName" to device.deviceName.trim().take(100),
            "deviceType" to device.deviceType,
            "brand" to device.brand.trim().take(80),
            "batteryPercent" to device.batteryPercent.coerceIn(0L, 100L),
            "connected" to device.connected,
            "lastSyncLabel" to device.lastSyncLabel.take(64),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun toggleWearableConnection(device: WearableDevice) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("wearableDevices").document(device.id)
        try {
            ref.update(
                mapOf(
                    "connected" to !device.connected,
                    "lastSyncLabel" to if (!device.connected) "Live" else "Paused",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun addWearableReading(reading: WearableReading): String {
        val uid = requireUserId()
        val docId = "rdg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("wearableReadings").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "metricType" to reading.metricType,
            "value" to reading.value,
            "unit" to reading.unit.take(24),
            "contextTag" to reading.contextTag,
            "deviceName" to reading.deviceName.trim().take(100),
            "recordedAtMillis" to reading.recordedAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun addProcedurePlan(plan: ProcedurePlan): String {
        val uid = requireUserId()
        val docId = "proc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("procedures").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "guideId" to plan.guideId.take(80),
            "title" to plan.title.trim().take(160),
            "cptCode" to plan.cptCode.trim().take(24),
            "surgeonName" to plan.surgeonName.trim().take(100),
            "facilityName" to plan.facilityName.trim().take(140),
            "facilityType" to plan.facilityType,
            "scheduledAtMillis" to plan.scheduledAtMillis,
            "estimatedBilledCost" to plan.estimatedBilledCost,
            "completedChecklistIds" to plan.completedChecklistIds.take(25),
            "notes" to plan.notes.trim().take(600),
            "status" to plan.status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun updateProcedureChecklist(procedureId: String, completedIds: List<String>) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("procedures").document(procedureId)
        try {
            ref.update(
                mapOf(
                    "completedChecklistIds" to completedIds.take(25),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun completeProcedure(procedureId: String) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("procedures").document(procedureId)
        try {
            ref.update(
                mapOf(
                    "status" to "COMPLETED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun addInsurancePlan(plan: InsurancePlan): String {
        val uid = requireUserId()
        val docId = "ins_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ref = userDoc(uid).collection("insurancePlans").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "carrierName" to plan.carrierName.trim().take(100),
            "planName" to plan.planName.trim().take(120),
            "memberId" to plan.memberId.trim().take(64),
            "groupNumber" to plan.groupNumber.trim().take(64),
            "networkType" to plan.networkType,
            "annualDeductible" to plan.annualDeductible,
            "deductibleMet" to plan.deductibleMet,
            "oopMax" to plan.oopMax,
            "oopMet" to plan.oopMet,
            "coinsurancePercent" to plan.coinsurancePercent.coerceIn(0L, 100L),
            "specialistCopay" to plan.specialistCopay,
            "isPrimary" to plan.isPrimary,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            ref.set(payload).await()
            docId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            throw e
        }
    }

    suspend fun updateInsuranceProgress(
        planId: String,
        deductibleMet: Double,
        oopMet: Double
    ) {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("insurancePlans").document(planId)
        try {
            ref.update(
                mapOf(
                    "deductibleMet" to deductibleMet,
                    "oopMet" to oopMet,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    /**
     * Explicit user-triggered workspace seeder for exploring IMHOTEP with sample clinical data.
     */
    suspend fun loadSampleWorkspace() {
        val uid = requireUserId()
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val hour = 3_600_000L
        val batch = db.batch()

        fun <T> addBatchDoc(collection: String, id: String, data: Map<String, Any>) {
            val ref = userDoc(uid).collection(collection).document(id)
            batch.set(ref, data)
        }

        addBatchDoc<HealthcareAccount>(
            "healthcareAccounts",
            "sample_mychart",
            mapOf(
                "userId" to uid,
                "providerName" to "MyChart • Epic",
                "portalType" to "MYCHART",
                "organization" to "Johns Hopkins Medicine",
                "memberHandle" to "MRN-•••4821",
                "status" to "CONNECTED",
                "syncAppointments" to true,
                "syncRecords" to true,
                "syncBilling" to true,
                "lastSyncedLabel" to "2 mins ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<HealthcareAccount>(
            "healthcareAccounts",
            "sample_mhealth",
            mapOf(
                "userId" to uid,
                "providerName" to "MHealth Fairview",
                "portalType" to "MHEALTH",
                "organization" to "MHealth Specialty Clinics",
                "memberHandle" to "MH-•••9034",
                "status" to "CONNECTED",
                "syncAppointments" to true,
                "syncRecords" to true,
                "syncBilling" to false,
                "lastSyncedLabel" to "14 mins ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<HealthcareAccount>(
            "healthcareAccounts",
            "sample_quest",
            mapOf(
                "userId" to uid,
                "providerName" to "Quest Diagnostics",
                "portalType" to "QUEST",
                "organization" to "Quest Patient Portal",
                "memberHandle" to "QD-•••1170",
                "status" to "CONNECTED",
                "syncAppointments" to false,
                "syncRecords" to true,
                "syncBilling" to true,
                "lastSyncedLabel" to "1 hr ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        addBatchDoc<Appointment>(
            "appointments",
            "sample_appt_1",
            mapOf(
                "userId" to uid,
                "title" to "Orthopedic Pre-Op Clearance",
                "providerName" to "Dr. Darius Patel, MD",
                "specialty" to "Orthopedic Surgery",
                "location" to "Johns Hopkins Pavilion B • Suite 410",
                "portalSource" to "MyChart • Epic",
                "scheduledAtMillis" to (now + 2 * day + 3 * hour),
                "reminderEnabled" to true,
                "reminderMinutesBefore" to 120L,
                "notes" to "Bring MRI report and verify NSAID stop date.",
                "status" to "UPCOMING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<Appointment>(
            "appointments",
            "sample_appt_2",
            mapOf(
                "userId" to uid,
                "title" to "Endocrinology CGM Review",
                "providerName" to "Dr. Layla Hassan, DO",
                "specialty" to "Endocrinology",
                "location" to "MHealth Metabolic Center • Room 204",
                "portalSource" to "MHealth Fairview",
                "scheduledAtMillis" to (now + 5 * day),
                "reminderEnabled" to true,
                "reminderMinutesBefore" to 60L,
                "notes" to "Review 14-day Dexcom G7 time-in-range trend.",
                "status" to "UPCOMING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        addBatchDoc<MedicalRecord>(
            "medicalRecords",
            "sample_rec_1",
            mapOf(
                "userId" to uid,
                "title" to "Comprehensive Metabolic & HbA1c",
                "category" to "LABS",
                "portalSource" to "Quest Diagnostics",
                "providerName" to "Dr. Layla Hassan, DO",
                "recordedDateLabel" to "Nov 10, 2026",
                "recordedAtMillis" to (now - 3 * day),
                "summary" to "Fasting glucose 104 mg/dL, HbA1c improved to 5.8% from 6.1%. eGFR > 90 mL/min, electrolytes within normal bounds.",
                "keyMetric" to "HbA1c 5.8% • Optimal",
                "flagged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<MedicalRecord>(
            "medicalRecords",
            "sample_rec_2",
            mapOf(
                "userId" to uid,
                "title" to "Right Knee MRI w/o Contrast",
                "category" to "IMAGING",
                "portalSource" to "MyChart • Epic",
                "providerName" to "Dr. Darius Patel, MD",
                "recordedDateLabel" to "Nov 04, 2026",
                "recordedAtMillis" to (now - 9 * day),
                "summary" to "Horizontal tear of the posterior horn of the medial meniscus. ACL, PCL, and collateral ligaments intact; mild joint effusion.",
                "keyMetric" to "Medial Meniscus Tear",
                "flagged" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<MedicalRecord>(
            "medicalRecords",
            "sample_rec_3",
            mapOf(
                "userId" to uid,
                "title" to "Lipid & Cardiovascular Panel",
                "category" to "LABS",
                "portalSource" to "MHealth Fairview",
                "providerName" to "Dr. Layla Hassan, DO",
                "recordedDateLabel" to "Oct 26, 2026",
                "recordedAtMillis" to (now - 18 * day),
                "summary" to "Total cholesterol 178 mg/dL, HDL 62 mg/dL, LDL 96 mg/dL, Triglycerides 98 mg/dL.",
                "keyMetric" to "LDL 96 mg/dL",
                "flagged" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        addBatchDoc<WearableDevice>(
            "wearableDevices",
            "sample_dev_cgm",
            mapOf(
                "userId" to uid,
                "deviceName" to "Dexcom G7 CGM",
                "deviceType" to "CGM",
                "brand" to "Dexcom",
                "batteryPercent" to 92L,
                "connected" to true,
                "lastSyncLabel" to "Live • 5m cadence",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<WearableDevice>(
            "wearableDevices",
            "sample_dev_ring",
            mapOf(
                "userId" to uid,
                "deviceName" to "Oura Ring Gen 4",
                "deviceType" to "FITNESS_TRACKER",
                "brand" to "Oura",
                "batteryPercent" to 78L,
                "connected" to true,
                "lastSyncLabel" to "Synced 10m ago",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val glucoseSeries = listOf(98.0, 106.0, 134.0, 121.0, 108.0, 114.0, 102.0)
        glucoseSeries.forEachIndexed { idx, value ->
            addBatchDoc<WearableReading>(
                "wearableReadings",
                "sample_glu_$idx",
                mapOf(
                    "userId" to uid,
                    "metricType" to "GLUCOSE",
                    "value" to value,
                    "unit" to "mg/dL",
                    "contextTag" to if (idx == 0) "FASTING" else "CGM_AUTO",
                    "deviceName" to "Dexcom G7 CGM",
                    "recordedAtMillis" to (now - (6 - idx) * 2 * hour),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        addBatchDoc<WearableReading>(
            "wearableReadings",
            "sample_hr_1",
            mapOf(
                "userId" to uid,
                "metricType" to "HEART_RATE",
                "value" to 61.0,
                "unit" to "bpm",
                "contextTag" to "RESTING",
                "deviceName" to "Oura Ring Gen 4",
                "recordedAtMillis" to (now - hour),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        addBatchDoc<WearableReading>(
            "wearableReadings",
            "sample_sleep_1",
            mapOf(
                "userId" to uid,
                "metricType" to "SLEEP_HOURS",
                "value" to 7.6,
                "unit" to "hrs",
                "contextTag" to "RESTING",
                "deviceName" to "Oura Ring Gen 4",
                "recordedAtMillis" to (now - 8 * hour),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        addBatchDoc<ProcedurePlan>(
            "procedures",
            "sample_proc_knee",
            mapOf(
                "userId" to uid,
                "guideId" to "guide_knee_scope",
                "title" to "Arthroscopic Knee Repair (Meniscus)",
                "cptCode" to "29881",
                "surgeonName" to "Dr. Darius Patel, MD",
                "facilityName" to "Johns Hopkins Outpatient Surgery Center",
                "facilityType" to "AMBULATORY_CENTER",
                "scheduledAtMillis" to (now + 11 * day),
                "estimatedBilledCost" to 7400.0,
                "completedChecklistIds" to listOf("prep_meds"),
                "notes" to "Prior authorization approved under Choice POS II.",
                "status" to "UPCOMING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        addBatchDoc<InsurancePlan>(
            "insurancePlans",
            "sample_ins_aetna",
            mapOf(
                "userId" to uid,
                "carrierName" to "Aetna",
                "planName" to "Choice POS II Gold",
                "memberId" to "W842901442",
                "groupNumber" to "GRP-40921",
                "networkType" to "PPO",
                "annualDeductible" to 1500.0,
                "deductibleMet" to 950.0,
                "oopMax" to 5500.0,
                "oopMet" to 1450.0,
                "coinsurancePercent" to 20L,
                "specialistCopay" to 40.0,
                "isPrimary" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        try {
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/sampleBatch")
            throw e
        }
    }
}
