package com.app.pillar.domain.usecase.login

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.repository.ConfigRepository
import com.app.pillar.domain.repository.LoginRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoginUseCase(
    private val loginRepository: LoginRepository,
    private val configRepository: ConfigRepository
) {

    suspend fun login(request: LoginRequest) = withContext(Dispatchers.IO) {
        loginRepository.login(request)
    }

    suspend fun logout(request: LogoutRequest) = withContext(Dispatchers.IO) {
        loginRepository.logout(request)
    }

    suspend fun refresh(request: LogoutRequest) = withContext(Dispatchers.IO) {
        loginRepository.refresh(request)
    }

    suspend fun saveToken(token: String, refreshToken: String) = withContext(Dispatchers.IO) {
        configRepository.saveToken(token)
        configRepository.saveRefreshToken(refreshToken)
    }

    suspend fun clearToken() = withContext(Dispatchers.IO) {
        configRepository.clearToken()
        configRepository.clearRefreshToken()
    }

    suspend fun getToken() = withContext(Dispatchers.IO) {
        configRepository.getToken()
    }

    suspend fun getRefreshToken() = withContext(Dispatchers.IO) {
        configRepository.getRefreshToken()
    }

}