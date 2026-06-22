package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ChatDocumentSession(
    val id: String? = null,
    @SerialName("id_chat_session") val idChatSessionRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("read_id") val readId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    val sessionId: String?
        get() = id ?: idChatSessionRaw
}

@Serializable
data class ChatDocumentMessage(
    val id: String? = null,
    @SerialName("id_message") val idMessageRaw: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("read_id") val readId: String? = null,
    val role: String = "",
    val content: String = "",
    @SerialName("created_at") val createdAt: String? = null,
) {
    val messageId: String?
        get() = id ?: idMessageRaw
}

@Serializable
data class StartChatDocumentRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("read_id") val readId: String,
)

@Serializable
data class SendChatDocumentMessageRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("session_id") val sessionId: String,
    val message: String,
)

@Serializable
data class ChatDocumentStartResponse(
    val message: String? = null,
    val session: ChatDocumentSession? = null,
    val messages: List<ChatDocumentMessage> = emptyList(),
    val error: JsonElement? = null,
)

@Serializable
data class ChatDocumentSessionListResponse(
    val sessions: List<ChatDocumentSession> = emptyList(),
    val message: String? = null,
)

@Serializable
data class ChatDocumentSendResponse(
    val message: String? = null,
    val session: ChatDocumentSession? = null,
    @SerialName("user_message") val userMessage: ChatDocumentMessage? = null,
    @SerialName("assistant_message") val assistantMessage: ChatDocumentMessage? = null,
    val error: JsonElement? = null,
)

@Serializable
data class ChatDocumentSessionResponse(
    val message: String? = null,
    val session: ChatDocumentSession? = null,
    val messages: List<ChatDocumentMessage> = emptyList(),
    val error: JsonElement? = null,
)
