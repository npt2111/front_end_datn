package com.example.studyassistant.utils

import android.content.Context
import com.example.studyassistant.data.AuthUser

object SessionManager {
    private const val PREF_NAME = "session_pref"
    private const val KEY_USER_ID = "id_user"
    private const val KEY_REMEMBER_ME = "remember_me"
    private const val KEY_PENDING_NEW_USER_EMAIL = "pending_new_user_email"
    private const val KEY_FULL_NAME = "full_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_AVATAR_URL = "avatar_url"
    private var memoryUser: AuthUser? = null
    private var avatarVersion: Long = 0L
    private var protectedAvatarUserId: String? = null
    private var protectedAvatarUrl: String? = null

    fun saveUserId(context: Context, userId: String) {
        memoryUser = AuthUser(id = userId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, userId)
            .putBoolean(KEY_REMEMBER_ME, true)
            .apply()
    }

    fun startSession(context: Context, user: AuthUser, remember: Boolean) {
        val userId = user.userId
        if (userId.isNullOrBlank()) return

        memoryUser = user
        protectedAvatarUserId = userId
        protectedAvatarUrl = user.userAvatarUrl?.takeIf { it.isNotBlank() }
        if (!remember) {
            clearStoredUser(context, keepPendingNewUser = true)
            return
        }

        writeUserProfile(context, user)
    }

    fun getUserId(context: Context): String? {
        memoryUser?.userId?.let { if (it.isNotBlank()) return it }
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_ID, null)
    }

    fun saveUserProfile(
        context: Context,
        user: AuthUser,
        remember: Boolean = isRemembered(context)
    ): AuthUser? {
        val currentUserId = getUserId(context)
        val incomingUserId = user.userId
        if (currentUserId.isNullOrBlank() || incomingUserId.isNullOrBlank()) return null
        if (currentUserId != incomingUserId) return null

        val mergedUser = mergeProtectedAvatar(user)
        memoryUser = mergedUser
        syncProtectedAvatarFromUser(mergedUser)
        if (!remember) {
            clearStoredUser(context, keepPendingNewUser = true)
            return mergedUser
        }
        writeUserProfile(context, mergedUser)
        return mergedUser
    }

    private fun mergeProtectedAvatar(user: AuthUser): AuthUser {
        val avatarUrl = protectedAvatarUrl?.takeIf { it.isNotBlank() }
        val avatarUserId = protectedAvatarUserId
        if (avatarUrl.isNullOrBlank() || avatarUserId.isNullOrBlank()) return user
        if (user.userId != avatarUserId) return user
        return user.copy(avatarUrl = avatarUrl)
    }

    private fun syncProtectedAvatarFromUser(user: AuthUser?) {
        val userId = user?.userId
        val avatarUrl = user?.userAvatarUrl?.takeIf { it.isNotBlank() }
        if (!userId.isNullOrBlank() && !avatarUrl.isNullOrBlank()) {
            if (protectedAvatarUserId == userId && protectedAvatarUrl == avatarUrl) return
            protectedAvatarUserId = userId
            protectedAvatarUrl = avatarUrl
            avatarVersion++
        }
    }

    private fun writeUserProfile(context: Context, user: AuthUser) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, user.userId.orEmpty())
            .putString(KEY_FULL_NAME, user.userFullName.orEmpty())
            .putString(KEY_EMAIL, user.userEmail.orEmpty())
            .putString(KEY_AVATAR_URL, user.userAvatarUrl.orEmpty())
            .putBoolean(KEY_REMEMBER_ME, true)
            .apply()
    }

    fun isRemembered(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMEMBER_ME, false)
    }

    fun getCachedUserProfile(context: Context): AuthUser? {
        memoryUser?.let { return it }
        if (!isRemembered(context)) return null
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
        memoryUser = null
        protectedAvatarUserId = null
        protectedAvatarUrl = null
        avatarVersion++
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_USER_ID)
            .remove(KEY_REMEMBER_ME)
            .remove(KEY_PENDING_NEW_USER_EMAIL)
            .remove(KEY_FULL_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_AVATAR_URL)
            .apply()
    }

    private fun clearStoredUser(context: Context, keepPendingNewUser: Boolean) {
        val editor = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_USER_ID)
            .remove(KEY_REMEMBER_ME)
            .remove(KEY_FULL_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_AVATAR_URL)
        if (!keepPendingNewUser) {
            editor.remove(KEY_PENDING_NEW_USER_EMAIL)
        }
        editor.apply()
    }

    fun notifyAvatarChanged(user: AuthUser? = memoryUser) {
        syncProtectedAvatarFromUser(user)
    }

    fun getAvatarVersion(): Long = avatarVersion
}
