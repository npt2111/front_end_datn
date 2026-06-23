package com.example.studyassistant.ui.home.Fragment.document

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import androidx.fragment.app.activityViewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.databinding.FragmentMyDocumentBinding
import com.example.studyassistant.ui.upload.ResultUploadFragment
import com.example.studyassistant.utils.BitmapDecodeUtils
import com.example.studyassistant.utils.DialogUtils
import com.example.studyassistant.utils.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MyDocumentFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
        private var cachedAvatarUrl: String? = null
        private var cachedAvatarBitmap: Bitmap? = null
    }

    private val viewModel: MyDocumentViewModel by activityViewModels()
    private var _binding: FragmentMyDocumentBinding? = null
    private val binding get() = _binding!!
    private var lastAvatarUrl: String? = null
    private var observedAvatarVersion: Long = -1L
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
        bindCachedProfile()
        setupRecyclerView()
        observeData()
        setupButton()
        startAutoRefresh()
    }

    override fun onResume() {
        super.onResume()
        val forceRefresh = observedAvatarVersion != SessionManager.getAvatarVersion()
        if (forceRefresh) {
            bindCachedProfile()
        }
        loadDocuments(forceRefresh = true)
    }

    private fun setupRecyclerView() {
        binding.rvMydocument.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = myDocumentAdapter
            setHasFixedSize(true)
        }
    }
    private fun setupButton() {
        binding.btnChatMyDo.setOnClickListener {
            findNavController().navigate(R.id.chatAllFragment)
        }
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
            val showEmptyDocuments = !state.isLoading && state.documents.isEmpty()
            binding.rvMydocument.visibility = if (showEmptyDocuments) View.GONE else View.VISIBLE
            binding.tvEmptyDocuments.visibility = if (showEmptyDocuments) View.VISIBLE else View.GONE
            state.user?.let { bindProfile(it, saveCache = true) }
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

    private fun loadDocuments(forceRefresh: Boolean = false) {
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        viewModel.loadMyDocumentData(userId, forceRefresh = forceRefresh)
    }

    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(AUTO_REFRESH_DELAY_MS)
                    loadDocuments(forceRefresh = true)
                }
            }
        }
    }

    private fun bindCachedProfile() {
        val cached = SessionManager.getCachedUserProfile(requireContext())
        viewModel.seedCachedUser(cached)
        if (cached != null) {
            bindProfile(cached, saveCache = false)
        } else {
            binding.tvProfileGreeting.text = "Hi, Bạn"
            setDefaultAvatar()
        }
    }

    private fun bindProfile(user: AuthUser, saveCache: Boolean) {
        val displayUser = if (saveCache) {
            SessionManager.saveUserProfile(requireContext(), user) ?: user
        } else {
            user
        }
        val displayName = displayUser.userFullName.orEmpty()
            .ifBlank { displayUser.userEmail.orEmpty().substringBefore("@").ifBlank { "Bạn" } }
        binding.tvProfileGreeting.text = "Hi, $displayName"
        loadAvatar(displayUser.userAvatarUrl)
    }

    private fun loadAvatar(url: String?) {
        val currentAvatarVersion = SessionManager.getAvatarVersion()
        if (observedAvatarVersion != currentAvatarVersion) {
            observedAvatarVersion = currentAvatarVersion
            cachedAvatarUrl = null
            cachedAvatarBitmap = null
            lastAvatarUrl = null
        }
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
                    client.get(avatarUrl.cacheBusted(currentAvatarVersion)).body()
                } finally {
                    client.close()
                }
                val bitmap = BitmapDecodeUtils.decodeSampledBitmap(bytes, maxSizePx = 1024)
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
        binding.imgProfileHeroAvatar.clearColorFilter()
        binding.imgProfileHeroAvatar.imageTintList = null
        binding.imgProfileHeroAvatar.setPadding(0, 0, 0, 0)
        binding.imgProfileHeroAvatar.clipToOutline = true
        binding.imgProfileHeroAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
        binding.imgProfileHeroAvatar.setImageBitmap(bitmap.toCircleBitmap())
    }

    private fun setDefaultAvatar() {
        ensureCircularAvatarOutline()
        binding.imgProfileHeroAvatar.setPadding(10.dp, 10.dp, 10.dp, 10.dp)
        binding.imgProfileHeroAvatar.clipToOutline = true
        binding.imgProfileHeroAvatar.scaleType = ImageView.ScaleType.FIT_CENTER
        binding.imgProfileHeroAvatar.setImageResource(R.drawable.ic_user)
        binding.imgProfileHeroAvatar.setColorFilter(Color.rgb(69, 80, 102))
    }

    private fun ensureCircularAvatarOutline() {
        binding.imgProfileHeroAvatar.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        binding.imgProfileHeroAvatar.clipToOutline = true
        binding.imgProfileHeroAvatar.invalidateOutline()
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

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()

    private fun String.cacheBusted(version: Long): String {
        if (version <= 0L) return this
        val separator = if (contains("?")) "&" else "?"
        return "$this${separator}v=$version"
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
