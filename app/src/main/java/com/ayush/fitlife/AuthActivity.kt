package com.ayush.fitlife

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class AuthActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)

        if (savedInstanceState == null) {
            showLogin()
        }
    }

    fun showLogin() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authFragmentContainer, LoginFragment())
            .commit()
    }

    fun showRegister() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.authFragmentContainer, RegisterFragment())
            .commit()
    }
}
