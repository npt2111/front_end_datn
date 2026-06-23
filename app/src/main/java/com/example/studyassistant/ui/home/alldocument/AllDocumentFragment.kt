package com.example.studyassistant.ui.home.alldocument

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentAllDocumentBinding
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentAdapter
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentItem
import com.example.studyassistant.ui.upload.ResultUploadFragment
import com.example.studyassistant.utils.DialogUtils
import com.example.studyassistant.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AllDocumentFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
    }

    private val viewModel: AllDocumentViewModel by activityViewModels()
    private var _binding: FragmentAllDocumentBinding? = null
    private val binding get() = _binding!!

    private val documentAdapter = MyDocumentAdapter(
        onItemClick = { item -> openResult(item) },
        onDeleteClick = { item -> deleteDocument(item) },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAllDocumentBinding.inflate(inflater, container, false)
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
        binding.rvAllDocument.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = documentAdapter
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
            viewModel.loadDocuments(userId = userId, pageIndex = currentPage - 1, forceRefresh = true)
        }
        binding.btnNextPage.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val currentPage = viewModel.state.value?.pageIndex ?: 0
            viewModel.loadDocuments(userId = userId, pageIndex = currentPage + 1, forceRefresh = true)
        }
    }

    private fun observeData() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            documentAdapter.submitItems(state.documents)
            binding.progressLoading.visibility = if (state.isLoading && state.documents.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.rvAllDocument.visibility = if (state.isLoading && state.documents.isEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }
            binding.tvEmpty.visibility = if (!state.isLoading && state.documents.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.tvPageIndicator.text = state.pageLabel
            binding.btnPrevPage.isEnabled = !state.isLoading && state.pageIndex > 0
            binding.btnNextPage.isEnabled = !state.isLoading && state.hasNextPage
            binding.paginationBar.visibility = if (!state.isLoading || state.documents.isNotEmpty()) {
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
        viewModel.loadDocuments(userId = userId, pageIndex = currentPage, forceRefresh = true)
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
        DialogUtils.showConfirmDialog(
            context = requireContext(),
            title = "Xóa tài liệu?",
            message = "Bạn có chắc muốn xóa tài liệu \"${item.title}\" không?",
            positiveText = "Xóa",
            destructive = true,
        ) {
                val userId = SessionManager.getUserId(requireContext()).orEmpty()
                viewModel.deleteDocument(userId = userId, readId = item.readId) {
                    Toast.makeText(requireContext(), "Đã xóa tài liệu.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
