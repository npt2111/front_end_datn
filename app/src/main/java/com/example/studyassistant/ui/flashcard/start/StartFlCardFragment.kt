package com.example.studyassistant.ui.flashcard.start

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentStartFlCardBinding
import com.example.studyassistant.ui.flashcard.flcard.FlashCardFragment
import com.example.studyassistant.ui.flashcard.flcard.FlashCardViewModel
import com.example.studyassistant.utils.SessionManager

class StartFlCardFragment : Fragment() {

    companion object {
        const val ARG_FLASHCARD_ID = "arg_flashcard_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_DIFFICULTY = "arg_difficulty"
        const val ARG_CARD_COUNT = "arg_card_count"
    }

    private var _binding: FragmentStartFlCardBinding? = null
    private val binding get() = _binding!!
    private val flashCardViewModel: FlashCardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStartFlCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        renderInfo()
        setupActions()
        prefetchFlashcard()
    }

    private fun renderInfo() {
        val fileName = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        val difficulty = arguments?.getString(ARG_DIFFICULTY).orEmpty()
        val cardCount = arguments?.getInt(ARG_CARD_COUNT) ?: 0

        binding.tvTopic.text = fileName
        binding.tvFormat.text = "Flash Card"
        binding.tvDifficulty.text = when (difficulty) {
            "easy" -> "Dễ"
            "medium" -> "Trung bình"
            "hard" -> "Khó"
            else -> difficulty.ifBlank { "Không rõ" }
        }
        binding.tvQuestions.text = "$cardCount thẻ"
    }

    private fun setupActions() {
        binding.btnGoBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnStartQuiz.setOnClickListener {
            findNavController().navigate(
                R.id.flashCardFragment,
                bundleOf(
                    FlashCardFragment.ARG_FLASHCARD_ID to arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
                    FlashCardFragment.ARG_FILE_NAME to arguments?.getString(ARG_FILE_NAME).orEmpty(),
                    FlashCardFragment.ARG_DIFFICULTY to arguments?.getString(ARG_DIFFICULTY).orEmpty(),
                ),
            )
        }
    }

    private fun prefetchFlashcard() {
        flashCardViewModel.prefetchFlashcard(
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
            flashcardId = arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
