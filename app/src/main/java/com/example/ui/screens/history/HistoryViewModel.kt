package com.example.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApiResult
import com.example.data.model.BridgeSessionDto
import com.example.data.model.SessionSummaryResponse
import com.example.data.model.SessionTurnDto
import com.example.data.repository.EnhancementsRepository
import com.example.data.repository.SessionRepository
import com.example.data.repository.TranslationRepository
import com.example.media.AudioPlaybackManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryListUiState(
    val sessions: List<BridgeSessionDto> = emptyList(),
    val total: Int = 0,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val pendingDeleteSession: BridgeSessionDto? = null,
    val errorMessage: String? = null
)

data class HistoryDetailUiState(
    val sessionId: String = "",
    val title: String = "Live Bridge Session",
    val dialect: String = "",
    val createdAt: String = "",
    val turns: List<SessionTurnDto> = emptyList(),
    val isLoading: Boolean = true,
    val playingTurnId: String? = null,
    val summaryState: SessionSummaryResponse? = null,
    val isGeneratingSummary: Boolean = false,
    val errorMessage: String? = null
)

class HistoryViewModel(
    private val sessionRepository: SessionRepository,
    private val translationRepository: TranslationRepository,
    private val enhancementsRepository: EnhancementsRepository,
    private val audioPlayback: AudioPlaybackManager
) : ViewModel() {

    private val _listState = MutableStateFlow(HistoryListUiState())
    val listState: StateFlow<HistoryListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow(HistoryDetailUiState())
    val detailState: StateFlow<HistoryDetailUiState> = _detailState.asStateFlow()

    private val pageSize = 20

    init {
        refreshSessions()
    }

    fun refreshSessions() {
        viewModelScope.launch {
            _listState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = sessionRepository.getSessions(limit = pageSize, offset = 0)) {
                is ApiResult.Success -> {
                    _listState.update {
                        it.copy(
                            sessions = res.data.data,
                            total = res.data.total,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _listState.update {
                        it.copy(isLoading = false, errorMessage = res.details.message)
                    }
                }
            }
        }
    }

    fun loadMoreSessions() {
        val state = _listState.value
        if (state.isLoadingMore || state.sessions.size >= state.total) return
        viewModelScope.launch {
            _listState.update { it.copy(isLoadingMore = true) }
            when (val res = sessionRepository.getSessions(limit = pageSize, offset = state.sessions.size)) {
                is ApiResult.Success -> {
                    _listState.update {
                        val combined = (it.sessions + res.data.data).distinctBy { s -> s.id }
                        it.copy(
                            sessions = combined,
                            total = res.data.total,
                            isLoadingMore = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _listState.update { it.copy(isLoadingMore = false) }
                }
            }
        }
    }

    fun askDeleteSession(session: BridgeSessionDto) {
        _listState.update { it.copy(pendingDeleteSession = session) }
    }

    fun dismissDeleteDialog() {
        _listState.update { it.copy(pendingDeleteSession = null) }
    }

    fun confirmDeleteSession() {
        val target = _listState.value.pendingDeleteSession ?: return
        _listState.update { it.copy(pendingDeleteSession = null) }
        viewModelScope.launch {
            when (sessionRepository.deleteSession(target.id)) {
                is ApiResult.Success -> {
                    _listState.update {
                        it.copy(
                            sessions = it.sessions.filterNot { s -> s.id == target.id },
                            total = (it.total - 1).coerceAtLeast(0)
                        )
                    }
                }
                is ApiResult.Error -> {
                    _listState.update { it.copy(errorMessage = "Could not delete session.") }
                }
            }
        }
    }

    fun loadSessionDetail(sessionId: String) {
        viewModelScope.launch {
            _detailState.update {
                HistoryDetailUiState(sessionId = sessionId, isLoading = true)
            }
            when (val res = sessionRepository.getSessionDetail(sessionId)) {
                is ApiResult.Success -> {
                    val d = res.data
                    val title = d.title ?: d.session?.title ?: "Live Bridge Session"
                    val dialect = d.dialect ?: d.session?.dialect.orEmpty()
                    val created = d.createdAt ?: d.session?.createdAt.orEmpty()
                    _detailState.update {
                        it.copy(
                            title = title,
                            dialect = dialect,
                            createdAt = created,
                            turns = d.turns,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update {
                        it.copy(isLoading = false, errorMessage = res.details.message)
                    }
                }
            }
        }
    }

    fun playTurnAudio(turn: SessionTurnDto) {
        if (turn.text.isBlank()) return
        _detailState.update { it.copy(playingTurnId = turn.id) }
        viewModelScope.launch {
            when (val res = translationRepository.textToSpeech(turn.text)) {
                is ApiResult.Success -> audioPlayback.playBase64AudioOrTts(res.data.audio, turn.text)
                is ApiResult.Error -> audioPlayback.speakWithSystemTts(turn.text)
            }
            _detailState.update { it.copy(playingTurnId = null) }
        }
    }

    fun generateSummary() {
        val current = _detailState.value
        if (current.isGeneratingSummary || current.sessionId.isBlank()) return
        _detailState.update { it.copy(isGeneratingSummary = true) }
        viewModelScope.launch {
            val summary = enhancementsRepository.generateSessionSummary(
                sessionId = current.sessionId,
                turns = current.turns
            )
            _detailState.update {
                it.copy(summaryState = summary, isGeneratingSummary = false)
            }
        }
    }

    fun buildShareTranscriptText(): String {
        val current = _detailState.value
        return buildString {
            appendLine("Eldorax Plus · ${current.title}")
            if (current.dialect.isNotBlank()) {
                appendLine("Dialect: ${current.dialect}")
            }
            if (current.createdAt.isNotBlank()) {
                appendLine("Date: ${current.createdAt.take(16).replace("T", " ")}")
            }
            appendLine()
            current.summaryState?.let { summary ->
                appendLine("Summary: ${summary.summary}")
                appendLine()
            }
            appendLine("Transcript:")
            current.turns.forEach { turn ->
                val who = if (turn.speaker == "hearing") "Hearing" else "Deaf Signer"
                appendLine("[$who] ${turn.text}")
            }
        }.trim()
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayback.stop()
    }

    class Factory(
        private val sessionRepository: SessionRepository,
        private val translationRepository: TranslationRepository,
        private val enhancementsRepository: EnhancementsRepository,
        private val audioPlayback: AudioPlaybackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(
                sessionRepository,
                translationRepository,
                enhancementsRepository,
                audioPlayback
            ) as T
        }
    }
}
