package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class DocumentReadResult(
    val id: String? = null,
    @SerialName("id_read") val idReadRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("mime_type") val mimeType: String? = null,
    val status: String? = null,
    @SerialName("extracted_text") val extractedText: String? = null,
    @SerialName("text_preview") val textPreview: String? = null,
    @SerialName("source_word_count") val sourceWordCount: Int = 0,
    val error: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    val readId: String?
        get() = id ?: idReadRaw
}

@Serializable
data class DocumentReadResponse(
    val message: String? = null,
    @SerialName("read_result") val readResult: DocumentReadResult? = null,
    val error: JsonElement? = null,
)

@Serializable
data class DocumentReadListResponse(
    @SerialName("read_results") val readResults: List<DocumentReadResult> = emptyList(),
    val message: String? = null,
)

@Serializable
data class SummaryJob(
    val id: String? = null,
    @SerialName("id_job") val idJobRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    val status: String? = null,
    val progress: Int = 0,
    val summary: String? = null,
    @SerialName("summary_text") val summaryTextRaw: String? = null,
    @SerialName("key_points") val keyPoints: List<String> = emptyList(),
    val error: String? = null,
    @SerialName("error_message") val errorRaw: String? = null,
) {
    val jobId: String?
        get() = id ?: idJobRaw

    val resolvedSummary: String?
        get() = summary ?: summaryTextRaw

    val resolvedError: String?
        get() = error ?: errorRaw
}

@Serializable
data class SummaryJobResponse(
    val message: String? = null,
    val job: SummaryJob? = null,
    val error: JsonElement? = null,
)

@Serializable
data class SummaryJobListResponse(
    val jobs: List<SummaryJob> = emptyList(),
    val message: String? = null,
)
