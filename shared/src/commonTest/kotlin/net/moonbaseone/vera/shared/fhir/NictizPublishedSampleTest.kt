package net.moonbaseone.vera.shared.fhir

import kotlinx.coroutines.runBlocking
import net.moonbaseone.vera.shared.appointments.buildCareContacts
import net.moonbaseone.vera.shared.appointments.toSummary
import net.moonbaseone.vera.shared.careplan.LocalCarePlanRepository
import net.moonbaseone.vera.shared.domain.TimelineEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NictizPublishedSampleTest {
    @Test
    fun repository_readsPublishedCarePlanAndAppointments() = runBlocking {
        val store = ActiveDatasetStore(MockDatasetId.NictizMedmij)
        val repo = LocalCarePlanRepository(MockDataService(datasetStore = store))

        val carePlan = repo.fetchCarePlan()
        assertEquals("CarePlan", carePlan.resourceType)
        assertEquals("nl-core-careplan-01", carePlan.id)
        @Suppress("UNCHECKED_CAST")
        val profile = (carePlan.data["meta"] as Map<String, Any?>)["profile"] as List<*>
        assertEquals("http://fhir.nl/fhir/StructureDefinition/nl-core-careplan", profile.single())

        val appointments = repo.fetchAppointments()
        assertEquals(5, appointments.size)
        assertEquals(
            listOf(
                "eafspraak-appointment-01",
                "eafspraak-appointment-02",
                "eafspraak-appointment-03",
                "eafspraak-appointment-04",
                "eafspraak-appointment-05",
            ),
            appointments.map { it.id },
        )
    }

    @Test
    fun carePlan_mapsVisibleFieldsAndLeavesVeraExtensionsEmpty() = runBlocking {
        val store = ActiveDatasetStore(MockDatasetId.NictizMedmij)
        val carePlan = MockDataService(datasetStore = store).fetchCarePlan()
        @Suppress("UNCHECKED_CAST")
        val activities = carePlan.data["activity"] as List<Map<String, Any?>>
        val events = TimelineEvent.fromCarePlanActivities(activities)

        assertEquals("Aanvrager: Dr. J. Jansen", events[0].title)
        assertNull(events[0].iknlGuidelineRef)
        assertTrue(events[0].actionItems.isEmpty())

        val benson = events[1]
        assertEquals("ontspanningstechniek van Benson (regime/therapie)", benson.title)
        assertEquals("2019-02-06", benson.dateIso)
        assertNull(benson.patientInstruction)
        assertNull(benson.nextSteps)
        assertTrue(benson.actionItems.isEmpty())
        assertNull(benson.iknlGuidelineRef)
    }

    @Test
    fun appointments_mapFieldsTheScreensShow() {
        val byId = NictizPublishedSample.appointments().associate { it.id to it.toSummary() }

        val surgery = byId.getValue("eafspraak-appointment-01")
        assertEquals("Poliklinische Controle Chirurgie", surgery.serviceType)
        assertEquals("2018-01-01T09:00:00+01:00", surgery.startIso)
        assertEquals("West vleugel", surgery.location)
        assertEquals("A.F. Snijder", surgery.practitioner)
        assertEquals("", surgery.reason)
        assertEquals("", surgery.comment)
        assertEquals("", surgery.phone)

        val cardio = byId.getValue("eafspraak-appointment-05")
        assertEquals("Controleafspraak Cardiologie", cardio.serviceType)
        assertEquals("Huisarts H. de Vries", cardio.practitioner)
        assertEquals("", cardio.location)
        assertEquals("Controleafspraak bij de cardiologie", cardio.comment)

        val scan = byId.getValue("eafspraak-appointment-03")
        assertEquals("CT-scan", scan.serviceType)
        assertEquals("F. Kiek", scan.practitioner)
        assertEquals("Oost vleugel", scan.location)
    }

    @Test
    fun breastFixture_stillUsesServiceTypeTextAndPractitioner() = runBlocking {
        val summary = MockDataService().fetchAppointments().first().toSummary()
        assertEquals("Poliklinisch consult medisch oncoloog", summary.serviceType)
        assertEquals("Dr. A. de Vries – Medisch oncoloog", summary.practitioner)
        assertEquals("UMC Utrecht – Afdeling Oncologie, Polikliniek 3B", summary.location)
        assertTrue(summary.phone.isNotBlank())
    }

    @Test
    fun contacts_fromNictizSample_omitFixtureDesk() {
        val summaries = NictizPublishedSample.appointments().map { it.toSummary() }
        val contacts = buildCareContacts(summaries, includeFixtureDesk = false)
        assertTrue(contacts.none { it.id == "contact-gp" || it.id == "contact-oncology-desk" })
        assertEquals(
            listOf("A.F. Snijder", "B. Kneder", "F. Kiek", "Huisarts H. de Vries"),
            contacts.map { it.name },
        )
        assertTrue(contacts.all { it.phone.isBlank() })
    }
}
