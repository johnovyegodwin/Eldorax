package com.example.data.repository

import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall

class SessionRepository(
    private val api: EldoraxApiService
) {
    suspend fun getSessions(limit: Int = 20, offset: Int = 0): ApiResult<SessionsListResponse> {
        return safeApiCall { api.getSessions(limit = limit, offset = offset) }
    }

    suspend fun createSession(title: String = "Live Bridge Session", dialect: String): ApiResult<BridgeSessionDto> {
        return safeApiCall {
            api.createSession(CreateSessionRequest(title = title, dialect = dialect))
        }
    }

    suspend fun getSessionDetail(sessionId: String): ApiResult<SessionDetailResponse> {
        return safeApiCall { api.getSessionDetail(sessionId) }
    }

    suspend fun addTurn(
        sessionId: String,
        speaker: String,
        text: String,
        confidence: Double? = null
    ): ApiResult<SessionTurnDto> {
        return safeApiCall {
            api.addSessionTurn(
                id = sessionId,
                body = CreateTurnRequest(speaker = speaker, text = text, confidence = confidence)
            )
        }
    }

    suspend fun deleteSession(sessionId: String): ApiResult<Unit> {
        return safeApiCall { api.deleteSession(sessionId) }
    }
}
