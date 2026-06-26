package com.example.studyassistant.ui.quiz.resultquiz

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.data.LearningRecommendation
import com.example.studyassistant.data.WrongQuestionInsight
import com.example.studyassistant.databinding.FragmentResultQuizBinding
import com.example.studyassistant.ui.quiz.previewquiz.StartQuizFragment
import com.example.studyassistant.ui.share.quiz.QrShareFragment
import com.example.studyassistant.utils.SessionManager
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class ResultQuizFragment : Fragment() {

    companion object {
        const val ARG_ATTEMPT_ID = "arg_attempt_id"
        const val ARG_QUIZ_ID = "arg_quiz_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_QUIZ_TYPE = "arg_quiz_type"
        const val ARG_DIFFICULTY = "arg_difficulty"
        const val ARG_QUESTION_COUNT = "arg_question_count"
        const val ARG_CORRECT_COUNT = "arg_correct_count"
        const val ARG_TOTAL_QUESTIONS = "arg_total_questions"
        const val ARG_COMPLETION_PERCENT = "arg_completion_percent"
        const val ARG_ELAPSED_SECONDS = "arg_elapsed_seconds"
        const val ARG_RECOMMENDATIONS_JSON = "arg_recommendations_json"
        const val ARG_WRONG_QUESTIONS_JSON = "arg_wrong_questions_json"
        const val ARG_AI_GENERATED = "arg_ai_generated"
    }

    private var _binding: FragmentResultQuizBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ResultQuizViewModel by activityViewModels()
    private val resultJson = Json {
        ignoreUnknownKeys = true
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentResultQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        renderResult()
        setupActions()
        observeInsights()
        observeRetake()
        loadHistoryInsightsIfNeeded()
    }

    private fun renderResult() {
        val correct = arguments?.getInt(ARG_CORRECT_COUNT) ?: 0
        val total = (arguments?.getInt(ARG_TOTAL_QUESTIONS) ?: 0).coerceAtLeast(1)
        val accuracy = ((correct.toFloat() / total.toFloat()) * 100).toInt()
        val completion = arguments?.getDouble(ARG_COMPLETION_PERCENT) ?: accuracy.toDouble()
        val elapsed = arguments?.getInt(ARG_ELAPSED_SECONDS) ?: 0

        binding.tvScorePercent.text = "$accuracy%"
        binding.tvCorrect.text = "$correct / $total"
        binding.tvAccuracy.text = "$accuracy%"
        binding.tvComplete.text = "${completion.toInt()}%"
        binding.tvTimeSpent.text = formatTime(elapsed)
        applyScoreRingColor(accuracy)
        renderLearningInsights(
            accuracy = accuracy,
            completion = completion,
            total = total,
            correct = correct,
        )
        binding.tvPraise.text = when {
            accuracy >= 80 -> "Tuyệt vời!"
            accuracy >= 50 -> "Tốt lắm!"
            else -> "Ôn tập lại nào"
        }
    }

    private fun renderLearningInsights(
        accuracy: Int,
        completion: Double,
        total: Int,
        correct: Int,
        recommendationsOverride: List<LearningRecommendation>? = null,
        wrongQuestionsOverride: List<WrongQuestionInsight>? = null,
        aiGeneratedOverride: Boolean? = null,
    ) {
        val wrongQuestions = wrongQuestionsOverride ?: decodeWrongQuestions()
        val recommendations = (recommendationsOverride ?: decodeRecommendations()).ifEmpty {
            buildFallbackRecommendations(
                accuracy = accuracy,
                completion = completion,
                total = total,
                correct = correct,
            )
        }

        binding.learningPanel.visibility = View.VISIBLE
        binding.tvLearningPanelTitle.text = if (aiGeneratedOverride ?: (arguments?.getBoolean(ARG_AI_GENERATED) == true)) {
            "AI gợi ý học tập"
        } else {
            "Gợi ý học tập"
        }
        binding.tvLearningSuggestions.text = recommendations.joinToString("\n\n") { item ->
            val title = item.title.ifBlank { "Gợi ý" }
            if (item.message.isBlank()) {
                "- $title"
            } else {
                "- $title: ${item.message}"
            }
        }

        if (wrongQuestions.isEmpty()) {
            binding.tvWrongQuestions.visibility = View.GONE
            binding.tvWrongQuestions.text = ""
            return
        }

        binding.tvWrongQuestions.visibility = View.VISIBLE
        binding.tvWrongQuestions.text = buildString {
            append("Danh sách câu sai:")
            wrongQuestions.take(5).forEach { item ->
                append("\n\nCâu ${item.questionNumber.coerceAtLeast(item.questionIndex + 1)}")
                if (item.question.isNotBlank()) append(": ${item.question}")
                formatAnswer(item.selectedAnswer, item.selectedAnswerText).takeIf { it.isNotBlank() }?.let {
                    append("\nBạn chọn: $it")
                }
                formatAnswer(item.correctAnswer, item.correctAnswerText).takeIf { it.isNotBlank() }?.let {
                    append("\nĐáp án đúng: $it")
                }
                if (item.explanation.isNotBlank()) append("\nGiải thích: ${item.explanation}")
            }
            if (wrongQuestions.size > 5) {
                append("\n\nCòn ${wrongQuestions.size - 5} câu sai khác. Hãy làm lại quiz để ôn tập tiếp.")
            }
        }
    }

    private fun formatAnswer(key: String, text: String): String {
        val answerKey = key.trim()
        val answerText = text.trim()
        return when {
            answerKey.isNotBlank() && answerText.isNotBlank() -> "$answerKey. $answerText"
            answerKey.isNotBlank() -> answerKey
            else -> answerText
        }
    }

    private fun buildFallbackRecommendations(
        accuracy: Int,
        completion: Double,
        total: Int,
        correct: Int,
    ): List<LearningRecommendation> {
        val wrongCount = (total - correct).coerceAtLeast(0)
        val items = mutableListOf<LearningRecommendation>()
        if (accuracy < 50) {
            items += LearningRecommendation(
                type = "retake_quiz",
                title = "Làm lại quiz",
                message = "Điểm của bạn dưới 50%, hãy làm lại quiz để củng cố kiến thức.",
            )
            items += LearningRecommendation(
                type = "create_flashcard",
                title = "Tạo flashcard ôn tập",
                message = "Bạn có thể tạo flashcard từ tài liệu này để ghi nhớ tốt hơn các phần còn yếu.",
            )
        }
        if (completion < 80) {
            items += LearningRecommendation(
                type = "continue_learning",
                title = "Tiếp tục học",
                message = "Bạn chưa hoàn thành hết quiz, hãy tiếp tục học để không bỏ sót nội dung quan trọng.",
            )
        }
        if (wrongCount > 0) {
            items += LearningRecommendation(
                type = "review_wrong_questions",
                title = "Ôn lại câu sai",
                message = "Bạn sai $wrongCount câu. Hãy xem lại đáp án và làm lại quiz.",
            )
        }
        if (items.isEmpty()) {
            items += LearningRecommendation(
                type = "keep_practicing",
                title = "Duy trì luyện tập",
                message = "Kết quả của bạn khá tốt. Bạn có thể thử quiz khó hơn hoặc ôn tập thêm bằng flashcard.",
            )
        }
        return items
    }

    private fun decodeRecommendations(): List<LearningRecommendation> {
        val raw = arguments?.getString(ARG_RECOMMENDATIONS_JSON).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            resultJson.decodeFromString<List<LearningRecommendation>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun decodeWrongQuestions(): List<WrongQuestionInsight> {
        val raw = arguments?.getString(ARG_WRONG_QUESTIONS_JSON).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            resultJson.decodeFromString<List<WrongQuestionInsight>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun loadHistoryInsightsIfNeeded() {
        if (decodeRecommendations().isNotEmpty() || decodeWrongQuestions().isNotEmpty()) return
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        val attemptId = arguments?.getString(ARG_ATTEMPT_ID).orEmpty()
        if (userId.isBlank() || attemptId.isBlank()) return

        binding.tvLearningSuggestions.text = "AI đang tải lại gợi ý học tập từ kết quả quiz..."
        viewModel.loadAttemptInsights(userId = userId, attemptId = attemptId)
    }

    private fun observeInsights() {
        viewModel.insightState.observe(viewLifecycleOwner) { state ->
            when (state) {
                ResultInsightState.Idle -> Unit
                ResultInsightState.Loading -> Unit
                is ResultInsightState.Loaded -> {
                    if (state.attemptId != arguments?.getString(ARG_ATTEMPT_ID).orEmpty()) return@observe
                    val correct = arguments?.getInt(ARG_CORRECT_COUNT) ?: 0
                    val total = (arguments?.getInt(ARG_TOTAL_QUESTIONS) ?: 0).coerceAtLeast(1)
                    val accuracy = ((correct.toFloat() / total.toFloat()) * 100).toInt()
                    renderLearningInsights(
                        accuracy = accuracy,
                        completion = arguments?.getDouble(ARG_COMPLETION_PERCENT) ?: accuracy.toDouble(),
                        total = total,
                        correct = correct,
                        recommendationsOverride = state.recommendations,
                        wrongQuestionsOverride = state.wrongQuestions,
                        aiGeneratedOverride = state.aiGenerated,
                    )
                }
                is ResultInsightState.Error -> {
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupActions() {
        binding.btnFinishSave.setOnClickListener {
            val options = NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, true)
                .build()
            findNavController().navigate(R.id.homeFragment, null, options)
        }
        binding.btnRetakeQuiz.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val attemptId = arguments?.getString(ARG_ATTEMPT_ID).orEmpty()
            if (attemptId.isBlank()) {
                openStartQuiz()
            } else {
                viewModel.deleteAttemptForRetake(userId = userId, attemptId = attemptId)
            }
        }
        binding.btnQRShare.setOnClickListener {
            findNavController().navigate(
                R.id.qrShareFragment,
                bundleOf(
                    QrShareFragment.ARG_QUIZ_ID to arguments?.getString(ARG_QUIZ_ID).orEmpty(),
                    QrShareFragment.ARG_FILE_NAME to arguments?.getString(ARG_FILE_NAME).orEmpty(),
                ),
            )
        }
    }

    private fun applyScoreRingColor(accuracy: Int) {
        val ringColor = when {
            accuracy >= 80 -> Color.parseColor("#10B981")
            accuracy >= 50 -> Color.parseColor("#075FC4")
            else -> Color.parseColor("#EF4444")
        }
        binding.scoreRing.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
            setStroke(dp(9), ringColor)
        }
        binding.tvScorePercent.setTextColor(ringColor)
    }

    private fun observeRetake() {
        viewModel.retakeState.observe(viewLifecycleOwner) { state ->
            when (state) {
                RetakeState.Idle -> Unit
                RetakeState.Loading -> {
                    binding.btnRetakeQuiz.isEnabled = false
                    binding.btnRetakeQuiz.alpha = 0.55f
                }
                RetakeState.Deleted -> {
                    binding.btnRetakeQuiz.isEnabled = true
                    binding.btnRetakeQuiz.alpha = 1f
                    openStartQuiz()
                }
                is RetakeState.Error -> {
                    binding.btnRetakeQuiz.isEnabled = true
                    binding.btnRetakeQuiz.alpha = 1f
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openStartQuiz() {
        findNavController().navigate(
            R.id.startQuizFragment,
            bundleOf(
                StartQuizFragment.ARG_QUIZ_ID to arguments?.getString(ARG_QUIZ_ID).orEmpty(),
                StartQuizFragment.ARG_FILE_NAME to arguments?.getString(ARG_FILE_NAME).orEmpty(),
                StartQuizFragment.ARG_QUIZ_TYPE to arguments?.getString(ARG_QUIZ_TYPE).orEmpty(),
                StartQuizFragment.ARG_DIFFICULTY to arguments?.getString(ARG_DIFFICULTY).orEmpty(),
                StartQuizFragment.ARG_QUESTION_COUNT to (arguments?.getInt(ARG_QUESTION_COUNT) ?: 0),
            ),
            NavOptions.Builder()
                .setPopUpTo(R.id.resultQuizFragment, true)
                .build(),
        )
    }

    private fun formatTime(seconds: Int): String {
        val minutes = seconds / 60
        val remainSeconds = seconds % 60
        return "$minutes:${remainSeconds.toString().padStart(2, '0')}"
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
