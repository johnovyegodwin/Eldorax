package com.example.data

import android.app.Application
import com.example.data.local.EldoraxDatabase
import com.example.data.local.SecureTokenStorage
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.ApiClientFactory
import com.example.data.repository.*
import com.example.media.AudioPlaybackManager
import com.example.media.WavAudioRecorder
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val tokenStorage = SecureTokenStorage(application)
    val prefsRepository = UserPreferencesRepository(application)
    val database = EldoraxDatabase.getInstance(application)

    val moshi = ApiClientFactory.createMoshi()
    val okHttpClient = ApiClientFactory.createOkHttpClient(tokenStorage)
    val apiService = ApiClientFactory.createApiService(okHttpClient, moshi)

    private val plainHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    val authRepository = AuthRepository(
        context = application,
        api = apiService,
        tokenStorage = tokenStorage,
        prefsRepo = prefsRepository,
        database = database
    )

    val profileRepository = ProfileRepository(
        api = apiService,
        prefsRepo = prefsRepository,
        tokenStorage = tokenStorage,
        database = database
    )

    val translationRepository = TranslationRepository(
        context = application,
        api = apiService,
        database = database,
        plainHttpClient = plainHttpClient
    )

    val sessionRepository = SessionRepository(api = apiService)

    val learnGameRepository = LearnGameRepository(
        api = apiService,
        database = database
    )

    val enhancementsRepository = EnhancementsRepository(
        api = apiService,
        database = database
    )

    val wavAudioRecorder = WavAudioRecorder()
    val audioPlaybackManager = AudioPlaybackManager(application)
}
