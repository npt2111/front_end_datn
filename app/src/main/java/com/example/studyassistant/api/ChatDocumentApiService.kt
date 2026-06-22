package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.ChatDocumentSendResponse
import com.example.studyassistant.data.ChatDocumentSessionListResponse
import com.example.studyassistant.data.ChatDocumentSessionResponse
import com.example.studyassistant.data.ChatDocumentStartResponse
import com.example.studyassistant.data.SendChatDocumentMessageRequest
import com.example.studyassistant.data.StartChatDocumentRequest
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

object ChatDocumentApiService {
    private const val BASE_URL = "https://study-assistant-y54g.onrender.com"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val client = HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 180_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 180_000
        }
        defaultRequest {
            url(BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun startChat(request: StartChatDocumentRequest): ApiResult<ChatDocumentStartResponse> {
        return try {
            val response: ChatDocumentStartResponse = client.post("/api/chat/document/start/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun listSessions(userId: String, limit: Int = 50, offset: Int = 0): ApiResult<ChatDocumentSessionListResponse> {
        return try {
            val response: ChatDocumentSessionListResponse = client.get("/api/chat/document/sessions/") {
                parameter("user_id", userId)
                parameter("limit", limit)
                parameter("offset", offset)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun getSession(sessionId: String, userId: String): ApiResult<ChatDocumentSessionResponse> {
        return try {
            val response: ChatDocumentSessionResponse = client.get("/api/chat/document/sessions/$sessionId/") {
                parameter("user_id", userId)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun deleteSession(sessionId: String, userId: String): ApiResult<ChatDocumentSessionResponse> {
        return try {
            val response: ChatDocumentSessionResponse = client.delete("/api/chat/document/sessions/$sessionId/") {
                parameter("user_id", userId)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun sendMessage(request: SendChatDocumentMessageRequest): ApiResult<ChatDocumentSendResponse> {
        return try {
            val response: ChatDocumentSendResponse = client.post("/api/chat/document/message/") {
                setBody(request)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.status.value, e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    private fun parseError(code: Int?, raw: String): String {
        if (raw.isBlank()) return "Unknown error"
        if (raw.trimStart().startsWith("<!DOCTYPE", ignoreCase = true) || raw.trimStart().startsWith("<html", ignoreCase = true)) {
            return if (code == 404) {
                "Backend chua co API chat tai lieu. Hay deploy backend moi roi thu lai."
            } else {
                "Backend tra ve loi HTML (${code ?: "unknown"})."
            }
        }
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
