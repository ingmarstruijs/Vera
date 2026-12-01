package net.moonbaseone.vera.shared.fhir

import net.moonbaseone.vera.shared.domain.IknlGuidelines
import net.moonbaseone.vera.shared.domain.IknlLinks

/**
 * Edge-case fixtures besides the breast sample, for UI testing.
 * [MockDatasetId.ManySteps] scrolls and joins two active steps.
 * [MockDatasetId.EmptyPlan] has one blank step and no appointments.
 * [MockDatasetId.LongLabels] uses long names and missing appointment fields.
 */
internal object MockAlternateDatasets {
    fun manyCarePlan(): FhirResource = carePlan(
        id = "careplan-many-001",
        title = "Zorgplan met veel stappen",
        diagnosis = listOf(
            mapOf("system" to IknlLinks.ICD10, "code" to "C50.4"),
            mapOf("system" to IknlLinks.SNOMED, "code" to "783541009"),
        ),
        activities = listOf(
            step("Diagnostiek afgerond", "completed", "2024-06-01", short = "Diagnostiek"),
            step(
                "Borstsparende operatie",
                "completed",
                "2024-08-12",
                short = "Chirurgie",
                codes = listOf(IknlLinks.SNOMED to "392021009"),
            ),
            step(
                "Chemotherapie afgerond",
                "completed",
                "2024-11-01",
                short = "Chemotherapie",
                actions = listOf(
                    "Vraag hoeveel kuren er echt gegeven zijn, of de dosis tussentijds " +
                        "is verlaagd, en wat u moet doen als tintelingen aanhouden.",
                ),
            ),
            step(
                "Radiotherapie loopt",
                "in-progress",
                "2025-03-01",
                short = "Radiotherapie",
                codes = listOf(IknlLinks.SNOMED to "108290001"),
            ),
            step(
                "HER2-therapie loopt",
                "in-progress",
                "2025-03-20",
                short = "HER2-therapie",
                codes = listOf(IknlLinks.ATC to "L01FD01"),
            ),
            step("Immunotherapie gepland", "scheduled", "2025-09-01", short = "Immunotherapie"),
            step(
                "Nacontrole",
                "scheduled",
                start = "",
                short = "Jaarlijkse nacontrole met beeldvorming en bloedonderzoek",
            ),
            step(
                "Status onbekend",
                "on-hold",
                "2026-01-15",
                short = "Overig",
                instruction = "Dit is hetzelfde als het actiepunt.",
                actions = listOf("Dit is hetzelfde als het actiepunt."),
            ),
        ),
    )

    fun manyAppointments(): List<FhirResource> = listOf(
        visit(
            id = "appt-many-001",
            serviceType = "Poliklinisch consult",
            reason = "Tussentijdse controle",
            start = "2025-04-08T10:00:00+02:00",
            practitioner = "Dr. A. de Vries",
            location = "UMC Utrecht – Poli 3B",
        ),
        visit(
            id = "appt-many-002",
            serviceType = "Bestraling",
            reason = "Fractie 12",
            start = "2025-04-09T08:15:00+02:00",
            practitioner = "Radiotherapie",
            location = "",
        ),
        visit(
            id = "appt-many-003",
            serviceType = "Infuus",
            reason = "HER2-kuur",
            start = "2025-04-16T09:00:00+02:00",
            practitioner = "",
            location = "Dagbehandeling",
        ),
        visit(
            id = "appt-many-004",
            serviceType = "Controle",
            reason = "",
            start = "2025-05-02T14:00:00+02:00",
            practitioner = "Oncoloog",
            location = "Poli",
        ),
        visit(
            id = "appt-many-005",
            serviceType = "Gezamenlijk gesprek met chirurg, oncoloog, radiotherapeut en verpleegkundig specialist",
            reason = "Bespreken van het verdere traject, bijwerkingen, werk en thuissituatie in één afspraak",
            start = "2025-05-20T11:30:00+02:00",
            practitioner = "Team oncologie",
            location = "UMC Utrecht – Vergaderkamer poli oncologie, gang B",
        ),
    )

    fun emptyCarePlan(): FhirResource = carePlan(
        id = "careplan-empty-001",
        title = "Zorgplan zonder details",
        diagnosis = emptyList(),
        activities = listOf(
            step("", "scheduled", start = "", short = null),
        ),
    )

    fun emptyAppointments(): List<FhirResource> = emptyList()

    fun longCarePlan(): FhirResource = carePlan(
        id = "careplan-long-001",
        title = "Zorgplan met lange teksten",
        diagnosis = listOf(mapOf("system" to IknlLinks.ICD10, "code" to "Z99.9")),
        activities = listOf(
            step(
                "Buitengewoonuitgebreide toelichting van het traject zonder herkenbaar trefwoord",
                "completed",
                "2023-02-01",
                instruction =
                    "Deze tekst is expres lang, zodat de kaart, het woordenboekvenster en " +
                        "het voorlezen een alinea moeten tonen die niet in twee regels past. " +
                        "Er staat geen actiepunt dat deze alinea herhaalt.",
                actions = listOf(
                    "Vraag of deze hele zin zichtbaar blijft als hij aan meer dan één " +
                        "afspraak wordt toegevoegd en daarna in Mijn vragen terugkomt.",
                ),
                iknl = IknlGuidelines.BREAST,
            ),
            step(
                "Tweede stap",
                "completed",
                "2024-01-01",
                short = "Controleafspraak die elk kwartaal terugkomt op drie verschillende locaties",
            ),
        ),
    )

    fun longAppointments(): List<FhirResource> = listOf(
        visit(
            id = "appt-long-001",
            serviceType = "Heel lange naam van een gecombineerd consult dat normaal op twee regels zou vallen",
            reason = "Reden die ook te lang is voor de kaart en daarom moet worden afgekapt of doorlopen",
            start = "2024-06-01T09:00:00+02:00",
            practitioner = "Dr. Iemand met een ongewoon lange functietitel en een tweede specialisme",
            location = "Ziekenhuis met een locatienaam die de rij in het afsprakenoverzicht vult",
        ),
        visit(
            id = "appt-long-002",
            serviceType = "Kort consult",
            reason = "Alleen een reden",
            start = "2024-07-01T09:00:00+02:00",
            practitioner = "",
            location = "",
        ),
    )

    private fun carePlan(
        id: String,
        title: String,
        diagnosis: List<Map<String, String>>,
        activities: List<Map<String, Any?>>,
    ): FhirResource = FhirResource(
        resourceType = "CarePlan",
        id = id,
        data = buildMap {
            put("resourceType", "CarePlan")
            put("id", id)
            put("status", "active")
            put("intent", "plan")
            put("title", title)
            put("subject", mapOf("reference" to "Patient/$id"))
            if (diagnosis.isNotEmpty()) put("diagnosisCoding", diagnosis)
            put("activity", activities)
        },
    )

    private fun step(
        codeText: String,
        status: String,
        start: String,
        end: String = start,
        short: String? = null,
        instruction: String = "",
        actions: List<String> = emptyList(),
        codes: List<Pair<String, String>> = emptyList(),
        iknl: String? = null,
    ): Map<String, Any?> {
        val code = buildMap<String, Any?> {
            put("text", codeText)
            if (codes.isNotEmpty()) {
                put(
                    "coding",
                    codes.map { (system, value) -> mapOf("system" to system, "code" to value) },
                )
            }
        }
        val detail = buildMap<String, Any?> {
            put("kind", "ServiceRequest")
            put("code", code)
            put("status", status)
            put("scheduledPeriod", mapOf("start" to start, "end" to end))
            put("description", codeText)
            if (instruction.isNotEmpty()) put("patientInstruction", instruction)
            if (actions.isNotEmpty()) put("actionItem", actions)
            if (!short.isNullOrBlank()) put("shortTitle", short)
            if (!iknl.isNullOrBlank()) put("iknlGuidelineRef", iknl)
        }
        return mapOf("detail" to detail)
    }

    private fun visit(
        id: String,
        serviceType: String,
        reason: String,
        start: String,
        practitioner: String,
        location: String,
    ): FhirResource = FhirResource(
        resourceType = "Appointment",
        id = id,
        data = buildMap {
            put("resourceType", "Appointment")
            put("id", id)
            put("status", "booked")
            put("serviceType", listOf(mapOf("text" to serviceType)))
            if (reason.isNotEmpty()) put("reasonCode", listOf(mapOf("text" to reason)))
            put("start", start)
            if (practitioner.isNotEmpty()) {
                put(
                    "participant",
                    listOf(mapOf("actor" to mapOf("display" to practitioner), "status" to "accepted")),
                )
            }
            if (location.isNotEmpty()) put("location", mapOf("display" to location))
        },
    )
}
