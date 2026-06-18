package com.example.studyassistant.ui.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.Shader
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.api.AnalyticsApiService
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.databinding.FragmentHomeBinding
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentFragment
import com.example.studyassistant.utils.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    companion object {
        private var cachedAvatarUrl: String? = null
        private var cachedAvatarBitmap: Bitmap? = null
    }

    private val viewModel: HomeViewModel by viewModels()
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private var lastAvatarUrl: String? = null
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
        bindCachedProfile()
        setButton()
        observeState()
        replaceFragment(MyDocumentFragment())
    }

    override fun onResume() {
        super.onResume()
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        viewModel.loadHomeData(userId)
        checkInToday(userId)
    }

    private fun checkInToday(userId: String) {
        if (userId.isBlank()) return
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { AnalyticsApiService.checkIn(userId) }
        }
    }

    private fun bindCachedProfile() {
        val cached = SessionManager.getCachedUserProfile(requireContext())
        if (cached != null) {
            bindProfile(cached, saveCache = false)
        } else {
            binding.tvName.text = "Bạn"
            setDefaultAvatar()
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            animateProgress(state.isLoading)
            state.user?.let { bindProfile(it, saveCache = true) }
            if (!state.error.isNullOrBlank() && state.error != lastShownError) {
                lastShownError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bindProfile(user: AuthUser, saveCache: Boolean) {
        if (saveCache) SessionManager.saveUserProfile(requireContext(), user)
        binding.tvName.text = user.userFullName.orEmpty()
            .ifBlank { user.userEmail.orEmpty().substringBefore("@").ifBlank { "Bạn" } }
        loadAvatar(user.userAvatarUrl)
    }

    private fun loadAvatar(url: String?) {
        val avatarUrl = url?.trim().orEmpty()
        if (avatarUrl.isBlank()) {
            lastAvatarUrl = null
            setDefaultAvatar()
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
                if (_binding != null) setDefaultAvatar()
            }
        }
    }

    private fun setAvatarBitmap(bitmap: Bitmap) {
        ensureCircularAvatarOutline()
        binding.imgAvt.clearColorFilter()
        binding.imgAvt.imageTintList = null
        binding.imgAvt.setPadding(0, 0, 0, 0)
        binding.imgAvt.clipToOutline = true
        binding.imgAvt.scaleType = ImageView.ScaleType.CENTER_CROP
        binding.imgAvt.setImageBitmap(bitmap.toCircleBitmap())
    }

    private fun setDefaultAvatar() {
        ensureCircularAvatarOutline()
        val padding = dp(8)
        binding.imgAvt.setPadding(padding, padding, padding, padding)
        binding.imgAvt.clipToOutline = true
        binding.imgAvt.scaleType = ImageView.ScaleType.CENTER_INSIDE
        binding.imgAvt.setImageResource(R.drawable.ic_user)
        binding.imgAvt.setColorFilter(android.graphics.Color.rgb(69, 80, 102))
    }

    private fun ensureCircularAvatarOutline() {
        binding.imgAvt.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        binding.imgAvt.clipToOutline = true
        binding.imgAvt.invalidateOutline()
    }

    private fun Bitmap.toCircleBitmap(): Bitmap {
        val size = minOf(width, height)
        val left = (width - size) / 2
        val top = (height - size) / 2
        val cropped = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cropCanvas = Canvas(cropped)
        val cropPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        cropCanvas.drawBitmap(
            this,
            Rect(left, top, left + size, top + size),
            Rect(0, 0, size, size),
            cropPaint,
        )
        val circle = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val circleCanvas = Canvas(circle)
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        circlePaint.shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        circleCanvas.drawCircle(size / 2f, size / 2f, size / 2f, circlePaint)
        return circle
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
    }

    private fun replaceFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.frameLayoutHome, fragment)
            .commit()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        binding.progressBar.animate().cancel()
        super.onDestroyView()
        _binding = null
    }
}
