package com.example.studyassistant.ui.chat.chatall

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentChatAllBinding
import com.example.studyassistant.ui.chat.chatdoc.ChatDocumentFragment
import com.example.studyassistant.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChatAllFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
    }

    private val viewModel: ChatAllViewModel by activityViewModels()
    private var _binding: FragmentChatAllBinding? = null
    private val binding get() = _binding!!

    private val chatAdapter = ChatAllAdapter(
        onItemClick = { item -> openChat(item) },
        onDeleteClick = { item -> deleteChat(item) },
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChatAllBinding.inflate(inflater, container, false)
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
        binding.rvAllChat.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = chatAdapter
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
            viewModel.loadChats(userId = userId, pageIndex = currentPage - 1, forceRefresh = true)
        }
        binding.btnNextPage.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            val currentPage = viewModel.state.value?.pageIndex ?: 0
            viewModel.loadChats(userId = userId, pageIndex = currentPage + 1, forceRefresh = true)
        }
    }

    private fun observeData() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            chatAdapter.submitItems(state.chats)
            binding.progressLoading.visibility = if (state.isLoading && state.chats.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.rvAllChat.visibility = if (state.isLoading && state.chats.isEmpty()) {
                View.GONE
            } else {
                View.VISIBLE
            }
            binding.tvEmpty.visibility = if (!state.isLoading && state.chats.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.tvPageIndicator.text = state.pageLabel
            binding.btnPrevPage.isEnabled = !state.isLoading && state.pageIndex > 0
            binding.btnNextPage.isEnabled = !state.isLoading && state.hasNextPage
            binding.paginationBar.visibility = if (!state.isLoading || state.chats.isNotEmpty()) {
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
        viewModel.loadChats(userId = userId, pageIndex = currentPage, forceRefresh = true)
    }

    private fun openChat(item: ChatAllItem) {
        findNavController().navigate(
            R.id.chatDocumentFragment,
            bundleOf(
                ChatDocumentFragment.ARG_SESSION_ID to item.sessionId,
                ChatDocumentFragment.ARG_READ_ID to item.readId,
                ChatDocumentFragment.ARG_FILE_NAME to item.title,
            ),
        )
    }

    private fun deleteChat(item: ChatAllItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Xoa doan chat?")
            .setMessage("Ban co chac muon xoa \"${item.title}\" khong?")
            .setNegativeButton("Khong", null)
            .setPositiveButton("Xoa") { _, _ ->
                val userId = SessionManager.getUserId(requireContext()).orEmpty()
                viewModel.deleteChat(userId = userId, sessionId = item.sessionId) {
                    Toast.makeText(requireContext(), "Da xoa doan chat.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        binding.rvAllChat.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
