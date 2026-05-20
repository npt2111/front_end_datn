package com.example.studyassistant.ui.home

import androidx.fragment.app.viewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentHomeBinding
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentFragment
import androidx.navigation.fragment.findNavController

class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by viewModels()
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater,container,false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setButton()
        setListen()
        replaceFragment(MyDocumentFragment())
    }

    private fun setListen() {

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
    }

    private fun replaceFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .replace(R.id.frameLayoutHome, fragment)
            .commit()
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
