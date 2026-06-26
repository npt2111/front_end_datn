package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FinishAttemptRequest
import com.example.studyassistant.data.QuizAttemptResponse
import com.example.studyassistant.data.QuizGenerateRequest
import com.example.studyassistant.data.QuizListResponse
import com.example.studyassistant.data.QuizResponse
import com.example.studyassistant.data.QuizShareRequest
import com.example.studyassistant.data.QuizShareResponse
import com.example.studyassistant.data.StartAttemptRequest
import com.example.studyassistant.data.SubmitAnswerRequest
import io.ktor.client.request.get
import io.ktor.client.request.delete
import io.ktor.client.request.parameter
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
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

object QuizApiService {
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

    suspend fun generateQuiz(request: QuizGenerateRequest): ApiResult<QuizResponse> {
        return try {
            val response: QuizResponse = client.post("/api/quiz/generate/") {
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

    suspend fun getQuiz(quizId: String, userId: String): ApiResult<QuizResponse> {
        return try {
            val response: QuizResponse = client.get("/api/quiz/items/$quizId/") {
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

    suspend fun listQuizzes(userId: String, limit: Int = 50, offset: Int = 0): ApiResult<QuizListResponse> {
        return try {
            val response: QuizListResponse = client.get("/api/quiz/items/") {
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

    suspend fun startAttempt(request: StartAttemptRequest): ApiResult<QuizAttemptResponse> {
        return try {
            val response: QuizAttemptResponse = client.post("/api/quiz/attempts/start/") {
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

    suspend fun submitAnswer(attemptId: String, request: SubmitAnswerRequest): ApiResult<QuizAttemptResponse> {
        return try {
            val response: QuizAttemptResponse = client.post("/api/quiz/attempts/$attemptId/answer/") {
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

    suspend fun finishAttempt(attemptId: String, request: FinishAttemptRequest): ApiResult<QuizAttemptResponse> {
        return try {
            val response: QuizAttemptResponse = client.post("/api/quiz/attempts/$attemptId/finish/") {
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

    suspend fun getAttempt(attemptId: String, userId: String): ApiResult<QuizAttemptResponse> {
        return try {
            val response: QuizAttemptResponse = client.get("/api/quiz/attempts/$attemptId/") {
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

    suspend fun deleteAttempt(attemptId: String, userId: String): ApiResult<QuizAttemptResponse> {
        return try {
            val response: QuizAttemptResponse = client.delete("/api/quiz/attempts/$attemptId/") {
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

    suspend fun deleteQuiz(quizId: String, userId: String): ApiResult<QuizResponse> {
        return try {
            val response: QuizResponse = client.delete("/api/quiz/items/$quizId/") {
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

    suspend fun createQuizShare(quizId: String, userId: String): ApiResult<QuizShareResponse> {
        return try {
            val response: QuizShareResponse = client.post("/api/quiz/items/$quizId/share/") {
                setBody(QuizShareRequest(userId = userId))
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

    suspend fun getSharedQuiz(shareCode: String): ApiResult<QuizShareResponse> {
        return try {
            val response: QuizShareResponse = client.get("/api/quiz/share/$shareCode/").body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun saveSharedQuiz(shareCode: String, userId: String): ApiResult<QuizShareResponse> {
        return try {
            val response: QuizShareResponse = client.post("/api/quiz/share/$shareCode/save/") {
                setBody(QuizShareRequest(userId = userId))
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
