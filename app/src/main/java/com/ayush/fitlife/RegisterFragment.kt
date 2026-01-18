package com.ayush.fitlife

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class RegisterFragment : Fragment() {

    private var edtFullName: EditText? = null
    private var edtEmail: EditText? = null
    private var edtPassword: EditText? = null
    private var cbTerms: CheckBox? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Ensure this layout filename is exactly fragment_register.xml
        return inflater.inflate(R.layout.fragment_register, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize views using the view passed into onViewCreated
        edtFullName = view.findViewById(R.id.edtFullName)
        edtEmail = view.findViewById(R.id.edtEmail)
        edtPassword = view.findViewById(R.id.edtPassword)
        cbTerms = view.findViewById(R.id.cbTerms)

        val btnSignUp = view.findViewById<MaterialButton>(R.id.btnSignUp)
        val btnGoToSignIn = view.findViewById<MaterialButton>(R.id.btnGoToSignIn)

        btnSignUp?.setOnClickListener {
            val name = edtFullName?.text.toString().trim()
            val email = edtEmail?.text.toString().trim()
            val password = edtPassword?.text.toString().trim()

            // Validation Logic
            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (name.any { it.isDigit() }) {
                Toast.makeText(requireContext(), "Name cannot contain numbers", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!email.contains("@")) {
                Toast.makeText(requireContext(), "Invalid email format", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(requireContext(), "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (cbTerms?.isChecked == false) {
                Toast.makeText(requireContext(), "Please accept terms", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save user details
            val sharedPreferences = requireActivity().getSharedPreferences("FitLifePrefs", Context.MODE_PRIVATE)
            sharedPreferences.edit {
                putString("fullName", name)
                putString("savedEmail", email)
                putString("savedPassword", password)
                putBoolean("isLoggedIn", false) // Set to false so they have to login once
                apply()
            }

            Toast.makeText(requireContext(), "Account created! Please login.", Toast.LENGTH_LONG).show()

            // Navigate back to Login
            (activity as? AuthActivity)?.showLogin()
        }

        btnGoToSignIn?.setOnClickListener {
            (activity as? AuthActivity)?.showLogin()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clean up references to avoid memory leaks
        edtFullName = null
        edtEmail = null
        edtPassword = null
        cbTerms = null
    }
}