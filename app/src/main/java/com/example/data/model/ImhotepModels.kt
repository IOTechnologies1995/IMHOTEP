package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class HealthcareAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerName: String = "",
    val portalType: String = "MYCHART",
    val organization: String = "",
    val memberHandle: String = "",
    val status: String = "CONNECTED",
    val syncAppointments: Boolean = true,
    val syncRecords: Boolean = true,
    val syncBilling: Boolean = true,
    val lastSyncedLabel: String = "Just now",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val providerName: String = "",
    val specialty: String = "",
    val location: String = "",
    val portalSource: String = "MyChart",
    val scheduledAtMillis: Long = 0L,
    val reminderEnabled: Boolean = true,
    val reminderMinutesBefore: Long = 60L,
    val notes: String = "",
    val status: String = "UPCOMING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class MedicalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "LABS",
    val portalSource: String = "MyChart",
    val providerName: String = "",
    val recordedDateLabel: String = "",
    val recordedAtMillis: Long = 0L,
    val summary: String = "",
    val keyMetric: String = "",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class WearableDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val deviceType: String = "CGM",
    val brand: String = "",
    val batteryPercent: Long = 85L,
    val connected: Boolean = true,
    val lastSyncLabel: String = "Live",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class WearableReading(
    @DocumentId val id: String = "",
    val userId: String = "",
    val metricType: String = "GLUCOSE",
    val value: Double = 0.0,
    val unit: String = "mg/dL",
    val contextTag: String = "CGM_AUTO",
    val deviceName: String = "",
    val recordedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ProcedurePlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val guideId: String = "custom",
    val title: String = "",
    val cptCode: String = "",
    val surgeonName: String = "",
    val facilityName: String = "",
    val facilityType: String = "AMBULATORY_CENTER",
    val scheduledAtMillis: Long = 0L,
    val estimatedBilledCost: Double = 0.0,
    val completedChecklistIds: List<String> = emptyList(),
    val notes: String = "",
    val status: String = "UPCOMING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class InsurancePlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val carrierName: String = "",
    val planName: String = "",
    val memberId: String = "",
    val groupNumber: String = "",
    val networkType: String = "PPO",
    val annualDeductible: Double = 0.0,
    val deductibleMet: Double = 0.0,
    val oopMax: Double = 0.0,
    val oopMet: Double = 0.0,
    val coinsurancePercent: Long = 20L,
    val specialistCopay: Double = 40.0,
    val isPrimary: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
