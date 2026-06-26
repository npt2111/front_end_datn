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
        } catch (_: Exception) {
            ApiResult.Error(null, "Không thể kết nối máy chủ.")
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
        } catch (_: Exception) {
            ApiResult.Error(null, "Không thể kết nối máy chủ.")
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
        } catch (_: Exception) {
            ApiResult.Error(null, "Không thể kết nối máy chủ.")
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
        } catch (_: Exception) {
            ApiResult.Error(null, "Không thể kết nối máy chủ.")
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
        } catch (_: Exception) {
            ApiResult.Error(null, "Không thể kết nối máy chủ.")
        }
    }

    private fun parseError(code: Int?, raw: String): String {
        val cleanRaw = raw.trim()
        if (cleanRaw.isBlank()) return "Có lỗi xảy ra, vui lòng thử lại."
        if (isAiBusyError(cleanRaw) || code == 503 || code == 429) {
            return "AI đang bận, vui lòng thử lại sau ít phút."
        }
        if (cleanRaw.startsWith("<!DOCTYPE", ignoreCase = true) || cleanRaw.startsWith("<html", ignoreCase = true)) {
            return if (code == 404) {
                "Backend chưa có API chat tài liệu. Hãy deploy backend mới rồi thử lại."
            } else {
                "Máy chủ đang gặp lỗi, vui lòng thử lại."
            }
        }
        return try {
            val root = json.parseToJsonElement(cleanRaw)
            when (root) {
                is JsonObject -> {
                    val message = root["message"]?.firstReadableText()
                        ?: root["detail"]?.firstReadableText()
                        ?: root["errors"]?.firstReadableText()
                        ?: root["error"]?.firstReadableText()
                        ?: cleanRaw
                    if (isAiBusyError(message)) {
                        "AI đang bận, vui lòng thử lại sau ít phút."
                    } else {
                        message.takeIf { !looksLikeRawJson(it) }
                            ?: "AI chưa trả lời được, vui lòng thử lại."
                    }
                }
                else -> root.firstReadableText() ?: cleanRaw
            }
        } catch (_: Exception) {
            if (looksLikeRawJson(cleanRaw)) {
                "AI chưa trả lời được, vui lòng thử lại."
            } else {
                cleanRaw
            }
        }
    }

    private fun isAiBusyError(value: String): Boolean {
        return value.contains("Gemini loi", ignoreCase = true)
            || value.contains("Gemini lỗi", ignoreCase = true)
            || value.contains("Groq loi", ignoreCase = true)
            || value.contains("Groq lỗi", ignoreCase = true)
            || value.contains("UNAVAILABLE", ignoreCase = true)
            || value.contains("high demand", ignoreCase = true)
            || value.contains("rate limit", ignoreCase = true)
            || value.contains("rate_limit", ignoreCase = true)
            || value.contains("quota", ignoreCase = true)
            || value.contains("503", ignoreCase = true)
            || value.contains("429", ignoreCase = true)
            || value.contains("temporarily", ignoreCase = true)
            || value.contains("quá tải", ignoreCase = true)
            || value.contains("đang bận", ignoreCase = true)
    }

    private fun looksLikeRawJson(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.startsWith("{") || trimmed.startsWith("[") || trimmed.contains("\"error\"")
    }

    private fun JsonElement.firstReadableText(): String? {
        return when (this) {
            is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            is JsonArray -> firstNotNullOfOrNull { it.firstReadableText() }
            is JsonObject -> values.firstNotNullOfOrNull { it.firstReadableText() }
            else -> null
        }
    }
}
