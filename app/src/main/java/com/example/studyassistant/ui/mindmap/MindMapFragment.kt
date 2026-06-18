package com.example.studyassistant.ui.mindmap

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.databinding.FragmentMindMapBinding
import com.example.studyassistant.utils.SessionManager
import org.json.JSONObject


class MindMapFragment : Fragment() {

    companion object {
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_FILE_NAME = "arg_file_name"
    }

    private val viewModel: MindMapViewModel by activityViewModels()
    private var _binding: FragmentMindMapBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentMindMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupWebView()
        setupActions()
        observeState()

        val readId = arguments?.getString(ARG_READ_ID).orEmpty()
        val fileName = arguments?.getString(ARG_FILE_NAME).orEmpty().ifBlank { "Document" }
        val userId = SessionManager.getUserId(requireContext()).orEmpty()
        binding.tvTopTitle.text = fileName
        viewModel.loadMindMap(userId = userId, readId = readId, fileName = fileName)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webMindMap.settings.javaScriptEnabled = true
        binding.webMindMap.settings.domStorageEnabled = true
        binding.webMindMap.settings.builtInZoomControls = true
        binding.webMindMap.settings.displayZoomControls = false
        binding.webMindMap.setBackgroundColor(android.graphics.Color.WHITE)
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.tvTopTitle.text = state.fileName
            binding.loadingGroup.visibility = if (state.isLoading) View.VISIBLE else View.GONE

            if (state.markdown.isNotBlank()) {
                binding.webMindMap.visibility = View.VISIBLE
                binding.webMindMap.loadMindMapMarkdown(state.markdown)
            }

            state.error?.takeIf { it.isNotBlank() }?.let { message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun WebView.loadMindMapMarkdown(markdown: String) {
        val markdownJson = JSONObject.quote(markdown)
        val html = """
            <!doctype html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=3.0">
                <style>
                    html, body { margin: 0; width: 100%; height: 100%; background: #ffffff; overflow: hidden; }
                    #mindmap { width: 100vw; height: 100vh; }
                    .markmap-node text { font-family: Arial, sans-serif; }
                </style>
                <script src="https://cdn.jsdelivr.net/npm/d3@7"></script>
                <script src="https://cdn.jsdelivr.net/npm/markmap-lib"></script>
                <script src="https://cdn.jsdelivr.net/npm/markmap-view"></script>
            </head>
            <body>
                <svg id="mindmap"></svg>
                <script>
                    const markdown = $markdownJson;
                    const transformer = new window.markmap.Transformer();
                    const transformed = transformer.transform(markdown);
                    window.markmap.Markmap.create('#mindmap', { autoFit: true, duration: 300 }, transformed.root);
                </script>
            </body>
            </html>
        """.trimIndent()
        loadDataWithBaseURL("https://cdn.jsdelivr.net/", html, "text/html", "UTF-8", null)
    }

    override fun onDestroyView() {
        binding.webMindMap.stopLoading()
        _binding = null
        super.onDestroyView()
    }
}
