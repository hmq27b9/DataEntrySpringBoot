// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/ui/DashboardActivity.kt
package com.example.dataentry.ui

import android.os.Bundle
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.example.dataentry.R
import com.example.dataentry.net.ApiClient
import com.example.dataentry.net.ApiException
import kotlinx.coroutines.launch

class DashboardActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        setTitle(R.string.dashboard)

        val username = findViewById<TextView>(R.id.username)
        val email = findViewById<TextView>(R.id.email)

        lifecycleScope.launch {
            try {
                val user = ApiClient.me(this@DashboardActivity)
                username.text = user.optString("username")
                email.text = user.optString("email")
            } catch (e: ApiException) {
                if (e.isUnauthorized) goToLogin() else email.text = e.message
            }
        }
    }
}
