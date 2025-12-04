package com.app.pillar.domain.service

import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.login.LoginResponse
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.model.logout.LogoutResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface UserAPIService {

    @POST("token/")
    suspend fun login(
        @Body request: LoginRequest
    ) : Response<LoginResponse>

    @POST("logout/")
    suspend fun logout(
        @Body request: LogoutRequest
    ) : Response<LogoutResponse>

}