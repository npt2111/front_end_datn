package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FinishFlashCardAttemptRequest
import com.example.studyassistant.data.FlashCardAttemptResponse
import com.example.studyassistant.data.FlashCardGenerateRequest
import com.example.studyassistant.data.FlashCardListResponse
import com.example.studyassistant.data.FlashCardProgressRequest
import com.example.studyassistant.data.FlashCardResponse
import com.example.studyassistant.data.FlashCardShareRequest
import com.example.studyassistant.data.FlashCardShareResponse
import com.example.studyassistant.data.StartFlashCardAttemptRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object FlashCardApiService {
    private const val BASE_URL = "https://study-assistant-y54g.onrender.com"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val client = HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 300_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 300_000
        }
        defaultRequest {
            url(BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun generateFlashCards(request: FlashCardGenerateRequest): ApiResult<FlashCardResponse> {
        return try {
            val response: FlashCardResponse = client.post("/api/flashcards/generate/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun getFlashCard(flashcardId: String, userId: String): ApiResult<FlashCardResponse> {
        return try {
            val response: FlashCardResponse = client.get("/api/flashcards/items/$flashcardId/") {
                parameter("user_id", userId)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun listFlashCards(userId: String, limit: Int = 50, offset: Int = 0): ApiResult<FlashCardListResponse> {
        return try {
            val response: FlashCardListResponse = client.get("/api/flashcards/items/") {
                parameter("user_id", userId)
                parameter("limit", limit)
                parameter("offset", offset)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun deleteFlashCard(flashcardId: String, userId: String): ApiResult<FlashCardResponse> {
        return try {
            val response: FlashCardResponse = client.delete("/api/flashcards/items/$flashcardId/") {
                parameter("user_id", userId)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun createFlashCardShare(flashcardId: String, userId: String): ApiResult<FlashCardShareResponse> {
        return try {
            val response: FlashCardShareResponse = client.post("/api/flashcards/items/$flashcardId/share/") {
                setBody(FlashCardShareRequest(userId = userId))
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun saveSharedFlashCard(shareCode: String, userId: String): ApiResult<FlashCardShareResponse> {
        return try {
            val response: FlashCardShareResponse = client.post("/api/flashcards/share/$shareCode/save/") {
                setBody(FlashCardShareRequest(userId = userId))
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun startAttempt(request: StartFlashCardAttemptRequest): ApiResult<FlashCardAttemptResponse> {
        return try {
            val response: FlashCardAttemptResponse = client.post("/api/flashcards/attempts/start/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun updateAttempt(attemptId: String, request: FlashCardProgressRequest): ApiResult<FlashCardAttemptResponse> {
        return try {
            val response: FlashCardAttemptResponse = client.post("/api/flashcards/attempts/$attemptId/progress/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun finishAttempt(attemptId: String, request: FinishFlashCardAttemptRequest): ApiResult<FlashCardAttemptResponse> {
        return try {
            val response: FlashCardAttemptResponse = client.post("/api/flashcards/attempts/$attemptId/finish/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    private fun parseError(raw: String): String {
        if (raw.isBlank()) return "Unknown error"
        return try {
            val root = json.parseToJsonElement(raw)
            when (root) {
                is JsonObject -> {
                    root["message"]?.firstReadableText()
                        ?: root["detail"]?.firstReadableText()
                        ?: root["errors"]?.firstReadableText()
                        ?: root["error"]?.firstReadableText()
                        ?: raw
                }
                else -> root.firstReadableText() ?: raw
            }
        } catch (_: Exception) {
            raw
        }
    }

    private fun JsonElement.firstReadableText(): String? {
        return when (this) {
            is JsonPrimitive -> contentOrNull?.trim()
            is JsonArray -> firstNotNullOfOrNull { it.firstReadableText() }
            is JsonObject -> values.firstNotNullOfOrNull { it.firstReadableText() }
            else -> null
        }
    }
}
