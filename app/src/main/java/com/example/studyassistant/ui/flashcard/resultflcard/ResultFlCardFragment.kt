package com.example.studyassistant.ui.flashcard.resultflcard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentResultFlCardBinding
import com.example.studyassistant.ui.flashcard.start.StartFlCardFragment
import com.example.studyassistant.ui.share.flcard.QrFlCardFragment

class ResultFlCardFragment : Fragment() {

    companion object {
        const val ARG_FLASHCARD_ID = "arg_flashcard_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_DIFFICULTY = "arg_difficulty"
        const val ARG_CARD_COUNT = "arg_card_count"
        const val ARG_VIEWED_COUNT = "arg_viewed_count"
        const val ARG_COMPLETION_PERCENT = "arg_completion_percent"
        const val ARG_ELAPSED_SECONDS = "arg_elapsed_seconds"
    }

    private var _binding: FragmentResultFlCardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentResultFlCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        renderResult()
        setupActions()
    }

    private fun renderResult() {
        val total = (arguments?.getInt(ARG_CARD_COUNT) ?: 0).coerceAtLeast(1)
        val viewed = (arguments?.getInt(ARG_VIEWED_COUNT) ?: total).coerceIn(0, total)
        val completion = arguments?.getDouble(ARG_COMPLETION_PERCENT) ?: ((viewed.toDouble() / total) * 100.0)
        val elapsed = arguments?.getInt(ARG_ELAPSED_SECONDS) ?: 0

        binding.tvScorePercent.text = "$viewed/$total"
        binding.tvPraise.text = if (viewed >= total) "Hoàn thành!" else "Tốt lắm!"
        binding.tvTimeSpent.text = formatTime(elapsed)
        binding.tvComplete.text = "${completion.toInt()}%"
    }

    private fun setupActions() {
        binding.btnFinishSave.setOnClickListener {
            val options = NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, true)
                .build()
            findNavController().navigate(R.id.homeFragment, null, options)
        }
        binding.btnRetake.setOnClickListener {
            findNavController().navigate(
                R.id.startFlCardFragment,
                bundleOf(
                    StartFlCardFragment.ARG_FLASHCARD_ID to arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
                    StartFlCardFragment.ARG_FILE_NAME to arguments?.getString(ARG_FILE_NAME).orEmpty(),
                    StartFlCardFragment.ARG_DIFFICULTY to arguments?.getString(ARG_DIFFICULTY).orEmpty(),
                    StartFlCardFragment.ARG_CARD_COUNT to (arguments?.getInt(ARG_CARD_COUNT) ?: 0),
                ),
                NavOptions.Builder()
                    .setPopUpTo(R.id.resultFlCardFragment, true)
                    .build(),
            )
        }
        binding.btnQRShare.setOnClickListener {
            findNavController().navigate(
                R.id.qrFlCardFragment,
                bundleOf(
                    QrFlCardFragment.ARG_FLASHCARD_ID to arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
                    QrFlCardFragment.ARG_FILE_NAME to arguments?.getString(ARG_FILE_NAME).orEmpty(),
                ),
            )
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
