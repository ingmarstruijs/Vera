# MedMij — research notes

Vera does **not** ship a live MedMij connection. There is no DigiD, OAuth, or test-server client. `UnsupportedFhirClient` still fails closed.

The screens read two published CC0 examples through `CarePlanRepository` (dataset `NictizMedmij`):

- Appointments: MedMij eAfspraak examples `eAfspraak-Appointment-01` … `05` from package `nictiz.fhir.nl.stu3.eafspraak` 1.0.6
- Care plan: `nl-core-careplan-01` from package `nictiz.fhir.nl.stu3.zib2017` 2.4.0 (the zib / BgZ care-plan example)

Nictiz does not publish one Bundle that contains both, and the examples are not the same fictional patient. Generated XHTML narratives are omitted; the structured fields are unchanged. Vera extensions (`shortTitle`, `patientInstruction`, `nextStep`, `actionItem`, `iknlGuidelineRef`) stay empty. Debug builds can still switch to the local breast-cancer fixtures.

## What MedMij is

MedMij is the Dutch agreements framework for exchanging health data between care providers (via a **Dienstverlener aanbieder**, DVA) and personal health environments / PGOs (**Dienstverlener persoon**, DVP). Data services use **HL7 FHIR** (Nictiz profiles). Patient authorization typically involves DigiD / OAuth 2.0 at the DVA.

## If Vera were to connect later

Likely roles to evaluate:

1. **PGO / DVP-style client** — pull care-plan, appointments, and related resources into the local vault after patient consent.
2. **Aanbiedermodule** — launch from a PGO with SMART-on-FHIR launch codes (see MedMij change-management docs).

Both paths require:

- MedMij participant agreement and ongoing audits
- **NEN 7510** (and related logging / NEN 7513 expectations)
- Choosing which gegevensdienst to implement first (e.g. BGZ, medication, oncology-related resources)
- Hardening the existing `FhirClient` boundary (`UnsupportedFhirClient` fails closed today)

## Code hooks already in-repo

| Piece | Role |
|-------|------|
| `FhirClient` / `UnsupportedFhirClient` | Future transport contract |
| `CarePlanRepository` | ViewModel-facing read API |
| `MockDataService` | Switches between the bundled Nictiz examples and the local demo datasets |

## Sources

- [MedMij — voorbereiden implementatie](https://changemanagement.medmij.nl/alpha-of-beta/actueel/voorbereiden-implementatie)
- Richtlijnendatabase / IKNL-supported guidelines (clinical content source of truth for Vera UX)
