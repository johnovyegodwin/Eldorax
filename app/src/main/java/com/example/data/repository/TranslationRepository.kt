package com.example.data.repository

import android.content.Context
import com.example.data.local.CachedSignEntity
import com.example.data.local.EldoraxDatabase
import com.example.data.model.*
import com.example.data.remote.EldoraxApiService
import com.example.data.remote.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

class TranslationRepository(
    private val context: Context,
    private val api: EldoraxApiService,
    private val database: EldoraxDatabase,
    private val plainHttpClient: OkHttpClient
) {
    private val cacheDir: File by lazy {
        File(context.filesDir, "sign_cache").apply { mkdirs() }
    }

    private fun cacheKey(token: String, personaApiId: String, dialect: String): String =
        "${token.trim().uppercase()}|$personaApiId|$dialect"

    suspend fun textToSign(text: String, dialect: String): ApiResult<TextToSignResponse> {
        return safeApiCall {
            api.textToSign(TextToSignRequest(text = text.trim(), dialect = dialect))
        }
    }

    suspend fun bulkLookupSigns(
        tokens: List<String>,
        dialect: String,
        personaUiId: String
    ): ApiResult<BulkSignsResponse> {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val joined = tokens.distinct().joinToString(",") { it.trim().uppercase() }
        val result = safeApiCall {
            api.bulkSigns(
                tokens = joined,
                dialect = dialect,
                personaId = personaApiId,
                limit = 24
            )
        }
        if (result is ApiResult.Success) {
            withContext(Dispatchers.IO) {
                val entities = result.data.images.mapNotNull { item ->
                    val url = item.image?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val key = cacheKey(item.token, personaApiId, dialect)
                    val existing = database.cachedSignDao().getByKey(key)
                    CachedSignEntity(
                        cacheKey = key,
                        token = item.token.uppercase(),
                        kind = item.kind,
                        hint = item.hint,
                        dialect = dialect,
                        personaId = personaApiId,
                        imageUrl = url,
                        localFilePath = existing?.localFilePath
                    )
                }
                if (entities.isNotEmpty()) {
                    database.cachedSignDao().upsertAll(entities)
                }
            }
        }
        return result
    }

    /**
     * Resolves a sign image URI (local file path if cached, otherwise remote URL downloaded & cached locally).
     * Falls back to POST /signs/portrait if /signs/image fails.
     */
    suspend fun getOrFetchSignImage(
        token: String,
        kind: String,
        hint: String?,
        dialect: String,
        personaUiId: String
    ): String? = withContext(Dispatchers.IO) {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val key = cacheKey(token, personaApiId, dialect)

        // 1. Check Room & disk cache
        val cached = database.cachedSignDao().getByKey(key)
        if (cached != null) {
            val localFile = cached.localFilePath?.let { File(it) }
            if (localFile != null && localFile.exists() && localFile.length() > 0L) {
                return@withContext localFile.absolutePath
            }
            if (cached.imageUrl.isNotBlank()) {
                val downloaded = downloadToCache(key, cached.imageUrl)
                if (downloaded != null) {
                    database.cachedSignDao().upsert(cached.copy(localFilePath = downloaded))
                    return@withContext downloaded
                }
                return@withContext cached.imageUrl
            }
        }

        // 2. Request sign image from /signs/image
        val signRes = safeApiCall {
            api.generateSignImage(
                SignImageRequest(
                    token = token,
                    kind = kind,
                    hint = hint,
                    dialect = dialect,
                    personaId = personaApiId
                )
            )
        }
        val imageUrl = when (signRes) {
            is ApiResult.Success -> signRes.data.image?.takeIf { it.isNotBlank() }
            is ApiResult.Error -> null
        } ?: run {
            // 3. Fallback to /signs/portrait
            val portraitRes = safeApiCall {
                api.getSignPortrait(SignPortraitRequest(personaId = personaApiId))
            }
            (portraitRes as? ApiResult.Success)?.data?.image?.takeIf { it.isNotBlank() }
        } ?: return@withContext null

        val localPath = downloadToCache(key, imageUrl)
        database.cachedSignDao().upsert(
            CachedSignEntity(
                cacheKey = key,
                token = token.uppercase(),
                kind = kind,
                hint = hint,
                dialect = dialect,
                personaId = personaApiId,
                imageUrl = imageUrl,
                localFilePath = localPath
            )
        )
        localPath ?: imageUrl
    }

    suspend fun cacheRemoteImageUrl(
        token: String,
        kind: String,
        hint: String?,
        dialect: String,
        personaUiId: String,
        imageUrl: String
    ): String? = withContext(Dispatchers.IO) {
        val personaApiId = EldoraxConstants.personaUiToApi(personaUiId)
        val key = cacheKey(token, personaApiId, dialect)
        val existing = database.cachedSignDao().getByKey(key)
        val existingFile = existing?.localFilePath?.let { File(it) }
        if (existingFile != null && existingFile.exists() && existingFile.length() > 0L) {
            return@withContext existingFile.absolutePath
        }
        val localPath = downloadToCache(key, imageUrl)
        database.cachedSignDao().upsert(
            CachedSignEntity(
                cacheKey = key,
                token = token.uppercase(),
                kind = kind,
                hint = hint,
                dialect = dialect,
                personaId = personaApiId,
                imageUrl = imageUrl,
                localFilePath = localPath
            )
        )
        localPath ?: imageUrl
    }

    private fun downloadToCache(key: String, url: String): String? {
        return try {
            if (url.startsWith("data:image")) return null
            val hash = sha256(key)
            val target = File(cacheDir, "$hash.img")
            if (target.exists() && target.length() > 0L) {
                return target.absolutePath
            }
            val request = Request.Builder().url(url).get().build()
            plainHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                target.writeBytes(bytes)
                target.absolutePath
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearImageCache() = withContext(Dispatchers.IO) {
        database.cachedSignDao().clearAll()
        database.cachedWordDao().clearAll()
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun speechToText(wavBase64: String): ApiResult<SpeechToTextResponse> {
        return safeApiCall {
            api.speechToText(SpeechToTextRequest(audio = wavBase64, mimeType = "audio/wav"))
        }
    }

    suspend fun signToText(
        frames: List<String>,
        dialect: String,
        context: String? = null
    ): ApiResult<SignToTextResponse> {
        return safeApiCall {
            api.signToText(
                SignToTextRequest(
                    frames = frames,
                    dialect = dialect,
                    context = context
                )
            )
        }
    }

    suspend fun textToSpeech(text: String, voice: String = "alloy"): ApiResult<TextToSpeechResponse> {
        return safeApiCall {
            api.textToSpeech(TextToSpeechRequest(text = text, voice = voice))
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
