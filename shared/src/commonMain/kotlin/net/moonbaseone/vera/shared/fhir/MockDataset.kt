package net.moonbaseone.vera.shared.fhir

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.moonbaseone.vera.shared.domain.IknlGuidelines

/**
 * Demo clinical scenarios the app can load from [MockDataService].
 * Not production FHIR — local fixtures for UX / care-plan exploration.
 */
enum class MockDatasetId {
    /** Published Nictiz examples. This is what the app opens on. */
    NictizMedmij,
    BreastHer2IIa,
    ManySteps,
    EmptyPlan,
    LongLabels,
}

data class MockDatasetInfo(
    val id: MockDatasetId,
    /** Short chip label. */
    val title: String,
    /** One-line clinical context under the picker. */
    val subtitle: String,
    /** Canonical Richtlijnendatabase URL for this scenario. */
    val guidelineUrl: String,
)

object MockDatasets {
    val all: List<MockDatasetInfo> = listOf(
        MockDatasetInfo(
            id = MockDatasetId.NictizMedmij,
            title = "Nictiz-voorbeeld",
            subtitle = "MedMij eAfspraak en zib-zorgplan. Geen actiepunten of IKNL-link.",
            guidelineUrl = "https://github.com/Nictiz/Nictiz-STU3-eAfspraak",
        ),
        MockDatasetInfo(
            id = MockDatasetId.BreastHer2IIa,
            title = "HER2+ mamma IIA",
            subtitle = "Radiotherapie + trastuzumab actief (UMC Utrecht)",
            guidelineUrl = IknlGuidelines.BREAST,
        ),
        MockDatasetInfo(
            id = MockDatasetId.ManySteps,
            title = "Veel stappen",
            subtitle = "Lange tijdlijn, twee actieve stappen, afspraken met lege velden",
            guidelineUrl = IknlGuidelines.BREAST,
        ),
        MockDatasetInfo(
            id = MockDatasetId.EmptyPlan,
            title = "Bijna leeg",
            subtitle = "Eén stap zonder datum, geen afspraken, geen IKNL-link",
            guidelineUrl = IknlGuidelines.BREAST,
        ),
        MockDatasetInfo(
            id = MockDatasetId.LongLabels,
            title = "Lange teksten",
            subtitle = "Lange namen en een afspraak zonder plaats of zorgverlener",
            guidelineUrl = IknlGuidelines.BREAST,
        ),
    )

    fun info(id: MockDatasetId): MockDatasetInfo =
        all.first { it.id == id }
}

/** In-memory selection of the active mock dataset; ViewModels reload on change. */
class ActiveDatasetStore(
    initial: MockDatasetId = MockDatasetId.BreastHer2IIa,
) {
    private val _id = MutableStateFlow(initial)
    val id: StateFlow<MockDatasetId> = _id.asStateFlow()

    fun select(id: MockDatasetId) {
        if (_id.value != id) {
            _id.value = id
        }
    }
}
