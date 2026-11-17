package com.example.data.catalog

data class ProcedureGuideStep(
    val id: String,
    val title: String,
    val timeframe: String,
    val detail: String
)

data class ProcedureGuide(
    val id: String,
    val title: String,
    val specialty: String,
    val cptCode: String,
    val typicalDuration: String,
    val anesthesiaType: String,
    val recoveryWindow: String,
    val typicalBilledHospital: Double,
    val typicalBilledAmbulatory: Double,
    val overview: String,
    val preOpSteps: List<ProcedureGuideStep>,
    val dayOfChecklist: List<String>,
    val recoveryMilestones: List<String>,
    val redFlags: List<String>
)

object ProcedureGuideCatalog {
    val guides: List<ProcedureGuide> = listOf(
        ProcedureGuide(
            id = "guide_knee_scope",
            title = "Arthroscopic Knee Repair (Meniscus / ACL)",
            specialty = "Orthopedic Surgery",
            cptCode = "29881",
            typicalDuration = "45–90 mins",
            anesthesiaType = "Regional nerve block + light sedation or general",
            recoveryWindow = "2–6 weeks (mobility), 3–6 months (full sport)",
            typicalBilledHospital = 12800.0,
            typicalBilledAmbulatory = 7400.0,
            overview = "Minimally invasive keyhole surgery using a micro-camera and precision instruments to trim or suture torn meniscus cartilage or reconstruct knee ligaments.",
            preOpSteps = listOf(
                ProcedureGuideStep("prep_meds", "Pause NSAIDs & Blood Thinners", "7 days prior", "Confirm with your surgeon when to pause aspirin, ibuprofen, fish oil, or anticoagulants."),
                ProcedureGuideStep("prep_labs", "Pre-Op Clearance & Labs", "3–5 days prior", "Ensure CBC, metabolic panel, and ECG (if over 50) are synced from MyChart."),
                ProcedureGuideStep("prep_fasting", "NPO Fasting Protocol", "Midnight before", "No solid food after midnight; clear water permitted up to 2 hours before arrival unless instructed otherwise."),
                ProcedureGuideStep("prep_driver", "Arrange Post-Op Escort", "24 hrs prior", "Sedation requires a responsible adult to drive you home and stay the first 12 hours.")
            ),
            dayOfChecklist = listOf(
                "Photo ID, insurance card, and pre-op imaging notes",
                "Loose-fitting shorts or wide-leg pants to clear knee brace",
                "Crutches or cold-therapy cuff if issued pre-operatively",
                "Leave jewelry, watches, and contact lenses at home"
            ),
            recoveryMilestones = listOf(
                "Hours 0–48: Elevate leg above heart, apply 20-min ice cycles, keep surgical dressing dry.",
                "Days 3–7: First physical therapy range-of-motion session; transition off narcotic pain meds.",
                "Weeks 2–4: Suture/staple check, progressive weight bearing per surgeon protocol."
            ),
            redFlags = listOf(
                "Fever above 101.5°F (38.6°C) or spreading redness/warmth around incisions",
                "New calf tightness, swelling, or sharp pain behind the knee",
                "Shortness of breath or chest discomfort"
            )
        ),
        ProcedureGuide(
            id = "guide_cholecystectomy",
            title = "Laparoscopic Cholecystectomy (Gallbladder)",
            specialty = "General Surgery",
            cptCode = "47562",
            typicalDuration = "60–90 mins",
            anesthesiaType = "General anesthesia",
            recoveryWindow = "1–2 weeks desk work, 4 weeks heavy lifting",
            typicalBilledHospital = 16500.0,
            typicalBilledAmbulatory = 9800.0,
            overview = "Laparoscopic removal of the gallbladder through four small abdominal ports to resolve recurrent gallstones or biliary inflammation.",
            preOpSteps = listOf(
                ProcedureGuideStep("prep_hibiclens", "Antiseptic Shower Prep", "Night before & morning of", "Wash abdomen with chlorhexidine (Hibiclens) soap as directed by surgical clinic."),
                ProcedureGuideStep("prep_fasting", "Strict NPO Fasting", "8 hours prior", "No food, milk, or gum within 8 hours of check-in."),
                ProcedureGuideStep("prep_glucose", "CGM / Diabetes Med Plan", "48 hrs prior", "Verify morning insulin or SGLT2-inhibitor hold instructions with endocrinology."),
                ProcedureGuideStep("prep_driver", "Confirm Home Escort", "24 hrs prior", "Same-day discharge requires adult pickup and first-night monitoring.")
            ),
            dayOfChecklist = listOf(
                "Confirm CGM sensor placement away from upper abdominal port sites",
                "Bring loose elastic-waist clothing to avoid pressure on incisions",
                "Pack list of current dosages and allergy records"
            ),
            recoveryMilestones = listOf(
                "Days 1–3: Mild right-shoulder ache from CO2 insufflation is common; short indoor walks accelerate relief.",
                "Days 4–10: Gradual reintroduction of low-fat meals; avoid lifting >10 lbs.",
                "Week 2–3: Post-op surgical check and return to normal diet."
            ),
            redFlags = listOf(
                "Yellowing of skin or eyes (jaundice) or clay-colored stools",
                "Persistent vomiting or inability to keep fluids down",
                "Worsening abdominal rigidity or fever above 101°F"
            )
        ),
        ProcedureGuide(
            id = "guide_cataract",
            title = "Cataract Extraction with Intraocular Lens",
            specialty = "Ophthalmology",
            cptCode = "66984",
            typicalDuration = "20–30 mins",
            anesthesiaType = "Topical numbing drops + mild IV relaxation",
            recoveryWindow = "24–72 hours visual clarity, 4 weeks full drop taper",
            typicalBilledHospital = 6200.0,
            typicalBilledAmbulatory = 3850.0,
            overview = "Ultrasonic phacoemulsification removes the clouded natural lens and replaces it with a clear custom-measured intraocular lens (IOL).",
            preOpSteps = listOf(
                ProcedureGuideStep("prep_drops", "Start Pre-Op Antibiotic Drops", "3 days prior", "Begin prescribed ophthalmic drops per dosing schedule."),
                ProcedureGuideStep("prep_contacts", "Remove Contact Lenses", "3–7 days prior", "Soft or rigid lenses must remain out before final biometry measurements."),
                ProcedureGuideStep("prep_fasting", "Light Fasting Window", "6 hours prior", "Follow anesthesia team guidance for morning medications with a sip of water.")
            ),
            dayOfChecklist = listOf(
                "Zero eye makeup, facial lotion, or perfume on surgery morning",
                "Wrap-around dark sunglasses for ride home",
                "Protective clear eye shield and post-op drop chart"
            ),
            recoveryMilestones = listOf(
                "Day 1: Wear eye shield while sleeping; expect mild glare or halos initially.",
                "Week 1: Do not rub eye, avoid dusty environments, and avoid bending below waist.",
                "Weeks 2–4: Complete steroid/NSAID drop taper and final refraction check."
            ),
            redFlags = listOf(
                "Sudden drop in vision or severe throbbing eye pain",
                "New curtain-like shadow or burst of floaters/flashes",
                "Thick yellow discharge from the surgical eye"
            )
        ),
        ProcedureGuide(
            id = "guide_colonoscopy",
            title = "Diagnostic & Therapeutic Colonoscopy",
            specialty = "Gastroenterology",
            cptCode = "45378",
            typicalDuration = "30–45 mins",
            anesthesiaType = "Monitored anesthesia care (Propofol sedation)",
            recoveryWindow = "24 hours sedation clearance",
            typicalBilledHospital = 4400.0,
            typicalBilledAmbulatory = 2350.0,
            overview = "Endoscopic examination of the large intestine with optional polyp removal or mucosal biopsy under twilight sedation.",
            preOpSteps = listOf(
                ProcedureGuideStep("prep_diet", "Low-Residue Diet", "3 days prior", "Avoid seeds, nuts, corn, and raw high-fiber vegetables."),
                ProcedureGuideStep("prep_liquids", "Clear Liquid Day & Split Prep", "24 hrs prior", "Consume only clear broths, electrolytes, and complete both split bowel-prep doses."),
                ProcedureGuideStep("prep_glp1", "GLP-1 / Diabetes Med Check", "7 days prior", "Check with GI clinic if taking weekly semaglutide/tirzepatide or insulin.")
            ),
            dayOfChecklist = listOf(
                "Adult driver present at check-in (rideshare alone is typically not allowed)",
                "Extra hydration packets for post-procedure recovery",
                "Confirm preventive vs. diagnostic CPT coding with insurance prior to check-in"
            ),
            recoveryMilestones = listOf(
                "Hours 0–6: Rest at home; no driving, legal decisions, or alcohol for 24 hours.",
                "Day 1–2: Resume light meals; biopsy pathology typically posts to MyChart within 5–7 days."
            ),
            redFlags = listOf(
                "Rectal bleeding exceeding a couple tablespoons",
                "Severe cramping, bloating, dizziness, or fever"
            )
        ),
        ProcedureGuide(
            id = "guide_cardiac_cath",
            title = "Diagnostic Coronary Angiogram",
            specialty = "Interventional Cardiology",
            cptCode = "93458",
            typicalDuration = "45–75 mins",
            anesthesiaType = "Local wrist/groin anesthetic + conscious sedation",
            recoveryWindow = "2–5 days wrist/groin site healing",
            typicalBilledHospital = 18900.0,
            typicalBilledAmbulatory = 11200.0,
            overview = "Catheter-based contrast imaging via radial (wrist) or femoral artery to inspect coronary blood flow and valve pressures.",
            preOpSteps = listOf(
                ProcedureGuideStep("prep_renal", "Renal & Creatinine Check", "7 days prior", "Confirm kidney function panel and contrast-allergy premedication if needed."),
                ProcedureGuideStep("prep_metformin", "Metformin / Anticoagulant Plan", "48 hrs prior", "Follow cardiology guidance on holding metformin or blood thinners."),
                ProcedureGuideStep("prep_fasting", "Overnight Fast", "Midnight before", "Take approved morning heart meds with a small sip of water.")
            ),
            dayOfChecklist = listOf(
                "Full current medication list and cardiac device card if applicable",
                "Loose short-sleeve shirt for radial wrist access monitoring",
                "Overnight bag in case stenting requires 23-hour observation"
            ),
            recoveryMilestones = listOf(
                "Hours 0–24: Keep radial compression band dry; avoid flexing wrist or lifting >5 lbs.",
                "Days 2–5: Monitor puncture site for bruising; stay well hydrated to clear contrast dye."
            ),
            redFlags = listOf(
                "Expanding lump, active bleeding, or numbness/coldness in hand or foot",
                "Recurrent chest pressure, dizziness, or shortness of breath"
            )
        )
    )

    fun findById(id: String): ProcedureGuide? = guides.firstOrNull { it.id == id }
}
