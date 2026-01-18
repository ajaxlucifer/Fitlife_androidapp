package com.ayush.fitlife

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class LoginFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_login, container, false)

        val edtEmail = view.findViewById<EditText>(R.id.edtLoginEmail)
        val edtPassword = view.findViewById<EditText>(R.id.edtLoginPassword)
        val btnLogin = view.findViewById<MaterialButton>(R.id.btnLogin)
        val btnGoToSignUp = view.findViewById<MaterialButton>(R.id.btnGoToSignUp)

        val sharedPreferences = requireActivity().getSharedPreferences("FitLifePrefs", Context.MODE_PRIVATE)
        
        // Auto-fill saved credentials if they exist
        val savedEmail = sharedPreferences.getString("savedEmail", "")
        val savedPassword = sharedPreferences.getString("savedPassword", "")
        edtEmail.setText(savedEmail)
        edtPassword.setText(savedPassword)

        btnLogin.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val password = edtPassword.text.toString().trim()

            // 1. All fields empty check
            if (email.isEmpty() && password.isEmpty()) {
                Toast.makeText(requireContext(), "All fields are empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Email specifically empty check
            if (email.isEmpty()) {
                Toast.makeText(requireContext(), "Gmail is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Email format check
            if (!email.contains("@")) {
                Toast.makeText(requireContext(), "Invalid email format. Must contain '@'", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 4. Password specifically empty check
            if (password.isEmpty()) {
                Toast.makeText(requireContext(), "Password is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 5. Password length check
            if (password.length < 6) {
                Toast.makeText(requireContext(), "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save credentials for next time and mark as logged in
            val editor = sharedPreferences.edit()
            editor.putString("savedEmail", email)
            editor.putString("savedPassword", password)
            editor.putBoolean("isLoggedIn", true)
            editor.apply()

            startActivity(Intent(requireContext(), MainActivity::class.java))
            requireActivity().finish()
        }

        btnGoToSignUp.setOnClickListener {
            (activity as? AuthActivity)?.showRegister()
        }

        return view
    }
}
