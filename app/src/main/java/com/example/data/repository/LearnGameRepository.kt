package com.example.data.repository

import com.example.data.local.CachedWordEntity
import com.example.data.local.EldoraxDatabase
import com.example.data.local.LocalActivityEntity
import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LearnWordsLoadResult(
    val words: List<SignImageDto>,
    val isFromOfflineCache: Boolean
)

class LearnGameRepository(
    private val api: EldoraxApiService,
    private val database: EldoraxDatabase
) {
    suspend fun getLearnWords(
        query: String,
        dialect: String,
        personaUiId: String
    ): ApiResult<LearnWordsLoadResult> {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val result = safeApiCall {
            api.getLearnWords(
                query = query.trim(),
                dialect = dialect,
                personaId = personaApiId,
                limit = 60
            )
        }
        return when (result) {
            is ApiResult.Success -> {
                val words = result.data.words
                withContext(Dispatchers.IO) {
                    val entities = words.map { w ->
                        CachedWordEntity(
                            wordKey = "${w.token.uppercase()}|$personaApiId|$dialect",
                            token = w.token,
                            kind = w.kind,
                            hint = w.hint,
                            dialect = dialect,
                            personaId = personaApiId,
                            imageUrl = w.image
                        )
                    }
                    if (entities.isNotEmpty()) {
                        database.cachedWordDao().upsertAll(entities)
                    }
                }
                ApiResult.Success(LearnWordsLoadResult(words = words, isFromOfflineCache = false))
            }
            is ApiResult.Error -> {
                val cached = withContext(Dispatchers.IO) {
                    val specific = database.cachedWordDao().searchWords(dialect, personaApiId, query.trim())
                    if (specific.isNotEmpty()) specific else database.cachedWordDao().getAllWords().filter {
                        query.isBlank() ||
                            it.token.contains(query.trim(), ignoreCase = true) ||
                            (it.hint?.contains(query.trim(), ignoreCase = true) == true)
                    }
                }
                if (cached.isNotEmpty()) {
                    ApiResult.Success(
                        LearnWordsLoadResult(
                            words = cached.map {
                                SignImageDto(
                                    token = it.token,
                                    kind = it.kind,
                                    hint = it.hint,
                                    image = it.imageUrl
                                )
                            },
                            isFromOfflineCache = true
                        )
                    )
                } else {
                    result
                }
            }
        }
    }

    suspend fun getSignPoses(
        token: String,
        kind: String,
        dialect: String
    ): ApiResult<List<SignPoseDto>> {
        val res = safeApiCall {
            api.getSignPoses(
                SignPoseRequest(
                    steps = listOf(PoseStepInput(token = token, kind = kind)),
                    dialect = dialect
                )
            )
        }
        return when (res) {
            is ApiResult.Success -> ApiResult.Success(res.data.poses)
            is ApiResult.Error -> res
        }
    }

    suspend fun getGameRounds(
        count: Int = 5,
        dialect: String,
        personaUiId: String
    ): ApiResult<List<GameRoundDto>> {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val res = safeApiCall {
            api.getGameRounds(count = count, dialect = dialect, personaId = personaApiId)
        }
        return when (res) {
            is ApiResult.Success -> ApiResult.Success(res.data.rounds)
            is ApiResult.Error -> res
        }
    }

    suspend fun recordPracticeActivity(wordToken: String, scorePercent: Int) {
        withContext(Dispatchers.IO) {
            database.localActivityDao().insert(
                LocalActivityEntity(
                    activityType = "practice",
                    label = wordToken,
                    scorePercent = scorePercent
                )
            )
        }
    }

    suspend fun recordQuizActivity(scorePercent: Int, difficulty: String) {
        withContext(Dispatchers.IO) {
            database.localActivityDao().insert(
                LocalActivityEntity(
                    activityType = "quiz",
                    label = difficulty,
                    scorePercent = scorePercent
                )
            )
        }
    }
}
