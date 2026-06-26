package com.example.studyassistant.ui.quiz.quiz

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.data.QuizOption
import com.example.studyassistant.databinding.FragmentQuizBinding
import com.example.studyassistant.ui.quiz.resultquiz.ResultQuizFragment
import com.example.studyassistant.utils.SessionManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class QuizFragment : Fragment() {

    companion object {
        const val ARG_QUIZ_ID = "arg_quiz_id"
    }

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!
    private val viewModel: QuizViewModel by activityViewModels()
    private val resultJson = Json {
        ignoreUnknownKeys = true
    }
    private var finishHandled = false
    private var lastErrorMessage: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        val quizId = arguments?.getString(ARG_QUIZ_ID).orEmpty()

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnNext.setOnClickListener {
            viewModel.nextQuestion(userId)
        }

        viewModel.loadQuiz(userId = userId, quizId = quizId)
        viewModel.state.observe(viewLifecycleOwner) { state ->
            render(state, userId)
        }
    }

    private fun render(state: QuizUiState, userId: String) {
        state.error?.takeIf { it.isNotBlank() && it != lastErrorMessage }?.let {
            lastErrorMessage = it
            Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
        }

        val quiz = state.quiz
        val questions = quiz?.questions.orEmpty()
        val currentQuestion = questions.getOrNull(state.currentIndex)
        val total = questions.size.coerceAtLeast(1)
        val questionNumber = (state.currentIndex + 1).coerceAtMost(total)
        val progressPercent = ((questionNumber.toFloat() / total.toFloat()) * 100).toInt()

        binding.tvQuestionProgress.text = "Câu hỏi $questionNumber/$total"
        binding.tvPercentComplete.text = "Hoàn thành $progressPercent%"
        binding.progressQuiz.progress = progressPercent
        binding.tvDocumentName.text = "${quiz?.fileName.orEmpty().ifBlank { "Document" }}"
        binding.tvDifficulty.text = difficultyLabel(quiz?.difficulty.orEmpty())
        binding.tvTime.text = formatTime(state.elapsedSeconds)
        binding.tvQuestion.text = currentQuestion?.question.orEmpty()

        binding.optionsContainer.removeAllViews()
        currentQuestion?.options.orEmpty().forEach { option ->
            binding.optionsContainer.addView(
                createOptionView(
                    option = option,
                    selectedKey = state.selectedAnswer?.selectedAnswer.orEmpty(),
                    correctKey = state.selectedAnswer?.correctAnswer.orEmpty(),
                    isAnswered = state.selectedAnswer != null,
                    isSubmitting = state.isSubmitting || state.attempt == null,
                    onClick = { viewModel.submitAnswer(userId, option.key) },
                ),
            )
        }

        val hasAnswer = state.selectedAnswer != null
        binding.explanationCard.visibility = if (hasAnswer) View.VISIBLE else View.GONE
        binding.tvExplanation.text = currentQuestion?.explanation.orEmpty()
        binding.btnNext.isEnabled = hasAnswer && !state.isSubmitting && state.attempt != null && !state.isFinished
        binding.btnNext.alpha = if (binding.btnNext.isEnabled) 1f else 0.55f
        binding.btnNext.text = if (state.currentIndex >= total - 1) "Hoàn thành" else "Câu tiếp theo"

        if (state.isFinished && !finishHandled) {
            finishHandled = true
            binding.btnNext.text = "Đã hoàn thành"
            binding.btnNext.isEnabled = false
            binding.btnNext.alpha = 0.55f
            val options = NavOptions.Builder()
                .setPopUpTo(R.id.quizFragment, true)
                .build()
            findNavController().navigate(
                R.id.resultQuizFragment,
                bundleOf(
                    ResultQuizFragment.ARG_ATTEMPT_ID to state.attempt?.attemptId.orEmpty(),
                    ResultQuizFragment.ARG_QUIZ_ID to state.quiz?.quizId.orEmpty(),
                    ResultQuizFragment.ARG_FILE_NAME to state.quiz?.fileName.orEmpty(),
                    ResultQuizFragment.ARG_QUIZ_TYPE to state.quiz?.quizType.orEmpty(),
                    ResultQuizFragment.ARG_DIFFICULTY to state.quiz?.difficulty.orEmpty(),
                    ResultQuizFragment.ARG_QUESTION_COUNT to (state.quiz?.questionCount ?: total),
                    ResultQuizFragment.ARG_CORRECT_COUNT to (state.attempt?.correctCount ?: 0),
                    ResultQuizFragment.ARG_TOTAL_QUESTIONS to (state.attempt?.totalQuestions ?: total),
                    ResultQuizFragment.ARG_COMPLETION_PERCENT to (state.attempt?.completionPercent ?: 0.0),
                    ResultQuizFragment.ARG_ELAPSED_SECONDS to (state.attempt?.elapsedSeconds ?: state.elapsedSeconds),
                    ResultQuizFragment.ARG_RECOMMENDATIONS_JSON to resultJson.encodeToString(state.recommendations),
                    ResultQuizFragment.ARG_WRONG_QUESTIONS_JSON to resultJson.encodeToString(state.wrongQuestions),
                    ResultQuizFragment.ARG_AI_GENERATED to state.aiGenerated,
                ),
                options,
            )
        }
    }

    private fun createOptionView(
        option: QuizOption,
        selectedKey: String,
        correctKey: String,
        isAnswered: Boolean,
        isSubmitting: Boolean,
        onClick: () -> Unit,
    ): View {
        val context = requireContext()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
            background = ContextCompat.getDrawable(context, optionBackground(option.key, selectedKey, correctKey, isAnswered))
            isEnabled = !isAnswered && !isSubmitting
            setOnClickListener {
                if (!isAnswered && !isSubmitting) onClick()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(74),
            ).apply {
                bottomMargin = dp(10)
            }
        }

        val badge = TextView(context).apply {
            text = option.key
            gravity = android.view.Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.blue))
            textSize = 12f
            background = ContextCompat.getDrawable(context, R.drawable.bg_quiz_answer_selected)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
        }
        val text = TextView(context).apply {
            text = option.text
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, android.R.color.black))
            textSize = 12f
            maxLines = 3
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(5)
            }
        }

        row.addView(badge)
        row.addView(text)
        return row
    }

    private fun optionBackground(
        key: String,
        selectedKey: String,
        correctKey: String,
        isAnswered: Boolean,
    ): Int {
        if (!isAnswered) return R.drawable.bg_quiz_answer_default
        return when {
            key == correctKey -> R.drawable.bg_quiz_answer_correct
            key == selectedKey && selectedKey != correctKey -> R.drawable.bg_quiz_answer_wrong
            else -> R.drawable.bg_quiz_answer_default
        }
    }

    private fun difficultyLabel(value: String): String {
        return when (value) {
            "easy" -> "Dễ"
            "medium" -> "Trung bình"
            "hard" -> "Khó"
            else -> value.ifBlank { "Không rõ" }
        }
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
