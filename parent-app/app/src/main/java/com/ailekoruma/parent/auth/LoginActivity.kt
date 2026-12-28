package com.ailekoruma.parent.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ailekoruma.parent.dashboard.DashboardActivity
import com.ailekoruma.parent.databinding.ActivityLoginBinding
import com.ailekoruma.parent.network.ParentApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (ParentApiClient.isLoggedIn(this)) {
            goToDashboard(); return
        }

        binding.loginButton.setOnClickListener { doLogin() }
        binding.registerButton.setOnClickListener { doRegister() }
    }

    private fun doLogin() {
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()
        binding.statusText.text = "Giris yapiliyor..."
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { ParentApiClient.login(this@LoginActivity, email, password) }
            if (ok) goToDashboard() else binding.statusText.text = "E-posta veya sifre hatali"
        }
    }

    private fun doRegister() {
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()
        binding.statusText.text = "Hesap olusturuluyor..."
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                ParentApiClient.register(this@LoginActivity, email, password, "Ailem")
            }
            if (ok) goToDashboard() else binding.statusText.text = "Kayit basarisiz (e-posta kullanimda olabilir)"
        }
    }

    private fun goToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
