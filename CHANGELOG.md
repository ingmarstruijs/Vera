# Changelog

Notable changes to the Vera repository. Dates are UTC.

## Unreleased

### Changed

- Care plan and appointments open on published Nictiz examples (MedMij eAfspraak and the zib care-plan example) instead of the breast-cancer demo. Those examples have no action points or IKNL link. Debug builds can still switch to the demo datasets.
- On-device translation uses Bergamot (Firefox Translations models) instead of Google ML Kit. German and French go through English. Models download on the first language switch and stay on the device. This needs an arm64 phone on Android 9 or newer.
- Read-aloud and speech recognition use Sherpa-ONNX (Piper voices and Whisper) instead of the Google speech engine, so they can run on GrapheneOS after the voice or recognition pack downloads. Appointment notes are read as sentences, with the date in words, in the app language.
- Android minimum version is 9 (API 28).
- Speech recognition and read-aloud show what is downloading, a progress bar, and what happens next. If nothing was recognized, the screen says so instead of closing quietly.
- Appointment notes put recording directly under the date and place, then three tabs: preparation, how you're doing, and my questions.
- Language choice is on its own Settings page, opened from the header.
- Care-plan action points use the same compact card as the next appointment. Only the appointment card stays green.
- On My questions, the empty list and the add-question field are one block. Suggested questions are ways to add one, and a question leaves that list once it is added.
- Starting a new appointment recording asks before the previous recording is deleted.
- Contact cards are shorter. The call button sits on the right, smaller and filled.
- The Later heading on Appointments lines up with the text in the cards below.
- The next appointment card shows a chevron at the top right.
- Settings includes appearance: system theme, light, or dark. The choice stays on the device.
- The header subtitle runs the full width under the top-right buttons, so it is no longer squeezed beside them.
- Speech downloads show 0–100% while the file arrives, then unpacking has its own 0–100%. Leaving the page does not stop that work; coming back shows how far it got. A voice already on the device is not downloaded again. Read-aloud and recording then show only a status line.
- Demo datasets besides breast cancer are edge cases: a long timeline, an almost empty plan, and long labels with missing appointment fields.
- The care-plan timeline is a horizontal line of steps: a status icon, the treatment name, and the date. Every circle and connecting line uses the same thin stroke. Status icons are solid: a check when done, a dot while active, and a calendar when planned. The step you are viewing has a faint fill, with the icon drawn on top, a colored name, and an underline. A green line joins two treatments that are both still active. It scrolls when the steps do not fit.
- How you're doing opens from the heart. Tap a spoken note to read it in full.
- An action point can be saved to one, several, or all appointments. The care plan names the appointment's My questions it was added to, and a short message confirms the change. The picker uses the same appointment cards as Appointments, with the date and name only.
- Contact cards and dictionary rows drop the repeated icon. Dictionary category chips are hidden; search still uses the category.
- Switching language no longer runs translations at the same time, and a failed translation leaves the Dutch text in place.
- A language change no longer closes the app when the on-device translator cannot start. The app opens again with the language you chose. Clinical text stays Dutch until that translator can run.
- IKNL links open the guideline module for a word or treatment code. An unknown code opens that diagnosis guideline. An unknown diagnosis has no link.
- Release builds keep only the arm64 speech library. Debug builds still include the emulator library.

### Fixed

- Switching the app language back to Dutch no longer leaves a glossary translation on screen when that translation was still finishing.

### Documentation

- The roadmap lists medication (Medicatiegegevens) and measurements (Meetwaarden) as the next screens, each from one published MedMij example.
- The README shows small screenshots of the care plan, dictionary, appointments, and contacts. Tap one to open it full size.

### Removed

- The dictionary no longer shows the note that translation stays on the device.
- Google ML Kit Translate and Entity Extraction. Name redaction stays on the regex shield (BSN, postal code, email, phone).

### Fixed

- Care-plan timeline lines reach the next step instead of stopping short.
- Appointment-note playback stays on screen and plays the recording. If it cannot start, the screen says so.
- Listening on How I'm doing waits until the spoken audio has actually played. The voice download follows the file host redirect, so the first listen can finish.
- How I'm doing reads a saved note aloud with the voice already on the device.
- Detekt `LoopWithTooManyJumpStatements` in appointment-notes playback progress ticker
- Hoe het gaat: when on-device speech recognition is missing (e.g. GrapheneOS), fall back to the same mic recording/playback as appointment notes
- Dark-mode section labels (e.g. “Later” on Afspraken) use on-surface colors so text stays readable

### Added

- Shared Compose UI module `:ui` (single UI codebase); thin `androidApp` host
- Solo-style Android release channel: every `main` push publishes Obtainium preview `0.1.<N>` via **Build & Sign Android**; `v*` tags on `main` publish stable/milestone Releases (`docs/RELEASING.md`)
- `versioning.gradle.kts` + optional `ANDROID_KEYSTORE_*` signing for `:androidApp:assembleRelease` (debug fallback when secrets absent)
- KMP smoke concurrency (cancel superseded runs on the same ref); smoke builds `:ui` + `:androidApp`
- Cursor agent rule `.cursor/rules/changelog.mdc` — agents update `CHANGELOG.md` in the same PR
- Demo dataset switcher for debug builds only (long-press care-plan title): HER2+ mamma, colon stadium III, lung early start; appointments reload with the same selection
- Clear IKNL source note on the care plan: Vera does not invent clinical content; citations open Richtlijnendatabase
- Header mic + symptoms list; spoken symptoms store with TTS replay
- Demo symptom samples seeded for emulator (STT often unavailable); visible in symptoms list + appointment notes
- Tap a symptom (list or appointment notes) to open a dialog with the full text
- Symptoms store and show local date/time in the list, appointment notes, and detail dialog
- Appointments list redesign (Volgende / Straks) and full-screen pocket guide per appointment (keep screen on, sections, local recording)
- Link care-plan / decoder action points into a pocket guide with persistent “In gids” state
- Inline glossary highlights with tap-to-explain sheet
- MedMij research notes: `docs/integrations/medmij.md`

### Changed

- Glossary bottomsheet and Woordenboek cards no longer show action points / “toevoegen aan notities”
- Soft teal + lavender visual system (mock-inspired): gradient wash, rounded elevated cards, circular icon badges; primary teal `#006054`, secondary purple for nav/chips
- Graceful mint→aqua→lavender hero wash behind app header + timeline (soft orbs, fades to surface under detail cards)
- Unified app header (actions + title + subtitle) on the same soft wash as page content; timeline chips show short care-step names (e.g. Chirurgie / Radiotherapie), status pill (Afgerond/Huidig/Gepland) on the phase detail card, purple mode pills, appointment hero without overlapping badge
- Care-plan timeline pills are taller with a phase-status icon (done / current / planned) and a compact date under the step name — no per-treatment-type icons
- Timeline pills: balanced capsule padding; current step uses a radio/“here” icon instead of play
- Care-plan chip short titles are derived from activity titles when a dataset omits `shortTitle` (e.g. Chemotherapie / Chirurgie / HER2-therapie)
- App icon: soft mint→lavender compass mark aligned with the new UI wash (organic soft ring, not a hard geometric circle)
- Care-plan steps use a swipeable carousel synced with the timeline navigator; vertical scroll stays inside the detail card
- Compact next-appointment hint on the current care-plan step (mint strip under body copy; opens Afspraken)
- Woordenboek + Contact restyled to the same soft card / icon-circle language
- Contact “Bellen” is an outlined button instead of a solid teal CTA
- Care-plan jargon: tap underlined terms for uitleg (chip strip + helper copy removed); actiepunten only from the care step
- Trimmed shell/screen helper subtitles, care-plan legend / IKNL chip row, and compact top app bar
- Symptoms list is a closable overlay (✕ / system back); bottom tabs stay on the main IA
- Product UI decision: **shared Compose** — no separate iOS SwiftUI; CMP iOS host is next
- Demo dataset chips removed from the care-plan screen (debug long-press only; not in release)
- “Pocket gids” renamed to **afspraak notities** (EN: appointment notes)
- “Toevoegen aan afspraak notities” is a compact text link instead of a large button
- Symptom recording offers **Stop en sla op** / **Stop en gooi weg** while listening
- Appointments list opens notes on card tap (no notes CTA / status chip); play icon only when a recording exists
- Appointment recording uses an on-page text button (Start opname / Stop en sla op); playback scrubber stays below when a recording exists
- Appointment recording stop defaults to **Stop en sla op**; playback has scrubber, progress, ±10s, stop, and delete-with-confirm
- Manual questions on appointment notes (type + add; suggested questions can be added; delete per question); hospital memo labeled as care-team prep
- Appointment notes: “Vraag toevoegen” sits under suggested questions, same TextButton style as “+ …” suggestions
- Appointment notes: symptoms, my questions, and suggested questions sections are collapsible
- Patient-facing “symptomen” renamed to **Hoe het gaat** (EN: How I’m doing) — everyday wording for spoken wellbeing notes
- How I’m doing: type an entry as well as speak it (text field + add on the screen and record sheet)
- App language picker (NL/EN/DE/FR) on Contact; choice persists and refreshes UI copy
- How I’m doing header action uses a heart outline (FavoriteBorder) instead of a list/smiley icon
- Woordenboek: determinate progress bar while translating glossary entries; partial results appear as they complete
- Care-plan / appointments / contacts / notes content localizes with app language (Dutch source → on-device translation)
- Woordenboek follows app language (separate doeltaal picker removed; compact privacy note kept)
- Care-plan subtitle uses the compass tagline (“Jouw persoonlijke oncologie kompas”)
- Appointment notes: empty state for My questions when none are added yet
- Appointments navigator: “Straks” renamed to “Later”
- Stable Obtainium signing via committed `ci/obtainium.keystore` (no more per-run debug fingerprints that block updates)
- Care-plan Begrijpelijk / Dokterstekst is a single segmented toggle
- Care-plan mode toggle labels: **Eenvoudig** / **Origineel** (was Begrijpelijk / Dokterstekst)
- Language switch shows a global progress dialog while on-device content translation runs (woordenboek inline progress removed)
- README compacted; Obtainium signing and current product IA reflected
- On-device translation: download NL→target model pair (fixes FR hang), serialize downloads, timeout + progress pulse

### Fixed

- App icon compass optically recentered in master + launcher assets
- Appointments (and related) double header: title only in the top app bar
- Next-appointment calendar badge no longer overflows the card
- Symptomen inspreken no longer crashes when the speech service fails or the sheet is dismissed (main-thread recognizer + soft-fail)
- IKNL guideline buttons now open the official Richtlijnendatabase URLs (care plan, decoder, jargon)

### Removed

- IKNL Richtlijn link and “Gebaseerd op de Richtlijnendatabase…” footer from appointment notes
- Green privacy sentinel dot from the top app bar
- SwiftUI `iosApp` screens / Xcode project (placeholder README for CMP host)
- `docs/screenshots/` promo images
- GitHub Actions changelog-on-merge bot (follow-up `chore/changelog-record-*` PRs); agents own the changelog instead
- Migration docs (`docs/migration/`), product-ideas backlog, and CMP/P11 gate text from README

### Merged

- [#32](https://github.com/ingmarstruijs/Vera/pull/32) — chore: replace changelog bot with agent rule (2026-11-23)
- [#29](https://github.com/ingmarstruijs/Vera/pull/29) — feat: Solo-style Obtainium Android release channel (2026-11-23)
- [#28](https://github.com/ingmarstruijs/Vera/pull/28) — Readable editable appointment pocket guide (2026-11-23)
- [#26](https://github.com/ingmarstruijs/Vera/pull/26) — Add English product ideas backlog doc (2026-11-04)
- [#24](https://github.com/ingmarstruijs/Vera/pull/24) — Update README.md (2026-11-04)
- [#21](https://github.com/ingmarstruijs/Vera/pull/21) — docs: Actions must be allowed to create PRs for changelog bot (2026-11-04)
- [#19](https://github.com/ingmarstruijs/Vera/pull/19) — fix(ci): changelog bot opens PR instead of pushing main (2026-11-04)
- [#18](https://github.com/ingmarstruijs/Vera/pull/18) — chore(VER-20): CI triggers, main protection docs, changelog on merge (2026-11-04)
- [#17](https://github.com/ingmarstruijs/Vera/pull/17) — feat: richer care-plan mocks + inline decode (VER-19) (2026-11-04)

### Added

- CI/repo hygiene: KMP smoke only on `pull_request`/`push` → `main` (no `cursor/**` push double-runs); changelog-on-merge workflow; contributing guide with `main` branch-protection clicks
- Vera app icon: shield + stylized V on DesignTokens sage (`#2F5D50`); master `assets/icons/vera-app-icon-1024.png`, Android adaptive `@mipmap/ic_launcher`, iOS `AppIcon` asset catalog

### Changed (P11 / Phase 6 leftover hardening)

- Gradle `:core` extract (domain, failure, i18n, navigation, design tokens); `:shared` exports `:core` for iOS
- `DefaultAppNavigator` (StateFlow); Decompose/Circuit deferred
- CI: detekt + `:androidApp:lintDebug` (a11y-minded); signing kept out of CI — [docs/setup/signing.md](docs/setup/signing.md)
- Dual-UI polish: Android legend/headings use DesignTokens; iOS `ClinicalColors` parity

### Changed (P11 / Phase 6 first slice)

- Documented **CMP vs dual-native product gate** (stay dual-native until explicit decision)
- Koin split into feature modules; `CarePlanRepository` vs `FhirClient` boundary prep
- Typed shell destinations (`AppDestination`); IA unlock → care plan → decoder/appointments
- EN/NL/DE/FR `StringCatalog` (+ Android `values-*`); calmer clinical DesignTokens / theme
- Accessibility defaults (content descriptions, iOS Dynamic Type caps); removed unused placeholder screen
- Module map documented for `:core` / `:shared` boundaries

### Removed (P10 / VER-14)

- Flutter application tree: `lib/`, Flutter `test/`, `pubspec.yaml`, `analysis_options.yaml`, Flutter hosts `android/`, `ios/`, `web/`, and `.metadata`
- Legacy Flutter docs: root `PLATFORM_SETUP.md`, `TEST_GUIDE.md` (replaced by `docs/setup/*` and `docs/testing.md`)

### Documentation (P10b)

- Root README rewritten for Kotlin Multiplatform (Android + iOS)
- English setup and testing guides under `docs/`
- Migration plan acceptance updated: Flutter decommission complete

### Previously removed (P0)

- Webviewer / WhatsApp Web-style P2P sharing (WebRTC, QR share/viewer, PrivacySentinel P2P status)
- Signalling host `signal.vera-app.nl` — decommission outside this repo (DNS / infra)

## KMP migration highlights

- **P1** — Gradle monorepo: `shared`, `androidApp`, `iosApp`, smoke CI
- **P2–P4** — Domain, SQLDelight vault crypto, Keystore/Keychain + biometrics
- **P5–P6** — Shell, auth gate, blueprint, decoder, appointments (+ speech)
- **P7** — On-device translation + NER (ML Kit Android; NLTagger / Translate stub iOS)
