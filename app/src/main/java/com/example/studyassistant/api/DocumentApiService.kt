package com.example.studyassistant.api

import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.DocumentReadListResponse
import com.example.studyassistant.data.DocumentReadResponse
import com.example.studyassistant.data.SummaryJobListResponse
import com.example.studyassistant.data.SummaryJobResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object DocumentApiService {
    private const val BASE_URL = "https://study-assistant-y54g.onrender.com"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val client = HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 120_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 120_000
        }
        defaultRequest {
            url(BASE_URL)
            contentType(ContentType.Application.Json)
        }
    }

    suspend fun uploadDocument(
        userId: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ): ApiResult<DocumentReadResponse> {
        return try {
            val response: DocumentReadResponse = client.submitFormWithBinaryData(
                url = "/api/documents/upload/",
                formData = formData {
                    append("user_id", userId)
                    append(
                        key = "file",
                        value = fileBytes,
                        headers = Headers.build {
                            append(HttpHeaders.ContentType, mimeType)
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        },
                    )
                },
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

    suspend fun getJob(jobId: String, userId: String): ApiResult<SummaryJobResponse> {
        return try {
            val response: SummaryJobResponse = client.get("/api/summarize/jobs/$jobId/") {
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

    suspend fun getReadResult(readId: String, userId: String): ApiResult<DocumentReadResponse> {
        return try {
            val response: DocumentReadResponse = client.get("/api/documents/reads/$readId/") {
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

    suspend fun listReadResults(userId: String, limit: Int = 20, offset: Int = 0): ApiResult<DocumentReadListResponse> {
        return try {
            val response: DocumentReadListResponse = client.get("/api/documents/reads/") {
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

    suspend fun deleteReadResult(readId: String, userId: String): ApiResult<DocumentReadResponse> {
        return try {
            val response: DocumentReadResponse = client.delete("/api/documents/reads/$readId/") {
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

    suspend fun listJobs(userId: String, limit: Int = 20): ApiResult<SummaryJobListResponse> {
        return try {
            val response: SummaryJobListResponse = client.get("/api/summarize/jobs/") {
                parameter("user_id", userId)
                parameter("limit", limit)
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
