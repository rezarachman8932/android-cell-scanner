package com.app.pillar.ui.view.login

import android.os.Bundle
import android.util.Log
import com.app.pillar.databinding.ActivityLoginBinding
import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.ui.view.base.BaseActivity
import org.koin.androidx.viewmodel.ext.android.viewModel

class LoginActivity : BaseActivity<ActivityLoginBinding>() {

    private val viewModel: LoginViewModel by viewModel()

    override fun inflateBinding(): ActivityLoginBinding {
        return ActivityLoginBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.isLoading.observe(this) {
            Log.i(packageName, "LOADING BEREEES!!!")
        }

        viewModel.isSucceedLogin.observe(this) {
            Log.i(packageName, "SUKSES LOGIN!!!")
        }

        setupViewHandler()
    }

    private fun setupViewHandler() {
        binding.viewLogin.setOnClickListener { login() }
    }

    private fun login() {
        val username = binding.editUsername.text.toString()
        val password = binding.editPassword.text.toString()

        viewModel.login(LoginRequest(username, password, 1))
    }

}