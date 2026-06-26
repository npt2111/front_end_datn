package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationListResponse(
    val notifications: List<StudyNotification> = emptyList(),
    @SerialName("unread_count") val unreadCount: Int = 0,
    val message: String? = null
)

@Serializable
data class StudyNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: String? = null,
    @SerialName("source_type") val sourceType: String? = null,
    @SerialName("source_id") val sourceId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("is_read") val isRead: Boolean = false
)

@Serializable
data class MarkNotificationReadRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("notification_id") val notificationId: String
)

@Serializable
data class MarkAllNotificationsReadRequest(
    @SerialName("user_id") val userId: String,
    val limit: Int = 30
)
