// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/ui/BaseActivity.kt
package com.example.dataentry.ui

import android.content.Intent
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.dataentry.R
import com.example.dataentry.model.DataSource
import com.example.dataentry.net.ApiClient
import com.example.dataentry.net.TokenStore
import kotlinx.coroutines.launch

/** Shared overflow menu: the Android version of the web header component. */
abstract class BaseActivity : AppCompatActivity() {

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_dashboard -> open(DashboardActivity::class.java, null)
            R.id.action_mongo -> open(DataEntryActivity::class.java, DataSource.MONGO)
            R.id.action_postgres -> open(DataEntryActivity::class.java, DataSource.POSTGRES)
            R.id.action_logout -> logout()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun open(target: Class<*>, source: DataSource?) {
        val key = target.simpleName + (source?.let { ":${it.name}" } ?: "")
        if (key == screenKey()) return // already on this screen

        val intent = Intent(this, target)
        if (source != null) intent.putExtra(DataEntryActivity.EXTRA_SOURCE, source.name)
        startActivity(intent)
        finish() // menu switches screens instead of stacking them
    }

    /** Identifies the current screen so the menu can ignore taps on it. */
    protected open fun screenKey(): String = javaClass.simpleName

    protected fun logout() {
        lifecycleScope.launch {
            ApiClient.logout(this@BaseActivity)
            goToLogin()
        }
    }

    protected fun goToLogin() {
        TokenStore.clear(this)
        val intent = Intent(this, LoginActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }
}
