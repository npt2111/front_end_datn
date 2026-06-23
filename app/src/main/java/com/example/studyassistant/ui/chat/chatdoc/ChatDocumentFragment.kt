package com.example.studyassistant.ui.chat.chatdoc

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.databinding.FragmentChatDocumentBinding
import com.example.studyassistant.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch


class ChatDocumentFragment : Fragment() {

    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_FILE_NAME = "arg_file_name"
        const val ARG_SESSION_ID = "arg_session_id"
    }

    private val viewModel: ChatDocumentViewModel by activityViewModels()
    private var _binding: FragmentChatDocumentBinding? = null
    private val binding get() = _binding!!
    private val adapter = ChatDocumentAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChatDocumentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecycler()
        setupActions()
        observeState()
        openCurrentChat()
        startAutoRefresh()
    }

    override fun onResume() {
        super.onResume()
        refreshCurrentSession()
    }

    private fun openCurrentChat() {
        val readId = arguments?.getString(ARG_READ_ID).orEmpty()
        val sessionId = arguments?.getString(ARG_SESSION_ID).orEmpty()
        val fileName = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        if (sessionId.isNotBlank()) {
            viewModel.loadSession(userId = userId, sessionId = sessionId, fallbackFileName = fileName)
        } else {
            viewModel.startChat(userId = userId, readId = readId, fileName = fileName)
        }
    }

    private fun setupRecycler() {
        binding.rvMessages.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.rvMessages.adapter = adapter
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnSend.setOnClickListener {
            sendCurrentMessage()
        }
        binding.edtMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrentMessage()
                true
            } else {
                false
            }
        }
        binding.btnImage.setOnClickListener {
            Toast.makeText(requireContext(), "Chat hien chi ho tro van ban.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendCurrentMessage() {
        val text = binding.edtMessage.text?.toString().orEmpty()
        if (text.isBlank()) return
        binding.edtMessage.text?.clear()
        viewModel.sendMessage(
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
            message = text,
        )
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.tvTitle.text = "StudyBuddy AI"
            binding.btnSend.isEnabled = !state.isSending && !state.isLoading
            binding.edtMessage.isEnabled = !state.isLoading
            adapter.submitItems(state.messages)
            if (state.messages.isNotEmpty()) {
                binding.rvMessages.post {
                    binding.rvMessages.smoothScrollToPosition(state.messages.lastIndex)
                }
            }
            state.error?.takeIf { it.isNotBlank() }?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(AUTO_REFRESH_DELAY_MS)
                    refreshCurrentSession()
                }
            }
        }
    }

    private fun refreshCurrentSession() {
        val session = viewModel.state.value?.session ?: return
        val sessionId = session.sessionId.orEmpty()
        if (sessionId.isBlank()) return
        viewModel.loadSession(
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
            sessionId = sessionId,
            fallbackFileName = session.fileName?.takeIf { it.isNotBlank() }
                ?: arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" },
            preserveCurrent = true,
        )
    }

    override fun onDestroyView() {
        binding.rvMessages.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
