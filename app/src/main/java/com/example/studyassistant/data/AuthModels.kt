package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    @SerialName("full_name") val fullName: String
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class GoogleLoginRequest(
    @SerialName("id_token") val idToken: String
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class AuthUser(
    val id: String? = null,
    @SerialName("id_user") val idUserRaw: String? = null,
    val email: String? = null,
    @SerialName("email_user") val emailUserRaw: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("full_name_user") val fullNameUserRaw: String? = null,
    val phone: String? = null,
    @SerialName("phone_user") val phoneUserRaw: String? = null,
    val address: String? = null,
    @SerialName("address_user") val addressUserRaw: String? = null,
    val birthday: String? = null,
    @SerialName("birthday_user") val birthdayUserRaw: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("is_profile_complete") val isProfileComplete: Boolean? = null
) {
    val userId: String?
        get() = id ?: idUserRaw

    val userEmail: String?
        get() = email ?: emailUserRaw

    val userFullName: String?
        get() = fullName ?: fullNameUserRaw

    val userPhone: String?
        get() = phone ?: phoneUserRaw

    val userAddress: String?
        get() = address ?: addressUserRaw

    val userBirthday: String?
        get() = birthday ?: birthdayUserRaw

    val userAvatarUrl: String?
        get() = avatarUrl

    val profileComplete: Boolean
        get() = isProfileComplete ?: listOf(userPhone, userAddress, userBirthday)
            .all { !it.isNullOrBlank() }
}

@Serializable
data class UpdateProfileRequest(
    @SerialName("full_name") val fullName: String,
    val email: String,
    val phone: String = "",
    val address: String = "",
    val birthday: String = ""
)

@Serializable
data class AvatarUploadResponse(
    val message: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val user: AuthUser? = null
) {
    val resolvedAvatarUrl: String?
        get() = avatarUrl ?: user?.userAvatarUrl
}

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
    @SerialName("confirm_password") val confirmPassword: String
)

@Serializable
data class ForgotPasswordRequest(
    val email: String
)

@Serializable
data class SimpleMessageResponse(
    val message: String? = null
)

@Serializable
data class FcmTokenRequest(
    @SerialName("id_user") val userId: String,
    val token: String,
    @SerialName("device_type") val deviceType: String = "android"
)

@Serializable
data class AuthTokens(
    val access: String? = null,
    val refresh: String? = null
)

@Serializable
data class AuthResponse(
    val message: String? = null,
    val user: AuthUser? = null,
    @SerialName("id_user") val idUserRaw: String? = null,
    @SerialName("email_user") val emailUserRaw: String? = null,
    @SerialName("full_name_user") val fullNameUserRaw: String? = null,
    val tokens: AuthTokens? = null,
    @SerialName("is_new_user") val isNewUser: Boolean = false,
    val error: JsonElement? = null
) {
    val resolvedUser: AuthUser?
        get() {
            if (user?.userId.isNullOrBlank().not()) return user

            if (
                !idUserRaw.isNullOrBlank() ||
                !emailUserRaw.isNullOrBlank() ||
                !fullNameUserRaw.isNullOrBlank()
            ) {
                return AuthUser(
                    id = idUserRaw,
                    email = emailUserRaw,
                    fullName = fullNameUserRaw
                )
            }
            return null
        }
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val code: Int?, val message: String) : ApiResult<Nothing>()
}
