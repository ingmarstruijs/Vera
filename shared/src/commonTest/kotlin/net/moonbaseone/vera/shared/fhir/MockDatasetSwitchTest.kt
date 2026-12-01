package net.moonbaseone.vera.shared.fhir

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MockDatasetSwitchTest {
    @Test
    fun switchingDataset_changesCarePlanAndAppointments() = runBlocking {
        val store = ActiveDatasetStore(MockDatasetId.BreastHer2IIa)
        val service = MockDataService(datasetStore = store, ioDelayMs = 0)

        val breast = service.fetchCarePlan()
        assertEquals("careplan-001", breast.id)
        assertEquals(3, service.fetchAppointments().size)

        store.select(MockDatasetId.ManySteps)
        val many = service.fetchCarePlan()
        assertEquals("careplan-many-001", many.id)
        assertEquals(5, service.fetchAppointments().size)

        store.select(MockDatasetId.EmptyPlan)
        assertEquals("careplan-empty-001", service.fetchCarePlan().id)
        assertTrue(service.fetchAppointments().isEmpty())

        store.select(MockDatasetId.LongLabels)
        assertEquals("careplan-long-001", service.fetchCarePlan().id)
        assertEquals(2, service.fetchAppointments().size)
    }

    @Test
    fun blueprintViewModel_reloadsOnDatasetChange() = runBlocking {
        val store = ActiveDatasetStore()
        val service = MockDataService(datasetStore = store, ioDelayMs = 0)
        val vm = net.moonbaseone.vera.shared.blueprint.BlueprintViewModel(
            carePlanRepository = net.moonbaseone.vera.shared.careplan.LocalCarePlanRepository(service),
            datasetStore = store,
        )
        // Allow init collect to load default
        kotlinx.coroutines.delay(50)
        val readyBreast = vm.state.value as net.moonbaseone.vera.shared.blueprint.BlueprintUiState.Ready
        assertTrue(readyBreast.events.isNotEmpty())
        val breastTitles = readyBreast.events.map { it.title }

        vm.selectDataset(MockDatasetId.ManySteps)
        kotlinx.coroutines.delay(50)
        val readyMany = vm.state.value as net.moonbaseone.vera.shared.blueprint.BlueprintUiState.Ready
        assertEquals(8, readyMany.events.size)
        assertTrue(readyMany.events.map { it.title } != breastTitles)

        vm.selectDataset(MockDatasetId.EmptyPlan)
        kotlinx.coroutines.delay(50)
        val readyEmpty = vm.state.value as net.moonbaseone.vera.shared.blueprint.BlueprintUiState.Ready
        assertEquals(1, readyEmpty.events.size)

        vm.dispose()
    }
}
