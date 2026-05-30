package com.example.studyassistant.ui.share.flcard

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.BuildConfig
import com.example.studyassistant.databinding.FragmentQrShareBinding
import com.example.studyassistant.utils.SessionManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.File
import java.io.FileOutputStream

class QrFlCardFragment : Fragment() {
    companion object {
        const val ARG_FLASHCARD_ID = "arg_flashcard_id"
        const val ARG_FILE_NAME = "arg_file_name"
    }

    private val viewModel: QrFlCardViewModel by viewModels()
    private var _binding: FragmentQrShareBinding? = null
    private val binding get() = _binding!!
    private var qrBitmap: Bitmap? = null
    private var lastError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentQrShareBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvQuizTitle.text = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Flash Card" }
        binding.tvTopTitle.text = "Chia se Flash Card"
        setupActions()
        observeState()
        viewModel.createShare(
            flashcardId = arguments?.getString(ARG_FLASHCARD_ID).orEmpty(),
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
        )
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnShareQr.setOnClickListener { shareQr() }
        binding.btnDownloadQr.setOnClickListener { saveQrToGallery(showToast = true) }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnShareQr.isEnabled = state.shareCode.isNotBlank()
            binding.btnDownloadQr.isEnabled = state.shareCode.isNotBlank()
            binding.btnShareQr.alpha = if (state.shareCode.isNotBlank()) 1f else 0.55f
            binding.btnDownloadQr.alpha = if (state.shareCode.isNotBlank()) 1f else 0.55f
            binding.tvShareCode.text = state.shareCode.ifBlank { "Dang tao ma..." }
            binding.tvShareUrl.text = state.shareUrl
            if (state.shareCode.isNotBlank()) {
                qrBitmap = createQrBitmap(state.shareCode)
                binding.imgQr.setImageBitmap(qrBitmap)
            }
            if (!state.error.isNullOrBlank() && state.error != lastError) {
                lastError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createQrBitmap(content: String): Bitmap {
        val size = 720
        val matrix: BitMatrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    private fun shareQr() {
        val bitmap = qrBitmap ?: return
        val file = File(requireContext().cacheDir, "flashcard_share_qr.png")
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        val uri = FileProvider.getUriForFile(requireContext(), "${BuildConfig.APPLICATION_ID}.fileprovider", file)
        val text = buildString {
            append("Flash Card share code: ${viewModel.state.value?.shareCode.orEmpty()}")
            val url = viewModel.state.value?.shareUrl.orEmpty()
            if (url.isNotBlank()) append("\n$url")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Chia se QR flashcard"))
    }

    private fun saveQrToGallery(showToast: Boolean) {
        val bitmap = qrBitmap ?: return
        val name = "flashcard_qr_${viewModel.state.value?.shareCode.orEmpty().ifBlank { System.currentTimeMillis().toString() }}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StudyAssistant")
        }
        val resolver = requireContext().contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            if (showToast) Toast.makeText(requireContext(), "Khong luu duoc QR.", Toast.LENGTH_SHORT).show()
            return
        }
        resolver.openOutputStream(uri)?.use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        if (showToast) Toast.makeText(requireContext(), "Da luu QR.", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
