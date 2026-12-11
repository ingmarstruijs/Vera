package net.moonbaseone.vera.shared.fhir

/**
 * Screen-path clinical data: two published Nictiz examples, read locally.
 *
 * Nictiz does not ship one Bundle that contains both a CarePlan and Appointments.
 * [carePlan] is `nl-core-careplan-01` from `nictiz.fhir.nl.stu3.zib2017` 2.4.0
 * (the zib / BgZ care-plan example). [appointments] are `eAfspraak-Appointment-01` … `05`
 * from `nictiz.fhir.nl.stu3.eafspraak` 1.0.6 (MedMij eAfspraak). They are not the same patient.
 * No network, DigiD, or OAuth.
 */
internal object NictizPublishedSample {
    fun carePlan(): FhirResource = resources.first { it.resourceType == "CarePlan" }

    fun appointments(): List<FhirResource> =
        resources.filter { it.resourceType == "Appointment" }

    private val resources: List<FhirResource> by lazy { load() }

    private fun load(): List<FhirResource> {
        val root = parseJsonMap(NICTIZ_SAMPLE_JSON)
        val entries = root["entry"] as? List<*> ?: emptyList<Any?>()
        return entries.mapNotNull { entry ->
            val resource = (entry as? Map<*, *>)?.get("resource") as? Map<*, *>
                ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val data = resource as Map<String, Any?>
            val type = data["resourceType"] as? String ?: return@mapNotNull null
            val id = data["id"] as? String ?: return@mapNotNull null
            FhirResource(resourceType = type, id = id, data = data)
        }
    }
}
