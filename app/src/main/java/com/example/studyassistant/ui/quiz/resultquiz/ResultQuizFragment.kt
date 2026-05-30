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
import androidx.fragment.app.viewModels
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentResultQuizBinding
import com.example.studyassistant.ui.quiz.previewquiz.StartQuizFragment
import com.example.studyassistant.ui.share.quiz.QrShareFragment
import com.example.studyassistant.utils.SessionManager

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
    }

    private var _binding: FragmentResultQuizBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ResultQuizViewModel by viewModels()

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
        observeRetake()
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
        binding.tvPraise.text = when {
            accuracy >= 80 -> "Tuyệt vời!"
            accuracy >= 50 -> "Tốt lắm!"
            else -> "Ôn tập lại nào"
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
