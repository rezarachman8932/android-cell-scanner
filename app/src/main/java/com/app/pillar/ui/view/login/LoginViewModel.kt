package com.app.pillar.ui.view.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.domain.model.login.LoginRequest
import com.app.pillar.domain.usecase.login.LoginUseCase
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginUseCase: LoginUseCase
) : BaseViewModel() {

    private val _succeedLogin = MutableLiveData(false)
    val isSucceedLogin: LiveData<Boolean> = _succeedLogin

    fun login(request: LoginRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = loginUseCase.login(request)

                if (response.isSuccessful) {
                    response.body()?.let {
                        loginUseCase.saveToken(it.access)
                        _succeedLogin.postValue(true)
                    }
                }
            } catch (throwable: Throwable) {
                _succeedLogin.postValue(false)
                throwable.printStackTrace()
            }
        }
    }

}