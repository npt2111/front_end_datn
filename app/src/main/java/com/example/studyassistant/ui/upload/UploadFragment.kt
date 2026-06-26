package com.example.studyassistant.ui.upload

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentUploadBinding
import com.example.studyassistant.utils.SessionManager

class UploadFragment : Fragment() {

    private val viewModel: UploadViewModel by activityViewModels()
    private var _binding: FragmentUploadBinding? = null
    private val binding get() = _binding!!

    private var hasNavigatedResult = false
    private var lastShownError: String? = null

    private val pickDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@registerForActivityResult
        handlePickedDocument(uri)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentUploadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hasNavigatedResult = false
        lastShownError = null
        viewModel.prepareForNewUpload()
        setupActions()
        observeState()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        binding.btnChooseFile.setOnClickListener {
            hasNavigatedResult = false
            pickDocumentLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                ),
            )
        }
    }

    private fun handlePickedDocument(uri: Uri) {
        val userId = SessionManager.getUserId(requireContext())
        if (userId.isNullOrBlank()) {
            toast("Bạn chưa đăng nhập, vui lòng đăng nhập lại.")
            return
        }

        val fileName = queryDisplayName(uri) ?: "document.pdf"
        val mimeType = requireContext().contentResolver.getType(uri) ?: guessMimeType(fileName)
        val bytes = try {
            requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }

        if (bytes == null || bytes.isEmpty()) {
            toast("Không đọc được nội dung file.")
            return
        }

        if (bytes.size > 20 * 1024 * 1024) {
            toast("File vượt quá 20MB.")
            return
        }

        viewModel.uploadDocument(
            userId = userId,
            fileName = fileName,
            mimeType = mimeType,
            fileBytes = bytes,
        )
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            val running = state.isUploading || state.isPolling
            binding.btnChooseFile.isEnabled = !running
            binding.analyzingCard.visibility = if (
                running || !state.error.isNullOrBlank()
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }

            val safeProgress = state.progress.coerceIn(0, 100)
            binding.progressAnalyze.progress = safeProgress
            binding.tvPercent.text = "$safeProgress%"

            binding.tvAnalyzing.text = when ((state.status ?: "").lowercase()) {
                "uploading" -> "Đang tải file..."
                "processing" -> "Đang đọc tài liệu..."
                "done" -> "Đọc tài liệu hoàn tất"
                "failed" -> "Đọc tài liệu thất bại"
                else -> getString(R.string.upload_analyzing)
            }

            binding.tvProcessing.text = when {
                !state.error.isNullOrBlank() -> state.error
                state.status.equals("uploading", ignoreCase = true) -> "Đang gửi tài liệu lên hệ thống"
                state.status.equals("processing", ignoreCase = true) -> "Đang trích xuất và phân tích nội dung"
                !state.fileName.isNullOrBlank() -> "File: ${state.fileName}"
                else -> getString(R.string.upload_processing)
            }

            if (!state.error.isNullOrBlank()) {
                if (lastShownError != state.error) {
                    lastShownError = state.error
                    toast(state.error)
                }
            }

            if (
                !hasNavigatedResult &&
                !state.readResultId.isNullOrBlank() &&
                state.status.equals("done", ignoreCase = true)
            ) {
                hasNavigatedResult = true
                findNavController().navigate(
                    R.id.resultUploadFragment,
                    bundleOf(
                        ResultUploadFragment.ARG_FILE_NAME to (state.fileName ?: "Document"),
                        ResultUploadFragment.ARG_READ_ID to state.readResultId,
                        ResultUploadFragment.ARG_WORD_COUNT to state.wordCount,
                        ResultUploadFragment.ARG_CREATED_AT to state.createdAt,
                    ),
                )
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return requireContext().contentResolver
            .query(uri, null, null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }

    private fun guessMimeType(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            else -> "application/octet-stream"
        }
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
