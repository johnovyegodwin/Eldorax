package com.example.ui.screens.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ApiResult
import com.example.data.model.EldoraxConstants
import com.example.data.model.LeaderboardEntryDto
import com.example.data.repository.EnhancementsRepository
import com.example.data.repository.LearnGameRepository
import com.example.data.repository.TranslationRepository
import com.example.media.AudioPlaybackManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuizDifficulty(val label: String, val secondsPerRound: Int, val description: String) {
    EASY("Easy", 20, "20s per sign · relaxed pace"),
    MEDIUM("Medium", 15, "15s per sign · standard"),
    HARD("Hard", 10, "10s per sign · speed challenge")
}

enum class QuizStage {
    LOBBY,
    ACTIVE,
    SUMMARY
}

data class QuizRoundUi(
    val correctAnswer: String,
    val imageUrl: String?,
    val localOrResolvedUri: String? = null,
    val hint: String?,
    val options: List<String>
)

data class GameUiState(
    val stage: QuizStage = QuizStage.LOBBY,
    val difficulty: QuizDifficulty = QuizDifficulty.MEDIUM,
    val soundEnabled: Boolean = true,
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaUiId: String = "amara",
    val displayName: String = "You",
    val leaderboard: List<LeaderboardEntryDto> = emptyList(),
    val isLeaderboardOpen: Boolean = false,
    val isLoadingRounds: Boolean = false,
    val errorMessage: String? = null,
    val rounds: List<QuizRoundUi> = emptyList(),
    val currentRoundIndex: Int = 0,
    val secondsRemaining: Int = 15,
    val isWaitingForImageRender: Boolean = true,
    val imageFailedFallbackToHint: Boolean = false,
    val selectedOption: String? = null,
    val isAnswerRevealed: Boolean = false,
    val scoreCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val xpEarned: Int = 0,
    val confettiTrigger: Int = 0
)

class GameViewModel(
    private val learnGameRepository: LearnGameRepository,
    private val translationRepository: TranslationRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val enhancementsRepository: EnhancementsRepository,
    private val audioPlayback: AudioPlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var safetyTimeoutJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        dialect = prefs.dialect,
                        personaUiId = prefs.personaIdUi,
                        soundEnabled = prefs.quizSoundEnabled,
                        displayName = prefs.displayName
                    )
                }
            }
        }
        loadLeaderboard()
    }

    fun loadLeaderboard() {
        viewModelScope.launch {
            val entries = enhancementsRepository.getLeaderboard(
                currentUserName = _uiState.value.displayName,
                currentXp = 120
            )
            _uiState.update { it.copy(leaderboard = entries) }
        }
    }

    fun setLeaderboardOpen(open: Boolean) {
        _uiState.update { it.copy(isLeaderboardOpen = open) }
        if (open) loadLeaderboard()
    }

    fun selectDifficulty(difficulty: QuizDifficulty) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch {
            prefsRepository.setQuizSoundEnabled(next)
        }
    }

    fun startQuiz() {
        if (_uiState.value.isLoadingRounds) return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRounds = true, errorMessage = null) }
            when (val res = learnGameRepository.getGameRounds(5, state.dialect, state.personaUiId)) {
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingRounds = false, errorMessage = res.details.message)
                    }
                }
                is ApiResult.Success -> {
                    val mapped = res.data.mapNotNull { dto ->
                        val answer = dto.answer.trim()
                        if (answer.isEmpty() || dto.options.isEmpty()) return@mapNotNull null
                        QuizRoundUi(
                            correctAnswer = answer,
                            imageUrl = dto.image?.image?.takeIf { it.isNotBlank() },
                            localOrResolvedUri = dto.image?.image?.takeIf { it.isNotBlank() },
                            hint = dto.image?.hint,
                            options = dto.options
                        )
                    }
                    if (mapped.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isLoadingRounds = false,
                                errorMessage = "No quiz rounds available right now. Please try again."
                            )
                        }
                        return@launch
                    }

                    _uiState.update {
                        it.copy(
                            stage = QuizStage.ACTIVE,
                            isLoadingRounds = false,
                            rounds = mapped,
                            currentRoundIndex = 0,
                            secondsRemaining = it.difficulty.secondsPerRound,
                            isWaitingForImageRender = true,
                            imageFailedFallbackToHint = false,
                            selectedOption = null,
                            isAnswerRevealed = false,
                            scoreCount = 0,
                            currentStreak = 0,
                            bestStreak = 0,
                            xpEarned = 0,
                            confettiTrigger = 0
                        )
                    }

                    preloadRoundImages(mapped, state.dialect, state.personaUiId)
                    startImageSafetyTimeout()
                }
            }
        }
    }

    private fun preloadRoundImages(
        rounds: List<QuizRoundUi>,
        dialect: String,
        personaUiId: String
    ) {
        rounds.forEachIndexed { idx, round ->
            val remote = round.imageUrl ?: return@forEachIndexed
            viewModelScope.launch {
                val cachedPath = translationRepository.cacheRemoteImageUrl(
                    token = round.correctAnswer,
                    kind = "sign",
                    hint = round.hint,
                    dialect = dialect,
                    personaUiId = personaUiId,
                    imageUrl = remote
                )
                if (!cachedPath.isNullOrBlank()) {
                    _uiState.update { s ->
                        val updated = s.rounds.mapIndexed { i, r ->
                            if (i == idx) r.copy(localOrResolvedUri = cachedPath) else r
                        }
                        s.copy(rounds = updated)
                    }
                }
            }
        }
    }

    private fun startImageSafetyTimeout() {
        safetyTimeoutJob?.cancel()
        val roundIdx = _uiState.value.currentRoundIndex
        val currentRound = _uiState.value.rounds.getOrNull(roundIdx)
        if (currentRound?.localOrResolvedUri.isNullOrBlank()) {
            _uiState.update {
                it.copy(isWaitingForImageRender = false, imageFailedFallbackToHint = true)
            }
            startRoundCountdown()
            return
        }

        safetyTimeoutJob = viewModelScope.launch {
            delay(8000L)
            val s = _uiState.value
            if (s.stage == QuizStage.ACTIVE && s.currentRoundIndex == roundIdx && s.isWaitingForImageRender) {
                _uiState.update {
                    it.copy(isWaitingForImageRender = false, imageFailedFallbackToHint = true)
                }
                startRoundCountdown()
            }
        }
    }

    fun onRoundImageLoaded(roundIndex: Int) {
        val s = _uiState.value
        if (s.stage != QuizStage.ACTIVE || s.currentRoundIndex != roundIndex) return
        if (!s.isWaitingForImageRender) return
        safetyTimeoutJob?.cancel()
        _uiState.update {
            it.copy(isWaitingForImageRender = false, imageFailedFallbackToHint = false)
        }
        startRoundCountdown()
    }

    fun onRoundImageFailed(roundIndex: Int) {
        val s = _uiState.value
        if (s.stage != QuizStage.ACTIVE || s.currentRoundIndex != roundIndex) return
        if (!s.isWaitingForImageRender) return
        safetyTimeoutJob?.cancel()
        _uiState.update {
            it.copy(isWaitingForImageRender = false, imageFailedFallbackToHint = true)
        }
        startRoundCountdown()
    }

    private fun startRoundCountdown() {
        timerJob?.cancel()
        val startSecs = _uiState.value.difficulty.secondsPerRound
        _uiState.update { it.copy(secondsRemaining = startSecs) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 && !_uiState.value.isAnswerRevealed) {
                delay(1000L)
                if (_uiState.value.isAnswerRevealed) break
                val next = (_uiState.value.secondsRemaining - 1).coerceAtLeast(0)
                _uiState.update { it.copy(secondsRemaining = next) }
                if (next == 0) {
                    handleTimeout()
                    break
                }
            }
        }
    }

    private fun handleTimeout() {
        val state = _uiState.value
        if (state.isAnswerRevealed) return
        if (state.soundEnabled) {
            audioPlayback.playQuizWrongTone()
        }
        _uiState.update {
            it.copy(
                isAnswerRevealed = true,
                selectedOption = null,
                currentStreak = 0
            )
        }
        scheduleAdvanceToNextRound()
    }

    fun selectOption(option: String) {
        val state = _uiState.value
        if (state.stage != QuizStage.ACTIVE || state.isAnswerRevealed || state.isWaitingForImageRender) return
        val round = state.rounds.getOrNull(state.currentRoundIndex) ?: return

        timerJob?.cancel()
        val isCorrect = option.equals(round.correctAnswer, ignoreCase = true)
        val nextStreak = if (isCorrect) state.currentStreak + 1 else 0
        val nextScore = if (isCorrect) state.scoreCount + 1 else state.scoreCount
        val nextBest = maxOf(state.bestStreak, nextStreak)

        if (state.soundEnabled) {
            if (isCorrect) audioPlayback.playQuizCorrectTone() else audioPlayback.playQuizWrongTone()
        }

        _uiState.update {
            it.copy(
                selectedOption = option,
                isAnswerRevealed = true,
                scoreCount = nextScore,
                currentStreak = nextStreak,
                bestStreak = nextBest,
                confettiTrigger = if (isCorrect) it.confettiTrigger + 1 else it.confettiTrigger
            )
        }
        scheduleAdvanceToNextRound()
    }

    private fun scheduleAdvanceToNextRound() {
        viewModelScope.launch {
            delay(1300L)
            val s = _uiState.value
            if (s.stage != QuizStage.ACTIVE) return@launch
            if (s.currentRoundIndex + 1 < s.rounds.size) {
                _uiState.update {
                    it.copy(
                        currentRoundIndex = it.currentRoundIndex + 1,
                        secondsRemaining = it.difficulty.secondsPerRound,
                        isWaitingForImageRender = true,
                        imageFailedFallbackToHint = false,
                        selectedOption = null,
                        isAnswerRevealed = false
                    )
                }
                startImageSafetyTimeout()
            } else {
                val pct = if (s.rounds.isNotEmpty()) (s.scoreCount * 100) / s.rounds.size else 0
                learnGameRepository.recordQuizActivity(pct, s.difficulty.label)
                val remoteXp = enhancementsRepository.submitGameScore(
                    score = s.scoreCount,
                    total = s.rounds.size,
                    bestStreak = s.bestStreak,
                    difficulty = s.difficulty.label,
                    dialect = s.dialect
                )?.xpEarned ?: ((s.scoreCount * 20) + (s.bestStreak * 5))

                _uiState.update {
                    it.copy(
                        stage = QuizStage.SUMMARY,
                        xpEarned = remoteXp,
                        confettiTrigger = if (pct >= 60) it.confettiTrigger + 1 else it.confettiTrigger
                    )
                }
                loadLeaderboard()
            }
        }
    }

    fun exitToLobby() {
        timerJob?.cancel()
        safetyTimeoutJob?.cancel()
        _uiState.update {
            it.copy(stage = QuizStage.LOBBY, isWaitingForImageRender = true, isAnswerRevealed = false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        safetyTimeoutJob?.cancel()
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
            return GameViewModel(
                learnGameRepository,
                translationRepository,
                prefsRepository,
                enhancementsRepository,
                audioPlayback
            ) as T
        }
    }
}
