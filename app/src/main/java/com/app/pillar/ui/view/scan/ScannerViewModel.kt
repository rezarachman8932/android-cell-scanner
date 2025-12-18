package com.app.pillar.ui.view.scan

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.data.scan_search.ScanCellInfoParam
import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.data.scan_search.StartStopScanningParam
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.model.task.StartStopResponse
import com.app.pillar.domain.usecase.login.UserUseCase
import com.app.pillar.domain.usecase.scan.StartScanningUseCase
import com.app.pillar.domain.usecase.scan.StopScanningUseCase
import com.app.pillar.domain.usecase.task.TaskUseCase
import com.app.pillar.helper.PayloadHelper
import com.app.pillar.scanner.foreground.CellScannerService
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScannerViewModel(
    private val startScanningUseCase: StartScanningUseCase,
    private val stopScanningUseCase: StopScanningUseCase,
    private val taskUseCase: TaskUseCase,
    private val userUseCase: UserUseCase
) : BaseViewModel(userUseCase) {

    private val _scanDetailParam = MutableLiveData<MutableList<ScanParam>>()
    val getScanDetailParam: LiveData<MutableList<ScanParam>> = _scanDetailParam

    private val _storedStartStopScanningParam = MutableLiveData<StartStopScanningParam?>()
    val storedStartStopScanningParam: LiveData<StartStopScanningParam?> = _storedStartStopScanningParam

    private val _currentCellId = MutableLiveData<String>()
    val currentCellId: LiveData<String> = _currentCellId

    private val _currentSectorId = MutableLiveData<String>()
    val currentSectorId: LiveData<String> = _currentSectorId

    private val _currentENodeB = MutableLiveData<String>()
    val currentENodeB: LiveData<String> = _currentENodeB

    private val _currentOperatorName = MutableLiveData<String>()
    val currentOperatorName: LiveData<String> = _currentOperatorName

    private val _mnc1 = MutableLiveData<Int?>()
    val getMNC1: LiveData<Int?> = _mnc1

    /**
     * NO NEED TO CLEAN THESE VARIABLES BELOW RIGHT AFTER STOP SCANNING
     */

    private val _succeedSaveScanTask = MutableLiveData<MutableList<ScanGetTaskParam>>()
    val succeedSaveScanTask: LiveData<MutableList<ScanGetTaskParam>> = _succeedSaveScanTask

    private val _isScanning = MutableLiveData(false)
    val isScanning: LiveData<Boolean> get() = _isScanning

    private val _succeedStart = MutableLiveData<StartStopResponse?>()
    val succeedStart: LiveData<StartStopResponse?> = _succeedStart

    private val _succeedStop = MutableLiveData<StartStopResponse?>()
    val succeedStop: LiveData<StartStopResponse?> = _succeedStop

    private val _errorStartStopScanning = MutableLiveData<Int>()
    val errorStartStopScanning: LiveData<Int> = _errorStartStopScanning

    private val _errorGetScanTask = MutableLiveData<Int>()
    val errorGetScanTask: LiveData<Int> = _errorGetScanTask

    private val _succeedGetTaskList = MutableLiveData<MutableList<ScanGetTaskParam>?>()
    val succeedGetTaskList: LiveData<MutableList<ScanGetTaskParam>?> = _succeedGetTaskList

    fun resetParameters() {
        _scanDetailParam.value = mutableListOf()
        _currentCellId.value = ""
        _currentSectorId.value = ""
        _currentENodeB.value = ""
        _currentOperatorName.value = ""
        _mnc1.value = null
        _storedStartStopScanningParam.value = null
    }

    fun setCurrentState(
        cellId: String,
        operatorName: String? = null,
        sectorId: String? = null,
        eNodeB: String? = null
    ) {
        setCurrentCellId(cellId)

        if (operatorName != null) {
            setCurrentOperatorName(operatorName)
        }

        if (sectorId != null) {
            setCurrentSectorId(sectorId)
        }

        if (eNodeB != null) {
            setCurrentENodeB(eNodeB)
        }
    }

    fun setStartStopScanningParam(param: StartStopScanningParam) {
        viewModelScope.launch {
            try {
                _storedStartStopScanningParam.postValue(param)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun isScanning(context: Context): Boolean {
        return CellScannerService.isRunning(context)
    }

    fun startScanning(context: Context, rotateMs: Long = 15_000L) {
        viewModelScope.launch {
            try {
                startScanningUseCase(context, rotateMs)
                _isScanning.postValue(true)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stopScanning(context: Context) {
        viewModelScope.launch {
            try {
                stopScanningUseCase(context)
                _isScanning.postValue(false)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun checkCurrentStatus(context: Context) {
        _isScanning.postValue(isScanning(context))
    }

    fun setScanParam(dataList: MutableList<ScanParam>) {
        viewModelScope.launch {
            try {
                _scanDetailParam.postValue(dataList)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setMNC1(networkMNC: Int?) {
        viewModelScope.launch {
            try {
                _mnc1.postValue(networkMNC)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCurrentCellId(cellId: String) {
        viewModelScope.launch {
            try {
                _currentCellId.postValue(cellId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCurrentSectorId(sectorId: String) {
        viewModelScope.launch {
            try {
                _currentSectorId.postValue(sectorId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCurrentENodeB(eNodeB: String) {
        viewModelScope.launch {
            try {
                _currentENodeB.postValue(eNodeB)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setCurrentOperatorName(operatorName: String) {
        viewModelScope.launch {
            try {
                _currentOperatorName.postValue(operatorName)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun startStop(request: StartStopRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val newRequest: StartStopRequest = if (request.action == PayloadHelper.ACTION_STOP) {
                    StartStopRequest(action = request.action, session_id = taskUseCase.getSessionId())
                } else {
                    request
                }

                val response = taskUseCase.startStop(newRequest)

                if (response.isSuccessful) {
                    response.body()?.let { it ->
                        if (request.action == PayloadHelper.ACTION_START) {
                            taskUseCase.saveSessionId(it.session_id)
                            _succeedStart.postValue(StartStopResponse(it.session_id))
                        } else {
                            if (it.session_id == taskUseCase.getSessionId()) {
                                taskUseCase.clearSessionId()
                                _succeedStop.postValue(StartStopResponse(it.session_id))
                            }
                        }
                    }
                } else if (response.code() == 403 || response.message() == "Forbidden") {
                    if (request.action == PayloadHelper.ACTION_START) {
                        _errorStartStopScanning.postValue(response.code())
                    }
                } else if (response.code() == 401) {
                    refreshToken(
                        onSuccess = { startStop(request) },
                        onFailure = { _errorStartStopScanning.postValue(response.code()) }
                    )
                }
            } catch (throwable: Throwable) {
                _errorStartStopScanning.postValue(0)
                throwable.printStackTrace()
            }
        }
    }

    fun getAssignedTaskList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = taskUseCase.getScanTask()

                if (response.isSuccessful) {
                    response.body()?.let { it ->
                        val scanTaskList = it.map {
                            ScanGetTaskParam(
                                it.id,
                                it.uid,
                                it.name,
                                it.cell_sites?.map { cellSite ->
                                    ScanCellInfoParam(
                                        cellSite.id, // <- eCell ID / Sector ID
                                        cellSite.tac_lac ?: 0,
                                        cellSite.enodeb_id,
                                        cellSite.eci, // <- Cell ID
                                        cellSite.rat.code,
                                        cellSite.operator.id,
                                        cellSite.operator.mnc,
                                        cellSite.operator.name
                                    )
                                }.orEmpty().toMutableList()
                            )
                        }.toMutableList()

                        _succeedGetTaskList.postValue(scanTaskList)

                        if (scanTaskList.size > taskUseCase.getStoredScanTask().size) {
                            val oldIds = taskUseCase.getStoredScanTask().map { it.id }.toSet()
                            val diffItems = scanTaskList.filter { it.id !in oldIds }.toMutableList()

                            taskUseCase.saveScanTask(scanTaskList)

                            _succeedSaveScanTask.postValue(diffItems)
                        }
                    }
                } else if (response.code() == 401) {
                    refreshToken(
                        onSuccess = { getAssignedTaskList() },
                        onFailure = { _errorGetScanTask.postValue(response.code()) }
                    )
                }
            } catch (throwable: Throwable) {
                _errorGetScanTask.postValue(0)
                throwable.printStackTrace()
            }
        }
    }

}