package com.example.studyassistant.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentHomeBinding
import com.example.studyassistant.ui.notification.NotifiViewModel
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentFragment
import com.example.studyassistant.utils.SessionManager

class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by activityViewModels()
    private val notifiViewModel: NotifiViewModel by activityViewModels()
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private var lastShownError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setButton()
        observeState()
        if (childFragmentManager.findFragmentById(R.id.frameLayoutHome) == null) {
            replaceFragment(MyDocumentFragment())
        }
    }

    override fun onResume() {
        super.onResume()
        refreshHome()
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            animateProgress(state.isLoading)
            state.user?.let { SessionManager.saveUserProfile(requireContext(), it) }
            if (!state.error.isNullOrBlank() && state.error != lastShownError) {
                lastShownError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
        notifiViewModel.state.observe(viewLifecycleOwner) { state ->
            binding.viewNotificationDot.visibility = if (state.hasUnread) View.VISIBLE else View.GONE
        }
    }

    private fun animateProgress(show: Boolean) {
        val progress = binding.progressBar
        progress.animate().cancel()
        if (show) {
            if (progress.visibility != View.VISIBLE) {
                progress.alpha = 0f
                progress.scaleX = 0.86f
                progress.scaleY = 0.86f
                progress.visibility = View.VISIBLE
            }
            progress.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160)
                .start()
        } else {
            progress.animate()
                .alpha(0f)
                .scaleX(0.86f)
                .scaleY(0.86f)
                .setDuration(140)
                .withEndAction {
                    if (_binding != null) progress.visibility = View.GONE
                }
                .start()
        }
    }

    private fun setButton() {
        binding.btnHome.setOnClickListener {
            findNavController().navigate(R.id.homeFragment)
        }
        binding.btnPlan.setOnClickListener {
            findNavController().navigate(R.id.planFragment)
        }
        binding.btnStats.setOnClickListener {
            findNavController().navigate(R.id.statsFragment)
        }
        binding.btnProfile.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }
        binding.tvCheckQR.setOnClickListener {
            findNavController().navigate(R.id.checkQrFragment)
        }
        binding.imgBell.setOnClickListener {
            findNavController().navigate(R.id.notifiFragment)
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.frameLayoutHome, fragment)
            .commit()
    }

    private fun refreshHome() {
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        viewModel.loadHomeData(userId, forceRefresh = true)
        viewModel.checkInToday(userId)
        notifiViewModel.loadNotifications(userId, forceRefresh = true)
    }

    override fun onDestroyView() {
        binding.progressBar.animate().cancel()
        super.onDestroyView()
        _binding = null
    }
}
