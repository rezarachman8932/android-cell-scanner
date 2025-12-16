package com.app.pillar.ui.view.session

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.app.pillar.domain.model.scan.SessionItem
import com.app.pillar.domain.usecase.csv.GetFileSessionUseCase

class SessionViewModel(
    private val getFileSessionUseCase: GetFileSessionUseCase
) : ViewModel() {

    private val _sessions = MutableLiveData<List<SessionItem>>()
    val sessions: LiveData<List<SessionItem>> get() = _sessions

    fun loadSessions() {
        _sessions.value = getFileSessionUseCase.invoke()
    }

}
