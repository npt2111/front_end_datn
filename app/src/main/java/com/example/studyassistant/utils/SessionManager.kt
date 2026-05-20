package com.example.studyassistant.utils

import android.content.Context
import com.example.studyassistant.data.AuthUser

object SessionManager {
    private const val PREF_NAME = "session_pref"
    private const val KEY_USER_ID = "id_user"
    private const val KEY_PENDING_NEW_USER_EMAIL = "pending_new_user_email"
    private const val KEY_FULL_NAME = "full_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_AVATAR_URL = "avatar_url"

    fun saveUserId(context: Context, userId: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, userId)
            .apply()
    }

    fun getUserId(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_ID, null)
    }

    fun saveUserProfile(context: Context, user: AuthUser) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, user.userId.orEmpty())
            .putString(KEY_FULL_NAME, user.userFullName.orEmpty())
            .putString(KEY_EMAIL, user.userEmail.orEmpty())
            .putString(KEY_AVATAR_URL, user.userAvatarUrl.orEmpty())
            .apply()
    }

    fun getCachedUserProfile(context: Context): AuthUser? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val userId = prefs.getString(KEY_USER_ID, null)
        val fullName = prefs.getString(KEY_FULL_NAME, null)
        val email = prefs.getString(KEY_EMAIL, null)
        val avatarUrl = prefs.getString(KEY_AVATAR_URL, null)
        if (userId.isNullOrBlank() && fullName.isNullOrBlank() && email.isNullOrBlank()) {
            return null
        }
        return AuthUser(
            id = userId,
            fullName = fullName,
            email = email,
            avatarUrl = avatarUrl
        )
    }

    fun savePendingNewUserEmail(context: Context, email: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_NEW_USER_EMAIL, email.trim().lowercase())
            .apply()
    }

    fun consumePendingNewUserEmail(context: Context, email: String): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val pendingEmail = prefs.getString(KEY_PENDING_NEW_USER_EMAIL, null)
        val normalizedEmail = email.trim().lowercase()
        val matched = !pendingEmail.isNullOrBlank() && pendingEmail == normalizedEmail
        if (matched) {
            prefs.edit().remove(KEY_PENDING_NEW_USER_EMAIL).apply()
        }
        return matched
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_USER_ID)
            .remove(KEY_PENDING_NEW_USER_EMAIL)
            .remove(KEY_FULL_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_AVATAR_URL)
            .apply()
    }
}
