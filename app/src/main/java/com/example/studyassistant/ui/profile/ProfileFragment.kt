package com.example.studyassistant.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.databinding.FragmentProfileBinding
import com.example.studyassistant.utils.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {
    companion object {
        private var cachedAvatarUrl: String? = null
        private var cachedAvatarBitmap: Bitmap? = null
    }

    private val viewModel: ProfileViewModel by activityViewModels()
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private var lastAvatarUrl: String? = null
    private var lastShownError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindActions()
        observeState()
        seedCachedProfile()
    }

    override fun onResume() {
        super.onResume()
        seedCachedProfile()
        viewModel.loadProfile(SessionManager.getUserId(requireContext()).orEmpty())
    }

    private fun seedCachedProfile() {
        val cached = SessionManager.getCachedUserProfile(requireContext())
        viewModel.seedCachedUser(cached)
        cached?.let(::bindProfile)
    }

    private fun bindActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.rowEditProfile.setOnClickListener {
            findNavController().navigate(R.id.editProfileFragment)
        }

        binding.rowChangePassword.setOnClickListener {
            findNavController().navigate(R.id.changePasswordFragment)
        }

        binding.btnLogout.setOnClickListener {
            SessionManager.clear(requireContext())
            requireContext()
                .getSharedPreferences("auth_pref", android.content.Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()

            val options = NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, true)
                .build()
            findNavController().navigate(R.id.loginFragment, null, options)
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            state.user?.let(::bindProfile)
            state.error?.takeIf { it != lastShownError }?.let {
                lastShownError = it
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bindProfile(user: AuthUser) {
        SessionManager.saveUserProfile(requireContext(), user)
        binding.tvFullName.text = user.userFullName.orEmpty().ifBlank { "Chua cap nhat ten" }
        binding.tvEmail.text = user.userEmail.orEmpty()
        loadAvatar(user.userAvatarUrl)
    }

    private fun loadAvatar(url: String?) {
        val avatarUrl = url?.trim().orEmpty()
        if (avatarUrl.isBlank()) {
            lastAvatarUrl = null
            val padding = dp(20)
            binding.imgProfileAvatar.setPadding(padding, padding, padding, padding)
            binding.imgProfileAvatar.scaleType = ImageView.ScaleType.CENTER
            binding.imgProfileAvatar.setImageResource(R.drawable.ic_user)
            binding.imgProfileAvatar.setColorFilter(android.graphics.Color.rgb(69, 80, 102))
            return
        }
        if (avatarUrl == cachedAvatarUrl && cachedAvatarBitmap != null) {
            lastAvatarUrl = avatarUrl
            setAvatarBitmap(cachedAvatarBitmap!!)
            return
        }
        if (avatarUrl == lastAvatarUrl) return
        lastAvatarUrl = avatarUrl

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val client = HttpClient(Android)
                val bytes: ByteArray = try {
                    client.get(avatarUrl).body()
                } finally {
                    client.close()
                }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bitmap != null && _binding != null) {
                    cachedAvatarUrl = avatarUrl
                    cachedAvatarBitmap = bitmap
                    setAvatarBitmap(bitmap)
                }
            } catch (_: Exception) {
                lastAvatarUrl = null
            }
        }
    }

    private fun setAvatarBitmap(bitmap: Bitmap) {
        binding.imgProfileAvatar.clearColorFilter()
        binding.imgProfileAvatar.imageTintList = null
        binding.imgProfileAvatar.setPadding(0, 0, 0, 0)
        binding.imgProfileAvatar.clipToOutline = true
        binding.imgProfileAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
        binding.imgProfileAvatar.setImageBitmap(bitmap)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
