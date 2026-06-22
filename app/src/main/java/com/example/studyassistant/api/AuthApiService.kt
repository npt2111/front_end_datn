package com.example.studyassistant.api


import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AvatarUploadResponse
import com.example.studyassistant.data.AuthResponse
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.ChangePasswordRequest
import com.example.studyassistant.data.FcmTokenRequest
import com.example.studyassistant.data.ForgotPasswordRequest
import com.example.studyassistant.data.GoogleLoginRequest
import com.example.studyassistant.data.LoginRequest
import com.example.studyassistant.data.RefreshTokenRequest
import com.example.studyassistant.data.RegisterRequest
import com.example.studyassistant.data.SimpleMessageResponse
import com.example.studyassistant.data.UpdateProfileRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpTimeout

import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest

import io.ktor.client.request.header
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.post
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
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

object AuthApiService {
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

    suspend fun register(request: RegisterRequest): ApiResult<AuthResponse> =
        post("/api/users/register/", request)

    suspend fun login(request: LoginRequest): ApiResult<AuthResponse> =
        post("/api/users/login/", request)

    suspend fun googleLogin(request: GoogleLoginRequest): ApiResult<AuthResponse> =
        post("/api/users/google-login/", request)

    suspend fun forgotPassword(request: ForgotPasswordRequest): ApiResult<SimpleMessageResponse> =
        post("/api/users/password-reset/request/", request)

    suspend fun refreshToken(request: RefreshTokenRequest): ApiResult<AuthResponse> =
        post("/api/users/token/refresh/", request)

    suspend fun me(accessToken: String): ApiResult<AuthUser> {
        return try {
            val response: AuthUser = client.get("/api/users/me/") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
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

    private suspend inline fun <reified Req : Any, reified Res : Any> post(
        path: String,
        body: Req
    ): ApiResult<Res> {
        return try {
            val response: Res = client.post(path) { setBody(body) }.body()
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
                        ?: root.firstReadableText()
                        ?: raw
                }
                else -> root.firstReadableText() ?: raw
            }
        } catch (_: Exception) {
            raw
        }
    }

    suspend fun getUserProfile(userId: String): ApiResult<AuthUser> {
        return try {
            val response: AuthUser = client.get("/api/users/$userId/").body()
            ApiResult.Success(response)
        } catch (e: ClientRequestException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: ServerResponseException) {
            ApiResult.Error(e.response.status.value, parseError(e.response.bodyAsText()))
        } catch (e: Exception) {
            ApiResult.Error(null, e.message ?: "Network error")
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        request: UpdateProfileRequest
    ): ApiResult<AuthUser> {
        return try {
            val response: AuthUser = client.patch("/api/users/$userId/") {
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

    suspend fun uploadAvatar(
        userId: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray
    ): ApiResult<AvatarUploadResponse> {
        return try {
            val response: AvatarUploadResponse = client.submitFormWithBinaryData(
                url = "/api/users/$userId/avatar/",
                formData = formData {
                    append(
                        key = "file",
                        value = fileBytes,
                        headers = Headers.build {
                            append(HttpHeaders.ContentType, mimeType)
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        }
                    )
                }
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

    suspend fun changePassword(
        userId: String,
        request: ChangePasswordRequest
    ): ApiResult<SimpleMessageResponse> {
        return try {
            val response: SimpleMessageResponse = client.patch("/api/users/$userId/change-password/") {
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

    suspend fun registerFcmToken(
        userId: String,
        token: String
    ): ApiResult<SimpleMessageResponse> =
        post("/api/planner/fcm-token/", FcmTokenRequest(userId = userId, token = token))

    private fun JsonElement.firstReadableText(): String? {
        return when (this) {
            is JsonPrimitive -> {
                val text = contentOrNull?.trim()
                if (text.isNullOrBlank()) null else text
            }
            is JsonArray -> this.firstNotNullOfOrNull { it.firstReadableText() }
            is JsonObject -> {
                val priorityKeys = listOf(
                    "non_field_errors",
                    "email",
                    "password",
                    "full_name",
                    "phone",
                    "address",
                    "birthday"
                )
                for (key in priorityKeys) {
                    val value = this[key] ?: continue
                    val extracted = value.firstReadableText()
                    if (!extracted.isNullOrBlank()) return extracted
                }
                this.values.firstNotNullOfOrNull { it.firstReadableText() }
            }
            else -> null
        }
    }
}
