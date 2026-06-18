package com.example.studyassistant.ui.profile.changepassword

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentChangePasswordBinding
import com.example.studyassistant.utils.SessionManager


class ChangePasswordFragment : Fragment() {
    private val viewModel: ChangePasswordViewModel by activityViewModels()
    private var _binding: FragmentChangePasswordBinding? = null
    private val binding get() = _binding!!
    private var hasHandledSuccess = false
    private val visibleFields = mutableSetOf<Int>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindActions()
        observeState()
        validateFields()
    }

    private fun bindActions() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        listOf(
            binding.edtCurrentPassword,
            binding.edtNewPassword,
            binding.edtConfirmPassword
        ).forEach { editText ->
            editText.transformationMethod = PasswordTransformationMethod.getInstance()
            editText.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    validateFields()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
            editText.setOnTouchListener { _, event ->
                handlePasswordToggle(editText, event)
            }
        }

        binding.btnUpdatePassword.setOnClickListener {
            if (!validateFields(showToast = true)) return@setOnClickListener

            viewModel.changePassword(
                userId = SessionManager.getUserId(requireContext()).orEmpty(),
                currentPassword = binding.edtCurrentPassword.text.toString(),
                newPassword = binding.edtNewPassword.text.toString(),
                confirmPassword = binding.edtConfirmPassword.text.toString()
            )
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnUpdatePassword.isEnabled = !state.isLoading

            state.error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }

            if (state.success && !hasHandledSuccess) {
                hasHandledSuccess = true
                Toast.makeText(requireContext(), "Doi mat khau thanh cong", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }

    private fun validateFields(showToast: Boolean = false): Boolean {
        val currentPassword = binding.edtCurrentPassword.text.toString()
        val newPassword = binding.edtNewPassword.text.toString()
        val confirmPassword = binding.edtConfirmPassword.text.toString()

        val currentValid = currentPassword.length >= 6
        val newValid = newPassword.length >= 6 && newPassword != currentPassword
        val confirmValid = confirmPassword.length >= 6 && confirmPassword == newPassword

        updateFieldState(binding.edtCurrentPassword, currentPassword, currentValid)
        updateFieldState(binding.edtNewPassword, newPassword, newValid)
        updateFieldState(binding.edtConfirmPassword, confirmPassword, confirmValid)

        if (showToast) {
            when {
                !currentValid -> toast("Mat khau hien tai phai co it nhat 6 ky tu")
                newPassword.length < 6 -> toast("Mat khau moi phai co it nhat 6 ky tu")
                newPassword == currentPassword -> toast("Mat khau moi khong duoc trung mat khau hien tai")
                !confirmValid -> toast("Xac nhan mat khau khong trung khop")
            }
        }

        return currentValid && newValid && confirmValid
    }

    private fun updateFieldState(editText: EditText, value: String, valid: Boolean) {
        editText.setBackgroundResource(
            when {
                value.isBlank() -> R.drawable.bg_password_field_neutral
                valid -> R.drawable.bg_password_field_valid
                else -> R.drawable.bg_password_field_invalid
            }
        )
    }

    private fun handlePasswordToggle(editText: EditText, event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return false

        val drawableEnd = editText.compoundDrawablesRelative[2] ?: editText.compoundDrawables[2]
        if (drawableEnd != null) {
            val iconStart = editText.width - editText.paddingEnd - drawableEnd.bounds.width()
            if (event.x >= iconStart) {
                togglePasswordVisibility(editText)
                return true
            }
        }
        return false
    }

    private fun togglePasswordVisibility(editText: EditText) {
        val key = editText.id
        val isVisible = visibleFields.contains(key)
        if (isVisible) {
            visibleFields.remove(key)
            editText.transformationMethod = PasswordTransformationMethod.getInstance()
        } else {
            visibleFields.add(key)
            editText.transformationMethod = HideReturnsTransformationMethod.getInstance()
        }
        editText.setSelection(editText.text?.length ?: 0)
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
