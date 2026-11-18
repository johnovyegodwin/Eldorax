package com.example.data.remote

import com.example.data.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface EldoraxApiService {

    // --- Auth ---
    @Headers("No-Auth: true")
    @POST("auth/signup")
    suspend fun signup(@Body body: SignupRequest): Response<AuthResponse>

    @Headers("No-Auth: true")
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @Headers("No-Auth: true")
    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<AuthResponse>

    @POST("auth/logout")
    suspend fun logout(@Body body: LogoutRequest): Response<Unit>

    @Headers("No-Auth: true")
    @POST("auth/password-reset")
    suspend fun passwordReset(@Body body: PasswordResetRequest): Response<Unit>

    // --- Profile & Dashboard ---
    @GET("me")
    suspend fun getMe(): Response<MeResponse>

    @PATCH("me")
    suspend fun patchMe(@Body body: PatchMeRequest): Response<Unit>

    @GET("me/stats")
    suspend fun getMeStats(): Response<MeStatsResponse>

    @POST("me/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<Unit>

    @DELETE("me")
    suspend fun deleteAccount(): Response<Unit>

    // --- Translation ---
    @POST("translate/text-to-sign")
    suspend fun textToSign(@Body body: TextToSignRequest): Response<TextToSignResponse>

    @GET("signs")
    suspend fun bulkSigns(
        @Query("tokens") tokens: String,
        @Query("dialect") dialect: String,
        @Query("personaId") personaId: String,
        @Query("limit") limit: Int = 24
    ): Response<BulkSignsResponse>

    @POST("signs/image")
    suspend fun generateSignImage(@Body body: SignImageRequest): Response<SignImageResponse>

    @POST("signs/portrait")
    suspend fun getSignPortrait(@Body body: SignPortraitRequest): Response<SignImageResponse>

    @POST("translate/speech-to-text")
    suspend fun speechToText(@Body body: SpeechToTextRequest): Response<SpeechToTextResponse>

    @POST("translate/sign-to-text")
    suspend fun signToText(@Body body: SignToTextRequest): Response<SignToTextResponse>

    @POST("translate/text-to-speech")
    suspend fun textToSpeech(@Body body: TextToSpeechRequest): Response<TextToSpeechResponse>

    // --- Sessions ---
    @GET("sessions")
    suspend fun getSessions(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Response<SessionsListResponse>

    @POST("sessions")
    suspend fun createSession(@Body body: CreateSessionRequest): Response<BridgeSessionDto>

    @GET("sessions/{id}")
    suspend fun getSessionDetail(@Path("id") id: String): Response<SessionDetailResponse>

    @POST("sessions/{id}/turns")
    suspend fun addSessionTurn(
        @Path("id") id: String,
        @Body body: CreateTurnRequest
    ): Response<SessionTurnDto>

    @DELETE("sessions/{id}")
    suspend fun deleteSession(@Path("id") id: String): Response<Unit>

    // --- Learn & Game ---
    @GET("learn/words")
    suspend fun getLearnWords(
        @Query("q") query: String = "",
        @Query("dialect") dialect: String,
        @Query("personaId") personaId: String,
        @Query("limit") limit: Int = 60
    ): Response<LearnWordsResponse>

    @POST("signs/poses")
    suspend fun getSignPoses(@Body body: SignPoseRequest): Response<SignPosesResponse>

    @GET("game/rounds")
    suspend fun getGameRounds(
        @Query("count") count: Int = 5,
        @Query("dialect") dialect: String,
        @Query("personaId") personaId: String
    ): Response<GameRoundsResponse>

    // --- Extended Assumed Endpoints ---
    @GET("scenarios")
    suspend fun getScenarios(
        @Query("dialect") dialect: String
    ): Response<ScenariosResponse>

    @GET("phrases/saved")
    suspend fun getSavedPhrases(): Response<SavedPhrasesResponse>

    @POST("phrases/saved")
    suspend fun savePhrase(@Body body: SavePhraseRequest): Response<SavedPhraseDto>

    @DELETE("phrases/saved/{id}")
    suspend fun deleteSavedPhrase(@Path("id") id: String): Response<Unit>

    @GET("me/achievements")
    suspend fun getAchievements(): Response<AchievementsResponse>

    @GET("learn/daily")
    suspend fun getDailySign(
        @Query("dialect") dialect: String,
        @Query("personaId") personaId: String
    ): Response<DailySignResponse>

    @GET("learn/alphabet")
    suspend fun getAlphabet(
        @Query("dialect") dialect: String,
        @Query("personaId") personaId: String
    ): Response<AlphabetResponse>

    @GET("game/leaderboard")
    suspend fun getLeaderboard(
        @Query("period") period: String = "weekly"
    ): Response<LeaderboardResponse>

    @POST("game/score")
    suspend fun submitGameScore(@Body body: SubmitGameScoreRequest): Response<SubmitGameScoreResponse>

    @POST("sessions/{id}/summary")
    suspend fun generateSessionSummary(@Path("id") id: String): Response<SessionSummaryResponse>
}
