package net.moonbaseone.vera.shared.ui

import net.moonbaseone.vera.shared.i18n.StringCatalog

/**
 * Compatibility facade over [StringCatalog] (EN/NL/DE/FR packs).
 * Prefer [StringCatalog.current] for new call sites.
 */
object UiCopy {
    private val s get() = StringCatalog.current

    val APP_NAME get() = s.appName
    val APP_TAGLINE get() = s.appTagline

    val SENTINEL_LOCAL_TITLE get() = s.sentinelLocalTitle
    val SENTINEL_LOCAL_SUBTITLE get() = s.sentinelLocalSubtitle

    val AUTH_TITLE get() = s.authTitle
    val AUTH_BIOMETRIC_PROMPT get() = s.authBiometricPrompt
    val AUTH_UNLOCK_BUTTON get() = s.authUnlockButton
    val AUTH_FAILED_PREFIX get() = s.authFailedPrefix
    val AUTH_SELF_DESTRUCT_WARNING get() = s.authSelfDestructWarning
    val AUTH_SELF_DESTRUCT_DONE get() = s.authSelfDestructDone
    val AUTH_SELF_DESTRUCT_TITLE get() = s.authSelfDestructTitle
    val AUTH_CREATE_TITLE get() = s.authCreateTitle
    val AUTH_CREATE_BODY get() = s.authCreateBody
    val AUTH_CREATE_BUTTON get() = s.authCreateButton
    val AUTH_LOADING get() = s.authLoading
    val OK get() = s.ok

    /** @deprecated Use [NAV_CARE_PLAN]; kept for older call sites. */
    val NAV_BLUEPRINT get() = s.navCarePlan
    val NAV_CARE_PLAN get() = s.navCarePlan
    val NAV_DECODER get() = s.navDecoder
    val NAV_APPOINTMENTS get() = s.navAppointments
    val NAV_CONTACTS get() = s.navContacts

    val BLUEPRINT_TITLE get() = s.blueprintTitle
    val BLUEPRINT_SUBTITLE get() = s.blueprintSubtitle
    val BLUEPRINT_PHASE_COMPLETED get() = s.blueprintPhaseCompleted
    val BLUEPRINT_PHASE_CURRENT get() = s.blueprintPhaseCurrent
    val BLUEPRINT_PHASE_FUTURE get() = s.blueprintPhaseFuture
    val BLUEPRINT_IKNL_SOURCE get() = s.blueprintIknlSource
    val BLUEPRINT_NO_DATA get() = s.blueprintNoData
    val BLUEPRINT_PLAIN_LANGUAGE get() = s.blueprintPlainLanguage
    val BLUEPRINT_ACTION_POINTS get() = s.blueprintActionPoints
    val BLUEPRINT_IKNL_LINK get() = s.blueprintIknlLink
    val BLUEPRINT_SCHEDULED_PREFIX get() = s.blueprintScheduledPrefix
    val BLUEPRINT_INSTRUCTION get() = s.blueprintInstruction
    val BLUEPRINT_NEXT_STEPS get() = s.blueprintNextSteps
    val BLUEPRINT_TAP_TERM_HINT get() = s.blueprintTapTermHint
    val BLUEPRINT_MODE_PLAIN get() = s.blueprintModePlain
    val BLUEPRINT_MODE_CLINICAL get() = s.blueprintModeClinical
    val BLUEPRINT_CLINICAL_LABEL get() = s.blueprintClinicalLabel
    val BLUEPRINT_DATASET_LABEL get() = s.blueprintDatasetLabel
    val BLUEPRINT_SOURCE_NOTE get() = s.blueprintSourceNote

    val DECODER_TITLE get() = s.decoderTitle
    val DECODER_SUBTITLE get() = s.decoderSubtitle
    val DECODER_SEARCH_HINT get() = s.decoderSearchHint
    val DECODER_LANGUAGE_LABEL get() = s.decoderLanguageLabel
    val DECODER_ACTION_LABEL get() = s.decoderActionLabel
    val DECODER_IKNL_BUTTON get() = s.decoderIknlButton
    val DECODER_TRANSLATION_UNAVAILABLE get() = s.decoderTranslationUnavailable
    val DECODER_DOWNLOADING_MODEL get() = s.decoderDownloadingModel
    val DECODER_DOWNLOAD_FAILED get() = s.decoderDownloadFailed
    val DECODER_TRANSLATING get() = s.decoderTranslating
    val DECODER_NO_RESULTS get() = s.decoderNoResults

    val APPOINTMENTS_TITLE get() = s.appointmentsTitle
    val APPOINTMENTS_SUBTITLE get() = s.appointmentsSubtitle
    val APPOINTMENTS_POCKET_GUIDE get() = s.appointmentsPocketGuide
    val APPOINTMENTS_POCKET_TITLE get() = s.appointmentsPocketTitle
    val APPOINTMENTS_POCKET_PANEL get() = s.appointmentsPocketPanel
    val APPOINTMENTS_POCKET_FOOTER get() = s.appointmentsPocketFooter
    val APPOINTMENTS_REASON get() = s.appointmentsReason
    val APPOINTMENTS_SYMPTOMS_HEADER get() = s.appointmentsSymptomsHeader
    val APPOINTMENTS_SYMPTOMS_EMPTY get() = s.appointmentsSymptomsEmpty
    val APPOINTMENTS_SYMPTOMS_SECTION get() = s.appointmentsSymptomsSection
    val APPOINTMENTS_VOICE_LOG get() = s.appointmentsVoiceLog
    val APPOINTMENTS_VOICE_LISTENING get() = s.appointmentsVoiceListening
    val APPOINTMENTS_VOICE_STOP get() = s.appointmentsVoiceStop
    val APPOINTMENTS_SUGGESTED_QUESTIONS get() = s.appointmentsSuggestedQuestions
    val APPOINTMENTS_NO_DATA get() = s.appointmentsNoData
    val APPOINTMENTS_SPEECH_UNAVAILABLE get() = s.appointmentsSpeechUnavailable
    val APPOINTMENTS_CLEAR get() = s.appointmentsClear
    val APPOINTMENTS_READ_ALOUD get() = s.appointmentsReadAloud
    val APPOINTMENTS_NOTES_LABEL get() = s.appointmentsNotesLabel
    val APPOINTMENTS_META_DATE get() = s.appointmentsMetaDate
    val APPOINTMENTS_META_TYPE get() = s.appointmentsMetaType
    val APPOINTMENTS_META_LOCATION get() = s.appointmentsMetaLocation
    val APPOINTMENTS_MEMO get() = s.appointmentsMemo
    val APPOINTMENTS_EXTRA_NOTES get() = s.appointmentsExtraNotes
    val APPOINTMENTS_EXTRA_NOTES_HINT get() = s.appointmentsExtraNotesHint
    val APPOINTMENTS_OPEN_FULL get() = s.appointmentsOpenFull
    val APPOINTMENTS_CLOSE_FULL get() = s.appointmentsCloseFull
    val APPOINTMENTS_SAVE_GUIDE get() = s.appointmentsSaveGuide
    val APPOINTMENTS_GUIDE_SAVED get() = s.appointmentsGuideSaved
    val APPOINTMENTS_OPEN_SAVED get() = s.appointmentsOpenSaved
    val APPOINTMENTS_SAVED_GUIDES get() = s.appointmentsSavedGuides
    val APPOINTMENTS_DELETE_NOTE get() = s.appointmentsDeleteNote
    val APPOINTMENTS_RE_RECORD get() = s.appointmentsReRecord
    val APPOINTMENTS_READ_SYMPTOM get() = s.appointmentsReadSymptom
    val APPOINTMENTS_CONTACTS_TITLE get() = s.appointmentsContactsTitle
    val APPOINTMENTS_CONTACTS_SUBTITLE get() = s.appointmentsContactsSubtitle
    val APPOINTMENTS_CALL get() = s.appointmentsCall
    val SYMPTOMS_HISTORY_TITLE get() = s.symptomsHistoryTitle
    val SYMPTOMS_JUST_NOW get() = s.symptomsJustNow

    val APPOINTMENTS_DEFAULT_QUESTIONS: List<String>
        get() = s.appointmentsDefaultQuestions

    val APPOINTMENTS_NEXT_LABEL get() = s.appointmentsNextLabel
    val APPOINTMENTS_VIEW_ALL get() = s.appointmentsViewAll
    val APPOINTMENTS_SOON_LABEL get() = s.appointmentsSoonLabel
    val APPOINTMENTS_PAST_LABEL get() = s.appointmentsPastLabel
    val APPOINTMENTS_OPEN_GUIDE get() = s.appointmentsOpenGuide
    val APPOINTMENTS_CREATE_GUIDE get() = s.appointmentsCreateGuide
    val APPOINTMENTS_GUIDE_NONE get() = s.appointmentsGuideNone
    val APPOINTMENTS_GUIDE_READY get() = s.appointmentsGuideReady
    val APPOINTMENTS_GUIDE_RECORDING get() = s.appointmentsGuideRecording

    val SYMPTOMS_TITLE get() = s.symptomsTitle
    val SYMPTOMS_EMPTY get() = s.symptomsEmpty
    val SYMPTOMS_RECORD_CTA get() = s.symptomsRecordCta
    val SYMPTOMS_DELETE get() = s.symptomsDelete
    val SYMPTOMS_SPEAK get() = s.symptomsSpeak
    val SYMPTOMS_VOICE_NOTE get() = s.symptomsVoiceNote
    val SYMPTOMS_STOP_SAVE get() = s.symptomsStopSave
    val SYMPTOMS_STOP_DISCARD get() = s.symptomsStopDiscard
    val SYMPTOMS_VIEW_FULL get() = s.symptomsViewFull
    val SYMPTOMS_TYPE_HINT get() = s.symptomsTypeHint
    val SYMPTOMS_ADD_TYPED get() = s.symptomsAddTyped
    val SETTINGS_LANGUAGE_LABEL get() = s.settingsLanguageLabel
    val SETTINGS_TITLE get() = s.settingsTitle
    val SETTINGS_SUBTITLE get() = s.settingsSubtitle
    val SETTINGS_THEME_LABEL get() = s.settingsThemeLabel
    val SETTINGS_THEME_SYSTEM get() = s.settingsThemeSystem
    val SETTINGS_THEME_LIGHT get() = s.settingsThemeLight
    val SETTINGS_THEME_DARK get() = s.settingsThemeDark

    val POCKET_PREP_TITLE get() = s.pocketPrepTitle
    val POCKET_MY_QUESTIONS get() = s.pocketMyQuestions
    val POCKET_ADD_QUESTION get() = s.pocketAddQuestion
    val POCKET_QUESTION_HINT get() = s.pocketQuestionHint
    val POCKET_HOSPITAL_MEMO_HINT get() = s.pocketHospitalMemoHint
    val POCKET_RECORD_TITLE get() = s.pocketRecordTitle
    val POCKET_RECORD_START get() = s.pocketRecordStart
    val POCKET_RECORD_STOP get() = s.pocketRecordStop
    val POCKET_PLAY_RECORDING get() = s.pocketPlayRecording
    val POCKET_PLAYBACK_FAILED get() = s.pocketPlaybackFailed
    val POCKET_SEEK_BACK get() = s.pocketSeekBack
    val POCKET_SEEK_FORWARD get() = s.pocketSeekForward
    val POCKET_DELETE_RECORDING get() = s.pocketDeleteRecording
    val POCKET_DELETE_RECORDING_CONFIRM get() = s.pocketDeleteRecordingConfirm
    val POCKET_DELETE_RECORDING_CONFIRM_ACTION get() = s.pocketDeleteRecordingConfirmAction
    val POCKET_REPLACE_RECORDING_TITLE get() = s.pocketReplaceRecordingTitle
    val POCKET_REPLACE_RECORDING_CONFIRM get() = s.pocketReplaceRecordingConfirm
    val POCKET_REPLACE_RECORDING_ACTION get() = s.pocketReplaceRecordingAction
    val POCKET_NO_SYMPTOMS_HINT get() = s.pocketNoSymptomsHint
    val POCKET_NO_QUESTIONS_HINT get() = s.pocketNoQuestionsHint
    val ADD_TO_POCKET_GUIDE get() = s.addToPocketGuide
    val IN_POCKET_GUIDE get() = s.inPocketGuide
    val PICK_APPOINTMENT_FOR_GUIDE get() = s.pickAppointmentForGuide
    val SPEECH_DOWNLOADING_RECOGNIZER get() = s.speechDownloadingRecognizer
    val SPEECH_DOWNLOADING_VOICE get() = s.speechDownloadingVoice
    val SPEECH_TRANSCRIBING get() = s.speechTranscribing
    val SPEECH_SPEAKING get() = s.speechSpeaking
    val SPEECH_NOTHING_HEARD get() = s.speechNothingHeard
    val SPEECH_DOWNLOAD_FAILED get() = s.speechDownloadFailed
    val SPEECH_RECOGNIZER_UNAVAILABLE get() = s.speechRecognizerUnavailable
    val SPEECH_SPEAK_FAILED get() = s.speechSpeakFailed
    val SPEECH_UNPACKING get() = s.speechUnpacking
    val SPEECH_RECORDING get() = s.speechRecording
    val PICK_APPOINTMENT_FOR_GUIDE_BODY get() = s.pickAppointmentForGuideBody
    val PICK_APPOINTMENT_CANCEL get() = s.pickAppointmentCancel
    val PICK_APPOINTMENT_ALL get() = s.pickAppointmentAll
    val PICK_APPOINTMENT_SAVE get() = s.pickAppointmentSave
    val ADDED_TO_QUESTIONS_ALL get() = s.addedToQuestionsAll

    fun addedToQuestions(appointment: String): String = s.addedToQuestionsOne.fill(appointment)

    fun addedToQuestionsCount(count: Int): String = s.addedToQuestionsMany.fill(count.toString())

    fun removedFromQuestions(appointment: String): String = s.removedFromQuestionsOne.fill(appointment)

    fun removedFromQuestionsCount(count: Int): String = s.removedFromQuestionsMany.fill(count.toString())
}

private fun String.fill(value: String): String = replace("%s", value)
