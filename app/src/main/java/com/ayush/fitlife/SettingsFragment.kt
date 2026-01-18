package com.ayush.fitlife

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)

        val btnLogout = view.findViewById<MaterialButton>(R.id.btnLogout)
        val txtUserName = view.findViewById<TextView>(R.id.txtUserName)
        val txtUserEmail = view.findViewById<TextView>(R.id.txtUserEmail)
        val switchTheme = view.findViewById<SwitchMaterial>(R.id.switchTheme)

        val sharedPreferences = requireActivity().getSharedPreferences("FitLifePrefs", Context.MODE_PRIVATE)
        val userName = sharedPreferences.getString("fullName", "John")
        val userEmail = sharedPreferences.getString("email", "john@gmail.com")
        val currentTheme = sharedPreferences.getInt("themeMode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

        // Set initial values
        txtUserName.text = userName
        txtUserEmail.text = userEmail

        // Set initial theme switch state
        switchTheme.isChecked = currentTheme == AppCompatDelegate.MODE_NIGHT_YES

        // Theme switching logic
        switchTheme.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) {
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                AppCompatDelegate.MODE_NIGHT_NO
            }
            sharedPreferences.edit { putInt("themeMode", mode) }
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        btnLogout.setOnClickListener {
            sharedPreferences.edit { putBoolean("isLoggedIn", false) }
            val intent = Intent(requireActivity(), AuthActivity::class.java)
            startActivity(intent)
            requireActivity().finish()
        }

        return view
    }
}
