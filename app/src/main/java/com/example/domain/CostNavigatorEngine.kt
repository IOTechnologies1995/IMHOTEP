package com.example.domain

import com.example.data.model.InsurancePlan
import kotlin.math.max
import kotlin.math.min

enum class CareSetting(val label: String, val networkDiscountMultiplier: Double) {
    IN_NETWORK_ASC("In-Network Surgery Center", 0.56),
    IN_NETWORK_HOSPITAL("In-Network Hospital", 0.68),
    OUT_OF_NETWORK("Out-of-Network Facility", 0.92)
}

data class CostBreakdown(
    val billedCharge: Double,
    val negotiatedAllowedAmount: Double,
    val networkDiscountSaved: Double,
    val copayApplied: Double,
    val deductibleApplied: Double,
    val coinsuranceApplied: Double,
    val patientEstimatedTotal: Double,
    val insuranceEstimatedCovers: Double,
    val cappedByOopMax: Boolean
)

object CostNavigatorEngine {
    fun calculate(
        billedCharge: Double,
        plan: InsurancePlan?,
        setting: CareSetting
    ): CostBreakdown {
        val safeBilled = max(0.0, billedCharge)
        if (safeBilled == 0.0) {
            return CostBreakdown(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false)
        }

        val allowedAmount = safeBilled * setting.networkDiscountMultiplier
        val networkSaved = max(0.0, safeBilled - allowedAmount)

        if (plan == null) {
            // Uninsured / cash estimate (no plan applied)
            return CostBreakdown(
                billedCharge = safeBilled,
                negotiatedAllowedAmount = allowedAmount,
                networkDiscountSaved = networkSaved,
                copayApplied = 0.0,
                deductibleApplied = 0.0,
                coinsuranceApplied = 0.0,
                patientEstimatedTotal = allowedAmount,
                insuranceEstimatedCovers = 0.0,
                cappedByOopMax = false
            )
        }

        val isOutOfNetwork = setting == CareSetting.OUT_OF_NETWORK
        val effectiveDeductibleTotal = if (isOutOfNetwork) plan.annualDeductible * 2.0 else plan.annualDeductible
        val remainingDeductible = max(0.0, effectiveDeductibleTotal - plan.deductibleMet)

        val effectiveOopMax = if (isOutOfNetwork) plan.oopMax * 2.0 else plan.oopMax
        val remainingOop = if (effectiveOopMax > 0.0) max(0.0, effectiveOopMax - plan.oopMet) else Double.MAX_VALUE

        val copay = min(allowedAmount, max(0.0, plan.specialistCopay))
        val afterCopay = max(0.0, allowedAmount - copay)

        val deductibleApplied = min(afterCopay, remainingDeductible)
        val afterDeductible = max(0.0, afterCopay - deductibleApplied)

        val effectiveCoinsuranceRate = if (isOutOfNetwork) {
            min(0.60, (plan.coinsurancePercent.toDouble() / 100.0) + 0.20)
        } else {
            plan.coinsurancePercent.coerceIn(0L, 100L).toDouble() / 100.0
        }
        val coinsuranceApplied = afterDeductible * effectiveCoinsuranceRate

        val rawPatientResponsibility = copay + deductibleApplied + coinsuranceApplied
        val capped = rawPatientResponsibility > remainingOop
        val finalPatientTotal = min(rawPatientResponsibility, remainingOop)
        val insuranceCovers = max(0.0, allowedAmount - finalPatientTotal)

        return CostBreakdown(
            billedCharge = safeBilled,
            negotiatedAllowedAmount = allowedAmount,
            networkDiscountSaved = networkSaved,
            copayApplied = copay,
            deductibleApplied = deductibleApplied,
            coinsuranceApplied = coinsuranceApplied,
            patientEstimatedTotal = finalPatientTotal,
            insuranceEstimatedCovers = insuranceCovers,
            cappedByOopMax = capped
        )
    }
}
