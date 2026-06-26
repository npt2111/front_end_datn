package com.example.studyassistant.ui.profile.editprofile


import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.databinding.FragmentEditProfileBinding
import com.example.studyassistant.utils.BitmapDecodeUtils
import com.example.studyassistant.utils.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import java.io.ByteArrayOutputStream
import java.util.Calendar
import kotlinx.coroutines.launch


class EditProfileFragment : Fragment() {
    private val viewModel: EditProfileViewModel by activityViewModels()
    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!
    private var isNewUser = false
    private var hasHandledSave = false
    private var lastAvatarUrl: String? = null
    private var pendingAvatarBitmap: Bitmap? = null
    private var pendingAvatarFileName: String? = null
    private var pendingAvatarMimeType: String? = null
    private val avatarMatrix = Matrix()
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var minAvatarScale = 1f
    private var maxAvatarScale = 4f
    private lateinit var scaleGestureDetector: ScaleGestureDetector

    private val pickAvatarLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@registerForActivityResult
        handlePickedAvatar(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isNewUser = arguments?.getBoolean("isNewUser") ?: false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindActions()
        bindSystemBack()
        scaleGestureDetector = ScaleGestureDetector(requireContext(), AvatarScaleListener())
        viewModel.clearState()
        observeState()

        seedCachedProfile()
        SessionManager.getUserId(requireContext()).orEmpty().let { userId ->
            if (userId.isBlank()) {
                toast("Khong tim thay id_user, vui long dang nhap lai.")
            } else {
                viewModel.loadProfile(userId)
            }
        }
    }

    private fun bindActions() {
        binding.btnBack.setOnClickListener { finishEditing() }
        binding.btnCancel.setOnClickListener { finishEditing() }
        binding.btnChangeAvt.setOnClickListener {
            pickAvatarLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
        }
        binding.edtBirthday.setOnClickListener {
            showBirthdayPicker()
        }
        binding.imgAvatar.setOnTouchListener { _, event ->
            handleAvatarDrag(event)
        }
        binding.btnSave.setOnClickListener {
            val userId = SessionManager.getUserId(requireContext()).orEmpty()
            if (userId.isBlank()) {
                toast("Khong tim thay id_user, vui long dang nhap lai.")
                return@setOnClickListener
            }
            val croppedAvatar = pendingAvatarBitmap?.let { cropAvatarFromFrame() }
            viewModel.saveProfile(
                userId = userId,
                fullName = binding.edtFullName.text.toString(),
                email = binding.edtEmail.text.toString(),
                phone = binding.edtPhone.text.toString(),
                address = binding.edtAddress.text.toString(),
                birthday = binding.edtBirthday.text.toString(),
                avatarFileName = pendingAvatarFileName,
                avatarMimeType = pendingAvatarMimeType,
                avatarBytes = croppedAvatar
            )
        }
    }

    private fun seedCachedProfile() {
        SessionManager.getCachedUserProfile(requireContext())?.let(::bindProfile)
    }

    private fun showBirthdayPicker() {
        val calendar = Calendar.getInstance()
        parseBirthday(binding.edtBirthday.text.toString())?.let { (year, month, day) ->
            calendar.set(year, month - 1, day)
        }

        DatePickerDialog(
            requireContext(),
            R.style.ThemeOverlay_StudyAssistant_DateTimeDialog,
            { _, year, month, dayOfMonth ->
                binding.edtBirthday.setText(
                    "%04d-%02d-%02d".format(year, month + 1, dayOfMonth)
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun parseBirthday(value: String): Triple<Int, Int, Int>? {
        val parts = value.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Triple(year, month, day)
    }

    private fun bindSystemBack() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finishEditing()
                }
            }
        )
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            val busy = state.isLoading || state.isSaving || state.isUploadingAvatar
            binding.progressBar.visibility = if (busy) View.VISIBLE else View.GONE
            binding.btnSave.isEnabled = !busy
            binding.btnCancel.isEnabled = !busy
            binding.btnChangeAvt.isEnabled = !busy

            state.user?.let(::bindProfile)

            state.error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }

            if (state.saved && !hasHandledSave) {
                hasHandledSave = true
                val savedUser = state.user?.let { SessionManager.saveUserProfile(requireContext(), it) }
                if (pendingAvatarBitmap != null) {
                    SessionManager.notifyAvatarChanged(savedUser ?: state.user)
                    pendingAvatarBitmap = null
                    pendingAvatarFileName = null
                    pendingAvatarMimeType = null
                    lastAvatarUrl = null
                }
                Toast.makeText(requireContext(), "Cap nhat ho so thanh cong", Toast.LENGTH_SHORT).show()
                finishAfterSave()
            }
        }
    }

    private fun bindProfile(user: AuthUser) {
        binding.edtFullName.setText(user.userFullName.orEmpty())
        binding.edtEmail.setText(user.userEmail.orEmpty())
        binding.edtPhone.setText(user.userPhone.orEmpty())
        binding.edtAddress.setText(user.userAddress.orEmpty())
        binding.edtBirthday.setText(normalizeBirthday(user.userBirthday))
        if (pendingAvatarBitmap != null && !user.userAvatarUrl.isNullOrBlank()) {
            SessionManager.notifyAvatarChanged(user)
        }
        if (pendingAvatarBitmap == null) {
            loadAvatar(user.userAvatarUrl)
        }
    }

    private fun handlePickedAvatar(uri: Uri) {
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        if (userId.isBlank()) {
            toast("Ban chua dang nhap, vui long dang nhap lai.")
            return
        }

        val mimeType = requireContext().contentResolver.getType(uri) ?: "image/jpeg"
        if (mimeType !in setOf("image/jpeg", "image/png", "image/webp")) {
            toast("Chi ho tro anh JPG, PNG hoac WEBP.")
            return
        }

        val bytes = try {
            requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }

        if (bytes == null || bytes.isEmpty()) {
            toast("Khong doc duoc anh.")
            return
        }
        if (bytes.size > 5 * 1024 * 1024) {
            toast("Anh vuot qua 5MB.")
            return
        }

        val bitmap = BitmapDecodeUtils.decodeSampledBitmap(bytes, maxSizePx = 1600)
        if (bitmap == null) {
            toast("Khong doc duoc anh.")
            return
        }

        pendingAvatarBitmap = bitmap
        pendingAvatarFileName = "avatar.jpg"
        pendingAvatarMimeType = "image/jpeg"
        showMovableAvatar(bitmap)
    }

    private fun loadAvatar(url: String?) {
        val avatarUrl = url?.trim().orEmpty()
        val avatarVersion = SessionManager.getAvatarVersion()
        val avatarLoadKey = "$avatarUrl#$avatarVersion"
        if (avatarUrl.isBlank() || avatarLoadKey == lastAvatarUrl) return
        lastAvatarUrl = avatarLoadKey

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val client = HttpClient(Android)
                val bytes: ByteArray = try {
                    client.get(avatarUrl.cacheBusted(avatarVersion)).body()
                } finally {
                    client.close()
                }
                val bitmap = BitmapDecodeUtils.decodeSampledBitmap(bytes, maxSizePx = 1024)
                if (bitmap != null && _binding != null) {
                    showMovableAvatar(bitmap, movable = false)
                }
            } catch (_: Exception) {
                lastAvatarUrl = null
            }
        }
    }

    private fun showMovableAvatar(bitmap: Bitmap, movable: Boolean = true) {
        if (movable) {
            pendingAvatarBitmap = bitmap
        }
        binding.imgAvatar.imageTintList = null
        binding.imgAvatar.clearColorFilter()
        binding.imgAvatar.setPadding(0, 0, 0, 0)
        binding.imgAvatar.clipToOutline = true
        binding.imgAvatar.scaleType = ImageView.ScaleType.MATRIX
        binding.imgAvatar.setImageBitmap(bitmap)
        binding.imgAvatar.post {
            fitAvatarToFrame(bitmap)
        }
    }

    private fun fitAvatarToFrame(bitmap: Bitmap) {
        val viewWidth = binding.imgAvatar.width.toFloat()
        val viewHeight = binding.imgAvatar.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || bitmap.width <= 0 || bitmap.height <= 0) return

        val scale = maxOf(viewWidth / bitmap.width, viewHeight / bitmap.height)
        minAvatarScale = scale
        maxAvatarScale = scale * 4f
        val dx = (viewWidth - bitmap.width * scale) / 2f
        val dy = (viewHeight - bitmap.height * scale) / 2f
        avatarMatrix.reset()
        avatarMatrix.postScale(scale, scale)
        avatarMatrix.postTranslate(dx, dy)
        binding.imgAvatar.imageMatrix = avatarMatrix
    }

    private fun handleAvatarDrag(event: MotionEvent): Boolean {
        val bitmap = pendingAvatarBitmap ?: return false
        scaleGestureDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (scaleGestureDetector.isInProgress) return true
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                avatarMatrix.postTranslate(dx, dy)
                clampAvatarMatrix(bitmap)
                binding.imgAvatar.imageMatrix = avatarMatrix
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
        }
        return true
    }

    private inner class AvatarScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val bitmap = pendingAvatarBitmap ?: return false
            val values = FloatArray(9)
            avatarMatrix.getValues(values)
            val currentScale = values[Matrix.MSCALE_X]
            if (currentScale <= 0f) return false

            val targetScale = (currentScale * detector.scaleFactor).coerceIn(
                minAvatarScale,
                maxAvatarScale
            )
            val scaleFactor = targetScale / currentScale
            avatarMatrix.postScale(scaleFactor, scaleFactor, detector.focusX, detector.focusY)
            clampAvatarMatrix(bitmap)
            binding.imgAvatar.imageMatrix = avatarMatrix
            return true
        }
    }

    private fun clampAvatarMatrix(bitmap: Bitmap) {
        val values = FloatArray(9)
        avatarMatrix.getValues(values)
        val scale = values[Matrix.MSCALE_X]
        var dx = values[Matrix.MTRANS_X]
        var dy = values[Matrix.MTRANS_Y]
        val viewWidth = binding.imgAvatar.width.toFloat()
        val viewHeight = binding.imgAvatar.height.toFloat()
        val scaledWidth = bitmap.width * scale
        val scaledHeight = bitmap.height * scale

        dx = if (scaledWidth <= viewWidth) {
            (viewWidth - scaledWidth) / 2f
        } else {
            dx.coerceIn(viewWidth - scaledWidth, 0f)
        }
        dy = if (scaledHeight <= viewHeight) {
            (viewHeight - scaledHeight) / 2f
        } else {
            dy.coerceIn(viewHeight - scaledHeight, 0f)
        }

        values[Matrix.MTRANS_X] = dx
        values[Matrix.MTRANS_Y] = dy
        avatarMatrix.setValues(values)
    }

    private fun cropAvatarFromFrame(): ByteArray? {
        val bitmap = pendingAvatarBitmap ?: return null
        val size = minOf(binding.imgAvatar.width, binding.imgAvatar.height)
        if (size <= 0) return null

        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(bitmap, avatarMatrix, null)

        return ByteArrayOutputStream().use { stream ->
            output.compress(Bitmap.CompressFormat.JPEG, 92, stream)
            stream.toByteArray()
        }
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun normalizeBirthday(value: String?): String {
        val text = value.orEmpty()
        return if (text.length >= 10) text.take(10) else text
    }

    private fun finishAfterSave() {
        if (isNewUser) {
            val options = NavOptions.Builder()
                .setPopUpTo(R.id.loginFragment, true)
                .build()
            findNavController().navigate(R.id.homeFragment, null, options)
        } else {
            findNavController().popBackStack()
        }
    }

    private fun finishEditing() {
        if (isNewUser) {
            val options = NavOptions.Builder()
                .setPopUpTo(R.id.loginFragment, true)
                .build()
            findNavController().navigate(R.id.homeFragment, bundleOf(), options)
        } else {
            findNavController().popBackStack()
        }
    }

    private fun String.cacheBusted(version: Long): String {
        if (version <= 0L) return this
        val separator = if (contains("?")) "&" else "?"
        return "$this${separator}v=$version"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
