package net.moonbaseone.vera.shared.domain

/** Medical jargon entry with plain-language Dutch translation. */
data class JargonEntry(
    /** Technical medical term (English, Latin, or Dutch clinical jargon). */
    val term: String,
    /** Plain-Dutch explanation for the patient. */
    val dutchExplanation: String,
    /** Concrete action item the patient can take. */
    val actionItem: String,
    val category: String = "",
    val fhirCode: String? = null,
    val iknlRef: String? = null,
    /** Alternate surface forms used by [GlossaryLinker] (e.g. "SLNB", "LVEF"). */
    val aliases: List<String> = emptyList(),
)

/** Built-in Dutch oncology glossary seeded from IKNL/NKI terminology. */
val BuiltInGlossary: List<JargonEntry> = listOf(
    JargonEntry(
        term = "HER2-positief",
        dutchExplanation =
            "Uw tumor maakt veel HER2-eiwit aan. Dit eiwit stimuleert de celgroei. " +
                "\"Positief\" betekent dat de tumor gevoelig is voor HER2-remmers zoals trastuzumab.",
        actionItem =
            "Vraag uw oncoloog of trastuzumab (Herceptin) onderdeel is van uw behandelplan.",
        category = "biomarker",
        fhirCode = "LOINC:18474-7",
        iknlRef = IknlGuidelines.BREAST_HER2,
        aliases = listOf("HER2", "Herceptin", "trastuzumab"),
    ),
    JargonEntry(
        term = "ER-negatief",
        dutchExplanation =
            "Uw tumor heeft geen oestrogeenreceptoren. " +
                "Dit betekent dat hormoontherapie (zoals tamoxifen) voor ú niet effectief is.",
        actionItem =
            "Bevestig met uw arts dat hormonale behandeling niet geïndiceerd is voor uw tumor.",
        category = "biomarker",
        fhirCode = "LOINC:85319-2",
        iknlRef = IknlGuidelines.BREAST_STAGING,
        aliases = listOf("ER-negatief", "oestrogeenreceptor"),
    ),
    JargonEntry(
        term = "Ki-67",
        dutchExplanation =
            "Ki-67 is een maat voor hoe snel de tumorcellen zich delen. " +
                "Een hoge Ki-67 (≥25%) betekent een sneller groeiende tumor die vaak " +
                "goed reageert op chemotherapie.",
        actionItem = "Vraag wat uw Ki-67-percentage betekent voor uw behandelkeuze.",
        category = "pathologie",
        fhirCode = "LOINC:85326-7",
        iknlRef = IknlGuidelines.BREAST_STAGING,
        aliases = listOf("Ki67", "proliferatieindex"),
    ),
    JargonEntry(
        term = "Invasief ductaal carcinoom",
        dutchExplanation =
            "Een kwaadaardige tumor die is ontstaan in de melkgangen van de borst " +
                "en die de grens van de gang is doorgegroeid naar het omliggende borstweefsel.",
        actionItem =
            "Vraag naar de exacte grootte (T-stadium) en of de randen (marges) vrij zijn na operatie.",
        category = "diagnose",
        fhirCode = "SNOMED:783541009",
        iknlRef = IknlGuidelines.BREAST,
        aliases = listOf("ductaal carcinoom", "IDC"),
    ),
    JargonEntry(
        term = "Stadium IIA",
        dutchExplanation =
            "Stadium IIA (cT2N0M0) betekent: tumor tussen 2 en 5 cm, " +
                "geen bewijs van uitzaaiing naar lymfeklieren of andere organen.",
        actionItem =
            "Vraag hoe het stadium uw behandelopties beïnvloedt en wat de te verwachten " +
                "behandelcyclus is.",
        category = "stadiëring",
        iknlRef = IknlGuidelines.BREAST_STAGING,
        aliases = listOf("cT2N0M0", "stadium IIA", "Stadium IIA"),
    ),
    JargonEntry(
        term = "Schildwachtklierprocedure (SLNB)",
        dutchExplanation =
            "Hierbij wordt de eerste lymfeklier waarop de tumor uitstroomt verwijderd " +
                "en onderzocht. Is deze klier vrij van kankercellen, dan is een volledige " +
                "okselkliertoilet meestal niet nodig.",
        actionItem =
            "Vraag of uw schildwachtklier vrij was (pN0 SN) en wat dit betekent voor uw prognose.",
        category = "procedure",
        iknlRef = IknlGuidelines.BREAST_SENTINEL,
        aliases = listOf("SLNB", "schildwachtklierprocedure", "schildwachtklier"),
    ),
    JargonEntry(
        term = "Borstsparende chirurgie (BCS)",
        dutchExplanation =
            "Operatie waarbij alleen de tumor en een randje gezond weefsel worden verwijderd, " +
                "gevolgd door bestraling van de resterende borst.",
        actionItem =
            "Bespreek of u in aanmerking komt voor BCS, anders voor een borstamputatie (mastectomie).",
        category = "procedure",
        iknlRef = IknlGuidelines.BREAST_BCS,
        aliases = listOf("BCS", "borstsparende chirurgie", "lumpectomie"),
    ),
    JargonEntry(
        term = "Hypofractionering",
        dutchExplanation =
            "Een bestralingsschema met minder maar iets hogere doses per sessie. " +
                "Bijv. 40 Gy in 15 fracties over 3 weken i.p.v. 50 Gy in 25 fracties over 5 weken.",
        actionItem =
            "Vraag hoeveel bestralingsafspraken u totaal heeft en welke bijwerkingen verwacht worden.",
        category = "radiotherapie",
        iknlRef = IknlGuidelines.BREAST_RADIOTHERAPY,
        aliases = listOf("hypofractionering", "FAST-Forward"),
    ),
    JargonEntry(
        term = "LVEF (linker ventrikel ejectiefractie)",
        dutchExplanation =
            "De LVEF meet hoe goed uw hart bloed rondpompt. " +
                "Trastuzumab kan de hartfunctie beïnvloeden; " +
                "uw LVEF wordt daarom elke 3 maanden gemeten via echografie.",
        actionItem =
            "Zorg dat u uw echocardiografie-afspraken bijhoudt tijdens trastuzumab-behandeling.",
        category = "cardiologie",
        iknlRef = IknlGuidelines.BREAST_HER2,
        aliases = listOf("LVEF", "ejectiefractie", "echocardiografie"),
    ),
    JargonEntry(
        term = "pCR (pathologisch complete respons)",
        dutchExplanation =
            "Pathologisch complete respons betekent dat er geen levende tumorcellen meer " +
                "gevonden worden in het verwijderde weefsel na neoadjuvante therapie. " +
                "pCR is geassocieerd met een gunstigere uitkomst.",
        actionItem =
            "Vraag uw arts wat pCR voor ú betekent en of het behandelplan hierdoor verandert.",
        category = "respons",
        iknlRef = IknlGuidelines.BREAST_NEOADJUVANT,
        aliases = listOf("pCR", "pathologisch complete respons", "complete respons"),
    ),
)
