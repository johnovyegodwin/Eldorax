package com.example.ui.screens.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.*
import com.example.data.repository.EnhancementsRepository
import com.example.data.repository.SessionRepository
import com.example.data.repository.TranslationRepository
import com.example.media.AudioPlaybackManager
import com.example.media.FrameBurstController
import com.example.media.WavAudioRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BridgeDirection(val label: String) {
    SPEECH_TO_SIGNS("Speech → Signs"),
    SIGNS_TO_SPEECH("Signs → Speech")
}

data class LiveGlossStepUi(
    val token: String,
    val kind: String,
    val hint: String?,
    val imageUri: String? = null,
    val isLoadingImage: Boolean = false
)

data class LiveTurnUi(
    val id: String,
    val speaker: String,
    val text: String,
    val confidence: Double? = null
)

data class LiveSessionUiState(
    val direction: BridgeDirection = BridgeDirection.SPEECH_TO_SIGNS,
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaUiId: String = "amara",
    val scenarios: List<ScenarioDto> = EnhancementsRepository.defaultCuratedScenarios(),
    val selectedScenarioId: String = "general",
    val savedPhraseTexts: Set<String> = emptySet(),
    val activeSentence: String = "Tap a phrase, speak, or type to translate",
    val glossSteps: List<LiveGlossStepUi> = emptyList(),
    val currentStepIndex: Int = 0,
    val isStagePlaying: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val isStageExpanded: Boolean = false,
    val isRecordingAudio: Boolean = false,
    val micAmplitude: Float = 0f,
    val isTranslating: Boolean = false,
    val isCapturingFrames: Boolean = false,
    val captureProgress: Pair<Int, Int> = 0 to 5,
    val lastConfidence: Double? = null,
    val turns: List<LiveTurnUi> = emptyList(),
    val isTurnLogOpen: Boolean = false,
    val isKeyboardDrawerOpen: Boolean = false,
    val isEmergencySosOpen: Boolean = false,
    val draftText: String = "",
    val statusBanner: String? = null,
    val errorMessage: String? = null
)

class LiveSessionViewModel(
    private val translationRepository: TranslationRepository,
    private val sessionRepository: SessionRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val enhancementsRepository: EnhancementsRepository,
    private val wavRecorder: WavAudioRecorder,
    private val audioPlayback: AudioPlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiveSessionUiState())
    val uiState: StateFlow<LiveSessionUiState> = _uiState.asStateFlow()

    val frameBurstController = FrameBurstController()

    private var activeSessionId: String? = null
    private var autoPlayJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        dialect = prefs.dialect,
                        personaUiId = prefs.personaIdUi
                    )
                }
            }
        }
        viewModelScope.launch {
            enhancementsRepository.savedPhrasesFlow.collect { list ->
                _uiState.update { s ->
                    s.copy(savedPhraseTexts = list.map { it.text.trim().lowercase() }.toSet())
                }
            }
        }
        viewModelScope.launch {
            val dialect = prefsRepository.preferencesFlow.first().dialect
            val loaded = enhancementsRepository.getScenarios(dialect)
            _uiState.update { it.copy(scenarios = loaded) }
        }
        viewModelScope.launch {
            wavRecorder.amplitude.collect { amp ->
                _uiState.update { it.copy(micAmplitude = amp) }
            }
        }
        viewModelScope.launch {
            wavRecorder.isRecording.collect { rec ->
                _uiState.update { it.copy(isRecordingAudio = rec) }
            }
        }
    }

    fun applyInitialArgs(scenarioId: String?, initialPhrase: String?) {
        if (!scenarioId.isNullOrBlank()) {
            _uiState.update { it.copy(selectedScenarioId = scenarioId) }
        }
        if (!initialPhrase.isNullOrBlank()) {
            translateTextInput(initialPhrase)
        }
    }

    fun selectScenario(scenarioId: String) {
        _uiState.update { it.copy(selectedScenarioId = scenarioId) }
    }

    fun setEmergencySosOpen(open: Boolean) {
        _uiState.update { it.copy(isEmergencySosOpen = open) }
    }

    fun toggleBookmarkActiveSentence() {
        val sentence = _uiState.value.activeSentence.trim()
        if (sentence.isEmpty() || sentence == "Tap a phrase, speak, or type to translate") return
        val scenarioName = _uiState.value.scenarios
            .find { it.id == _uiState.value.selectedScenarioId }?.name ?: "General"
        val dialect = _uiState.value.dialect
        viewModelScope.launch {
            enhancementsRepository.savePhrase(sentence, scenarioName, dialect)
            _uiState.update { it.copy(statusBanner = "Saved \"$sentence\" to your Phrasebook") }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun swapDirection() {
        autoPlayJob?.cancel()
        _uiState.update {
            val next = if (it.direction == BridgeDirection.SPEECH_TO_SIGNS) {
                BridgeDirection.SIGNS_TO_SPEECH
            } else {
                BridgeDirection.SPEECH_TO_SIGNS
            }
            it.copy(
                direction = next,
                isStagePlaying = false,
                errorMessage = null
            )
        }
    }

    fun toggleStageExpanded() {
        _uiState.update { it.copy(isStageExpanded = !it.isStageExpanded) }
    }

    fun toggleTurnLog(open: Boolean? = null) {
        _uiState.update { it.copy(isTurnLogOpen = open ?: !it.isTurnLogOpen) }
    }

    fun setKeyboardDrawerOpen(open: Boolean) {
        _uiState.update { it.copy(isKeyboardDrawerOpen = open) }
    }

    fun updateDraftText(text: String) {
        _uiState.update { it.copy(draftText = text) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val snapped = when {
            speed <= 0.75f -> 0.5f
            speed >= 1.25f -> 1.5f
            else -> 1.0f
        }
        _uiState.update { it.copy(playbackSpeed = snapped) }
        if (_uiState.value.isStagePlaying) {
            startAutoPlayLoop()
        }
    }

    fun stepSpeedDown() {
        val current = _uiState.value.playbackSpeed
        setPlaybackSpeed(if (current > 1.0f) 1.0f else 0.5f)
    }

    fun stepSpeedUp() {
        val current = _uiState.value.playbackSpeed
        setPlaybackSpeed(if (current < 1.0f) 1.0f else 1.5f)
    }

    fun selectGlossStep(index: Int) {
        val steps = _uiState.value.glossSteps
        if (index !in steps.indices) return
        _uiState.update { it.copy(currentStepIndex = index) }
        ensureStepImageLoaded(index)
    }

    fun togglePlayPause() {
        val steps = _uiState.value.glossSteps
        if (steps.isEmpty()) return
        val nextPlaying = !_uiState.value.isStagePlaying
        _uiState.update { it.copy(isStagePlaying = nextPlaying) }
        if (nextPlaying) {
            startAutoPlayLoop()
        } else {
            autoPlayJob?.cancel()
        }
    }

    private fun startAutoPlayLoop() {
        autoPlayJob?.cancel()
        autoPlayJob = viewModelScope.launch {
            while (_uiState.value.isStagePlaying) {
                val steps = _uiState.value.glossSteps
                if (steps.isEmpty()) break
                val idx = _uiState.value.currentStepIndex
                ensureStepImageLoaded(idx)
                val stepDelay = (1800L / _uiState.value.playbackSpeed).toLong().coerceIn(800L, 4000L)
                delay(stepDelay)
                if (!_uiState.value.isStagePlaying) break
                val nextIdx = if (idx + 1 < steps.size) idx + 1 else 0
                _uiState.update { it.copy(currentStepIndex = nextIdx) }
            }
        }
    }

    fun translateTextInput(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        _uiState.update {
            it.copy(
                direction = BridgeDirection.SPEECH_TO_SIGNS,
                activeSentence = trimmed,
                draftText = "",
                isKeyboardDrawerOpen = false,
                isTranslating = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val dialect = prefs.dialect
            val persona = prefs.personaIdUi

            logTurnAsync(speaker = "hearing", text = trimmed, confidence = null)

            when (val res = translationRepository.textToSign(trimmed, dialect)) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isTranslating = false, errorMessage = res.details.message)
                    }
                }
                is ApiResult.Success -> {
                    val gloss = res.data.gloss
                    if (gloss.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isTranslating = false,
                                glossSteps = emptyList(),
                                errorMessage = "No sign steps returned for \"$trimmed\"."
                            )
                        }
                        return@launch
                    }

                    val initialSteps = gloss.map { g ->
                        LiveGlossStepUi(
                            token = g.token,
                            kind = g.kind,
                            hint = g.hint,
                            isLoadingImage = true
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isTranslating = false,
                            glossSteps = initialSteps,
                            currentStepIndex = 0,
                            isStagePlaying = true
                        )
                    }

                    val tokens = gloss.map { it.token }
                    val bulkRes = translationRepository.bulkLookupSigns(tokens, dialect, persona)
                    val bulkMap = (bulkRes as? ApiResult.Success)?.data?.images
                        ?.associateBy { it.token.uppercase() }
                        .orEmpty()

                    val mergedSteps = initialSteps.map { step ->
                        val found = bulkMap[step.token.uppercase()]?.image
                        if (!found.isNullOrBlank()) {
                            step.copy(imageUri = found, isLoadingImage = false)
                        } else {
                            step
                        }
                    }
                    _uiState.update { it.copy(glossSteps = mergedSteps) }

                    mergedSteps.indices.forEach { idx ->
                        ensureStepImageLoaded(idx)
                    }
                    startAutoPlayLoop()
                }
            }
        }
    }

    private fun ensureStepImageLoaded(index: Int) {
        val currentSteps = _uiState.value.glossSteps
        val step = currentSteps.getOrNull(index) ?: return
        if (!step.imageUri.isNullOrBlank() && !step.isLoadingImage) return

        viewModelScope.launch {
            val dialect = _uiState.value.dialect
            val persona = _uiState.value.personaUiId
            _uiState.update { state ->
                val updated = state.glossSteps.mapIndexed { i, s ->
                    if (i == index) s.copy(isLoadingImage = true) else s
                }
                state.copy(glossSteps = updated)
            }

            val resolvedUri = translationRepository.getOrFetchSignImage(
                token = step.token,
                kind = step.kind,
                hint = step.hint,
                dialect = dialect,
                personaUiId = persona
            )

            _uiState.update { state ->
                val updated = state.glossSteps.mapIndexed { i, s ->
                    if (i == index) {
                        s.copy(
                            imageUri = resolvedUri ?: s.imageUri,
                            isLoadingImage = false
                        )
                    } else s
                }
                state.copy(glossSteps = updated)
            }
        }
    }

    fun toggleAudioRecording() {
        if (_uiState.value.isRecordingAudio) {
            stopRecordingAndTranslate()
        } else {
            val started = wavRecorder.startRecording()
            if (!started) {
                _uiState.update {
                    it.copy(errorMessage = "Could not initialize microphone audio recording.")
                }
            } else {
                _uiState.update { it.copy(errorMessage = null) }
            }
        }
    }

    private fun stopRecordingAndTranslate() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true) }
            val wavBase64 = wavRecorder.stopAndEncodeWavBase64()
            if (wavBase64.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = "Audio was too short. Please speak clearly and try again."
                    )
                }
                return@launch
            }
            when (val sttRes = translationRepository.speechToText(wavBase64)) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isTranslating = false, errorMessage = sttRes.details.message)
                    }
                }
                is ApiResult.Success -> {
                    val text = sttRes.data.text.trim()
                    if (text.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isTranslating = false,
                                errorMessage = "No speech detected. Please try again."
                            )
                        }
                    } else {
                        translateTextInput(text)
                    }
                }
            }
        }
    }

    fun captureAndRecognizeSign() {
        if (_uiState.value.isCapturingFrames) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCapturingFrames = true,
                    captureProgress = 0 to 5,
                    errorMessage = null
                )
            }
            val frames = frameBurstController.captureFramesBurst(
                frameCount = 5,
                intervalMs = 450L
            ) { current, total ->
                _uiState.update { it.copy(captureProgress = current to total) }
            }

            if (frames.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isCapturingFrames = false,
                        errorMessage = "Unable to capture camera frames. Ensure camera preview is active."
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isCapturingFrames = false, isTranslating = true) }
            val dialect = _uiState.value.dialect
            val scenarioName = _uiState.value.scenarios
                .find { it.id == _uiState.value.selectedScenarioId }?.name
            when (
                val res = translationRepository.signToText(
                    frames = frames,
                    dialect = dialect,
                    context = scenarioName
                )
            ) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isTranslating = false, errorMessage = res.details.message)
                    }
                }
                is ApiResult.Success -> {
                    val recognized = res.data.text.trim().ifEmpty { res.data.observed.orEmpty().trim() }
                    if (recognized.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isTranslating = false,
                                errorMessage = "Could not recognize a clear sign. Try better lighting."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isTranslating = false,
                                activeSentence = recognized,
                                lastConfidence = res.data.confidence
                            )
                        }
                        logTurnAsync(
                            speaker = "deaf",
                            text = recognized,
                            confidence = res.data.confidence
                        )
                        speakTextAloud(recognized)
                    }
                }
            }
        }
    }

    fun speakTextAloud(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || clean == "Tap a phrase, speak, or type to translate") return
        viewModelScope.launch {
            when (val res = translationRepository.textToSpeech(clean)) {
                is ApiResult.Success -> audioPlayback.playBase64AudioOrTts(res.data.audio, clean)
                is ApiResult.Error -> audioPlayback.speakWithSystemTts(clean)
            }
        }
    }

    private fun logTurnAsync(speaker: String, text: String, confidence: Double?) {
        val localId = "local_${System.currentTimeMillis()}"
        _uiState.update {
            it.copy(
                turns = it.turns + LiveTurnUi(
                    id = localId,
                    speaker = speaker,
                    text = text,
                    confidence = confidence
                )
            )
        }
        viewModelScope.launch {
            val dialect = _uiState.value.dialect
            val scenarioName = _uiState.value.scenarios
                .find { it.id == _uiState.value.selectedScenarioId }?.name ?: "Live Bridge"
            val sessionId = activeSessionId ?: run {
                val created = sessionRepository.createSession(
                    title = "$scenarioName Session",
                    dialect = dialect
                )
                (created as? ApiResult.Success)?.data?.id?.also { activeSessionId = it }
            }
            if (!sessionId.isNullOrBlank()) {
                sessionRepository.addTurn(
                    sessionId = sessionId,
                    speaker = speaker,
                    text = text,
                    confidence = confidence
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoPlayJob?.cancel()
        wavRecorder.cancelRecording()
        audioPlayback.stop()
    }

    class Factory(
        private val translationRepository: TranslationRepository,
        private val sessionRepository: SessionRepository,
        private val prefsRepository: UserPreferencesRepository,
        private val enhancementsRepository: EnhancementsRepository,
        private val wavRecorder: WavAudioRecorder,
        private val audioPlayback: AudioPlaybackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LiveSessionViewModel(
                translationRepository,
                sessionRepository,
                prefsRepository,
                enhancementsRepository,
                wavRecorder,
                audioPlayback
            ) as T
        }
    }
}
