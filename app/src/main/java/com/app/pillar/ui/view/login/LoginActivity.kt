package com.app.pillar.ui.view.login

import android.os.Bundle
import com.app.pillar.R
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

        viewModel.isLoading.observe(this) { isLoading ->
            if (isLoading) {
                showLoading()
            } else {
                hideLoading()
            }
        }

        viewModel.isSucceedLogin.observe(this) {
            if (it) {
                navigateToScanPage()
            } else {
                showSnackBarError(findViewById(R.id.root_layout), getString(R.string.notification_login_failed))
            }
        }

        setupViewHandler()
    }

    private fun setupViewHandler() {
        binding.viewLogin.setOnClickListener { login() }
    }

    private fun login() {
        val username = binding.editUsername.text.toString()
        val password = binding.editPassword.text.toString()

        viewModel.login(LoginRequest(
            username,
            password,
            1,
            getDeviceInfo().deviceId,
            getDeviceInfo().deviceModel))
    }

}