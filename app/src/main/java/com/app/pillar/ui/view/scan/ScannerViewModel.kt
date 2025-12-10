package com.app.pillar.ui.view.scan

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.domain.usecase.scan.StartScanningUseCase
import com.app.pillar.domain.usecase.scan.StopScanningUseCase
import com.app.pillar.scanner.foreground.CellScannerService
import com.app.pillar.ui.view.base.BaseViewModel
import kotlinx.coroutines.launch

class ScannerViewModel(
    private val startScanningUseCase: StartScanningUseCase,
    private val stopScanningUseCase: StopScanningUseCase
) : BaseViewModel() {

    private val _isScanning = MutableLiveData(false)
    val isScanning: LiveData<Boolean> get() = _isScanning

    private val _scanDetailParam = MutableLiveData<MutableList<ScanParam>>()
    val getScanDetailParam: LiveData<MutableList<ScanParam>> = _scanDetailParam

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

    fun resetParameters() {
        _scanDetailParam.value = mutableListOf()
        _currentCellId.value = ""
        _currentSectorId.value = ""
        _currentENodeB.value = ""
        _currentOperatorName.value = ""
        _mnc1.value = null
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

}