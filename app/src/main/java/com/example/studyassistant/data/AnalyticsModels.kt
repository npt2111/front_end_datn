package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AnalyticsCheckinRequest(
    @SerialName("user_id") val userId: String
)

@Serializable
data class AnalyticsCheckinResponse(
    val created: Boolean = false
)

@Serializable
data class StatsOverviewResponse(
    val stats: StatsOverview? = null,
    val message: String? = null
)

@Serializable
data class StatsOverview(
    @SerialName("weekly_goal") val weeklyGoal: WeeklyGoalStats = WeeklyGoalStats(),
    @SerialName("activity_chart") val activityChart: List<ActivityChartPoint> = emptyList(),
    @SerialName("growth_percent") val growthPercent: Double = 0.0,
    @SerialName("streak_days") val streakDays: Int = 0,
    @SerialName("document_count") val documentCount: Int = 0,
    @SerialName("recent_activities") val recentActivities: List<RecentStudyActivity> = emptyList()
)

@Serializable
data class WeeklyGoalStats(
    @SerialName("studied_hours") val studiedHours: Double = 0.0,
    @SerialName("goal_hours") val goalHours: Double = 20.0,
    @SerialName("progress_percent") val progressPercent: Int = 0,
    @SerialName("week_start_date") val weekStartDate: String? = null,
    @SerialName("week_end_date") val weekEndDate: String? = null
)

@Serializable
data class ActivityChartPoint(
    val date: String? = null,
    @SerialName("day_label") val dayLabel: String? = null,
    val hours: Double = 0.0
)

@Serializable
data class RecentStudyActivity(
    val id: String? = null,
    val type: String = "study",
    val title: String = "Học tập",
    val description: String = "",
    @SerialName("duration_seconds") val durationSeconds: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
)
