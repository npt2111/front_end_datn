package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreatePlanTaskRequest(
    @SerialName("id_user") val userId: String,
    @SerialName("task_name") val taskName: String,
    val subject: String,
    @SerialName("task_date") val taskDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val priority: String,
    val status: String = "pending"
)

@Serializable
data class UpdatePlanTaskRequest(
    @SerialName("task_name") val taskName: String,
    val subject: String,
    @SerialName("task_date") val taskDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    val priority: String
)

@Serializable
data class PlanTaskResponse(
    val message: String? = null,
    val task: PlanTask? = null
)

@Serializable
data class PlanTaskListResponse(
    val tasks: List<PlanTask> = emptyList()
)

@Serializable
data class UpdatePlanTaskStatusRequest(
    val status: String
)

@Serializable
data class PlanTask(
    @SerialName("id_task") val idTask: String? = null,
    @SerialName("id_user") val userId: String? = null,
    @SerialName("task_name") val taskName: String? = null,
    val subject: String? = null,
    @SerialName("task_date") val taskDate: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    val priority: String? = null,
    val status: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
