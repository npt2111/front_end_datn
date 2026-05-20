package com.example.studyassistant.ui.upload

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentResultUploadBinding

class ResultUploadFragment : Fragment() {

    companion object {
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_SUMMARY = "arg_summary"
        const val ARG_KEY_POINTS = "arg_key_points"
        const val ARG_JOB_ID = "arg_job_id"
    }

    private val viewModel: ResultUploadViewModel by viewModels()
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
        val summary = arguments?.getString(ARG_SUMMARY)
        val keyPoints = arguments?.getStringArrayList(ARG_KEY_POINTS)?.toList().orEmpty()
        viewModel.setResultData(
            fileName = fileName,
            summary = summary,
            keyPoints = keyPoints,
        )
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnMindMap.setOnClickListener {
            Toast.makeText(requireContext(), "Mind Map feature is coming soon.", Toast.LENGTH_SHORT).show()
        }
        binding.btnChat.setOnClickListener {
            Toast.makeText(requireContext(), "Chat feature is coming soon.", Toast.LENGTH_SHORT).show()
        }
        binding.btnFlashCard.setOnClickListener {
            Toast.makeText(requireContext(), "Flash Card feature is coming soon.", Toast.LENGTH_SHORT).show()
        }
        binding.btnQuiz.setOnClickListener {
            Toast.makeText(requireContext(), "Quiz feature is coming soon.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.tvFileTitle.text = state.fileName
            //binding.tvFileMeta.text = state.fileMeta
            binding.tvSummaryContent.text = state.summary
            renderKeyPoints(state.keyPoints)
        }
    }

    private fun renderKeyPoints(points: List<String>) {
        binding.layoutKeyPoints.removeAllViews()

        val source = if (points.isEmpty()) {
            listOf(getString(R.string.result_default_point))
        } else {
            points
        }

        for (point in source) {
            val itemView = layoutInflater.inflate(
                R.layout.item_result_key_point,
                binding.layoutKeyPoints,
                false,
            )
            itemView.findViewById<TextView>(R.id.tvKeyPointText).text = point
            binding.layoutKeyPoints.addView(itemView)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
