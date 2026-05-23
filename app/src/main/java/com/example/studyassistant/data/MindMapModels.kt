package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class MindMapResult(
    val id: String? = null,
    @SerialName("id_mindmap") val idMindmapRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("read_id") val readId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    val status: String? = null,
    val markdown: String = "",
    val error: String? = null,
) {
    val mindMapId: String?
        get() = id ?: idMindmapRaw
}

@Serializable
data class MindMapGenerateRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("read_id") val readId: String,
)

@Serializable
data class MindMapResponse(
    val message: String? = null,
    val mindmap: MindMapResult? = null,
    val cached: Boolean = false,
    val error: JsonElement? = null,
)
