package com.example.studyassistant.ui.register

import androidx.fragment.app.activityViewModels
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.databinding.FragmentRegisterBinding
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

class RegisterFragment : Fragment() {


    private val viewModel: RegisterViewModel by activityViewModels()
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private lateinit var credentialManager: CredentialManager
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private var hasHandledGoogleRegister = false


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        credentialManager = CredentialManager.create(requireContext())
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
            signUpWithGoogle()
        }
        binding.btnFraLogin.setOnClickListener {
            findNavController().navigate(R.id.loginFragment)
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.btnCreatAccount.isEnabled = !state.isLoading
            binding.btnRegisGG.isEnabled = !state.isLoading
            binding.btnFraLogin.isEnabled = !state.isLoading
            binding.tvLoginChange.isEnabled = !state.isLoading

            state.error?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }

            val userId = state.user?.userId
            if (!userId.isNullOrBlank() && !hasHandledGoogleRegister) {
                hasHandledGoogleRegister = true
                SessionManager.saveUserProfile(
                    requireContext(),
                    state.user,
                    remember = true
                )
                syncFcmToken(userId)
                if (state.isNewUser) {
                    findNavController().navigate(
                        R.id.editProfileFragment,
                        android.os.Bundle().apply { putBoolean("isNewUser", true) }
                    )
                } else {
                    findNavController().navigate(R.id.homeFragment)
                }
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

    private fun signUpWithGoogle() {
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
                Log.e("GOOGLE_REGISTER", "Credential failed", error)
                Toast.makeText(requireContext(), error.message ?: "Khong the mo dang ky Google", Toast.LENGTH_SHORT).show()
            } catch (error: GoogleIdTokenParsingException) {
                Log.e("GOOGLE_REGISTER", "Invalid Google ID token", error)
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
            viewModel.registerWithGoogle(firebaseIdToken)
        } catch (error: Exception) {
            Log.e("GOOGLE_REGISTER", "Firebase sign-in failed", error)
            Toast.makeText(requireContext(), error.message ?: "Dang ky Google that bai", Toast.LENGTH_SHORT).show()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
