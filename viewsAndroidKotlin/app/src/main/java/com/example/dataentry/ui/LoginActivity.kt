// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/ui/LoginActivity.kt
package com.example.dataentry.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.dataentry.R
import com.example.dataentry.net.ApiClient
import com.example.dataentry.net.ApiException
import com.example.dataentry.net.TokenStore
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var errorView: TextView
    private lateinit var loginBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Already signed in? The dashboard will bounce back here if the token has expired.
        if (TokenStore.get(this) != null) {
            startDashboard()
            return
        }

        setContentView(R.layout.activity_login)
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        errorView = findViewById(R.id.loginError)
        loginBtn = findViewById(R.id.loginBtn)

        loginBtn.setOnClickListener { submit() }
        passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
    }

    private fun submit() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (email.isEmpty() || password.isEmpty()) {
            showError("Email and password required")
            return
        }

        errorView.visibility = View.GONE
        loginBtn.isEnabled = false
        loginBtn.text = "..."

        lifecycleScope.launch {
            try {
                val json = ApiClient.login(email, password)
                TokenStore.set(this@LoginActivity, json.optString("token"))
                startDashboard()
            } catch (e: ApiException) {
                showError(e.message ?: "Login failed")
                loginBtn.isEnabled = true
                loginBtn.setText(R.string.continue_label)
            }
        }
    }

    private fun showError(msg: String) {
        errorView.text = msg
        errorView.visibility = View.VISIBLE
    }

    private fun startDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
