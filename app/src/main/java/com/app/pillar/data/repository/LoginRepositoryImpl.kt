package com.app.pillar.data.repository

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.repository.LoginRepository
import com.app.pillar.domain.service.UserManagementService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoginRepositoryImpl(
    private val userManagementService: UserManagementService
) : LoginRepository {

    override suspend fun login(request: LoginRequest) = withContext(Dispatchers.IO) {
        userManagementService.login(request)
    }

}