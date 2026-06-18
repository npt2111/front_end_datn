package com.example.studyassistant.ui.upload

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
import com.example.studyassistant.databinding.FragmentResultUploadBinding
import com.example.studyassistant.ui.chat.chatdoc.ChatDocumentFragment
import com.example.studyassistant.ui.flashcard.CreatFlashCardFragment
import com.example.studyassistant.ui.mindmap.MindMapFragment
import com.example.studyassistant.ui.quiz.CreatQuizFragment


class ResultUploadFragment : Fragment() {

    companion object {
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_WORD_COUNT = "arg_word_count"
        const val ARG_CREATED_AT = "arg_created_at"
    }

    private val viewModel: ResultUploadViewModel by activityViewModels()
    private var _binding: FragmentResultUploadBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentResultUploadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initDataFromArguments()
        setupActions()
        observeState()
    }

    private fun initDataFromArguments() {
        val fileName = arguments?.getString(ARG_FILE_NAME)
        val readId = arguments?.getString(ARG_READ_ID)
        val wordCount = arguments?.getInt(ARG_WORD_COUNT) ?: 0
        val createdAt = arguments?.getString(ARG_CREATED_AT)
        viewModel.setResultData(
            fileName = fileName,
            readResultId = readId,
            wordCount = wordCount,
            createdAt = createdAt,
        )
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnMindMap.setOnClickListener {
            val state = viewModel.state.value
            if (state?.readResultId.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Thieu ket qua doc file.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findNavController().navigate(
                R.id.mindMapFragment,
                bundleOf(
                    MindMapFragment.ARG_READ_ID to state?.readResultId,
                    MindMapFragment.ARG_FILE_NAME to state?.fileName,
                ),
            )
        }
        binding.btnChat.setOnClickListener {
            val state = viewModel.state.value
            if (state?.readResultId.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Thieu ket qua doc file.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findNavController().navigate(
                R.id.chatDocumentFragment,
                bundleOf(
                    ChatDocumentFragment.ARG_READ_ID to state?.readResultId,
                    ChatDocumentFragment.ARG_FILE_NAME to state?.fileName,
                ),
            )
        }
        binding.btnFlashCard.setOnClickListener {
            val state = viewModel.state.value
            if (state?.readResultId.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Thieu ket qua doc file.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findNavController().navigate(
                R.id.creatFlashCardFragment,
                bundleOf(
                    CreatFlashCardFragment.ARG_READ_ID to state?.readResultId,
                    CreatFlashCardFragment.ARG_FILE_NAME to state?.fileName,
                ),
            )
        }
        binding.btnQuiz.setOnClickListener {
            val state = viewModel.state.value
            if (state?.readResultId.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Thieu ket qua doc file.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findNavController().navigate(
                R.id.creatQuizFragment,
                bundleOf(
                    CreatQuizFragment.ARG_READ_ID to state?.readResultId,
                    CreatQuizFragment.ARG_FILE_NAME to state?.fileName,
                ),
            )
        }
    }
    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.tvFileTitle.text = state.fileName
            binding.tvNameDocument.text = state.timeAgo.ifBlank { "New Document" }
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
