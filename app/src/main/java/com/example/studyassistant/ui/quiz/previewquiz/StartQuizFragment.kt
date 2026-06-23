package com.example.studyassistant.ui.quiz.previewquiz

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentStartQuizBinding
import com.example.studyassistant.ui.quiz.quiz.QuizFragment
import com.example.studyassistant.ui.quiz.quiz.QuizViewModel
import com.example.studyassistant.utils.SessionManager

class StartQuizFragment : Fragment() {

    companion object {
        const val ARG_QUIZ_ID = "arg_quiz_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_QUIZ_TYPE = "arg_quiz_type"
        const val ARG_DIFFICULTY = "arg_difficulty"
        const val ARG_QUESTION_COUNT = "arg_question_count"
    }

    private var _binding: FragmentStartQuizBinding? = null
    private val binding get() = _binding!!
    private val quizViewModel: QuizViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStartQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        renderInfo()
        setupActions()
        prefetchQuiz()
    }

    private fun renderInfo() {
        val fileName = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        val quizType = arguments?.getString(ARG_QUIZ_TYPE).orEmpty()
        val difficulty = arguments?.getString(ARG_DIFFICULTY).orEmpty()
        val questionCount = arguments?.getInt(ARG_QUESTION_COUNT) ?: 0

        binding.tvTopic.text = fileName
        binding.tvFormat.text = when (quizType) {
            "true_false" -> "Đúng/Sai"
            else -> "Nhiều đáp án"
        }
        binding.tvDifficulty.text = when (difficulty) {
            "easy" -> "Dễ"
            "medium" -> "Trung bình"
            "hard" -> "Khó"
            else -> difficulty.ifBlank { "Khó" }
        }
        binding.tvQuestions.text = "$questionCount Câu hỏi"
    }

    private fun setupActions() {
        binding.btnGoBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnStartQuiz.setOnClickListener {
            findNavController().navigate(
                R.id.quizFragment,
                bundleOf(
                    QuizFragment.ARG_QUIZ_ID to arguments?.getString(ARG_QUIZ_ID).orEmpty(),
                ),
            )
        }
    }

    private fun prefetchQuiz() {
        quizViewModel.prefetchQuiz(
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
            quizId = arguments?.getString(ARG_QUIZ_ID).orEmpty(),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
