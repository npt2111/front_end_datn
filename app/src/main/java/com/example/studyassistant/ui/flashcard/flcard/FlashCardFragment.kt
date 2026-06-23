package com.example.studyassistant.ui.flashcard.flcard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentFlashCardBinding
import com.example.studyassistant.ui.flashcard.resultflcard.ResultFlCardFragment
import com.example.studyassistant.utils.SessionManager

class FlashCardFragment : Fragment() {

    companion object {
        const val ARG_FLASHCARD_ID = "arg_flashcard_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_DIFFICULTY = "arg_difficulty"
    }

    private val viewModel: FlashCardViewModel by activityViewModels()
    private var _binding: FragmentFlashCardBinding? = null
    private val binding get() = _binding!!
    private var lastError: String? = null
    private var finishHandled = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentFlashCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActions()
        viewModel.loadFlashcard(
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
            flashcardId = arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
        )
        observeState()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.cardFlash.setOnClickListener { flipCard() }
        binding.btnFlip.setOnClickListener { flipCard() }
        binding.btnPrev.setOnClickListener { viewModel.previousCard() }
        binding.btnNext.setOnClickListener {
            viewModel.nextCard(SessionManager.getUserId(requireContext()).orEmpty())
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            if (!state.error.isNullOrBlank() && state.error != lastError) {
                lastError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
            render(state)
            if (state.isFinished && !finishHandled) {
                finishHandled = true
                findNavController().navigate(
                    R.id.resultFlCardFragment,
                    bundleOf(
                        ResultFlCardFragment.ARG_FLASHCARD_ID to state.flashcard?.flashcardId.orEmpty(),
                        ResultFlCardFragment.ARG_FILE_NAME to (state.flashcard?.fileName
                            ?: arguments?.getString(ARG_FILE_NAME).orEmpty()),
                        ResultFlCardFragment.ARG_DIFFICULTY to (state.flashcard?.difficulty
                            ?: arguments?.getString(ARG_DIFFICULTY).orEmpty()),
                        ResultFlCardFragment.ARG_CARD_COUNT to (state.attempt?.totalCards
                            ?: state.flashcard?.cards?.size ?: 0),
                        ResultFlCardFragment.ARG_VIEWED_COUNT to (state.attempt?.viewedCount ?: 0),
                        ResultFlCardFragment.ARG_COMPLETION_PERCENT to (state.attempt?.completionPercent ?: 0.0),
                        ResultFlCardFragment.ARG_ELAPSED_SECONDS to (state.attempt?.elapsedSeconds ?: state.elapsedSeconds),
                    ),
                )
            }
        }
    }

    private fun render(state: FlashCardUiState) {
        val flashcard = state.flashcard
        val cards = flashcard?.cards.orEmpty()
        val total = cards.size.coerceAtLeast(1)
        val currentNumber = (state.currentIndex + 1).coerceAtMost(total)
        val percent = ((currentNumber.toFloat() / total.toFloat()) * 100).toInt()
        val currentCard = cards.getOrNull(state.currentIndex)

        binding.tvCardProgress.text = "Thẻ $currentNumber/$total"
        binding.tvPercentComplete.text = "Hoàn thành $percent%"
        binding.progressFlashcard.progress = percent
        binding.tvDocumentName.text = "${(flashcard?.fileName ?: arguments?.getString(ARG_FILE_NAME)).orEmpty().ifBlank { "Document" }}"
        binding.tvDifficulty.text = difficultyLabel(flashcard?.difficulty ?: arguments?.getString(ARG_DIFFICULTY).orEmpty())
        binding.tvTime.text = formatTime(state.elapsedSeconds)
        binding.tvSideLabel.text = if (state.isBackSide) "ĐÁP ÁN" else "CÂU HỎI"
        binding.tvCardText.text = if (state.isBackSide) {
            currentCard?.back.orEmpty()
        } else {
            currentCard?.front.orEmpty()
        }
        binding.tvTapHint.text = if (state.isBackSide) "Chạm để xem câu hỏi" else "Chạm để xem đáp án"
        binding.btnPrev.isEnabled = state.currentIndex > 0
        binding.btnPrev.alpha = if (state.currentIndex > 0) 1f else 0.45f
        binding.tvNextLabel.text = if (state.currentIndex >= total - 1) "Hoàn thành" else "Tiếp theo"
        binding.tvNextIcon.setImageResource(
            if (state.currentIndex >= total - 1) R.drawable.ic_result_check else R.drawable.ic_next_card,
        )
        binding.btnNext.isEnabled = !state.isSaving && state.attempt != null
        binding.btnNext.alpha = if (binding.btnNext.isEnabled) 1f else 0.55f
    }

    private fun flipCard() {
        val card = binding.cardFlash
        card.animate()
            .rotationY(90f)
            .setDuration(140)
            .withEndAction {
                viewModel.toggleSide()
                card.rotationY = -90f
                card.animate()
                    .rotationY(0f)
                    .setDuration(140)
                    .start()
            }
            .start()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
