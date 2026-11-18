package com.example.ui.screens.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ApiResult
import com.example.data.model.EldoraxConstants
import com.example.data.model.SavedPhraseDto
import com.example.data.model.SignImageDto
import com.example.data.model.SignPoseDto
import com.example.data.repository.EnhancementsRepository
import com.example.data.repository.LearnGameRepository
import com.example.data.repository.TranslationRepository
import com.example.media.AudioPlaybackManager
import com.example.media.FrameBurstController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LearnSubTab(val label: String) {
    DICTIONARY("Dictionary"),
    FINGERSPELLING("Fingerspell"),
    SAVED("Saved")
}

data class FingerspellStep(
    val letter: String,
    val imageUri: String? = null,
    val isLoading: Boolean = false
)

data class LearnUiState(
    val activeTab: LearnSubTab = LearnSubTab.DICTIONARY,
    val searchQuery: String = "",
    val selectedCategory: String = "All Signs",
    val categories: List<String> = listOf("All Signs"),
    val words: List<SignImageDto> = emptyList(),
    val filteredWords: List<SignImageDto> = emptyList(),
    val isOfflineCache: Boolean = false,
    val isLoadingWords: Boolean = true,
    val errorMessage: String? = null,
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaUiId: String = "amara",
    // Fingerspelling Studio
    val alphabetItems: List<SignImageDto> = emptyList(),
    val fingerspellInput: String = "",
    val fingerspellSteps: List<FingerspellStep> = emptyList(),
    val activeFingerspellIndex: Int = 0,
    val isFingerspellPlaying: Boolean = false,
    // Saved Phrasebook
    val savedPhrases: List<SavedPhraseDto> = emptyList(),
    // Practice View
    val practicingWord: SignImageDto? = null,
    val referenceImageUri: String? = null,
    val poseGuide: SignPoseDto? = null,
    val isLoadingPose: Boolean = false,
    val isCheckingHandshape: Boolean = false,
    val matchPercent: Int? = null,
    val practiceFeedback: String? = null
)

class LearnViewModel(
    private val learnGameRepository: LearnGameRepository,
    private val translationRepository: TranslationRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val enhancementsRepository: EnhancementsRepository,
    private val audioPlayback: AudioPlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearnUiState())
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()

    val frameBurstController = FrameBurstController()
    private var searchJob: Job? = null
    private var fingerspellPlayJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                val changed = _uiState.value.dialect != prefs.dialect || _uiState.value.personaUiId != prefs.personaIdUi
                _uiState.update { it.copy(dialect = prefs.dialect, personaUiId = prefs.personaIdUi) }
                if (changed || _uiState.value.words.isEmpty()) {
                    loadWords(prefs.dialect, prefs.personaIdUi, _uiState.value.searchQuery)
                    loadAlphabet(prefs.dialect, prefs.personaIdUi)
                }
            }
        }
        viewModelScope.launch {
            enhancementsRepository.savedPhrasesFlow.collect { saved ->
                _uiState.update { it.copy(savedPhrases = saved) }
            }
        }
        viewModelScope.launch {
            enhancementsRepository.syncSavedPhrases()
        }
    }

    fun selectTab(tab: LearnSubTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilter()
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadWords(_uiState.value.dialect, _uiState.value.personaUiId, query)
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        applyFilter()
    }

    fun refresh() {
        loadWords(_uiState.value.dialect, _uiState.value.personaUiId, _uiState.value.searchQuery)
        loadAlphabet(_uiState.value.dialect, _uiState.value.personaUiId)
        viewModelScope.launch { enhancementsRepository.syncSavedPhrases() }
    }

    private fun loadAlphabet(dialect: String, personaUiId: String) {
        viewModelScope.launch {
            val letters = enhancementsRepository.getAlphabet(dialect, personaUiId)
            _uiState.update { it.copy(alphabetItems = letters) }
        }
    }

    fun onFingerspellInputChanged(text: String) {
        _uiState.update { it.copy(fingerspellInput = text.take(24)) }
    }

    fun startFingerspelling(text: String = _uiState.value.fingerspellInput) {
        val chars = text.uppercase().filter { it.isLetterOrDigit() }
        if (chars.isEmpty()) return

        fingerspellPlayJob?.cancel()
        val steps = chars.map { ch ->
            FingerspellStep(letter = ch.toString(), isLoading = true)
        }
        _uiState.update {
            it.copy(
                fingerspellSteps = steps,
                activeFingerspellIndex = 0,
                isFingerspellPlaying = true
            )
        }

        val dialect = _uiState.value.dialect
        val persona = _uiState.value.personaUiId
        steps.forEachIndexed { idx, step ->
            viewModelScope.launch {
                val uri = translationRepository.getOrFetchSignImage(
                    token = step.letter,
                    kind = "fingerspell",
                    hint = "Fingerspell letter ${step.letter}",
                    dialect = dialect,
                    personaUiId = persona
                )
                _uiState.update { s ->
                    val updated = s.fingerspellSteps.mapIndexed { i, item ->
                        if (i == idx) item.copy(imageUri = uri, isLoading = false) else item
                    }
                    s.copy(fingerspellSteps = updated)
                }
            }
        }

        fingerspellPlayJob = viewModelScope.launch {
            while (_uiState.value.isFingerspellPlaying && _uiState.value.fingerspellSteps.isNotEmpty()) {
                delay(1250L)
                if (!_uiState.value.isFingerspellPlaying) break
                _uiState.update { s ->
                    val next = if (s.activeFingerspellIndex + 1 < s.fingerspellSteps.size) {
                        s.activeFingerspellIndex + 1
                    } else 0
                    s.copy(activeFingerspellIndex = next)
                }
            }
        }
    }

    fun selectFingerspellStep(index: Int) {
        if (index !in _uiState.value.fingerspellSteps.indices) return
        _uiState.update { it.copy(activeFingerspellIndex = index) }
    }

    fun toggleFingerspellPlay() {
        val next = !_uiState.value.isFingerspellPlaying
        _uiState.update { it.copy(isFingerspellPlaying = next) }
        if (next && _uiState.value.fingerspellSteps.isNotEmpty()) {
            fingerspellPlayJob?.cancel()
            fingerspellPlayJob = viewModelScope.launch {
                while (_uiState.value.isFingerspellPlaying) {
                    delay(1250L)
                    if (!_uiState.value.isFingerspellPlaying) break
                    _uiState.update { s ->
                        val nxt = if (s.activeFingerspellIndex + 1 < s.fingerspellSteps.size) s.activeFingerspellIndex + 1 else 0
                        s.copy(activeFingerspellIndex = nxt)
                    }
                }
            }
        } else {
            fingerspellPlayJob?.cancel()
        }
    }

    fun speakSavedPhrase(text: String) {
        audioPlayback.speakWithSystemTts(text)
    }

    fun deleteSavedPhrase(id: String) {
        viewModelScope.launch {
            enhancementsRepository.deleteSavedPhrase(id)
        }
    }

    private fun loadWords(dialect: String, personaUiId: String, query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWords = true, errorMessage = null) }
            when (val res = learnGameRepository.getLearnWords(query, dialect, personaUiId)) {
                is ApiResult.Success -> {
                    val words = res.data.words
                    val dynamicKinds = words.map { it.kind.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted()
                    val cats = listOf("All Signs") + dynamicKinds
                    _uiState.update {
                        it.copy(
                            words = words,
                            categories = cats,
                            selectedCategory = if (it.selectedCategory in cats) it.selectedCategory else "All Signs",
                            isOfflineCache = res.data.isFromOfflineCache,
                            isLoadingWords = false
                        )
                    }
                    applyFilter()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingWords = false, errorMessage = res.details.message)
                    }
                }
            }
        }
    }

    private fun applyFilter() {
        val state = _uiState.value
        val q = state.searchQuery.trim()
        val cat = state.selectedCategory
        val filtered = state.words.filter { word ->
            val matchesCat = cat == "All Signs" || word.kind.equals(cat, ignoreCase = true)
            val matchesQ = q.isEmpty() ||
                word.token.contains(q, ignoreCase = true) ||
                (word.hint?.contains(q, ignoreCase = true) == true)
            matchesCat && matchesQ
        }
        _uiState.update { it.copy(filteredWords = filtered) }
    }

    fun openPractice(word: SignImageDto) {
        fingerspellPlayJob?.cancel()
        _uiState.update {
            it.copy(
                practicingWord = word,
                referenceImageUri = word.image,
                poseGuide = null,
                isLoadingPose = true,
                matchPercent = null,
                practiceFeedback = "Position your hands in view and tap Check Handshape"
            )
        }
        viewModelScope.launch {
            val dialect = _uiState.value.dialect
            val persona = _uiState.value.personaUiId

            val cachedUri = if (!word.image.isNullOrBlank()) {
                translationRepository.cacheRemoteImageUrl(
                    token = word.token,
                    kind = word.kind,
                    hint = word.hint,
                    dialect = dialect,
                    personaUiId = persona,
                    imageUrl = word.image
                )
            } else {
                translationRepository.getOrFetchSignImage(
                    token = word.token,
                    kind = word.kind,
                    hint = word.hint,
                    dialect = dialect,
                    personaUiId = persona
                )
            }
            _uiState.update { it.copy(referenceImageUri = cachedUri ?: word.image) }

            when (val poseRes = learnGameRepository.getSignPoses(word.token, word.kind, dialect)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            poseGuide = poseRes.data.firstOrNull(),
                            isLoadingPose = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoadingPose = false) }
                }
            }
        }
    }

    fun closePractice() {
        _uiState.update {
            it.copy(
                practicingWord = null,
                poseGuide = null,
                matchPercent = null,
                practiceFeedback = null
            )
        }
    }

    fun checkHandshape() {
        val target = _uiState.value.practicingWord ?: return
        if (_uiState.value.isCheckingHandshape) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingHandshape = true,
                    practiceFeedback = "Capturing 3 handshape frames..."
                )
            }
            val frames = frameBurstController.captureFramesBurst(
                frameCount = 3,
                intervalMs = 420L
            )
            if (frames.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isCheckingHandshape = false,
                        practiceFeedback = "Camera frames unavailable. Check camera permission."
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(practiceFeedback = "Analyzing handshape...") }
            val dialect = _uiState.value.dialect
            when (
                val res = translationRepository.signToText(
                    frames = frames,
                    dialect = dialect,
                    context = "Practicing sign for ${target.token}"
                )
            ) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingHandshape = false,
                            practiceFeedback = res.details.message
                        )
                    }
                }
                is ApiResult.Success -> {
                    val recognized = res.data.text.trim()
                    val observed = res.data.observed.orEmpty().trim()
                    val conf = (res.data.confidence * 100.0).toInt().coerceIn(0, 100)
                    val targetClean = target.token.trim()
                    val exactMatch = recognized.equals(targetClean, ignoreCase = true) ||
                        recognized.contains(targetClean, ignoreCase = true) ||
                        observed.contains(targetClean, ignoreCase = true)

                    val score = when {
                        exactMatch -> conf.coerceAtLeast(82)
                        recognized.isNotBlank() -> (conf * 0.65).toInt().coerceIn(35, 76)
                        else -> conf.coerceIn(15, 50)
                    }

                    val feedback = when {
                        score >= 85 -> "Perfect Handshape! Recognized \"$recognized\""
                        score >= 65 -> "Close! Detected \"$recognized\". Check location & movement."
                        else -> if (recognized.isNotBlank()) "Detected \"$recognized\". Align handshape with ${target.token}."
                        else "Adjust lighting & keep your hands centered in frame."
                    }

                    learnGameRepository.recordPracticeActivity(target.token, score)
                    _uiState.update {
                        it.copy(
                            isCheckingHandshape = false,
                            matchPercent = score,
                            practiceFeedback = feedback
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        fingerspellPlayJob?.cancel()
    }

    class Factory(
        private val learnGameRepository: LearnGameRepository,
        private val translationRepository: TranslationRepository,
        private val prefsRepository: UserPreferencesRepository,
        private val enhancementsRepository: EnhancementsRepository,
        private val audioPlayback: AudioPlaybackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearnViewModel(
                learnGameRepository,
                translationRepository,
                prefsRepository,
                enhancementsRepository,
                audioPlayback
            ) as T
        }
    }
}
