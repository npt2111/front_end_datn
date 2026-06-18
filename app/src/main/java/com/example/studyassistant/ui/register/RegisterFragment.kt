package com.example.studyassistant.ui.register

import androidx.fragment.app.activityViewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentRegisterBinding
import com.example.studyassistant.utils.SessionManager

class RegisterFragment : Fragment() {


    private val viewModel: RegisterViewModel by activityViewModels()
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setListen()
        setButton()
        observeState()
    }

    private fun setListen() {
        binding.tvLoginChange.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }
    }

    private fun setButton() {
        binding.btnCreatAccount.setOnClickListener {
            viewModel.register(
                binding.edtFulName.text.toString(),
                binding.edtEmail.text.toString(),
                binding.edtPassword.text.toString()
            )
        }

        binding.btnRegisGG.setOnClickListener {

        }
        binding.btnFraLogin.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.btnCreatAccount.isEnabled = !state.isLoading

            state.error?.let {
                android.widget.Toast.makeText(requireContext(), it, android.widget.Toast.LENGTH_SHORT).show()
            }

            if (state.isSuccess) {
                SessionManager.savePendingNewUserEmail(
                    requireContext(),
                    binding.edtEmail.text.toString()
                )
                findNavController().navigate(R.id.loginFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
