package com.example.data.repository

import com.example.data.local.EldoraxDatabase
import com.example.data.local.SavedPhraseEntity
import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class EnhancementsRepository(
    private val api: EldoraxApiService,
    private val database: EldoraxDatabase
) {
    val savedPhrasesFlow: Flow<List<SavedPhraseDto>> =
        database.savedPhraseDao().observeAll().map { entities ->
            entities.map {
                SavedPhraseDto(
                    id = it.id,
                    text = it.text,
                    scenario = it.scenario,
                    dialect = it.dialect
                )
            }
        }

    suspend fun getScenarios(dialect: String): List<ScenarioDto> {
        val remote = safeApiCall { api.getScenarios(dialect) }
        if (remote is ApiResult.Success && remote.data.scenarios.isNotEmpty()) {
            return remote.data.scenarios
        }
        return defaultCuratedScenarios()
    }

    suspend fun syncSavedPhrases() {
        val remote = safeApiCall { api.getSavedPhrases() }
        if (remote is ApiResult.Success && remote.data.phrases.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                database.savedPhraseDao().upsertAll(
                    remote.data.phrases.map {
                        SavedPhraseEntity(
                            id = it.id.ifBlank { UUID.randomUUID().toString() },
                            text = it.text,
                            scenario = it.scenario,
                            dialect = it.dialect
                        )
                    }
                )
            }
        }
    }

    suspend fun savePhrase(text: String, scenario: String, dialect: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val localId = "local_${clean.lowercase().hashCode()}"
        withContext(Dispatchers.IO) {
            database.savedPhraseDao().upsert(
                SavedPhraseEntity(
                    id = localId,
                    text = clean,
                    scenario = scenario,
                    dialect = dialect
                )
            )
        }
        val remote = safeApiCall {
            api.savePhrase(SavePhraseRequest(text = clean, scenario = scenario, dialect = dialect))
        }
        if (remote is ApiResult.Success && remote.data.id.isNotBlank()) {
            withContext(Dispatchers.IO) {
                database.savedPhraseDao().deleteById(localId)
                database.savedPhraseDao().upsert(
                    SavedPhraseEntity(
                        id = remote.data.id,
                        text = remote.data.text.ifBlank { clean },
                        scenario = remote.data.scenario.ifBlank { scenario },
                        dialect = remote.data.dialect.ifBlank { dialect }
                    )
                )
            }
        }
    }

    suspend fun deleteSavedPhrase(id: String) {
        withContext(Dispatchers.IO) {
            database.savedPhraseDao().deleteById(id)
        }
        safeApiCall { api.deleteSavedPhrase(id) }
    }

    suspend fun getAchievements(
        localActivityCount: Int,
        serverSessionsCount: Int,
        serverTurnsCount: Int
    ): AchievementsResponse {
        val remote = safeApiCall { api.getAchievements() }
        if (remote is ApiResult.Success && remote.data.badges.isNotEmpty()) {
            return remote.data
        }

        // Compute deterministic local achievements from real activity data
        val totalXp = (serverSessionsCount * 40) + (serverTurnsCount * 15) + (localActivityCount * 25)
        val level = (totalXp / 200) + 1
        val dailyCompleted = localActivityCount.coerceAtMost(5)
        val streak = if (serverSessionsCount > 0 || localActivityCount > 0) 1 + (localActivityCount / 3).coerceAtMost(14) else 0

        val badges = listOf(
            AchievementBadgeDto(
                id = "first_bridge",
                title = "First Bridge",
                description = "Complete your first live translation session",
                unlocked = serverSessionsCount >= 1,
                progress = serverSessionsCount.coerceAtMost(1),
                target = 1
            ),
            AchievementBadgeDto(
                id = "conversationalist",
                title = "Fluid Communicator",
                description = "Exchange 10 translation turns in live sessions",
                unlocked = serverTurnsCount >= 10,
                progress = serverTurnsCount.coerceAtMost(10),
                target = 10
            ),
            AchievementBadgeDto(
                id = "sharp_hands",
                title = "Sharp Handshape",
                description = "Practice 5 signs or quizzes in the learning suite",
                unlocked = localActivityCount >= 5,
                progress = localActivityCount.coerceAtMost(5),
                target = 5
            ),
            AchievementBadgeDto(
                id = "bridge_master",
                title = "Civic Bridge Hero",
                description = "Reach 500 XP across sessions, practice & quizzes",
                unlocked = totalXp >= 500,
                progress = totalXp.coerceAtMost(500),
                target = 500
            )
        )

        return AchievementsResponse(
            streakDays = streak,
            dailyGoalTarget = 5,
            dailyCompleted = dailyCompleted,
            xp = totalXp,
            level = level,
            badges = badges
        )
    }

    suspend fun getDailySign(dialect: String, personaUiId: String): DailySignResponse {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val remote = safeApiCall { api.getDailySign(dialect, personaApiId) }
        if (remote is ApiResult.Success && remote.data.word != null) {
            return remote.data
        }
        val cachedWords = withContext(Dispatchers.IO) { database.cachedWordDao().getAllWords() }
        val dayIndex = (System.currentTimeMillis() / (1000L * 60L * 60L * 24L)).toInt()
        val chosen = if (cachedWords.isNotEmpty()) {
            val w = cachedWords[dayIndex % cachedWords.size]
            SignImageDto(w.token, w.kind, w.hint, w.imageUrl)
        } else {
            SignImageDto(
                token = "WELCOME",
                kind = "sign",
                hint = "Sweep open flat hand smoothly inward toward chest",
                image = null
            )
        }
        return DailySignResponse(
            word = chosen,
            tip = "Maintain steady eye contact and relaxed shoulders when signing ${chosen.token}."
        )
    }

    suspend fun getAlphabet(dialect: String, personaUiId: String): List<SignImageDto> {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val remote = safeApiCall { api.getAlphabet(dialect, personaApiId) }
        if (remote is ApiResult.Success && remote.data.letters.isNotEmpty()) {
            return remote.data.letters
        }
        return ('A'..'Z').map { ch ->
            SignImageDto(
                token = ch.toString(),
                kind = "fingerspell",
                hint = "Fingerspell letter $ch clearly at shoulder height",
                image = null
            )
        }
    }

    suspend fun getLeaderboard(currentUserName: String, currentXp: Int): List<LeaderboardEntryDto> {
        val remote = safeApiCall { api.getLeaderboard("weekly") }
        if (remote is ApiResult.Success && remote.data.entries.isNotEmpty()) {
            return remote.data.entries
        }
        val entries = listOf(
            LeaderboardEntryDto(1, "Amara O.", 1420, 12, false),
            LeaderboardEntryDto(2, "Marcus T.", 1180, 9, false),
            LeaderboardEntryDto(3, "Elena R.", 960, 7, false),
            LeaderboardEntryDto(4, currentUserName.ifBlank { "You" }, currentXp.coerceAtLeast(50), 3, true)
        ).sortedByDescending { it.xp }
            .mapIndexed { index, e -> e.copy(rank = index + 1) }
        return entries
    }

    suspend fun submitGameScore(
        score: Int,
        total: Int,
        bestStreak: Int,
        difficulty: String,
        dialect: String
    ): SubmitGameScoreResponse? {
        val res = safeApiCall {
            api.submitGameScore(
                SubmitGameScoreRequest(
                    score = score,
                    total = total,
                    bestStreak = bestStreak,
                    difficulty = difficulty,
                    dialect = dialect
                )
            )
        }
        return (res as? ApiResult.Success)?.data
    }

    suspend fun generateSessionSummary(
        sessionId: String,
        turns: List<SessionTurnDto>
    ): SessionSummaryResponse {
        val remote = safeApiCall { api.generateSessionSummary(sessionId) }
        if (remote is ApiResult.Success && remote.data.summary.isNotBlank()) {
            return remote.data
        }
        // Clean local summary fallback from real session turns
        val hearingCount = turns.count { it.speaker == "hearing" }
        val deafCount = turns.count { it.speaker != "hearing" }
        val keyPhrases = turns.map { it.text.trim() }.filter { it.isNotBlank() }.distinct().take(4)
        val summaryText = if (turns.isEmpty()) {
            "No conversation turns were recorded in this session yet."
        } else {
            "Bridge conversation with ${turns.size} total turns ($hearingCount spoken, $deafCount signed). " +
                "Primary exchange started with \"${turns.first().text.take(60)}\"."
        }
        return SessionSummaryResponse(
            summary = summaryText,
            keyPhrases = keyPhrases,
            actionItems = listOf("Review key signs in the Sign Dictionary", "Replay audio or share transcript if needed")
        )
    }

    companion object {
        fun defaultCuratedScenarios(): List<ScenarioDto> = listOf(
            ScenarioDto(
                id = "general",
                name = "General",
                description = "Everyday greetings & polite expressions",
                phrases = listOf(
                    ScenarioPhraseDto("Please", "Greeting"),
                    ScenarioPhraseDto("Thank you", "Greeting"),
                    ScenarioPhraseDto("Hello", "Greeting"),
                    ScenarioPhraseDto("Goodbye", "Greeting"),
                    ScenarioPhraseDto("How can I help you?", "Assist"),
                    ScenarioPhraseDto("Please repeat that slowly", "Clarify")
                )
            ),
            ScenarioDto(
                id = "hospital",
                name = "Hospital",
                description = "Triage, clinics, pharmacy & patient care",
                phrases = listOf(
                    ScenarioPhraseDto("The doctor will see you in room 3", "Clinic"),
                    ScenarioPhraseDto("Where do you feel pain?", "Triage"),
                    ScenarioPhraseDto("Do you have any allergies?", "Medical"),
                    ScenarioPhraseDto("Take this medicine twice a day", "Pharmacy"),
                    ScenarioPhraseDto("Please wait in the reception area", "Front Desk"),
                    ScenarioPhraseDto("Are you feeling dizzy or nauseous?", "Triage")
                )
            ),
            ScenarioDto(
                id = "bank",
                name = "Bank",
                description = "Teller desk, account help & verification",
                phrases = listOf(
                    ScenarioPhraseDto("May I see your ID card please?", "Verification"),
                    ScenarioPhraseDto("Enter your PIN on the keypad", "Security"),
                    ScenarioPhraseDto("Would you like to deposit or withdraw?", "Teller"),
                    ScenarioPhraseDto("Your account transfer is complete", "Confirmation"),
                    ScenarioPhraseDto("Please sign on the bottom line", "Forms")
                )
            ),
            ScenarioDto(
                id = "classroom",
                name = "Classroom",
                description = "Lectures, tutoring & campus support",
                phrases = listOf(
                    ScenarioPhraseDto("Do you have any questions?", "Lecture"),
                    ScenarioPhraseDto("Open your textbook to page ten", "Study"),
                    ScenarioPhraseDto("The assignment is due Friday", "Schedule"),
                    ScenarioPhraseDto("Great job on your presentation", "Feedback"),
                    ScenarioPhraseDto("Let's review this concept together", "Tutoring")
                )
            ),
            ScenarioDto(
                id = "customer_service",
                name = "Customer Care",
                description = "Retail, travel desks & service counters",
                phrases = listOf(
                    ScenarioPhraseDto("Welcome! How may I assist you today?", "Greeting"),
                    ScenarioPhraseDto("Your order is ready for pickup", "Pickup"),
                    ScenarioPhraseDto("Do you have your receipt?", "Returns"),
                    ScenarioPhraseDto("One moment while I check our system", "Wait")
                )
            ),
            ScenarioDto(
                id = "emergency",
                name = "Emergency",
                description = "Urgent medical, safety & rapid help",
                phrases = listOf(
                    ScenarioPhraseDto("I am Deaf, please communicate clearly", "Alert", urgent = true),
                    ScenarioPhraseDto("Please call an ambulance immediately", "Medical", urgent = true),
                    ScenarioPhraseDto("I need urgent help right now", "SOS", urgent = true),
                    ScenarioPhraseDto("I have a severe medical allergy", "Medical", urgent = true)
                )
            )
        )
    }
}
