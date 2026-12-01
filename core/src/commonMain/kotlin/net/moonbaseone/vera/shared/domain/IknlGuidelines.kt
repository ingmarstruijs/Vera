package net.moonbaseone.vera.shared.domain

/**
 * Canonical public URLs for Dutch oncology guidelines on Richtlijnendatabase
 * (Federatie Medisch Specialisten / IKNL-ondersteunde richtlijnen).
 *
 * Prefer these over outdated iknl.nl guideline path aliases.
 */
object IknlGuidelines {
    const val BREAST =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/startpagina_-_borstkanker.html"
    const val BREAST_STAGING =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/" +
            "behandeling_invasief_carcinoom/neoadjuvante_behandeling/initiele_stadiering.html"
    const val BREAST_NEOADJUVANT =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/" +
            "behandeling_invasief_carcinoom/neoadjuvante_behandeling.html"
    const val BREAST_HER2 =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/behandeling_invasief_carcinoom/" +
            "neoadjuvante_behandeling/systemische_therapie/her2_positieve_borstkanker.html"
    const val BREAST_BCS =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/behandeling_invasief_carcinoom/" +
            "primair_chirurgische_behandeling/borstsparende_therapie_mst.html"
    const val BREAST_SENTINEL =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/behandeling_invasief_carcinoom/" +
            "primair_chirurgische_behandeling/axillaire_stadi_ring_swk_procedure.html"
    const val BREAST_RADIOTHERAPY =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/behandeling_invasief_carcinoom/" +
            "primair_chirurgische_behandeling/radiotherapie.html"
    const val BREAST_FOLLOW_UP =
        "https://richtlijnendatabase.nl/richtlijn/borstkanker/follow-up_-_borstkanker.html"
    const val COLON =
        "https://richtlijnendatabase.nl/richtlijn/colorectaal_carcinoom_crc/startpagina_-_colorectaal_carcinoom.html"
    const val LUNG_NSCLC =
        "https://richtlijnendatabase.nl/richtlijn/niet_kleincellig_longcarcinoom/niet_kleincellig_longcarcinoom.html"
}
