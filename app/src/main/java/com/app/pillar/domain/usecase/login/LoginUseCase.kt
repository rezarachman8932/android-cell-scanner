package com.app.pillar.domain.usecase.login

import com.app.pillar.domain.repository.LoginRepository

class LoginUseCase(
    private val repository: LoginRepository
) {
    operator fun invoke() {
        repository.login()
    }
}