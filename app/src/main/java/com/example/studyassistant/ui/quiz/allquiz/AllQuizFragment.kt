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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentAllQuizBinding
import com.example.studyassistant.ui.quiz.resultquiz.ResultQuizFragment
import com.example.studyassistant.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AllQuizFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
    }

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
        startAutoRefresh()
    }

    override fun onResume() {
        super.onResume()
        refreshCurrentPage()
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
        binding.btnPrevPage.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val currentPage = viewModel.state.value?.pageIndex ?: 0
            viewModel.loadQuizzes(userId = userId, pageIndex = currentPage - 1, forceRefresh = true)
        }
        binding.btnNextPage.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val currentPage = viewModel.state.value?.pageIndex ?: 0
            viewModel.loadQuizzes(userId = userId, pageIndex = currentPage + 1, forceRefresh = true)
        }
    }

    private fun observeData() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            val items = state.quizzes.map {
                it.copy(timeLabel = it.timeLabel.ifBlank { "" })
            }
            quizAdapter.submitItems(items)
            binding.progressLoading.visibility = if (state.isLoading && state.quizzes.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.rvAllQuiz.visibility = if (state.isLoading && state.quizzes.isEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }
            binding.tvEmpty.visibility = if (!state.isLoading && state.quizzes.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.tvPageIndicator.text = state.pageLabel
            binding.btnPrevPage.isEnabled = !state.isLoading && state.pageIndex > 0
            binding.btnNextPage.isEnabled = !state.isLoading && state.hasNextPage
            binding.paginationBar.visibility = if (!state.isLoading || state.quizzes.isNotEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(AUTO_REFRESH_DELAY_MS)
                    refreshCurrentPage()
                }
            }
        }
    }

    private fun refreshCurrentPage() {
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        val currentPage = viewModel.state.value?.pageIndex ?: 0
        viewModel.loadQuizzes(userId = userId, pageIndex = currentPage, forceRefresh = true)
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
