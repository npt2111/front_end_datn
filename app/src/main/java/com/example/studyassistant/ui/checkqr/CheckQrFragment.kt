package com.example.studyassistant.ui.checkqr

import android.graphics.BitmapFactory
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentCheckQrBinding
import com.example.studyassistant.ui.flashcard.start.StartFlCardFragment
import com.example.studyassistant.ui.quiz.previewquiz.StartQuizFragment
import com.example.studyassistant.utils.SessionManager
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ResultPoint
import com.google.zxing.common.HybridBinarizer
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult

class CheckQrFragment : Fragment() {
    private val viewModel: CheckQrViewModel by activityViewModels()
    private var _binding: FragmentCheckQrBinding? = null
    private val binding get() = _binding!!
    private var lastError: String? = null
    private var isHandlingQr = false

    private val cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startScanner()
        } else {
            Toast.makeText(requireContext(), "Cần quyền camera để quét QR.", Toast.LENGTH_SHORT).show()
        }
    }

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        val bitmap = runCatching {
            requireContext().contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull()
        if (bitmap == null) {
            Toast.makeText(requireContext(), "Khong mo duoc anh.", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }

        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        runCatching { MultiFormatReader().decode(binaryBitmap).text }
            .onSuccess {
                if (!isHandlingQr) {
                    isHandlingQr = true
                    binding.barcodeView.pause()
                    handleQrContent(it.orEmpty())
                }
            }
            .onFailure {
                Toast.makeText(requireContext(), "Khong doc duoc QR tu anh.", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCheckQrBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.barcodeView.setStatusText("")
        setupActions()
        observeState()
        requestCameraThenStart()
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnUploadQr.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnUploadQr.isEnabled = !state.isLoading
            binding.btnUploadQr.alpha = if (state.isLoading) 0.55f else 1f
            state.quiz?.let { quiz ->
                Toast.makeText(
                    requireContext(),
                    if (state.owner) "Day la quiz cua ban." else "Da luu quiz vao tai khoan.",
                    Toast.LENGTH_SHORT,
                ).show()
                viewModel.clearScannedContent()
                findNavController().navigate(
                    R.id.startQuizFragment,
                    bundleOf(
                        StartQuizFragment.ARG_QUIZ_ID to quiz.quizId.orEmpty(),
                        StartQuizFragment.ARG_FILE_NAME to quiz.fileName.orEmpty(),
                        StartQuizFragment.ARG_QUIZ_TYPE to quiz.quizType.orEmpty(),
                        StartQuizFragment.ARG_DIFFICULTY to quiz.difficulty.orEmpty(),
                        StartQuizFragment.ARG_QUESTION_COUNT to quiz.questionCount,
                    ),
                )
            }
            state.flashcard?.let { flashcard ->
                Toast.makeText(
                    requireContext(),
                    if (state.owner) "Day la flashcard cua ban." else "Da luu flashcard vao tai khoan.",
                    Toast.LENGTH_SHORT,
                ).show()
                viewModel.clearScannedContent()
                findNavController().navigate(
                    R.id.startFlCardFragment,
                    bundleOf(
                        StartFlCardFragment.ARG_FLASHCARD_ID to flashcard.flashcardId.orEmpty(),
                        StartFlCardFragment.ARG_FILE_NAME to flashcard.fileName.orEmpty(),
                        StartFlCardFragment.ARG_DIFFICULTY to flashcard.difficulty.orEmpty(),
                        StartFlCardFragment.ARG_CARD_COUNT to flashcard.cardCount,
                    ),
                )
            }
            if (!state.error.isNullOrBlank() && state.error != lastError) {
                lastError = state.error
                isHandlingQr = false
                binding.barcodeView.resume()
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestCameraThenStart() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startScanner()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startScanner() {
        binding.barcodeView.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult?) {
                val content = result?.text.orEmpty()
                if (content.isBlank() || isHandlingQr) return
                isHandlingQr = true
                binding.barcodeView.pause()
                handleQrContent(content)
            }

            override fun possibleResultPoints(resultPoints: MutableList<ResultPoint>?) = Unit
        })
        binding.barcodeView.resume()
    }

    private fun handleQrContent(content: String) {
        val shareCode = extractShareCode(content)
        if (shareCode.isBlank()) {
            isHandlingQr = false
            binding.barcodeView.resume()
            Toast.makeText(requireContext(), "QR khong hop le.", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.saveSharedQuiz(
            shareCode = shareCode,
            userId = SessionManager.getUserId(requireContext()).orEmpty(),
        )
    }

    private fun extractShareCode(raw: String): String {
        val text = raw.trim()
        val lastPath = text.substringBefore("?").trimEnd('/').substringAfterLast("/")
        val candidate = if (lastPath.isNotBlank() && lastPath != text) lastPath else text
        return Regex("[A-Za-z0-9]{6,32}")
            .find(candidate)
            ?.value
            ?.lowercase()
            .orEmpty()
    }

    override fun onDestroyView() {
        binding.barcodeView.pause()
        super.onDestroyView()
        _binding = null
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && !isHandlingQr) binding.barcodeView.resume()
    }

    override fun onPause() {
        if (_binding != null) binding.barcodeView.pause()
        super.onPause()
    }
}
