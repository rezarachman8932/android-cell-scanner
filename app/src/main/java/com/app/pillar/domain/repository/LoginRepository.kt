package com.app.pillar.domain.repository

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.login.LoginResponse
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.model.logout.LogoutResponse
import retrofit2.Response

interface LoginRepository {
    suspend fun login(request: LoginRequest): Response<LoginResponse>
    suspend fun logout(request: LogoutRequest): Response<LogoutResponse>
}