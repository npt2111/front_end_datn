package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.CreatePlanTaskRequest
import com.example.studyassistant.data.PlanTaskListResponse
import com.example.studyassistant.data.PlanTaskResponse
import com.example.studyassistant.data.UpdatePlanTaskRequest
import com.example.studyassistant.data.UpdatePlanTaskStatusRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.delete
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object PlanApiService {
    private const val BASE_URL = "https://study-assistant-y54g.onrender.com"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val client = HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 30000
            connectTimeoutMillis = 30000
            socketTimeoutMillis = 30000
        }
        defaultRequest {
            url(BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun createTask(request: CreatePlanTaskRequest): ApiResult<PlanTaskResponse> {
        return try {
            val response: PlanTaskResponse = client.post("/api/planner/tasks/") {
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

    suspend fun listTasks(userId: String, taskDate: String): ApiResult<PlanTaskListResponse> {
        return try {
            val response: PlanTaskListResponse = client.get(
                "/api/planner/tasks/?id_user=$userId&task_date=$taskDate"
            ).body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun updateTaskStatus(
        taskId: String,
        status: String
    ): ApiResult<PlanTaskResponse> {
        return try {
            val response: PlanTaskResponse = client.patch("/api/planner/tasks/$taskId/status/") {
                setBody(UpdatePlanTaskStatusRequest(status))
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

    suspend fun updateTask(
        taskId: String,
        request: UpdatePlanTaskRequest
    ): ApiResult<PlanTaskResponse> {
        return try {
            val response: PlanTaskResponse = client.patch("/api/planner/tasks/$taskId/") {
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

    suspend fun deleteTask(taskId: String): ApiResult<PlanTaskResponse> {
        return try {
            val response: PlanTaskResponse = client.delete("/api/planner/tasks/$taskId/").body()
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
            if (root is JsonObject) {
                root["message"]?.readableText()
                    ?: root["detail"]?.readableText()
                    ?: root["error"]?.readableText()
                    ?: raw
            } else {
                root.readableText() ?: raw
            }
        } catch (_: Exception) {
            raw
        }
    }

    private fun kotlinx.serialization.json.JsonElement.readableText(): String? {
        return when (this) {
            is JsonPrimitive -> contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            is JsonObject -> values.firstNotNullOfOrNull { it.readableText() }
            else -> null
        }
    }
}
