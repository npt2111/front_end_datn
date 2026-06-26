package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.MarkAllNotificationsReadRequest
import com.example.studyassistant.data.MarkNotificationReadRequest
import com.example.studyassistant.data.NotificationListResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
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

object NotificationApiService {
    private const val BASE_URL = "https://study-assistant-y54g.onrender.com"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val client = HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 30_000
        }
        defaultRequest {
            url(BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun listNotifications(userId: String, limit: Int = 30): ApiResult<NotificationListResponse> {
        return try {
            val response: NotificationListResponse = client.get("/api/notifications/") {
                parameter("user_id", userId)
                parameter("limit", limit)
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Không thể kết nối máy chủ.")
        }
    }

    suspend fun markRead(userId: String, notificationId: String): ApiResult<NotificationListResponse> {
        return try {
            val response: NotificationListResponse = client.post("/api/notifications/read/") {
                setBody(MarkNotificationReadRequest(userId, notificationId))
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Không thể kết nối máy chủ.")
        }
    }

    suspend fun markAllRead(userId: String, limit: Int = 30): ApiResult<NotificationListResponse> {
        return try {
            val response: NotificationListResponse = client.post("/api/notifications/read-all/") {
                setBody(MarkAllNotificationsReadRequest(userId, limit))
            }.body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Không thể kết nối máy chủ.")
        }
    }

    private fun parseError(raw: String): String {
        if (raw.isBlank()) return "Có lỗi xảy ra."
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
            is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            is JsonArray -> firstNotNullOfOrNull { it.firstReadableText() }
            is JsonObject -> values.firstNotNullOfOrNull { it.firstReadableText() }
            else -> null
        }
    }
}
