package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class GeneratedFlashCard(
    val number: Int = 0,
    val front: String = "",
    val back: String = "",
)

@Serializable
data class FlashCardGeneration(
    val id: String? = null,
    @SerialName("id_flashcard") val idFlashcardRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("read_id") val readId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    val difficulty: String? = null,
    @SerialName("card_count") val cardCount: Int = 0,
    val status: String? = null,
    val cards: List<GeneratedFlashCard> = emptyList(),
    val error: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("latest_attempt") val latestAttempt: FlashCardAttempt? = null,
) {
    val flashcardId: String?
        get() = id ?: idFlashcardRaw
}

@Serializable
data class FlashCardGenerateRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("read_id") val readId: String,
    val difficulty: String,
    @SerialName("card_count") val cardCount: Int,
)

@Serializable
data class FlashCardResponse(
    val message: String? = null,
    val flashcard: FlashCardGeneration? = null,
    val error: JsonElement? = null,
)

@Serializable
data class FlashCardListResponse(
    val flashcards: List<FlashCardGeneration> = emptyList(),
)

@Serializable
data class FlashCardAttempt(
    val id: String? = null,
    @SerialName("id_attempt") val idAttemptRaw: String? = null,
    @SerialName("flashcard_id") val flashcardId: String? = null,
    @SerialName("user_id") val userId: String? = null,
    val status: String? = null,
    @SerialName("viewed_count") val viewedCount: Int = 0,
    @SerialName("total_cards") val totalCards: Int = 0,
    @SerialName("current_index") val currentIndex: Int = 0,
    @SerialName("completion_percent") val completionPercent: Double = 0.0,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int = 0,
) {
    val attemptId: String?
        get() = id ?: idAttemptRaw
}

@Serializable
data class StartFlashCardAttemptRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("flashcard_id") val flashcardId: String,
)

@Serializable
data class FlashCardProgressRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("current_index") val currentIndex: Int,
    @SerialName("viewed_count") val viewedCount: Int,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int,
)

@Serializable
data class FinishFlashCardAttemptRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int,
)

@Serializable
data class FlashCardAttemptResponse(
    val message: String? = null,
    val attempt: FlashCardAttempt? = null,
    val error: JsonElement? = null,
)

@Serializable
data class FlashCardShareRequest(
    @SerialName("user_id") val userId: String,
)

@Serializable
data class FlashCardShareResponse(
    val message: String? = null,
    @SerialName("share_code") val shareCode: String? = null,
    @SerialName("share_url") val shareUrl: String? = null,
    val saved: Boolean = false,
    val owner: Boolean = false,
    val flashcard: FlashCardGeneration? = null,
    val error: JsonElement? = null,
)
