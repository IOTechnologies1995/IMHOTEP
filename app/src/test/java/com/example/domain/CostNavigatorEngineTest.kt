package com.example.domain

import com.example.data.model.InsurancePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CostNavigatorEngineTest {

    private val samplePlan = InsurancePlan(
        carrierName = "Aetna",
        planName = "Choice POS II",
        memberId = "W123",
        groupNumber = "G1",
        networkType = "PPO",
        annualDeductible = 2000.0,
        deductibleMet = 1000.0,
        oopMax = 4000.0,
        oopMet = 1500.0,
        coinsurancePercent = 20L,
        specialistCopay = 50.0
    )

    @Test
    fun inNetworkAsc_appliesDiscountCopayDeductibleAndCoinsurance() {
        val result = CostNavigatorEngine.calculate(
            billedCharge = 10000.0,
            plan = samplePlan,
            setting = CareSetting.IN_NETWORK_ASC
        )
        // Allowed = 5600; copay = 50; after copay = 5550; rem ded = 1000; after ded = 4550; coinsurance 20% = 910
        // Raw patient = 50 + 1000 + 910 = 1960; rem OOP = 2500 -> not capped
        assertEquals(5600.0, result.negotiatedAllowedAmount, 0.01)
        assertEquals(1960.0, result.patientEstimatedTotal, 0.01)
        assertEquals(3640.0, result.insuranceEstimatedCovers, 0.01)
    }

    @Test
    fun highCharge_capsPatientShareAtRemainingOopMax() {
        val result = CostNavigatorEngine.calculate(
            billedCharge = 30000.0,
            plan = samplePlan,
            setting = CareSetting.IN_NETWORK_HOSPITAL
        )
        assertTrue(result.cappedByOopMax)
        assertEquals(2500.0, result.patientEstimatedTotal, 0.01)
    }
}
