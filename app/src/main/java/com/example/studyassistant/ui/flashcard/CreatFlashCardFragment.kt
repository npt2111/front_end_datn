package com.example.studyassistant.ui.flashcard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentCreatFlashCardBinding
import com.example.studyassistant.ui.flashcard.start.StartFlCardFragment
import com.example.studyassistant.utils.SessionManager

class CreatFlashCardFragment : Fragment() {
    companion object {
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_FILE_NAME = "arg_file_name"
    }

    private val viewModel: CreatFlashCardViewModel by activityViewModels()
    private var _binding: FragmentCreatFlashCardBinding? = null
    private val binding get() = _binding!!
    private var handledFlashcardId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCreatFlashCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvDocumentName.text = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        setupActions()
        observeState()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnEasy.setOnClickListener { viewModel.selectDifficulty("easy") }
        binding.btnMedium.setOnClickListener { viewModel.selectDifficulty("medium") }
        binding.btnHard.setOnClickListener { viewModel.selectDifficulty("hard") }
        binding.btnCount10.setOnClickListener { viewModel.selectCardCount(10) }
        binding.btnCount20.setOnClickListener { viewModel.selectCardCount(20) }
        binding.btnCount30.setOnClickListener { viewModel.selectCardCount(30) }
        binding.btnStartGenerating.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val readId = arguments?.getString(ARG_READ_ID).orEmpty()
            viewModel.generate(userId = userId, readId = readId)
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            renderDifficulty(state.difficulty)
            renderCount(state.cardCount)
            binding.generatingCard.visibility = if (state.isGenerating) View.VISIBLE else View.GONE
            binding.btnStartGenerating.isEnabled = !state.isGenerating
            binding.btnStartGenerating.alpha = if (state.isGenerating) 0.55f else 1f

            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }

            val flashcardId = state.flashcard?.flashcardId.orEmpty()
            if (flashcardId.isNotBlank() && handledFlashcardId != flashcardId) {
                handledFlashcardId = flashcardId
                findNavController().navigate(
                    R.id.startFlCardFragment,
                    bundleOf(
                        StartFlCardFragment.ARG_FLASHCARD_ID to flashcardId,
                        StartFlCardFragment.ARG_FILE_NAME to (state.flashcard?.fileName
                            ?: arguments?.getString(ARG_FILE_NAME).orEmpty()),
                        StartFlCardFragment.ARG_DIFFICULTY to (state.flashcard?.difficulty ?: state.difficulty),
                        StartFlCardFragment.ARG_CARD_COUNT to if ((state.flashcard?.cardCount ?: 0) > 0) {
                            state.flashcard?.cardCount
                        } else {
                            state.cardCount
                        },
                    ),
                )
            }
        }
    }

    private fun renderDifficulty(selected: String) {
        setSelected(binding.btnEasy, selected == "easy")
        setSelected(binding.btnMedium, selected == "medium")
        setSelected(binding.btnHard, selected == "hard")
    }

    private fun renderCount(selected: Int) {
        setSelected(binding.btnCount10, selected == 10)
        setSelected(binding.btnCount20, selected == 20)
        setSelected(binding.btnCount30, selected == 30)
    }

    private fun setSelected(view: TextView, selected: Boolean) {
        view.background = ContextCompat.getDrawable(
            requireContext(),
            if (selected) R.drawable.bg_quiz_count_selected else R.drawable.bg_quiz_option_unselected,
        )
        view.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.blue else android.R.color.black,
            ),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
