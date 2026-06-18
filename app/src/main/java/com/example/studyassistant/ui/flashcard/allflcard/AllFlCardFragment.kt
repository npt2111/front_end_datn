package com.example.studyassistant.ui.flashcard.allflcard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentAllFlCardBinding
import com.example.studyassistant.ui.flashcard.resultflcard.ResultFlCardFragment
import com.example.studyassistant.utils.SessionManager


class AllFlCardFragment : Fragment() {
    private val viewModel: AllFlCardViewModel by activityViewModels()
    private var _binding: FragmentAllFlCardBinding? = null
    private val binding get() = _binding!!

    private val flCardAdapter = AllFlCardAdapter(
        onItemClick = { item -> openResult(item) },
        onDeleteClick = { item -> deleteFlashCard(item) },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAllFlCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupActions()
        observeData()
        viewModel.loadFlashCards(SessionManager.getUserId(requireContext()).orEmpty())
    }

    private fun setupRecyclerView() {
        binding.rvAllFlCard.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = flCardAdapter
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
            flCardAdapter.submitItems(state.flashcards)
            binding.tvEmpty.visibility = if (!state.isLoading && state.flashcards.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openResult(item: AllFlCardItem) {
        findNavController().navigate(
            R.id.resultFlCardFragment,
            bundleOf(
                ResultFlCardFragment.ARG_FLASHCARD_ID to item.flashcardId,
                ResultFlCardFragment.ARG_FILE_NAME to item.title,
                ResultFlCardFragment.ARG_DIFFICULTY to item.difficulty,
                ResultFlCardFragment.ARG_CARD_COUNT to item.cardCount,
                ResultFlCardFragment.ARG_VIEWED_COUNT to item.viewedCount,
                ResultFlCardFragment.ARG_COMPLETION_PERCENT to item.completionPercent,
                ResultFlCardFragment.ARG_ELAPSED_SECONDS to item.elapsedSeconds,
            ),
        )
    }

    private fun deleteFlashCard(item: AllFlCardItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Xoa flashcard?")
            .setMessage("Ban co chac muon xoa \"${item.title}\" khong?")
            .setNegativeButton("Khong", null)
            .setPositiveButton("Xoa") { _, _ ->
                val userId = SessionManager.getUserId(requireContext()).orEmpty()
                viewModel.deleteFlashCard(userId = userId, flashcardId = item.flashcardId) {
                    Toast.makeText(requireContext(), "Da xoa flashcard.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
