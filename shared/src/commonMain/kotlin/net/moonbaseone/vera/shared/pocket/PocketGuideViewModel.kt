package net.moonbaseone.vera.shared.pocket

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.moonbaseone.vera.shared.appointments.AppointmentSummary
import net.moonbaseone.vera.shared.appointments.toSummary
import net.moonbaseone.vera.shared.careplan.CarePlanRepository
import net.moonbaseone.vera.shared.i18n.StringCatalog
import net.moonbaseone.vera.shared.models.SpeechModelCatalog
import net.moonbaseone.vera.shared.speech.FakeTextToSpeech
import net.moonbaseone.vera.shared.speech.SpeechInstallUpdate
import net.moonbaseone.vera.shared.speech.SpokenScript
import net.moonbaseone.vera.shared.speech.TextToSpeech
import net.moonbaseone.vera.shared.speech.activeSpeechTag
import net.moonbaseone.vera.shared.speech.installStatus
import net.moonbaseone.vera.shared.symptoms.SymptomEntry
import net.moonbaseone.vera.shared.symptoms.SymptomStore
import net.moonbaseone.vera.shared.translation.DatasetContentLocalizer
import net.moonbaseone.vera.shared.ui.UiCopy
import net.moonbaseone.vera.shared.util.DateDisplay

data class PocketGuideUiState(
    val isLoading: Boolean = true,
    val appointment: AppointmentSummary? = null,
    val guide: PocketGuide? = null,
    val recentSymptoms: List<SymptomEntry> = emptyList(),
    val suggestedQuestions: List<String> = emptyList(),
    val isRecording: Boolean = false,
    val isPlaying: Boolean = false,
    val playbackPositionMs: Long = 0L,
    val playbackDurationMs: Long = 0L,
    val errorMessage: String? = null,
    val speechMessage: String? = null,
    val downloadProgress: Float? = null,
    val speechWorking: Boolean = false,
    val speechInstalling: Boolean = false,
)

class PocketGuideViewModel(
    private val carePlanRepository: CarePlanRepository,
    private val pocketGuideStore: PocketGuideStore,
    private val symptomStore: SymptomStore,
    private val audioRecorder: AppointmentAudioRecorder = FakeAppointmentAudioRecorder(),
    private val audioPlayer: AppointmentAudioPlayer = FakeAppointmentAudioPlayer(),
    private val textToSpeech: TextToSpeech = FakeTextToSpeech(),
    private val contentLocalizer: DatasetContentLocalizer? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow(PocketGuideUiState())
    val state: StateFlow<PocketGuideUiState> = _state.asStateFlow()

    private var appointmentId: String? = null
    private var progressJob: Job? = null
    private var preparedPath: String? = null
    private var sourceAppointment: AppointmentSummary? = null
    private var sourceGuide: PocketGuide? = null
    private var localizeJob: Job? = null
    private var speakJob: Job? = null
    private var collectorsStarted = false

    init {
        scope.launch {
            textToSpeech.packInstalls.collect { packs ->
                val preferred = SpeechModelCatalog.voiceFor(activeSpeechTag()).id
                val update = packs[preferred]
                    ?: packs.entries.firstOrNull { it.key.startsWith("voice-") }?.value
                applyObservedInstall(update)
            }
        }
    }

    private fun applyObservedInstall(update: SpeechInstallUpdate?) {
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
        val status = update.installStatus(UiCopy.SPEECH_DOWNLOADING_VOICE, UiCopy.SPEECH_UNPACKING)
        _state.update { state ->
            state.copy(
                speechMessage = status.message,
                downloadProgress = status.progress,
                speechWorking = status.working,
                speechInstalling = true,
            )
        }
    }

    fun load(appointmentId: String) {
        this.appointmentId = appointmentId
        scope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val appt = carePlanRepository.fetchAppointments()
                    .map { it.toSummary() }
                    .firstOrNull { it.id == appointmentId }
                val guide = pocketGuideStore.ensure(appointmentId)
                sourceAppointment = appt
                sourceGuide = guide
                _state.update {
                    it.copy(
                        isLoading = false,
                        appointment = appt,
                        guide = guide,
                        recentSymptoms = symptomStore.recent(10),
                        suggestedQuestions = UiCopy.APPOINTMENTS_DEFAULT_QUESTIONS,
                        isRecording = audioRecorder.isRecording(),
                    )
                }
                preparePlaybackIfNeeded(guide.recordingPath)
                publishLocalized()
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: UiCopy.APPOINTMENTS_NO_DATA,
                    )
                }
            }
        }
        if (!collectorsStarted) {
            collectorsStarted = true
            scope.launch {
                symptomStore.entries.collect { list ->
                    _state.update { it.copy(recentSymptoms = list.take(10)) }
                }
            }
            scope.launch {
                pocketGuideStore.guides.collect { map ->
                    val id = this@PocketGuideViewModel.appointmentId ?: return@collect
                    map[id]?.let { g ->
                        sourceGuide = g
                        _state.update { it.copy(guide = g) }
                        preparePlaybackIfNeeded(g.recordingPath)
                        publishLocalized()
                    }
                }
            }
            scope.launch {
                StringCatalog.activeLocaleFlow.collect {
                    publishLocalized()
                }
            }
        }
    }

    private fun publishLocalized() {
        val localizer = contentLocalizer ?: return
        val appt = sourceAppointment
        localizeJob?.cancel()
        localizeJob = scope.launch {
            try {
                val target = StringCatalog.activeLocale.tag
                val localizedAppt = if (appt == null) {
                    null
                } else if (target == "nl" || !localizer.ensureReady(target)) {
                    appt
                } else {
                    localizer.localizeAppointment(appt, target)
                }
                if (appointmentId == null) return@launch
                _state.update {
                    it.copy(
                        appointment = localizedAppt,
                        suggestedQuestions = UiCopy.APPOINTMENTS_DEFAULT_QUESTIONS,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Throwable) {
                if (appointmentId == null) return@launch
                _state.update {
                    it.copy(
                        appointment = appt,
                        suggestedQuestions = UiCopy.APPOINTMENTS_DEFAULT_QUESTIONS,
                    )
                }
            }
        }
    }

    fun readAloud() {
        val appt = _state.value.appointment ?: return
        val guide = _state.value.guide
        val body = SpokenScript.appointment(
            serviceType = appt.serviceType,
            whenLabel = DateDisplay.formatIso(appt.startIso).replace("·", ","),
            reason = appt.reason,
            notes = guide?.notes.orEmpty(),
            actions = guide?.linkedActionTexts.orEmpty(),
            symptoms = _state.value.recentSymptoms.map { it.text },
            questions = UiCopy.APPOINTMENTS_DEFAULT_QUESTIONS,
        )
        scope.launch {
            speakWithStatus(body)
        }
    }

    fun speakSymptom(entryId: String) {
        val entry = _state.value.recentSymptoms.firstOrNull { it.id == entryId } ?: return
        scope.launch {
            val path = entry.audioPath
            if (!path.isNullOrBlank() && audioPlayer.isAvailable()) {
                speakJob?.cancel()
                textToSpeech.stop()
                _state.update {
                    it.copy(speechMessage = null, downloadProgress = null, speechWorking = false)
                }
                audioPlayer.play(path)
            } else {
                speakWithStatus(entry.text)
            }
        }
    }

    private fun speakWithStatus(text: String) {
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
            val spoken = textToSpeech.speak(text, localeTag = activeSpeechTag()) { update ->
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

    fun addManualQuestion(text: String) {
        val id = appointmentId ?: return
        pocketGuideStore.addManualQuestion(id, text)
    }

    fun removeQuestion(actionId: String) {
        val id = appointmentId ?: return
        pocketGuideStore.unlinkActionItem(id, actionId)
    }

    fun addSuggestedQuestion(text: String) {
        addManualQuestion(text)
    }

    fun startRecording(replaceExisting: Boolean = false) {
        val id = appointmentId ?: return
        if (_state.value.isRecording) return
        scope.launch {
            stopPlaybackInternal()
            if (replaceExisting) {
                clearSavedRecording(id)
            }
            val result = audioRecorder.start(id)
            result.fold(
                onSuccess = {
                    _state.update { it.copy(isRecording = true, errorMessage = null) }
                },
                onFailure = { err ->
                    _state.update { it.copy(errorMessage = err.message) }
                },
            )
        }
    }

    /** Stop recording and keep the file (default). */
    fun stopAndSaveRecording() {
        val id = appointmentId ?: return
        if (!_state.value.isRecording) return
        scope.launch {
            val result = audioRecorder.stop()
            result.fold(
                onSuccess = { path ->
                    pocketGuideStore.setRecordingPath(id, path)
                    _state.update { it.copy(isRecording = false) }
                    preparePlaybackIfNeeded(path)
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isRecording = false,
                            errorMessage = err.message,
                        )
                    }
                },
            )
        }
    }

    fun togglePlayback() {
        if (_state.value.isPlaying) {
            pausePlayback()
        } else {
            playRecording()
        }
    }

    fun playRecording() {
        val path = _state.value.guide?.recordingPath ?: return
        scope.launch {
        if (preparedPath != path) {
            preparePlaybackIfNeeded(path)
        }
        if (preparedPath != path) return@launch
        val duration = audioPlayer.getDurationMs()
        if (duration > 0L && audioPlayer.getPositionMs() >= duration) {
            audioPlayer.seekTo(0L)
        }
        if (!audioPlayer.play()) {
            _state.update {
                it.copy(isPlaying = false, errorMessage = UiCopy.POCKET_PLAYBACK_FAILED)
            }
            return@launch
        }
            _state.update {
                it.copy(
                    isPlaying = true,
                    playbackPositionMs = audioPlayer.getPositionMs(),
                )
            }
            startProgressTicker()
        }
    }

    fun pausePlayback() {
        audioPlayer.pause()
        progressJob?.cancel()
        _state.update {
            it.copy(
                isPlaying = false,
                playbackPositionMs = audioPlayer.getPositionMs(),
            )
        }
    }

    fun stopPlayback() {
        stopPlaybackInternal()
    }

    fun seekBy(deltaMs: Long) {
        audioPlayer.seekBy(deltaMs)
        _state.update { it.copy(playbackPositionMs = audioPlayer.getPositionMs()) }
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
        _state.update { it.copy(playbackPositionMs = audioPlayer.getPositionMs()) }
    }

    fun deleteRecording() {
        val id = appointmentId ?: return
        scope.launch {
            stopPlaybackInternal()
            clearSavedRecording(id)
        }
    }

    private fun clearSavedRecording(id: String) {
        val path = _state.value.guide?.recordingPath
        preparedPath = null
        if (!path.isNullOrBlank()) {
            audioRecorder.deleteFile(path)
        }
        pocketGuideStore.setRecordingPath(id, null)
        _state.update {
            it.copy(
                playbackPositionMs = 0L,
                playbackDurationMs = 0L,
                isPlaying = false,
            )
        }
    }

    fun dispose() {
        progressJob?.cancel()
        if (audioRecorder.isRecording()) {
            scope.launch { audioRecorder.stop() }
        }
        audioPlayer.stop()
        textToSpeech.stop()
        scope.cancel()
    }

    private suspend fun preparePlaybackIfNeeded(path: String?) {
        if (path.isNullOrBlank()) {
            stopPlaybackInternal()
            preparedPath = null
            _state.update {
                it.copy(
                    playbackPositionMs = 0L,
                    playbackDurationMs = 0L,
                    isPlaying = false,
                )
            }
            return
        }
        if (preparedPath == path && _state.value.playbackDurationMs > 0L) return
        val result = audioPlayer.prepare(path)
        result.fold(
            onSuccess = { duration ->
                preparedPath = path
                _state.update {
                    it.copy(
                        playbackDurationMs = duration,
                        playbackPositionMs = 0L,
                        isPlaying = false,
                    )
                }
            },
            onFailure = { err ->
                preparedPath = null
                _state.update {
                    it.copy(
                        playbackDurationMs = 0L,
                        playbackPositionMs = 0L,
                        isPlaying = false,
                        errorMessage = err.message,
                    )
                }
            },
        )
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val playing = audioPlayer.isPlaying()
                val position = audioPlayer.getPositionMs()
                val duration = audioPlayer.getDurationMs()
                _state.update {
                    it.copy(
                        isPlaying = playing,
                        playbackPositionMs = position,
                        playbackDurationMs = duration.coerceAtLeast(it.playbackDurationMs),
                    )
                }
                val finished = duration > 0L && position >= duration
                if (!playing || finished) {
                    if (finished) {
                        audioPlayer.stop()
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                playbackPositionMs = duration,
                            )
                        }
                    }
                    break
                }
                delay(200)
            }
        }
    }

    private fun stopPlaybackInternal() {
        progressJob?.cancel()
        audioPlayer.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                playbackPositionMs = 0L,
            )
        }
    }
}
