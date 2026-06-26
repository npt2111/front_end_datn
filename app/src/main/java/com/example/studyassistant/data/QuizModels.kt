package com.example.studyassistant.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class QuizOption(
    val key: String = "",
    val text: String = "",
)

@Serializable
data class QuizQuestion(
    val number: Int = 0,
    val question: String = "",
    val options: List<QuizOption> = emptyList(),
    @SerialName("correct_answer") val correctAnswer: String = "",
    val explanation: String = "",
)

@Serializable
data class QuizGeneration(
    val id: String? = null,
    @SerialName("id_quiz") val idQuizRaw: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("read_id") val readId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("quiz_type") val quizType: String? = null,
    val difficulty: String? = null,
    @SerialName("question_count") val questionCount: Int = 0,
    val status: String? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val error: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("latest_attempt") val latestAttempt: QuizAttempt? = null,
) {
    val quizId: String?
        get() = id ?: idQuizRaw
}

@Serializable
data class QuizGenerateRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("read_id") val readId: String,
    @SerialName("quiz_type") val quizType: String,
    val difficulty: String,
    @SerialName("question_count") val questionCount: Int,
)

@Serializable
data class QuizResponse(
    val message: String? = null,
    val quiz: QuizGeneration? = null,
    val error: JsonElement? = null,
)

@Serializable
data class QuizListResponse(
    val quizzes: List<QuizGeneration> = emptyList(),
)

@Serializable
data class QuizAttemptAnswer(
    @SerialName("question_index") val questionIndex: Int = 0,
    @SerialName("question_number") val questionNumber: Int = 0,
    @SerialName("selected_answer") val selectedAnswer: String = "",
    @SerialName("correct_answer") val correctAnswer: String = "",
    @SerialName("is_correct") val isCorrect: Boolean = false,
)

@Serializable
data class LearningRecommendation(
    val type: String = "",
    val title: String = "",
    val message: String = "",
)

@Serializable
data class WrongQuestionInsight(
    @SerialName("question_index") val questionIndex: Int = 0,
    @SerialName("question_number") val questionNumber: Int = 0,
    val question: String = "",
    @SerialName("selected_answer") val selectedAnswer: String = "",
    @SerialName("selected_answer_text") val selectedAnswerText: String = "",
    @SerialName("correct_answer") val correctAnswer: String = "",
    @SerialName("correct_answer_text") val correctAnswerText: String = "",
    val explanation: String = "",
)

@Serializable
data class QuizAttempt(
    val id: String? = null,
    @SerialName("id_attempt") val idAttemptRaw: String? = null,
    @SerialName("quiz_id") val quizId: String? = null,
    @SerialName("user_id") val userId: String? = null,
    val status: String? = null,
    val answers: List<QuizAttemptAnswer> = emptyList(),
    @SerialName("correct_count") val correctCount: Int = 0,
    @SerialName("wrong_count") val wrongCount: Int = 0,
    @SerialName("total_questions") val totalQuestions: Int = 0,
    @SerialName("completion_percent") val completionPercent: Double = 0.0,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int = 0,
) {
    val attemptId: String?
        get() = id ?: idAttemptRaw
}

@Serializable
data class StartAttemptRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("quiz_id") val quizId: String,
)

@Serializable
data class SubmitAnswerRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("question_index") val questionIndex: Int,
    @SerialName("selected_answer") val selectedAnswer: String,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int,
)

@Serializable
data class FinishAttemptRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("elapsed_seconds") val elapsedSeconds: Int,
)

@Serializable
data class QuizAttemptResponse(
    val message: String? = null,
    val attempt: QuizAttempt? = null,
    val answer: QuizAttemptAnswer? = null,
    val recommendations: List<LearningRecommendation> = emptyList(),
    @SerialName("wrong_questions") val wrongQuestions: List<WrongQuestionInsight> = emptyList(),
    @SerialName("accuracy_percent") val accuracyPercent: Double = 0.0,
    @SerialName("ai_generated") val aiGenerated: Boolean = false,
    val error: JsonElement? = null,
)

@Serializable
data class QuizShareRequest(
    @SerialName("user_id") val userId: String,
)

@Serializable
data class QuizShareResponse(
    val message: String? = null,
    @SerialName("share_code") val shareCode: String? = null,
    @SerialName("share_url") val shareUrl: String? = null,
    val saved: Boolean = false,
    val owner: Boolean = false,
    val quiz: QuizGeneration? = null,
    val error: JsonElement? = null,
)
