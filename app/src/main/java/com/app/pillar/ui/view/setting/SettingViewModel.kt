package com.app.pillar.ui.view.setting

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.domain.usecase.sim.GetSimModeUseCase
import com.app.pillar.domain.usecase.sim.SetSimModeUseCase
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.launch

class SettingViewModel(
    private val getSimModeUseCase: GetSimModeUseCase,
    private val setSimModeUseCase: SetSimModeUseCase
) : BaseViewModel() {

    private val _isMultipleSim = MutableLiveData(false)
    val isMultipleSim: LiveData<Boolean> = _isMultipleSim

    fun setSimModel(isMultiple: Boolean) {
        viewModelScope.launch {
            try {
                _isMultipleSim.postValue(isMultiple)
                setSimModeUseCase(isMultiple)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getSimModeType() : Boolean {
        return getSimModeUseCase.invoke()
    }

}