package com.example.studyassistant.ui.home.Fragment.document

import androidx.fragment.app.viewModels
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
import com.example.studyassistant.databinding.FragmentMyDocumentBinding
import com.example.studyassistant.ui.upload.ResultUploadFragment
import com.example.studyassistant.utils.SessionManager

class MyDocumentFragment : Fragment() {

    private val viewModel: MyDocumentViewModel by viewModels()
    private var _binding: FragmentMyDocumentBinding? = null
    private val binding get() = _binding!!
    private val myDocumentAdapter = MyDocumentAdapter(
        onItemClick = { item -> openResult(item) },
        onDeleteClick = { item -> deleteDocument(item) },
    )


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyDocumentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeData()
        setupButton()
        loadDocuments()
    }

    private fun setupRecyclerView() {
        binding.rvMydocument.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = myDocumentAdapter
            setHasFixedSize(true)
        }
    }
    private fun setupButton() {
        binding.btnUploadMydo.setOnClickListener {
            findNavController().navigate(R.id.uploadFragment)
        }
        binding.btnQuizAll.setOnClickListener {
            findNavController().navigate(R.id.allQuizFragment)
        }
        binding.btnFlCardAll.setOnClickListener {
            findNavController().navigate(R.id.allFlCardFragment)
        }
        binding.tvViewAll.setOnClickListener {
            findNavController().navigate(R.id.allDocumentFragment)
        }
        binding.tvTodayTaskCount.setOnClickListener {
            if ((viewModel.state.value?.todayTaskCount ?: 0) > 0) {
                findNavController().navigate(R.id.planFragment)
            }
        }
    }

    private fun observeData() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            myDocumentAdapter.submitItems(state.documents)
            binding.tvDailyStreakDays.text = state.streakDays.toString()
            binding.tvTodayTaskCount.isEnabled = state.todayTaskCount > 0
            binding.tvTodayTaskCount.isClickable = state.todayTaskCount > 0
            binding.tvTodayTaskCount.text = if (state.todayTaskCount > 0) {
                "${state.todayTaskCount} nhiệm vụ"
            } else {
                "Không có nhiệm vụ nào"
            }
            if (!state.error.isNullOrBlank()) {
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadDocuments() {
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        viewModel.loadRecentDocuments(userId)
        viewModel.loadDailySummary(userId)
    }

    private fun openResult(item: MyDocumentItem) {
        findNavController().navigate(
            R.id.resultUploadFragment,
            bundleOf(
                ResultUploadFragment.ARG_FILE_NAME to item.title,
                ResultUploadFragment.ARG_READ_ID to item.readId,
                ResultUploadFragment.ARG_WORD_COUNT to item.wordCount,
                ResultUploadFragment.ARG_CREATED_AT to item.createdAt,
            ),
        )
    }

    private fun deleteDocument(item: MyDocumentItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Xoa document?")
            .setMessage("Ban co chac muon xoa \"${item.title}\" khong?")
            .setNegativeButton("Khong", null)
            .setPositiveButton("Xoa") { _, _ ->
                val userId = SessionManager.getUserId(requireContext()).orEmpty()
                viewModel.deleteDocument(userId = userId, readId = item.readId) {
                    Toast.makeText(requireContext(), "Da xoa document.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
