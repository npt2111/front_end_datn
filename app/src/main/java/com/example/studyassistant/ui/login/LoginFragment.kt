package com.example.studyassistant.ui.login

import androidx.fragment.app.viewModels
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentLoginBinding
import com.example.studyassistant.utils.SessionManager

class LoginFragment : Fragment() {


    private val viewModel: LoginViewModel by viewModels()
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private var isPasswordVisible = false
    private var hasHandledLogin = false



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater,container, false)
        return  binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setButton()
        setListen()
        setupPasswordToggle()
        observeState()
    }

    private fun setListen() {
        binding.checkboxRemember.setOnClickListener {

        }
        binding.tvForgot.setOnClickListener {

        }
        binding.txtRegiterChange.setOnClickListener{
            findNavController().navigate(R.id.registerFragment)
        }

    }

    private fun setButton() {

        binding.btnLogin.setOnClickListener {
            viewModel.login(
                binding.edtEmail.text.toString(),
                binding.edtPassword.text.toString()
            )
        }


        binding.btnLoginGG.setOnClickListener {

        }
        binding.btnFraRegis.setOnClickListener {
            findNavController().navigate(R.id.registerFragment)
        }

    }
    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.btnLogin.isEnabled = !state.isLoading
            binding.btnFraRegis.isEnabled = !state.isLoading
            binding.txtRegiterChange.isEnabled = !state.isLoading
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE

            state.error?.let {
                android.widget.Toast.makeText(requireContext(), it, android.widget.Toast.LENGTH_SHORT).show()
            }

            val userId = state.user?.userId
            if (!userId.isNullOrBlank() && !hasHandledLogin) {
                hasHandledLogin = true
                SessionManager.saveUserProfile(requireContext(), state.user)
                val isNewlyRegistered = SessionManager.consumePendingNewUserEmail(
                    requireContext(),
                    binding.edtEmail.text.toString()
                )
                if (isNewlyRegistered) {
                    findNavController().navigate(
                        R.id.editProfileFragment,
                        android.os.Bundle().apply { putBoolean("isNewUser", true) }
                    )
                } else {
                    findNavController().navigate(R.id.homeFragment)
                }
            }
        }
    }

    private fun setupPasswordToggle() {
        binding.edtPassword.transformationMethod = PasswordTransformationMethod.getInstance()
        binding.edtPassword.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = binding.edtPassword.compoundDrawablesRelative[2]
                    ?: binding.edtPassword.compoundDrawables[2]
                if (drawableEnd != null) {
                    val iconStart = binding.edtPassword.width - binding.edtPassword.paddingEnd - drawableEnd.bounds.width()
                    if (event.x >= iconStart) {
                        togglePasswordVisibility()
                        return@setOnTouchListener true
                    }
                }
            }
            false
        }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible
        binding.edtPassword.transformationMethod = if (isPasswordVisible) {
            HideReturnsTransformationMethod.getInstance()
        } else {
            PasswordTransformationMethod.getInstance()
        }
        binding.edtPassword.setSelection(binding.edtPassword.text?.length ?: 0)
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
