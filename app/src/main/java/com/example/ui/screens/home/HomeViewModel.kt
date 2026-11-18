package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalActivityEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.*
import com.example.data.repository.EnhancementsRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SessionRepository
import com.example.media.AudioPlaybackManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class HomeUiState(
    val firstName: String = "Friend",
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaUiId: String = "amara",
    val sessionsCount: Int = 0,
    val turnsCount: Int = 0,
    val practicedCount: Int = 0,
    val weeklyChart: List<Pair<String, Int>> = listOf(
        "Mon" to 0, "Tue" to 0, "Wed" to 0, "Thu" to 0, "Fri" to 0, "Sat" to 0, "Sun" to 0
    ),
    val recentSessions: List<BridgeSessionDto> = emptyList(),
    val achievements: AchievementsResponse? = null,
    val dailySign: DailySignResponse? = null,
    val scenarios: List<ScenarioDto> = EnhancementsRepository.defaultCuratedScenarios(),
    val isAchievementsOpen: Boolean = false,
    val isEmergencySosOpen: Boolean = false,
    val notificationsMarkedRead: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val profileRepository: ProfileRepository,
    private val sessionRepository: SessionRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val enhancementsRepository: EnhancementsRepository,
    private val audioPlayback: AudioPlaybackManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val remoteStatsFlow = MutableStateFlow<MeStatsResponse?>(null)
    private val remoteSessionsFlow = MutableStateFlow<List<BridgeSessionDto>>(emptyList())

    init {
        observeCombinedData()
        refresh()
    }

    private fun observeCombinedData() {
        viewModelScope.launch {
            combine(
                prefsRepository.preferencesFlow,
                profileRepository.localActivitiesFlow,
                remoteStatsFlow,
                remoteSessionsFlow
            ) { prefs, localActivities, stats, sessions ->
                val first = prefs.displayName.trim().split(" ").firstOrNull()?.takeIf { it.isNotBlank() } ?: "Friend"
                val serverSessions = stats?.sessions ?: sessions.size
                val serverTurns = stats?.turns ?: 0
                val practiced = localActivities.size + (stats?.recentSessions?.count { (it.turnCount ?: 0) > 0 } ?: 0)
                val chart = buildWeeklySeries(stats?.recentSessions.orEmpty(), sessions, localActivities)

                Triple(
                    Triple(first, prefs.dialect, prefs.personaIdUi),
                    Triple(serverSessions, serverTurns, practiced),
                    Triple(chart, sessions, localActivities.size to prefs.notificationsMarkedRead)
                )
            }.collect { (profile, kpis, extra) ->
                val (first, dialect, personaUi) = profile
                val (chart, sessions, actAndNotif) = extra
                val (localActCount, notifRead) = actAndNotif
                _uiState.update {
                    it.copy(
                        firstName = first,
                        dialect = dialect,
                        personaUiId = personaUi,
                        sessionsCount = kpis.first,
                        turnsCount = kpis.second,
                        practicedCount = kpis.third,
                        weeklyChart = chart,
                        recentSessions = sessions.take(4),
                        notificationsMarkedRead = notifRead
                    )
                }
                val ach = enhancementsRepository.getAchievements(
                    localActivityCount = localActCount,
                    serverSessionsCount = kpis.first,
                    serverTurnsCount = kpis.second
                )
                _uiState.update { it.copy(achievements = ach) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            profileRepository.fetchMe()
            when (val statsRes = profileRepository.fetchStats()) {
                is ApiResult.Success -> remoteStatsFlow.value = statsRes.data
                is ApiResult.Error -> _uiState.update { it.copy(errorMessage = statsRes.details.message) }
            }
            when (val sessRes = sessionRepository.getSessions(limit = 20, offset = 0)) {
                is ApiResult.Success -> remoteSessionsFlow.value = sessRes.data.data
                is ApiResult.Error -> Unit
            }
            val dialect = _uiState.value.dialect
            val persona = _uiState.value.personaUiId
            val daily = enhancementsRepository.getDailySign(dialect, persona)
            val scenarios = enhancementsRepository.getScenarios(dialect)
            _uiState.update {
                it.copy(
                    dailySign = daily,
                    scenarios = scenarios,
                    isLoading = false,
                    isRefreshing = false
                )
            }
        }
    }

    fun setAchievementsOpen(open: Boolean) {
        _uiState.update { it.copy(isAchievementsOpen = open) }
    }

    fun setEmergencySosOpen(open: Boolean) {
        _uiState.update { it.copy(isEmergencySosOpen = open) }
    }

    fun speakEmergencyPhrase(text: String) {
        audioPlayback.speakWithSystemTts(text)
    }

    fun markAllNotificationsRead() {
        _uiState.update { it.copy(notificationsMarkedRead = true) }
        viewModelScope.launch {
            prefsRepository.setNotificationsMarkedRead(true)
        }
    }

    private fun buildWeeklySeries(
        recentStatsSessions: List<RecentSessionDto>,
        sessions: List<BridgeSessionDto>,
        localActivities: List<LocalActivityEntity>
    ): List<Pair<String, Int>> {
        val counts = IntArray(7) { 0 }
        val isoParsers = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss"
        ).map { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        }

        fun parseTimestamp(raw: String?): Long? {
            if (raw.isNullOrBlank()) return null
            for (fmt in isoParsers) {
                runCatching { return fmt.parse(raw)?.time }
            }
            return null
        }

        fun incrementDay(timeMs: Long, weight: Int = 1) {
            val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
            val idx = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            counts[idx] += weight
        }

        val seenIds = mutableSetOf<String>()
        recentStatsSessions.forEach { s ->
            seenIds.add(s.id)
            parseTimestamp(s.createdAt)?.let { incrementDay(it, (s.turnCount ?: 1).coerceAtLeast(1)) }
        }
        sessions.forEach { s ->
            if (seenIds.add(s.id)) {
                parseTimestamp(s.createdAt)?.let { incrementDay(it, 1) }
            }
        }
        localActivities.forEach { act ->
            incrementDay(act.timestampMs, 1)
        }

        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return labels.mapIndexed { i, label -> label to counts[i] }
    }

    class Factory(
        private val profileRepository: ProfileRepository,
        private val sessionRepository: SessionRepository,
        private val prefsRepository: UserPreferencesRepository,
        private val enhancementsRepository: EnhancementsRepository,
        private val audioPlayback: AudioPlaybackManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                profileRepository,
                sessionRepository,
                prefsRepository,
                enhancementsRepository,
                audioPlayback
            ) as T
        }
    }
}
