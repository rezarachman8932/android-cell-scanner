package com.app.pillar.data.repository

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.repository.LoginRepository
import com.app.pillar.domain.service.UserAPIService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoginRepositoryImpl(
    private val userAPIService: UserAPIService
) : LoginRepository {

    override suspend fun login(request: LoginRequest) = withContext(Dispatchers.IO) {
        userAPIService.login(request)
    }

    override suspend fun logout(request: LogoutRequest) = withContext(Dispatchers.IO) {
        userAPIService.logout(request)
    }

    override suspend fun refresh(request: LogoutRequest) = withContext(Dispatchers.IO) {
        userAPIService.refresh(request)
    }

}