package com.example.data.remote

import com.example.data.model.ApiErrorDetails
import com.example.data.model.ApiResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import retrofit2.Response
import java.io.IOException

object ApiErrorParser {
    private val moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    fun parse(statusCode: Int, rawErrorBody: String?): ApiErrorDetails {
        if (rawErrorBody.isNullOrBlank()) {
            return ApiErrorDetails(
                statusCode = statusCode,
                message = defaultMessageForCode(statusCode)
            )
        }
        return try {
            val map = mapAdapter.fromJson(rawErrorBody)
            val baseMessage = (map?.get("error") as? String)?.takeIf { it.isNotBlank() }
                ?: (map?.get("message") as? String)?.takeIf { it.isNotBlank() }
                ?: defaultMessageForCode(statusCode)

            val fieldErrors = mutableMapOf<String, String>()
            val issues = map?.get("issues") as? List<*>
            issues?.forEach { item ->
                val issue = item as? Map<*, *> ?: return@forEach
                val msg = (issue["message"] as? String)?.takeIf { it.isNotBlank() } ?: return@forEach
                val fieldKey = extractFieldKey(issue)
                if (!fieldKey.isNullOrBlank() && !fieldErrors.containsKey(fieldKey)) {
                    fieldErrors[fieldKey] = msg
                }
            }

            ApiErrorDetails(
                statusCode = statusCode,
                message = baseMessage,
                fieldErrors = fieldErrors
            )
        } catch (_: Throwable) {
            ApiErrorDetails(
                statusCode = statusCode,
                message = defaultMessageForCode(statusCode)
            )
        }
    }

    private fun extractFieldKey(issue: Map<*, *>): String? {
        val directField = (issue["field"] as? String)?.takeIf { it.isNotBlank() }
        if (directField != null) return normalizeFieldName(directField)

        val pathVal = issue["path"]
        when (pathVal) {
            is List<*> -> {
                val last = pathVal.lastOrNull()?.toString()?.takeIf { it.isNotBlank() }
                if (last != null) return normalizeFieldName(last)
            }
            is String -> {
                if (pathVal.isNotBlank()) return normalizeFieldName(pathVal)
            }
        }
        return null
    }

    private fun normalizeFieldName(raw: String): String = when (raw.lowercase()) {
        "email" -> "email"
        "password" -> "password"
        "displayname", "display_name", "name" -> "displayName"
        "currentpassword", "current_password" -> "currentPassword"
        "newpassword", "new_password" -> "newPassword"
        else -> raw
    }

    private fun defaultMessageForCode(code: Int): String = when (code) {
        400, 422 -> "Please check the highlighted fields and try again."
        401 -> "Your session has expired. Please sign in again."
        403 -> "You do not have permission to perform this action."
        404 -> "The requested resource was not found."
        409 -> "An account with this email already exists."
        429 -> "Too many requests. Please wait a moment and try again."
        in 500..599 -> "Server temporarily unavailable. Please try again shortly."
        else -> "Request failed ($code). Please try again."
    }
}

suspend inline fun <reified T> safeApiCall(crossinline call: suspend () -> Response<T>): ApiResult<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            when {
                body != null -> ApiResult.Success(body)
                T::class == Unit::class -> {
                    @Suppress("UNCHECKED_CAST")
                    ApiResult.Success(Unit as T)
                }
                else -> ApiResult.Error(
                    ApiErrorDetails(
                        statusCode = response.code(),
                        message = "Empty response body from server."
                    )
                )
            }
        } else {
            val rawError = response.errorBody()?.string()
            ApiResult.Error(ApiErrorParser.parse(response.code(), rawError))
        }
    } catch (e: IOException) {
        ApiResult.Error(
            ApiErrorDetails(
                statusCode = -1,
                message = "Unable to reach Eldorax servers. Check your internet connection."
            )
        )
    } catch (e: Throwable) {
        ApiResult.Error(
            ApiErrorDetails(
                statusCode = -1,
                message = e.message ?: "Unexpected error occurred."
            )
        )
    }
}
