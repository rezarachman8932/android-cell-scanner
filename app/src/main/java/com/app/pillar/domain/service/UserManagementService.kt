package com.app.pillar.domain.service

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.login.LoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface UserManagementService {

    @POST("token")
    suspend fun login(
        @Body request: LoginRequest
    ) : Response<LoginResponse>

}