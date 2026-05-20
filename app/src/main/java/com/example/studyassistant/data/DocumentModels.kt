package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
