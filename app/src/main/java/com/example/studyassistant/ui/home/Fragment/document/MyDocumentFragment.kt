package com.example.studyassistant.ui.home.Fragment.document

import androidx.fragment.app.viewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentMyDocumentBinding

class MyDocumentFragment : Fragment() {

    private val viewModel: MyDocumentViewModel by viewModels()
    private var _binding: FragmentMyDocumentBinding? = null
    private val binding get() = _binding!!
    private val myDocumentAdapter = MyDocumentAdapter()


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMyDocumentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeData()
        setupButton()
    }

    private fun setupRecyclerView() {
        binding.rvMydocument.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = myDocumentAdapter
            setHasFixedSize(true)
        }
    }
    private fun setupButton() {
        binding.btnUploadMydo.setOnClickListener {
            findNavController().navigate(R.id.uploadFragment)
        }
    }

    private fun observeData() {
        viewModel.recentActivities.observe(viewLifecycleOwner) { items ->
            myDocumentAdapter.submitItems(items)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
