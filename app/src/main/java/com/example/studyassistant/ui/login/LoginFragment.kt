package com.example.studyassistant.ui.login

import androidx.fragment.app.activityViewModels
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.databinding.FragmentLoginBinding
import com.example.studyassistant.utils.SessionManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val GOOGLE_WEB_CLIENT_ID =
    "583240555172-b7h8a1csou6t4f0nrc60r8jd3lbrfrt6.apps.googleusercontent.com"

class LoginFragment : Fragment() {


    private val viewModel: LoginViewModel by activityViewModels()
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private var isPasswordVisible = false
    private var hasHandledLogin = false
    private lateinit var credentialManager: CredentialManager
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater,container, false)
        return  binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        credentialManager = CredentialManager.create(requireContext())
        viewModel.clearState()
        navigateIfRemembered()
        setButton()
        setListen()
        setupPasswordToggle()
        observeState()
    }

    private fun navigateIfRemembered() {
        val cachedUser = SessionManager.getCachedUserProfile(requireContext())
        val userId = cachedUser?.userId
        if (SessionManager.isRemembered(requireContext()) && !userId.isNullOrBlank()) {
            hasHandledLogin = true
            syncFcmToken(userId)
            findNavController().navigate(
                R.id.homeFragment,
                null,
                NavOptions.Builder()
                    .setPopUpTo(R.id.loginFragment, true)
                    .build()
            )
        }
    }

    private fun setListen() {
        binding.checkboxRemember.setOnClickListener {

        }
        binding.tvForgot.setOnClickListener {
            findNavController().navigate(R.id.forgotPassFragment)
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
            signInWithGoogle()
        }
        binding.btnFraRegis.setOnClickListener {
            findNavController().navigate(R.id.registerFragment)
        }

    }
    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.btnLogin.isEnabled = !state.isLoading
            binding.btnLoginGG.isEnabled = !state.isLoading
            binding.btnFraRegis.isEnabled = !state.isLoading
            binding.txtRegiterChange.isEnabled = !state.isLoading
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE

            state.error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }

            val userId = state.user?.userId
            if (!userId.isNullOrBlank() && !hasHandledLogin) {
                hasHandledLogin = true
                SessionManager.startSession(
                    requireContext(),
                    state.user,
                    remember = binding.checkboxRemember.isChecked
                )
                syncFcmToken(userId)
                val isNewlyRegistered = SessionManager.consumePendingNewUserEmail(
                    requireContext(),
                    binding.edtEmail.text.toString()
                ) || state.isNewUser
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

    private fun signInWithGoogle() {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(GOOGLE_WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = credentialManager.getCredential(
                    context = requireContext(),
                    request = request
                )
                val credential = response.credential
                if (
                    credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    signInFirebaseWithGoogle(googleCredential.idToken)
                } else {
                    Toast.makeText(requireContext(), "Tai khoan Google khong hop le", Toast.LENGTH_SHORT).show()
                }
            } catch (_: GetCredentialCancellationException) {
                // User closed the account picker.
            } catch (error: GetCredentialException) {
                Log.e("GOOGLE_LOGIN", "Credential failed", error)
                Toast.makeText(requireContext(), error.message ?: "Khong the mo dang nhap Google", Toast.LENGTH_SHORT).show()
            } catch (error: GoogleIdTokenParsingException) {
                Log.e("GOOGLE_LOGIN", "Invalid Google ID token", error)
                Toast.makeText(requireContext(), "Khong doc duoc Google ID token", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun signInFirebaseWithGoogle(googleIdToken: String) {
        try {
            val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val firebaseIdToken = authResult.user?.getIdToken(false)?.await()?.token
            if (firebaseIdToken.isNullOrBlank()) {
                Toast.makeText(requireContext(), "Khong lay duoc Firebase ID token", Toast.LENGTH_SHORT).show()
                return
            }
            viewModel.loginWithGoogle(firebaseIdToken)
        } catch (error: Exception) {
            Log.e("GOOGLE_LOGIN", "Firebase sign-in failed", error)
            Toast.makeText(requireContext(), error.message ?: "Dang nhap Google that bai", Toast.LENGTH_SHORT).show()
        }
    }

    private fun syncFcmToken(userId: String) {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (token.isNullOrBlank()) return@addOnSuccessListener
            CoroutineScope(Dispatchers.IO).launch {
                when (val result = AuthApiService.registerFcmToken(userId, token)) {
                    is ApiResult.Success -> Log.d("FCM_TOKEN", "FCM token synced")
                    is ApiResult.Error -> Log.e("FCM_TOKEN", "Sync failed: ${result.code} ${result.message}")
                }
            }
        }.addOnFailureListener { error ->
            Log.e("FCM_TOKEN", "Get token failed", error)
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
