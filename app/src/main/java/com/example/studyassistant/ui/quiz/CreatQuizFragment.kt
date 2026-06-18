package com.example.studyassistant.ui.quiz

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentCreatQuizBinding
import com.example.studyassistant.ui.quiz.previewquiz.StartQuizFragment
import com.example.studyassistant.utils.SessionManager

class CreatQuizFragment : Fragment() {

    companion object {
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_FILE_NAME = "arg_file_name"
    }

    private val viewModel: CreatQuizViewModel by activityViewModels()
    private var _binding: FragmentCreatQuizBinding? = null
    private val binding get() = _binding!!

    private val readId: String
        get() = arguments?.getString(ARG_READ_ID).orEmpty()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCreatQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvDocumentName.text = "${arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }}"
        setupActions()
        observeState()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnMultipleChoice.setOnClickListener {
            viewModel.setQuizType("multiple_choice")
        }
        binding.btnTrueFalse.setOnClickListener {
            viewModel.setQuizType("true_false")
        }
        binding.btnEasy.setOnClickListener {
            viewModel.setDifficulty("easy")
        }
        binding.btnMedium.setOnClickListener {
            viewModel.setDifficulty("medium")
        }
        binding.btnHard.setOnClickListener {
            viewModel.setDifficulty("hard")
        }
        binding.btnCount10.setOnClickListener {
            viewModel.setQuestionCount(10)
        }
        binding.btnCount20.setOnClickListener {
            viewModel.setQuestionCount(20)
        }
        binding.btnCount30.setOnClickListener {
            viewModel.setQuestionCount(30)
        }
        binding.btnStartGenerating.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            viewModel.generateQuiz(userId = userId, readId = readId)
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            renderSelection(state)
            binding.generatingCard.visibility = if (state.isGenerating) View.VISIBLE else View.GONE
            binding.btnStartGenerating.isEnabled = !state.isGenerating
            binding.btnStartGenerating.alpha = if (state.isGenerating) 0.65f else 1f
            binding.btnStartGenerating.text = if (state.isGenerating) {
                "Đang tạo..."
            } else {
                "Tạo Quiz"
            }

            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
            state.quiz?.takeIf { it.quizId != state.handledQuizId }?.let { quiz ->
                viewModel.markQuizHandled(quiz.quizId)
                findNavController().navigate(
                    R.id.startQuizFragment,
                    bundleOf(
                        StartQuizFragment.ARG_QUIZ_ID to quiz.quizId.orEmpty(),
                        StartQuizFragment.ARG_FILE_NAME to (quiz.fileName ?: arguments?.getString(ARG_FILE_NAME).orEmpty()),
                        StartQuizFragment.ARG_QUIZ_TYPE to (quiz.quizType ?: state.quizType),
                        StartQuizFragment.ARG_DIFFICULTY to (quiz.difficulty ?: state.difficulty),
                        StartQuizFragment.ARG_QUESTION_COUNT to if (quiz.questionCount > 0) quiz.questionCount else state.questionCount,
                    ),
                )
            }
        }
    }

    private fun renderSelection(state: CreatQuizUiState) {
        setSegmentSelected(binding.btnMultipleChoice, state.quizType == "multiple_choice")
        setSegmentSelected(binding.btnTrueFalse, state.quizType == "true_false")

        setPillSelected(binding.btnEasy, state.difficulty == "easy")
        setPillSelected(binding.btnMedium, state.difficulty == "medium")
        setPillSelected(binding.btnHard, state.difficulty == "hard")

        setCountSelected(binding.btnCount10, state.questionCount == 10)
        setCountSelected(binding.btnCount20, state.questionCount == 20)
        setCountSelected(binding.btnCount30, state.questionCount == 30)
    }

    private fun setSegmentSelected(view: TextView, selected: Boolean) {
        view.setBackgroundResource(if (selected) R.drawable.bg_quiz_option_unselected else 0)
        view.setTextColor(color(if (selected) R.color.result_blue else R.color.plan_text_secondary))
    }

    private fun setPillSelected(view: TextView, selected: Boolean) {
        view.setBackgroundResource(
            if (selected) R.drawable.bg_quiz_option_selected else R.drawable.bg_quiz_option_unselected
        )
        view.setTextColor(color(if (selected) R.color.white else R.color.plan_text_secondary))
    }

    private fun setCountSelected(view: TextView, selected: Boolean) {
        view.setBackgroundResource(
            if (selected) R.drawable.bg_quiz_count_selected else R.drawable.bg_quiz_option_unselected
        )
        view.setTextColor(color(if (selected) R.color.result_blue else R.color.plan_text_secondary))
    }

    private fun color(resId: Int): Int {
        return ContextCompat.getColor(requireContext(), resId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
