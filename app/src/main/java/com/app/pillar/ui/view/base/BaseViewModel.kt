package com.app.pillar.ui.view.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.usecase.login.UserUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent

abstract class BaseViewModel(
    private val userUseCase: UserUseCase
) : ViewModel(), KoinComponent {

    protected fun refreshToken(
        onSuccess: (() -> Unit)? = null,
        onFailure: (() -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val refreshToken = userUseCase.getRefreshToken()
                    ?: throw IllegalStateException("Refresh token is null!")

                val response = userUseCase.refresh(LogoutRequest(refreshToken))

                if (response.isSuccessful) {
                    response.body()?.let {
                        userUseCase.clearToken()
                        userUseCase.saveToken(it.access, it.refresh)
                        onSuccess?.invoke()
                    } ?: run {
                        onFailure?.invoke()
                    }
                } else {
                    onFailure?.invoke()
                }
            } catch (e: Throwable) {
                onFailure?.invoke()
                e.printStackTrace()
            } finally { }
        }
    }

}