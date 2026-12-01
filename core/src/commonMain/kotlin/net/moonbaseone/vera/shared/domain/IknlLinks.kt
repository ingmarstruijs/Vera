package net.moonbaseone.vera.shared.domain

/**
 * A clinical code as it appears on a FHIR resource (system + code).
 * Real patient records and the sample datasets use the same shape.
 */
data class ClinicalCode(
    val system: String,
    val code: String,
)

/**
 * Maps a clinical code to a Richtlijnendatabase module.
 * A code with no module falls back to the guideline for the diagnosis.
 * An unknown diagnosis has no link.
 */
object IknlLinks {
    const val SNOMED = "http://snomed.info/sct"
    const val ICD10 = "http://hl7.org/fhir/sid/icd-10"
    const val LOINC = "http://loinc.org"
    const val ATC = "http://www.whocc.no/atc"

    private val modules: Map<ClinicalCode, String> = mapOf(
        ClinicalCode(SNOMED, "108290001") to IknlGuidelines.BREAST_RADIOTHERAPY,
        ClinicalCode(SNOMED, "392021009") to IknlGuidelines.BREAST_BCS,
        ClinicalCode(SNOMED, "396487001") to IknlGuidelines.BREAST_SENTINEL,
        ClinicalCode(SNOMED, "367336001") to IknlGuidelines.BREAST_NEOADJUVANT,
        ClinicalCode(SNOMED, "71651007") to IknlGuidelines.BREAST_FOLLOW_UP,
        ClinicalCode(ATC, "L01FD01") to IknlGuidelines.BREAST_HER2,
        ClinicalCode(LOINC, "18474-7") to IknlGuidelines.BREAST_HER2,
        ClinicalCode(LOINC, "85319-2") to IknlGuidelines.BREAST_STAGING,
        ClinicalCode(LOINC, "85326-7") to IknlGuidelines.BREAST_STAGING,
        ClinicalCode(SNOMED, "783541009") to IknlGuidelines.BREAST,
    )

    private data class GuideRule(
        val system: String,
        val prefix: String,
        val url: String,
    )

    private val guides = listOf(
        GuideRule(ICD10, "C50", IknlGuidelines.BREAST),
        GuideRule(SNOMED, "783541009", IknlGuidelines.BREAST),
        GuideRule(ICD10, "C18", IknlGuidelines.COLON),
        GuideRule(ICD10, "C19", IknlGuidelines.COLON),
        GuideRule(ICD10, "C20", IknlGuidelines.COLON),
        GuideRule(ICD10, "C34", IknlGuidelines.LUNG_NSCLC),
    )

    fun moduleFor(codes: List<ClinicalCode>): String? =
        codes.firstNotNullOfOrNull { modules[it] }

    fun guideFor(codes: List<ClinicalCode>): String? =
        codes.firstNotNullOfOrNull { code ->
            guides.firstOrNull { rule ->
                code.system == rule.system && code.code.startsWith(rule.prefix)
            }?.url
        }

    /**
     * Module for the activity, otherwise the diagnosis guideline, otherwise an
     * explicit URL already stored on the record.
     */
    fun resolve(
        activityCodes: List<ClinicalCode>,
        diagnosisCodes: List<ClinicalCode>,
        explicit: String? = null,
    ): String? = moduleFor(activityCodes)
        ?: guideFor(diagnosisCodes)
        ?: explicit?.trim()?.takeIf { it.isNotEmpty() }

    fun readCodings(codeField: Any?): List<ClinicalCode> {
        val codeMap = codeField as? Map<*, *> ?: return emptyList()
        val coding = codeMap["coding"] as? List<*> ?: return emptyList()
        return coding.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val system = map["system"] as? String ?: return@mapNotNull null
            val code = map["code"] as? String ?: return@mapNotNull null
            ClinicalCode(system, code)
        }
    }

    fun readList(raw: Any?): List<ClinicalCode> {
        val items = raw as? List<*> ?: return emptyList()
        return items.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val system = map["system"] as? String ?: return@mapNotNull null
            val code = map["code"] as? String ?: return@mapNotNull null
            ClinicalCode(system, code)
        }
    }
}
