package com.app.pillar.ui.view.login

import androidx.lifecycle.ViewModel
import com.app.pillar.domain.usecase.login.LoginUseCase

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
) : ViewModel() {
}