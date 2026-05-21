package com.example.studyassistant.ui.quiz.previewquiz

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentStartQuizBinding
import com.example.studyassistant.ui.quiz.quiz.QuizFragment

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
    }

    private fun renderInfo() {
        val fileName = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        val quizType = arguments?.getString(ARG_QUIZ_TYPE).orEmpty()
        val difficulty = arguments?.getString(ARG_DIFFICULTY).orEmpty()
        val questionCount = arguments?.getInt(ARG_QUESTION_COUNT) ?: 0

        binding.tvTopic.text = fileName
        binding.tvFormat.text = when (quizType) {
            "true_false" -> "True / False"
            else -> "Multiple Choice"
        }
        binding.tvDifficulty.text = when (difficulty) {
            "easy" -> "Easy"
            "medium" -> "Medium"
            "hard" -> "Hard"
            else -> difficulty.ifBlank { "Hard" }
        }
        binding.tvQuestions.text = "$questionCount Questions"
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
