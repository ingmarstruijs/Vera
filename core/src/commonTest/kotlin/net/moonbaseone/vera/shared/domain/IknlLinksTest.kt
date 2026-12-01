package net.moonbaseone.vera.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IknlLinksTest {
    @Test
    fun module_winsOverDiagnosisHomepage() {
        val url = IknlLinks.resolve(
            activityCodes = listOf(ClinicalCode(IknlLinks.SNOMED, "108290001")),
            diagnosisCodes = listOf(ClinicalCode(IknlLinks.ICD10, "C50.4")),
            explicit = IknlGuidelines.BREAST,
        )
        assertEquals(IknlGuidelines.BREAST_RADIOTHERAPY, url)
    }

    @Test
    fun unknownActivity_usesDiagnosisGuideline() {
        val url = IknlLinks.resolve(
            activityCodes = listOf(ClinicalCode(IknlLinks.SNOMED, "000")),
            diagnosisCodes = listOf(ClinicalCode(IknlLinks.ICD10, "C18.2")),
        )
        assertEquals(IknlGuidelines.COLON, url)
    }

    @Test
    fun unknownDiagnosis_hasNoLink() {
        assertNull(
            IknlLinks.resolve(
                activityCodes = emptyList(),
                diagnosisCodes = listOf(ClinicalCode(IknlLinks.ICD10, "Z99")),
            ),
        )
    }
}
