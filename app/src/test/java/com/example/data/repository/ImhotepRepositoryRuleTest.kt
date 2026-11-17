package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.Appointment
import com.example.data.model.HealthcareAccount
import com.example.data.model.InsurancePlan
import com.example.data.model.ProcedurePlan
import com.example.data.model.WearableReading
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ImhotepRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun authenticatedOwner_createsAndObservesAccountsAppointmentsWearablesProceduresInsurance() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repo = ImhotepRepository(firestore)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile("Nefertari User", ALICE_EMAIL)

            val accountId = repo.addHealthcareAccount(
                HealthcareAccount(
                    providerName = "MyChart • Epic",
                    portalType = "MYCHART",
                    organization = "Mayo Clinic",
                    memberHandle = "MRN-9921"
                )
            )
            assertTrue(accountId.isNotBlank())

            val apptId = repo.addAppointment(
                Appointment(
                    title = "Cardiology Follow-up",
                    providerName = "Dr. Imhotep",
                    specialty = "Cardiology",
                    location = "Heart Center 3B",
                    portalSource = "MyChart • Epic",
                    scheduledAtMillis = System.currentTimeMillis() + 86_400_000L,
                    reminderEnabled = true,
                    reminderMinutesBefore = 60L,
                    notes = "Bring wearable logs"
                )
            )
            assertTrue(apptId.isNotBlank())

            val readingId = repo.addWearableReading(
                WearableReading(
                    metricType = "GLUCOSE",
                    value = 108.0,
                    unit = "mg/dL",
                    contextTag = "FASTING",
                    deviceName = "Dexcom G7",
                    recordedAtMillis = System.currentTimeMillis()
                )
            )
            assertTrue(readingId.isNotBlank())

            val procId = repo.addProcedurePlan(
                ProcedurePlan(
                    guideId = "guide_knee_scope",
                    title = "Arthroscopic Knee Repair",
                    cptCode = "29881",
                    surgeonName = "Dr. Patel",
                    facilityName = "Obsidian ASC",
                    facilityType = "AMBULATORY_CENTER",
                    scheduledAtMillis = System.currentTimeMillis() + 604_800_000L,
                    estimatedBilledCost = 7400.0,
                    completedChecklistIds = listOf("prep_meds"),
                    notes = "Confirm prior auth"
                )
            )
            assertTrue(procId.isNotBlank())

            val insId = repo.addInsurancePlan(
                InsurancePlan(
                    carrierName = "Aetna",
                    planName = "Choice POS II",
                    memberId = "W100200300",
                    groupNumber = "G-500",
                    networkType = "PPO",
                    annualDeductible = 2000.0,
                    deductibleMet = 500.0,
                    oopMax = 6000.0,
                    oopMet = 900.0,
                    coinsurancePercent = 20L,
                    specialistCopay = 40.0
                )
            )
            assertTrue(insId.isNotBlank())

            val accounts = withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeAccounts(uid).first { list -> list.any { it.id == accountId } }
            }
            assertTrue(accounts.any { it.id == accountId })

            repo.updateProcedureChecklist(procId, listOf("prep_meds", "prep_labs"))
            val procs = withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeProcedures(uid).first { list ->
                    list.any { it.id == procId && it.completedChecklistIds.contains("prep_labs") }
                }
            }
            assertTrue(procs.isNotEmpty())
        }
    }

    @Test
    fun crossUserAccess_readingAnothersSubcollection_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = ImhotepRepository(firestore)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addHealthcareAccount(
                HealthcareAccount(
                    providerName = "MHealth",
                    portalType = "MHEALTH",
                    organization = "MHealth Clinic",
                    memberHandle = "MH-4412"
                )
            )
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = ImhotepRepository(firestore)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeAccounts(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's accounts")
        } catch (e: Exception) {
            val fsEx = e.unwrapFirestoreException()
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
        }
    }

    @Test
    fun unauthenticatedCaller_observeAccounts_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = ImhotepRepository(firestore)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeAccounts("alice_uid").first()
            }
            fail("Expected PERMISSION_DENIED when unauthenticated")
        } catch (e: Exception) {
            val fsEx = e.unwrapFirestoreException()
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
        }
    }

    private companion object {
        const val ALICE_EMAIL = "alice_imhotep@test.com"
        const val BOB_EMAIL = "bob_imhotep@test.com"
        const val DEFAULT_TIMEOUT_MS = 6000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
