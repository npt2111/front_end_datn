package com.example.studyassistant.ui.notification

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.databinding.FragmentNotifiBinding
import com.example.studyassistant.utils.SessionManager

class NotifiFragment : Fragment() {
    private val viewModel: NotifiViewModel by activityViewModels()
    private var _binding: FragmentNotifiBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: NotifiAdapter
    private var lastShownError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentNotifiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = NotifiAdapter { notification ->
            viewModel.markRead(userId(), notification.id)
        }
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.tvReadAll.setOnClickListener { viewModel.markAllRead(userId()) }

        observeState()
        viewModel.loadNotifications(userId(), forceRefresh = true)
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadNotifications(userId(), forceRefresh = true)
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            adapter.submitItems(state.notifications)
            binding.progressLoading.visibility = if (state.isLoading && state.notifications.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
            binding.rvNotifications.visibility = if (state.notifications.isNotEmpty()) View.VISIBLE else View.GONE
            binding.emptyState.visibility = if (!state.isLoading && state.notifications.isEmpty()) View.VISIBLE else View.GONE
            binding.tvReadAll.isEnabled = state.hasUnread
            binding.tvReadAll.alpha = if (state.hasUnread) 1f else 0.45f
            if (!state.error.isNullOrBlank() && state.error != lastShownError) {
                lastShownError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun userId(): String = SessionManager.getUserId(requireContext()).orEmpty()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
