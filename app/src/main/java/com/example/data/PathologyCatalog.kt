package com.example.data

data class TestParameterTemplate(
    val name: String,
    val unit: String,
    val maleMin: Double? = null,
    val maleMax: Double? = null,
    val femaleMin: Double? = null,
    val femaleMax: Double? = null,
    val qualitativeRange: String = "",
    val individualPrice: Double = 100.0
) {
    fun refMinFor(gender: String): Double? =
        if (gender.equals("Female", ignoreCase = true)) (femaleMin ?: maleMin) else maleMin

    fun refMaxFor(gender: String): Double? =
        if (gender.equals("Female", ignoreCase = true)) (femaleMax ?: maleMax) else maleMax

    fun rangeTextFor(gender: String): String =
        MeasurementEvaluator.formatRange(refMinFor(gender), refMaxFor(gender), qualitativeRange)
}

data class PathologyPanel(
    val id: String,
    val name: String,
    val shortCode: String,
    val department: String,
    val sampleType: String,
    val panelPrice: Double,
    val parameters: List<TestParameterTemplate>
)

object PathologyCatalog {

    val standardPanels: List<PathologyPanel> = listOf(
        PathologyPanel(
            id = "cbc",
            name = "Complete Blood Count (CBC)",
            shortCode = "CBC",
            department = "Hematology",
            sampleType = "Whole Blood (EDTA)",
            panelPrice = 350.0,
            parameters = listOf(
                TestParameterTemplate("Hemoglobin (Hb)", "g/dL", 13.0, 17.0, 12.0, 15.0, individualPrice = 80.0),
                TestParameterTemplate("Total RBC Count", "mill/cumm", 4.5, 5.5, 3.8, 4.8, individualPrice = 80.0),
                TestParameterTemplate("Total WBC Count (TLC)", "/cumm", 4000.0, 11000.0, 4000.0, 11000.0, individualPrice = 80.0),
                TestParameterTemplate("Platelet Count", "lakhs/cumm", 1.5, 4.5, 1.5, 4.5, individualPrice = 100.0),
                TestParameterTemplate("PCV / Hematocrit", "%", 40.0, 50.0, 36.0, 46.0, individualPrice = 60.0),
                TestParameterTemplate("MCV", "fL", 83.0, 101.0, 83.0, 101.0, individualPrice = 60.0),
                TestParameterTemplate("MCH", "pg", 27.0, 32.0, 27.0, 32.0, individualPrice = 60.0),
                TestParameterTemplate("MCHC", "g/dL", 31.5, 34.5, 31.5, 34.5, individualPrice = 60.0),
                TestParameterTemplate("Neutrophils", "%", 40.0, 75.0, 40.0, 75.0, individualPrice = 50.0),
                TestParameterTemplate("Lymphocytes", "%", 20.0, 40.0, 20.0, 40.0, individualPrice = 50.0),
                TestParameterTemplate("Monocytes", "%", 2.0, 10.0, 2.0, 10.0, individualPrice = 50.0),
                TestParameterTemplate("Eosinophils", "%", 1.0, 6.0, 1.0, 6.0, individualPrice = 50.0)
            )
        ),
        PathologyPanel(
            id = "sugar",
            name = "Blood Sugar / Diabetes Profile",
            shortCode = "SUGAR",
            department = "Clinical Biochemistry",
            sampleType = "Fluoride Plasma / Whole Blood",
            panelPrice = 180.0,
            parameters = listOf(
                TestParameterTemplate("Fasting Blood Sugar (FBS)", "mg/dL", 70.0, 100.0, 70.0, 100.0, individualPrice = 70.0),
                TestParameterTemplate("Post-Prandial Sugar (PPBS)", "mg/dL", 70.0, 140.0, 70.0, 140.0, individualPrice = 70.0),
                TestParameterTemplate("Random Blood Sugar (RBS)", "mg/dL", 70.0, 140.0, 70.0, 140.0, individualPrice = 70.0),
                TestParameterTemplate("HbA1c (Glycosylated Hb)", "%", 4.0, 5.6, 4.0, 5.6, individualPrice = 450.0)
            )
        ),
        PathologyPanel(
            id = "lft",
            name = "Liver Function Test (LFT)",
            shortCode = "LFT",
            department = "Clinical Biochemistry",
            sampleType = "Serum",
            panelPrice = 550.0,
            parameters = listOf(
                TestParameterTemplate("Total Bilirubin", "mg/dL", 0.2, 1.2, 0.2, 1.2, individualPrice = 120.0),
                TestParameterTemplate("Direct Bilirubin", "mg/dL", 0.0, 0.3, 0.0, 0.3, individualPrice = 100.0),
                TestParameterTemplate("Indirect Bilirubin", "mg/dL", 0.2, 0.9, 0.2, 0.9, individualPrice = 100.0),
                TestParameterTemplate("SGOT (AST)", "U/L", 5.0, 40.0, 5.0, 35.0, individualPrice = 120.0),
                TestParameterTemplate("SGPT (ALT)", "U/L", 7.0, 45.0, 7.0, 35.0, individualPrice = 120.0),
                TestParameterTemplate("Alkaline Phosphatase (ALP)", "U/L", 40.0, 130.0, 35.0, 105.0, individualPrice = 120.0),
                TestParameterTemplate("Total Protein", "g/dL", 6.4, 8.3, 6.4, 8.3, individualPrice = 100.0),
                TestParameterTemplate("Serum Albumin", "g/dL", 3.5, 5.2, 3.5, 5.2, individualPrice = 100.0)
            )
        ),
        PathologyPanel(
            id = "kft",
            name = "Kidney Function Test (KFT)",
            shortCode = "KFT",
            department = "Clinical Biochemistry",
            sampleType = "Serum",
            panelPrice = 550.0,
            parameters = listOf(
                TestParameterTemplate("Blood Urea", "mg/dL", 15.0, 40.0, 15.0, 40.0, individualPrice = 120.0),
                TestParameterTemplate("Serum Creatinine", "mg/dL", 0.7, 1.3, 0.6, 1.1, individualPrice = 120.0),
                TestParameterTemplate("Serum Uric Acid", "mg/dL", 3.5, 7.2, 2.6, 6.0, individualPrice = 120.0),
                TestParameterTemplate("Serum Sodium (Na+)", "mEq/L", 136.0, 145.0, 136.0, 145.0, individualPrice = 150.0),
                TestParameterTemplate("Serum Potassium (K+)", "mEq/L", 3.5, 5.1, 3.5, 5.1, individualPrice = 150.0),
                TestParameterTemplate("Serum Calcium", "mg/dL", 8.6, 10.2, 8.6, 10.2, individualPrice = 150.0)
            )
        ),
        PathologyPanel(
            id = "lipid",
            name = "Lipid Profile",
            shortCode = "LIPID",
            department = "Clinical Biochemistry",
            sampleType = "Fasting Serum",
            panelPrice = 500.0,
            parameters = listOf(
                TestParameterTemplate("Total Cholesterol", "mg/dL", 125.0, 200.0, 125.0, 200.0, individualPrice = 150.0),
                TestParameterTemplate("Triglycerides", "mg/dL", 40.0, 150.0, 40.0, 150.0, individualPrice = 150.0),
                TestParameterTemplate("HDL Cholesterol", "mg/dL", 40.0, 60.0, 50.0, 70.0, individualPrice = 150.0),
                TestParameterTemplate("LDL Cholesterol", "mg/dL", 0.0, 100.0, 0.0, 100.0, individualPrice = 150.0),
                TestParameterTemplate("VLDL Cholesterol", "mg/dL", 5.0, 30.0, 5.0, 30.0, individualPrice = 120.0)
            )
        ),
        PathologyPanel(
            id = "thyroid",
            name = "Thyroid Profile (T3, T4, TSH)",
            shortCode = "TFT",
            department = "Endocrinology",
            sampleType = "Serum",
            panelPrice = 450.0,
            parameters = listOf(
                TestParameterTemplate("Total T3 (Triiodothyronine)", "ng/mL", 0.8, 2.0, 0.8, 2.0, individualPrice = 180.0),
                TestParameterTemplate("Total T4 (Thyroxine)", "ug/dL", 5.1, 14.1, 5.1, 14.1, individualPrice = 180.0),
                TestParameterTemplate("TSH (Ultra-Sensitive)", "uIU/mL", 0.4, 4.2, 0.4, 4.2, individualPrice = 220.0)
            )
        ),
        PathologyPanel(
            id = "urine",
            name = "Urine Routine & Microscopy",
            shortCode = "URINE",
            department = "Clinical Pathology",
            sampleType = "Midstream Urine",
            panelPrice = 150.0,
            parameters = listOf(
                TestParameterTemplate("Urine Color", "", qualitativeRange = "Pale Yellow", individualPrice = 50.0),
                TestParameterTemplate("Urine pH", "", 4.6, 8.0, 4.6, 8.0, individualPrice = 50.0),
                TestParameterTemplate("Specific Gravity", "", 1.005, 1.030, 1.005, 1.030, individualPrice = 50.0),
                TestParameterTemplate("Urine Sugar", "", qualitativeRange = "Nil", individualPrice = 50.0),
                TestParameterTemplate("Urine Protein / Albumin", "", qualitativeRange = "Nil", individualPrice = 50.0),
                TestParameterTemplate("Pus Cells", "/hpf", 0.0, 5.0, 0.0, 5.0, individualPrice = 50.0),
                TestParameterTemplate("Urine RBCs", "/hpf", 0.0, 2.0, 0.0, 2.0, individualPrice = 50.0)
            )
        ),
        PathologyPanel(
            id = "fever",
            name = "Fever Panel (Widal, Malaria, Dengue)",
            shortCode = "FEVER",
            department = "Serology & Microbiology",
            sampleType = "Whole Blood & Serum",
            panelPrice = 650.0,
            parameters = listOf(
                TestParameterTemplate("Widal S. Typhi (O)", "", qualitativeRange = "Negative (<1:80)", individualPrice = 150.0),
                TestParameterTemplate("Widal S. Typhi (H)", "", qualitativeRange = "Negative (<1:80)", individualPrice = 150.0),
                TestParameterTemplate("Malaria Antigen (Pf / Pv)", "", qualitativeRange = "Negative", individualPrice = 250.0),
                TestParameterTemplate("Dengue NS1 Antigen", "", qualitativeRange = "Non-Reactive", individualPrice = 400.0),
                TestParameterTemplate("Platelet Count", "lakhs/cumm", 1.5, 4.5, 1.5, 4.5, individualPrice = 100.0)
            )
        ),
        PathologyPanel(
            id = "inflammation",
            name = "ESR & CRP Inflammation Panel",
            shortCode = "CRP/ESR",
            department = "Immunology",
            sampleType = "EDTA Blood & Serum",
            panelPrice = 300.0,
            parameters = listOf(
                TestParameterTemplate("ESR (1st Hour Westergren)", "mm/hr", 0.0, 15.0, 0.0, 20.0, individualPrice = 100.0),
                TestParameterTemplate("C-Reactive Protein (CRP)", "mg/L", 0.0, 6.0, 0.0, 6.0, individualPrice = 250.0)
            )
        ),
        PathologyPanel(
            id = "vitamins",
            name = "Vitamin & Iron Profile",
            shortCode = "VIT",
            department = "Special Biochemistry",
            sampleType = "Serum",
            panelPrice = 1200.0,
            parameters = listOf(
                TestParameterTemplate("Vitamin D (25-OH)", "ng/mL", 30.0, 100.0, 30.0, 100.0, individualPrice = 700.0),
                TestParameterTemplate("Vitamin B12", "pg/mL", 200.0, 900.0, 200.0, 900.0, individualPrice = 550.0),
                TestParameterTemplate("Serum Iron", "ug/dL", 60.0, 170.0, 50.0, 150.0, individualPrice = 300.0),
                TestParameterTemplate("Serum Ferritin", "ng/mL", 24.0, 336.0, 11.0, 307.0, individualPrice = 450.0)
            )
        ),
        PathologyPanel(
            id = "serology",
            name = "Serology & Viral Screening",
            shortCode = "VIRAL",
            department = "Serology",
            sampleType = "Serum",
            panelPrice = 600.0,
            parameters = listOf(
                TestParameterTemplate("HBsAg (Hepatitis B)", "", qualitativeRange = "Non-Reactive", individualPrice = 200.0),
                TestParameterTemplate("Anti-HCV (Hepatitis C)", "", qualitativeRange = "Non-Reactive", individualPrice = 250.0),
                TestParameterTemplate("HIV I & II Screening", "", qualitativeRange = "Non-Reactive", individualPrice = 250.0),
                TestParameterTemplate("VDRL", "", qualitativeRange = "Non-Reactive", individualPrice = 150.0)
            )
        )
    )
}
