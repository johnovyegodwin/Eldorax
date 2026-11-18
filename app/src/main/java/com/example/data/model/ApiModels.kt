package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

object EldoraxConstants {
    const val BASE_URL = "https://eldorax.metaplus.llc/api/public/v1/"

    val SUPPORTED_DIALECTS = listOf(
        "Nigerian Sign Language",
        "American Sign Language",
        "British Sign Language",
        "Ghanaian Sign Language",
        "South African Sign Language"
    )

    data class PersonaOption(
        val uiId: String,
        val apiId: String,
        val displayName: String,
        val roleTitle: String,
        val accentHex: Long
    )

    val PERSONAS = listOf(
        PersonaOption("amara", "default", "Amara", "Lead NSL & ASL Signer", 0xFF38BDF8),
        PersonaOption("marcus", "marcus", "Marcus", "Hospital & Civic Bridge", 0xFF6366F1),
        PersonaOption("elena", "elena", "Elena", "Classroom & Bank Guide", 0xFF10B981)
    )

    fun normalizePersonaToUi(apiPersonaId: String?): String =
        when (apiPersonaId?.lowercase()) {
            null, "", "default", "amara" -> "amara"
            "marcus" -> "marcus"
            "elena" -> "elena"
            else -> apiPersonaId.lowercase()
        }

    fun personaUiToApi(uiPersonaId: String?): String =
        when (uiPersonaId?.lowercase()) {
            null, "", "amara", "default" -> "default"
            "marcus" -> "marcus"
            "elena" -> "elena"
            else -> uiPersonaId.lowercase()
        }

    fun dialectShortCode(dialect: String): String = when {
        dialect.contains("Nigerian", ignoreCase = true) -> "NSL"
        dialect.contains("American", ignoreCase = true) -> "ASL"
        dialect.contains("British", ignoreCase = true) -> "BSL"
        dialect.contains("Ghanaian", ignoreCase = true) -> "GSL"
        dialect.contains("South African", ignoreCase = true) -> "SASL"
        else -> dialect.take(4).uppercase()
    }
}

// --- Auth ---

@JsonClass(generateAdapter = true)
data class SignupRequest(
    val email: String,
    val password: String,
    val displayName: String
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshRequest(
    val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class LogoutRequest(
    val refreshToken: String? = null
)

@JsonClass(generateAdapter = true)
data class PasswordResetRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String? = null,
    val email: String? = null,
    @Json(name = "display_name") val displayNameSnake: String? = null,
    val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class SessionDto(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val expiresIn: Long? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val user: UserDto? = null,
    val session: SessionDto? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val message: String? = null
)

// --- Profile & Dashboard ---

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val dialect: String? = null,
    @Json(name = "persona_id") val personaId: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MeResponse(
    val id: String? = null,
    val email: String? = null,
    val profile: ProfileDto? = null,
    val roles: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class PatchMeRequest(
    val displayName: String? = null,
    val dialect: String? = null,
    val personaId: String? = null
)

@JsonClass(generateAdapter = true)
data class RecentSessionDto(
    val id: String = "",
    val title: String? = null,
    val dialect: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "turn_count") val turnCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class MeStatsResponse(
    val sessions: Int = 0,
    val turns: Int = 0,
    val recentSessions: List<RecentSessionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

// --- Translation ---

@JsonClass(generateAdapter = true)
data class TextToSignRequest(
    val text: String,
    val dialect: String,
    val context: String? = null
)

@JsonClass(generateAdapter = true)
data class GlossStepDto(
    val token: String = "",
    val kind: String = "sign",
    val hint: String? = null
)

@JsonClass(generateAdapter = true)
data class TextToSignResponse(
    val gloss: List<GlossStepDto> = emptyList(),
    val simplified: String? = null
)

@JsonClass(generateAdapter = true)
data class SignImageDto(
    val token: String = "",
    val kind: String = "sign",
    val hint: String? = null,
    val image: String? = null
)

@JsonClass(generateAdapter = true)
data class BulkSignsResponse(
    val images: List<SignImageDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SignImageRequest(
    val token: String,
    val kind: String = "sign",
    val hint: String? = null,
    val dialect: String,
    val personaId: String = "default"
)

@JsonClass(generateAdapter = true)
data class SignImageResponse(
    val image: String? = null,
    val cached: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SignPortraitRequest(
    val personaId: String = "default"
)

@JsonClass(generateAdapter = true)
data class SpeechToTextRequest(
    val audio: String,
    val mimeType: String = "audio/wav"
)

@JsonClass(generateAdapter = true)
data class SpeechToTextResponse(
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class SignToTextRequest(
    val frames: List<String>,
    val dialect: String,
    val context: String? = null
)

@JsonClass(generateAdapter = true)
data class SignToTextResponse(
    val text: String = "",
    val confidence: Double = 0.0,
    val observed: String? = null
)

@JsonClass(generateAdapter = true)
data class TextToSpeechRequest(
    val text: String,
    val voice: String = "alloy"
)

@JsonClass(generateAdapter = true)
data class TextToSpeechResponse(
    val audio: String = ""
)

// --- Sessions ---

@JsonClass(generateAdapter = true)
data class BridgeSessionDto(
    val id: String = "",
    @Json(name = "user_id") val userId: String? = null,
    val title: String? = null,
    val dialect: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SessionsListResponse(
    val data: List<BridgeSessionDto> = emptyList(),
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class CreateSessionRequest(
    val title: String = "Live Bridge Session",
    val dialect: String
)

@JsonClass(generateAdapter = true)
data class SessionTurnDto(
    val id: String = "",
    val speaker: String = "hearing",
    val text: String = "",
    val confidence: Double? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SessionDetailResponse(
    val id: String = "",
    val title: String? = null,
    val dialect: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    val session: BridgeSessionDto? = null,
    val turns: List<SessionTurnDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateTurnRequest(
    val speaker: String,
    val text: String,
    val confidence: Double? = null
)

// --- Learn & Game ---

@JsonClass(generateAdapter = true)
data class LearnWordsResponse(
    val words: List<SignImageDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PoseStepInput(
    val token: String,
    val kind: String = "sign"
)

@JsonClass(generateAdapter = true)
data class SignPoseRequest(
    val steps: List<PoseStepInput>,
    val dialect: String
)

@JsonClass(generateAdapter = true)
data class SignPoseDto(
    val token: String = "",
    val hands: String? = null,
    val shape: String? = null,
    val location: String? = null,
    val movement: String? = null,
    val face: String? = null
)

@JsonClass(generateAdapter = true)
data class SignPosesResponse(
    val poses: List<SignPoseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GameRoundImageDto(
    val token: String = "",
    val kind: String = "sign",
    val hint: String? = null,
    val image: String? = null
)

@JsonClass(generateAdapter = true)
data class GameRoundDto(
    val answer: String = "",
    val image: GameRoundImageDto? = null,
    val options: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GameRoundsResponse(
    val rounds: List<GameRoundDto> = emptyList()
)

// --- Extended Assumed Endpoints (Scenarios, Bookmarks, Streaks/Badges, Daily Sign, Leaderboard, Session AI Summary) ---

@JsonClass(generateAdapter = true)
data class ScenarioPhraseDto(
    val text: String = "",
    val category: String = "General",
    val urgent: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScenarioDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val phrases: List<ScenarioPhraseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ScenariosResponse(
    val scenarios: List<ScenarioDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SavedPhraseDto(
    val id: String = "",
    val text: String = "",
    val scenario: String = "General",
    val dialect: String = "",
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SavedPhrasesResponse(
    val phrases: List<SavedPhraseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SavePhraseRequest(
    val text: String,
    val scenario: String = "General",
    val dialect: String
)

@JsonClass(generateAdapter = true)
data class AchievementBadgeDto(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val unlocked: Boolean = false,
    val progress: Int = 0,
    val target: Int = 1
)

@JsonClass(generateAdapter = true)
data class AchievementsResponse(
    val streakDays: Int = 0,
    val dailyGoalTarget: Int = 5,
    val dailyCompleted: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    val badges: List<AchievementBadgeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailySignResponse(
    val word: SignImageDto? = null,
    val tip: String? = null
)

@JsonClass(generateAdapter = true)
data class AlphabetResponse(
    val letters: List<SignImageDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntryDto(
    val rank: Int = 1,
    val displayName: String = "",
    val xp: Int = 0,
    val streak: Int = 0,
    val isCurrentUser: Boolean = false
)

@JsonClass(generateAdapter = true)
data class LeaderboardResponse(
    val entries: List<LeaderboardEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SubmitGameScoreRequest(
    val score: Int,
    val total: Int,
    val bestStreak: Int,
    val difficulty: String,
    val dialect: String
)

@JsonClass(generateAdapter = true)
data class SubmitGameScoreResponse(
    val xpEarned: Int = 0,
    val totalXp: Int = 0
)

@JsonClass(generateAdapter = true)
data class SessionSummaryResponse(
    val summary: String = "",
    val keyPhrases: List<String> = emptyList(),
    val actionItems: List<String> = emptyList()
)

// --- Errors ---

data class ApiErrorDetails(
    val statusCode: Int,
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
)

class ApiException(
    val details: ApiErrorDetails
) : Exception(details.message)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val details: ApiErrorDetails) : ApiResult<Nothing>()
}
