package com.app.pillar.ui.view.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.model.logout.LogoutRequest
import com.app.pillar.domain.usecase.login.LoginUseCase
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginUseCase: LoginUseCase
) : BaseViewModel() {

    private val _succeedLogin = MutableLiveData<Boolean>()
    val isSucceedLogin: LiveData<Boolean> = _succeedLogin

    private val _succeedLogout = MutableLiveData<Boolean>()
    val isSucceedLogout: LiveData<Boolean> = _succeedLogout

    private val _succeedRefresh = MutableLiveData<Boolean>()
    val isSucceedRefresh: LiveData<Boolean> = _succeedRefresh

    private val _loading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _loading

    fun login(request: LoginRequest) {
        _loading.postValue(true)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = loginUseCase.login(request)

                if (response.isSuccessful) {
                    response.body()?.let {
                        loginUseCase.saveToken(it.access, it.refresh)
                        _succeedLogin.postValue(true)
                    }
                }
            } catch (throwable: Throwable) {
                _succeedLogin.postValue(false)
                throwable.printStackTrace()
            }
        }

        _loading.postValue(false)
    }

    fun logout() {
        _loading.postValue(true)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val request = loginUseCase.getRefreshToken()?.let { LogoutRequest(it) }
                val response = request?.let { loginUseCase.logout(it) }

                if (response != null) {
                    if (response.isSuccessful) {
                        response.body()?.let {
                            loginUseCase.clearToken()
                            _succeedLogout.postValue(true)
                        }
                    }
                }
            } catch (throwable: Throwable) {
                _succeedLogout.postValue(false)
                throwable.printStackTrace()
            }
        }

        _loading.postValue(false)
    }

    fun refresh() {
        _loading.postValue(true)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val request = loginUseCase.getRefreshToken()?.let { LogoutRequest(it) }
                val response = request?.let { loginUseCase.refresh(it) }

                if (response != null) {
                    if (response.isSuccessful) {
                        response.body()?.let {
                            loginUseCase.clearToken()
                            loginUseCase.saveToken(it.access, it.refresh)
                            _succeedRefresh.postValue(true)
                        }
                    }
                }
            } catch (throwable: Throwable) {
                _succeedRefresh.postValue(false)
                throwable.printStackTrace()
            }
        }

        _loading.postValue(false)
    }

}