package com.example.data.remote

import com.example.data.local.SecureTokenStorage
import com.example.data.model.EldoraxConstants
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import org.json.JSONObject

class AuthHeadersInterceptor(
    private val tokenStorage: SecureTokenStorage
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val isNoAuth = original.header("No-Auth") == "true"

        val builder = original.newBuilder()
            .removeHeader("No-Auth")
            .header("Accept", "application/json")

        val method = original.method.uppercase()
        if (method == "POST" || method == "PATCH" || method == "PUT") {
            builder.header("Content-Type", "application/json")
        }

        if (!isNoAuth) {
            val token = tokenStorage.getAccessToken()
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
        }

        return chain.proceed(builder.build())
    }
}

class TokenRefreshAuthenticator(
    private val tokenStorage: SecureTokenStorage,
    private val refreshClient: OkHttpClient
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Never attempt refresh on auth endpoints themselves or after a retry
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") ||
            path.endsWith("/auth/signup") ||
            path.endsWith("/auth/refresh") ||
            path.endsWith("/auth/password-reset")
        ) {
            return null
        }

        if (responseCount(response) >= 2) {
            return null
        }

        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        synchronized(lock) {
            val currentToken = tokenStorage.getAccessToken()
            // Another concurrent request already refreshed the token
            if (!currentToken.isNullOrBlank() && currentToken != failedToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshToken = tokenStorage.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                tokenStorage.clearTokens(expired = true)
                return null
            }

            val newTokens = performRefreshCall(refreshToken)
            if (newTokens == null) {
                tokenStorage.clearTokens(expired = true)
                return null
            }

            tokenStorage.saveSession(
                accessToken = newTokens.first,
                refreshToken = newTokens.second ?: refreshToken,
                userId = null,
                email = null
            )

            return response.request.newBuilder()
                .header("Authorization", "Bearer ${newTokens.first}")
                .build()
        }
    }

    private fun performRefreshCall(refreshToken: String): Pair<String, String?>? {
        return try {
            val payload = JSONObject().put("refreshToken", refreshToken).toString()
            val req = Request.Builder()
                .url("${EldoraxConstants.BASE_URL}auth/refresh")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .build()

            refreshClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bodyStr = resp.body?.string().orEmpty()
                if (bodyStr.isBlank()) return null
                val json = JSONObject(bodyStr)
                val sessionObj = json.optJSONObject("session")
                val access = sessionObj?.optString("accessToken")?.takeIf { it.isNotBlank() }
                    ?: json.optString("accessToken").takeIf { it.isNotBlank() }
                    ?: return null
                val newRefresh = sessionObj?.optString("refreshToken")?.takeIf { it.isNotBlank() }
                    ?: json.optString("refreshToken").takeIf { it.isNotBlank() }
                access to newRefresh
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
