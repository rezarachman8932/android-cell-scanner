package com.app.pillar.ui.view.scan

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.app.pillar.domain.usecase.StartScanningUseCase
import com.app.pillar.domain.usecase.StopScanningUseCase
import com.app.pillar.scanner.foreground.CellScannerService

class ScannerViewModel(
    private val startScanningUseCase: StartScanningUseCase,
    private val stopScanningUseCase: StopScanningUseCase
) : ViewModel() {

    private val _isScanning = MutableLiveData(false)
    val isScanning: LiveData<Boolean> get() = _isScanning

    fun startScanning(context: Context, rotateMs: Long = 1 * 60 * 1000L) {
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
        val running = CellScannerService.isRunning(context)
        _isScanning.postValue(running)
    }

}