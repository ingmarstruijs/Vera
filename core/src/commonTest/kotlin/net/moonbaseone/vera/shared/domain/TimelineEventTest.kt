package net.moonbaseone.vera.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimelineEventTest {
    @Test
    fun fromCarePlanActivities_mapsPhases() {
        val activities = listOf(
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Chemo – VOLTOOID"),
                    "status" to "completed",
                    "scheduledPeriod" to mapOf("start" to "2024-12-20"),
                    "description" to "Done",
                ),
            ),
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Radio – ACTIEF"),
                    "status" to "in-progress",
                    "scheduledPeriod" to mapOf("start" to "2025-03-01"),
                ),
            ),
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Follow-up – GEPLAND"),
                    "status" to "scheduled",
                    "scheduledPeriod" to mapOf("start" to "2026-06-01"),
                ),
            ),
        )

        val events = TimelineEvent.fromCarePlanActivities(activities)
        assertEquals(3, events.size)
        assertEquals(TimelinePhase.Completed, events[0].phase)
        assertEquals(TimelinePhase.Current, events[1].phase)
        assertEquals(TimelinePhase.Future, events[2].phase)
        assertEquals("Chemo", events[0].title)
        assertEquals("Chemotherapie", events[0].chipLabel())
        assertEquals("Chemotherapie", events[0].shortTitle)
        assertEquals("2024-12-20", events[0].dateIso)
    }

    @Test
    fun fromCarePlanActivities_derivesShortTitleWhenMissing() {
        val activities = listOf(
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Adjuvante radiotherapie – ACTIEF"),
                    "status" to "in-progress",
                    "scheduledPeriod" to mapOf("start" to "2025-03-01"),
                ),
            ),
        )
        val event = TimelineEvent.fromCarePlanActivities(activities).single()
        assertEquals("Adjuvante radiotherapie", event.title)
        assertEquals("Radiotherapie", event.shortTitle)
        assertEquals("Radiotherapie", event.chipLabel())
    }

    @Test
    fun fromCarePlanActivities_prefersExplicitShortTitle() {
        val activities = listOf(
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Adjuvante radiotherapie – ACTIEF"),
                    "shortTitle" to "Bestraling",
                    "status" to "in-progress",
                    "scheduledPeriod" to mapOf("start" to "2025-03-01"),
                ),
            ),
        )
        val event = TimelineEvent.fromCarePlanActivities(activities).single()
        assertEquals("Bestraling", event.chipLabel())
    }

    @Test
    fun deriveShortTitle_mapsCommonCareSteps() {
        assertEquals(
            "Chemotherapie",
            TimelineEvent.deriveShortTitle("Neoadjuvante chemotherapie (TCHP schema)"),
        )
        assertEquals(
            "Chirurgie",
            TimelineEvent.deriveShortTitle("Borstsparende chirurgie + schildwachtklierprocedure"),
        )
        assertEquals(
            "HER2-therapie",
            TimelineEvent.deriveShortTitle("Adjuvant trastuzumab + pertuzumab (1 jaar)"),
        )
        assertEquals(
            "Nacontrole",
            TimelineEvent.deriveShortTitle("Jaarlijkse mammografie controle-plan"),
        )
        assertEquals("Nacontrole", TimelineEvent.deriveShortTitle("Follow-up CEA + CT"))
        assertEquals("MDO", TimelineEvent.deriveShortTitle("MDO longoncologie"))
        assertEquals("Behandeling", TimelineEvent.deriveShortTitle("Behandeling na MDO"))
        assertEquals("Diagnostiek", TimelineEvent.deriveShortTitle("Diagnostiek NSCLC"))
        assertEquals("Chirurgie", TimelineEvent.deriveShortTitle("Hemicolectomie rechts"))
    }

    @Test
    fun fromCarePlanActivities_readsNictizCodingAndLeavesVeraExtensionsEmpty() {
        val activities = listOf(
            mapOf(
                "reference" to mapOf(
                    "reference" to "ProcedureRequest/zib-procedurerequest-02",
                    "display" to "Aanvrager: Dr. J. Jansen",
                ),
            ),
            mapOf(
                "detail" to mapOf(
                    "code" to mapOf(
                        "coding" to listOf(
                            mapOf(
                                "system" to "http://snomed.info/sct",
                                "code" to "228567003",
                                "display" to "ontspanningstechniek van Benson (regime/therapie)",
                            ),
                        ),
                    ),
                    "status" to "completed",
                    "scheduledTiming" to mapOf(
                        "repeat" to mapOf(
                            "boundsPeriod" to mapOf("start" to "2019-02-06"),
                        ),
                    ),
                ),
            ),
        )

        val events = TimelineEvent.fromCarePlanActivities(activities)
        assertEquals("Aanvrager: Dr. J. Jansen", events[0].title)
        assertEquals("", events[0].dateIso)
        assertNull(events[0].patientInstruction)
        assertTrue(events[0].actionItems.isEmpty())
        assertNull(events[0].nextSteps)
        assertNull(events[0].iknlGuidelineRef)

        val benson = events[1]
        assertEquals("ontspanningstechniek van Benson (regime/therapie)", benson.title)
        assertEquals("2019-02-06", benson.dateIso)
        assertEquals(TimelinePhase.Completed, benson.phase)
        assertNull(benson.patientInstruction)
        assertTrue(benson.actionItems.isEmpty())
        assertNull(benson.nextSteps)
        assertNull(benson.iknlGuidelineRef)
    }

    @Test
    fun fromCarePlanActivities_mapsRichFields() {
        val activities = listOf(
            mapOf(
                "detail" to mapOf(
                    "kind" to "ServiceRequest",
                    "code" to mapOf("text" to "Radio – ACTIEF"),
                    "status" to "in-progress",
                    "scheduledPeriod" to mapOf("start" to "2025-03-01"),
                    "description" to "Hypofractionering na BCS.",
                    "patientInstruction" to "Noteer huidreacties.",
                    "nextStep" to "Nacontrole na laatste fractie.",
                    "actionItem" to listOf("Vraag hoeveel fracties u nog heeft."),
                    "iknlGuidelineRef" to IknlGuidelines.BREAST,
                ),
            ),
        )

        val event = TimelineEvent.fromCarePlanActivities(activities).single()
        assertEquals("Hypofractionering na BCS.", event.description)
        assertEquals("Noteer huidreacties.", event.patientInstruction)
        assertEquals("Nacontrole na laatste fractie.", event.nextSteps)
        assertEquals(listOf("Vraag hoeveel fracties u nog heeft."), event.actionItems)
        assertEquals(IknlGuidelines.BREAST, event.iknlGuidelineRef)
        assertTrue(event.glossaryHaystack().contains("Hypofractionering"))
        assertTrue(event.glossaryHaystack().contains("huidreacties"))
    }
}
