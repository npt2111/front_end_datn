package com.example.studyassistant.ui.summarize

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.studyassistant.databinding.FragmentSummarizeBinding

class SummarizeFragment : Fragment() {

    companion object {
        const val ARG_READ_ID = "arg_read_id"
        const val ARG_FILE_NAME = "arg_file_name"
    }

    private var _binding: FragmentSummarizeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSummarizeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
