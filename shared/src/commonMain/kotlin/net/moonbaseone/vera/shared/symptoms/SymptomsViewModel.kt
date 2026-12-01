package net.moonbaseone.vera.shared.symptoms

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.moonbaseone.vera.shared.pocket.AppointmentAudioPlayer
import net.moonbaseone.vera.shared.pocket.AppointmentAudioRecorder
import net.moonbaseone.vera.shared.pocket.FakeAppointmentAudioPlayer
import net.moonbaseone.vera.shared.pocket.FakeAppointmentAudioRecorder
import net.moonbaseone.vera.shared.models.SpeechModelCatalog
import net.moonbaseone.vera.shared.speech.FakeSpeechToText
import net.moonbaseone.vera.shared.speech.FakeTextToSpeech
import net.moonbaseone.vera.shared.speech.ListenPhase
import net.moonbaseone.vera.shared.speech.SpeechInstallUpdate
import net.moonbaseone.vera.shared.speech.SpeechToText
import net.moonbaseone.vera.shared.speech.TextToSpeech
import net.moonbaseone.vera.shared.speech.activeSpeechTag
import net.moonbaseone.vera.shared.speech.installStatus
import net.moonbaseone.vera.shared.ui.UiCopy

data class SymptomsUiState(
    val entries: List<SymptomEntry> = emptyList(),
    val isListening: Boolean = false,
    val draftText: String = "",
    /** True when STT and/or local mic recording can capture a voice note. */
    val speechAvailable: Boolean = false,
    val errorMessage: String? = null,
    val playingEntryId: String? = null,
    val speechMessage: String? = null,
    val downloadProgress: Float? = null,
    /** True only while a download has no known size. */
    val speechWorking: Boolean = false,
    /** True while a pack is downloading or unpacking, before capture or playback. */
    val speechInstalling: Boolean = false,
)

class SymptomsViewModel(
    private val symptomStore: SymptomStore,
    private val speechToText: SpeechToText = FakeSpeechToText(),
    private val textToSpeech: TextToSpeech = FakeTextToSpeech(),
    private val audioRecorder: AppointmentAudioRecorder = FakeAppointmentAudioRecorder(),
    private val audioPlayer: AppointmentAudioPlayer = FakeAppointmentAudioPlayer(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(SymptomsUiState())
    val state: StateFlow<SymptomsUiState> = _state.asStateFlow()

    /** When false, a completed recognition session must not persist text. */
    private var commitOnComplete: Boolean = true

    /** True while capturing via MediaRecorder because the speech model is not ready. */
    private var audioCaptureActive: Boolean = false

    /** True while Sherpa is recording and will transcribe on stop. */
    @Volatile
    private var recognizing: Boolean = false

    /** True while the recognition model is still downloading. */
    @Volatile
    private var preparing: Boolean = false

    private var sessionJob: Job? = null
    private var speakJob: Job? = null

    init {
        scope.launch {
            val stt = speechToText.isAvailable()
            val mic = audioRecorder.isAvailable()
            _state.update { it.copy(speechAvailable = stt || mic) }
        }
        scope.launch {
            symptomStore.entries.collect { list ->
                _state.update { it.copy(entries = list) }
            }
        }
        scope.launch {
            combine(speechToText.packInstalls, textToSpeech.packInstalls) { recognizer, voice ->
                recognizer + voice
            }.collect { packs ->
                val whisper = packs[SpeechModelCatalog.whisperTiny.id]
                if (whisper != null) {
                    applyObservedInstall(whisper, UiCopy.SPEECH_DOWNLOADING_RECOGNIZER)
                } else {
                    applyObservedInstall(voicePack(packs), UiCopy.SPEECH_DOWNLOADING_VOICE)
                }
            }
        }
    }

    private fun voicePack(packs: Map<String, SpeechInstallUpdate>): SpeechInstallUpdate? {
        val preferred = SpeechModelCatalog.voiceFor(activeSpeechTag()).id
        return packs[preferred] ?: packs.entries.firstOrNull { it.key.startsWith("voice-") }?.value
    }

    private fun applyObservedInstall(update: SpeechInstallUpdate?, downloadingMessage: String) {
        if (update == null) {
            _state.update { state ->
                if (!state.speechInstalling) {
                    state
                } else {
                    state.copy(
                        speechMessage = null,
                        downloadProgress = null,
                        speechWorking = false,
                        speechInstalling = false,
                    )
                }
            }
            return
        }
        val status = update.installStatus(downloadingMessage, UiCopy.SPEECH_UNPACKING)
        _state.update { state ->
            state.copy(
                speechMessage = status.message,
                downloadProgress = status.progress,
                speechWorking = status.working,
                speechInstalling = true,
            )
        }
    }

    fun startListening() {
        val current = _state.value
        if (!current.speechAvailable || current.isListening) return
        commitOnComplete = true
        recognizing = false
        audioCaptureActive = false
        preparing = false
        textToSpeech.stop()
        speakJob?.cancel()
        sessionJob = scope.launch {
            val modelReady = speechToText.isAvailable()
            _state.update {
                it.copy(
                    isListening = true,
                    draftText = "",
                    errorMessage = null,
                    speechMessage = if (modelReady) {
                        UiCopy.SPEECH_RECORDING
                    } else {
                        UiCopy.SPEECH_DOWNLOADING_RECOGNIZER
                    },
                    downloadProgress = null,
                    speechWorking = false,
                    speechInstalling = !modelReady,
                )
            }
            preparing = !modelReady
            val ready = speechToText.prepare { update ->
                val status = update.installStatus(
                    UiCopy.SPEECH_DOWNLOADING_RECOGNIZER,
                    UiCopy.SPEECH_UNPACKING,
                )
                _state.update { state ->
                    state.copy(
                        speechMessage = status.message,
                        downloadProgress = status.progress,
                        speechWorking = status.working,
                        speechInstalling = true,
                    )
                }
            }
            preparing = false
            if (!isActive || !_state.value.isListening) return@launch
            if (ready) {
                recognizing = true
                _state.update {
                    it.copy(
                        speechMessage = UiCopy.SPEECH_RECORDING,
                        downloadProgress = null,
                        speechWorking = false,
                        speechInstalling = false,
                    )
                }
                try {
                    startSttSession()
                } finally {
                    recognizing = false
                }
            } else {
                _state.update {
                    it.copy(
                        speechMessage = UiCopy.SPEECH_RECOGNIZER_UNAVAILABLE,
                        downloadProgress = null,
                        speechWorking = false,
                        speechInstalling = false,
                    )
                }
                startAudioSession()
            }
        }
    }

    private suspend fun startSttSession() {
        val result = speechToText.listen(
            localeTag = "nl-NL",
            onPartial = { partial ->
                _state.update { it.copy(draftText = partial) }
            },
            onPhase = { phase ->
                val working = phase == ListenPhase.Transcribing
                _state.update {
                    it.copy(
                        speechMessage = if (working) {
                            UiCopy.SPEECH_TRANSCRIBING
                        } else {
                            UiCopy.SPEECH_RECORDING
                        },
                        downloadProgress = null,
                        speechWorking = false,
                        speechInstalling = false,
                    )
                }
            },
        )
        result.fold(
            onSuccess = { text ->
                val shouldCommit = commitOnComplete
                val finalText = text.trim().ifBlank { _state.value.draftText.trim() }
                if (shouldCommit && finalText.isNotEmpty()) {
                    symptomStore.add(finalText)
                    _state.update { it.cleared() }
                } else if (shouldCommit) {
                    _state.update { it.cleared(error = UiCopy.SPEECH_NOTHING_HEARD) }
                } else {
                    _state.update { it.cleared() }
                }
            },
            onFailure = { err ->
                _state.update { current ->
                    if (!current.isListening || !commitOnComplete) {
                        current.cleared()
                    } else {
                        current.cleared(
                            error = err.message ?: UiCopy.APPOINTMENTS_SPEECH_UNAVAILABLE,
                        )
                    }
                }
            },
        )
    }

    private suspend fun startAudioSession() {
        audioCaptureActive = true
        val started = audioRecorder.start("symptom")
        started.onFailure { err ->
            audioCaptureActive = false
            _state.update {
                it.cleared(error = err.message ?: UiCopy.APPOINTMENTS_SPEECH_UNAVAILABLE)
            }
        }
    }

    /** Finish recognition/recording and keep the result if any. */
    fun stopAndSave() {
        if (!_state.value.isListening || preparing) return
        commitOnComplete = true
        if (audioCaptureActive) {
            scope.launch {
                val pathResult = audioRecorder.stop()
                audioCaptureActive = false
                pathResult.fold(
                    onSuccess = { path ->
                        symptomStore.add(
                            text = UiCopy.SYMPTOMS_VOICE_NOTE,
                            audioPath = path,
                        )
                        _state.update { it.cleared() }
                    },
                    onFailure = { err ->
                        _state.update {
                            it.cleared(error = err.message)
                        }
                    },
                )
            }
        } else if (recognizing) {
            speechToText.stop()
        } else {
            commitOnComplete = false
            sessionJob?.cancel()
            _state.update { it.cleared() }
        }
    }

    /** Abort recognition/recording and drop any draft. */
    fun stopAndDiscard() {
        if (!_state.value.isListening) return
        commitOnComplete = false
        if (audioCaptureActive) {
            scope.launch {
                val pathResult = audioRecorder.stop()
                audioCaptureActive = false
                pathResult.getOrNull()?.let { audioRecorder.deleteFile(it) }
                _state.update { it.cleared() }
            }
        } else if (recognizing) {
            speechToText.cancel()
            _state.update { it.cleared() }
        } else {
            sessionJob?.cancel()
            _state.update { it.cleared() }
        }
    }

    /** Abort an in-flight session (e.g. sheet dismissed). */
    fun cancelListening() {
        commitOnComplete = false
        if (audioCaptureActive) {
            scope.launch {
                val pathResult = audioRecorder.stop()
                audioCaptureActive = false
                pathResult.getOrNull()?.let { audioRecorder.deleteFile(it) }
                _state.update { it.cleared() }
            }
        } else if (recognizing) {
            speechToText.cancel()
            _state.update { it.cleared() }
        } else {
            sessionJob?.cancel()
            _state.update { it.cleared() }
        }
    }

    fun toggleListening() {
        if (_state.value.isListening) stopAndSave() else startListening()
    }

    fun speak(entryId: String) {
        val entry = _state.value.entries.firstOrNull { it.id == entryId } ?: return
        scope.launch {
            val path = entry.audioPath
            if (!path.isNullOrBlank() && audioPlayer.isAvailable()) {
                if (_state.value.playingEntryId == entryId) {
                    audioPlayer.stop()
                    _state.update { it.copy(playingEntryId = null) }
                    return@launch
                }
                textToSpeech.stop()
                _state.update { it.copy(playingEntryId = entryId) }
                audioPlayer.play(path).fold(
                    onSuccess = { _state.update { it.copy(playingEntryId = null) } },
                    onFailure = { err ->
                        _state.update {
                            it.copy(
                                playingEntryId = null,
                                errorMessage = err.message,
                            )
                        }
                    },
                )
            } else {
                speakText(entry.text)
            }
        }
    }

    private fun speakText(text: String) {
        speakJob?.cancel()
        textToSpeech.stop()
        speakJob = scope.launch {
            _state.update {
                it.copy(
                    speechMessage = UiCopy.SPEECH_SPEAKING,
                    downloadProgress = null,
                    speechWorking = false,
                    speechInstalling = false,
                    errorMessage = null,
                )
            }
            val spoken = textToSpeech.speak(
                text,
                localeTag = activeSpeechTag(),
            ) { update ->
                val status = update.installStatus(
                    UiCopy.SPEECH_DOWNLOADING_VOICE,
                    UiCopy.SPEECH_UNPACKING,
                )
                _state.update { state ->
                    state.copy(
                        speechMessage = status.message,
                        downloadProgress = status.progress,
                        speechWorking = status.working,
                        speechInstalling = true,
                    )
                }
            }
            if (!isActive) return@launch
            _state.update {
                it.copy(
                    speechMessage = null,
                    downloadProgress = null,
                    speechWorking = false,
                    speechInstalling = false,
                    errorMessage = if (spoken) null else UiCopy.SPEECH_SPEAK_FAILED,
                )
            }
        }
    }

    fun addTyped(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        symptomStore.add(trimmed)
        return true
    }

    fun delete(entryId: String) {
        val entry = _state.value.entries.firstOrNull { it.id == entryId }
        entry?.audioPath?.let { audioRecorder.deleteFile(it) }
        if (_state.value.playingEntryId == entryId) {
            audioPlayer.stop()
            _state.update { it.copy(playingEntryId = null) }
        }
        symptomStore.delete(entryId)
    }

    fun dispose() {
        speechToText.cancel()
        textToSpeech.stop()
        audioPlayer.stop()
        if (audioCaptureActive) {
            scope.launch {
                audioRecorder.stop().getOrNull()?.let { audioRecorder.deleteFile(it) }
            }
        }
        scope.cancel()
    }

    private fun SymptomsUiState.cleared(error: String? = null) = copy(
        isListening = false,
        draftText = "",
        speechMessage = null,
        downloadProgress = null,
        speechWorking = false,
        speechInstalling = false,
        errorMessage = error,
    )
}
