package net.moonbaseone.vera.shared.careplan

import net.moonbaseone.vera.shared.fhir.FhirResource
import net.moonbaseone.vera.shared.fhir.MockDataService

/**
 * Local care-plan / appointment read surface used by ViewModels.
 *
 * The app's dataset store starts on the published Nictiz examples.
 * Debug builds can still select the local fixtures. A live MedMij client
 * can plug in behind [net.moonbaseone.vera.shared.fhir.FhirClient] later
 * without rewriting shell ViewModels.
 */
interface CarePlanRepository {
    suspend fun fetchCarePlan(): FhirResource
    suspend fun fetchAppointments(): List<FhirResource>
}

/** Local mock-backed store (switchable [net.moonbaseone.vera.shared.fhir.MockDatasetId] fixtures). */
class LocalCarePlanRepository(
    private val mockData: MockDataService,
) : CarePlanRepository {
    override suspend fun fetchCarePlan(): FhirResource = mockData.fetchCarePlan()

    override suspend fun fetchAppointments(): List<FhirResource> = mockData.fetchAppointments()
}
