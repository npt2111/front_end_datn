package com.example.studyassistant.ui.quiz.allquiz

import androidx.fragment.app.activityViewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentAllQuizBinding
import com.example.studyassistant.ui.quiz.resultquiz.ResultQuizFragment
import com.example.studyassistant.utils.SessionManager

class AllQuizFragment : Fragment() {
    private val viewModel: AllQuizViewModel by activityViewModels()
    private var _binding: FragmentAllQuizBinding? = null
    private val binding get() = _binding!!

    private val quizAdapter = AllQuizAdapter(
        onItemClick = { item -> openQuiz(item) },
        onDeleteClick = { item -> deleteQuiz(item) },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAllQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupActions()
        observeData()
        viewModel.loadQuizzes(SessionManager.getUserId(requireContext()).orEmpty())
    }

    private fun setupRecyclerView() {
        binding.rvAllQuiz.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = quizAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun observeData() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            val items = state.quizzes.map {
                it.copy(timeLabel = it.timeLabel.ifBlank { "" })
            }
            quizAdapter.submitItems(items)
            binding.tvEmpty.visibility = if (!state.isLoading && state.quizzes.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openQuiz(item: AllQuizItem) {
        findNavController().navigate(
            R.id.resultQuizFragment,
            bundleOf(
                ResultQuizFragment.ARG_ATTEMPT_ID to item.attemptId,
                ResultQuizFragment.ARG_QUIZ_ID to item.quizId,
                ResultQuizFragment.ARG_FILE_NAME to item.title,
                ResultQuizFragment.ARG_QUIZ_TYPE to item.quizType,
                ResultQuizFragment.ARG_DIFFICULTY to item.difficulty,
                ResultQuizFragment.ARG_QUESTION_COUNT to item.questionCount,
                ResultQuizFragment.ARG_CORRECT_COUNT to item.correctCount,
                ResultQuizFragment.ARG_TOTAL_QUESTIONS to item.totalQuestions,
                ResultQuizFragment.ARG_COMPLETION_PERCENT to item.completionPercent,
                ResultQuizFragment.ARG_ELAPSED_SECONDS to item.elapsedSeconds,
            ),
        )
    }

    private fun deleteQuiz(item: AllQuizItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Xoa quiz?")
            .setMessage("Ban co chac muon xoa \"${item.title}\" khong?")
            .setNegativeButton("Khong", null)
            .setPositiveButton("Xoa") { _, _ ->
                val userId = SessionManager.getUserId(requireContext()).orEmpty()
                viewModel.deleteQuiz(userId = userId, quizId = item.quizId) {
                    Toast.makeText(requireContext(), "Da xoa quiz.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
