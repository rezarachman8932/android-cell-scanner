package com.app.pillar.ui.view.splash

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.domain.usecase.login.UserUseCase
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.launch

class SplashViewModel(
    private val userUseCase: UserUseCase
) : BaseViewModel(userUseCase) {

    private val _loggedIn = MutableLiveData<Boolean>()
    val isLoggedIn: LiveData<Boolean> get() = _loggedIn

    fun checkLoggedIn() {
        viewModelScope.launch {
            try {
                val token = userUseCase.getToken()
                if (token != null) {
                    _loggedIn.postValue(true)
                } else {
                    _loggedIn.postValue(false)
                }
            } catch (e: Exception) {
                _loggedIn.postValue(false)
                e.printStackTrace()
            }
        }
    }

}