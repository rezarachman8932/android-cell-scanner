package com.app.pillar.domain.usecase.scan

import android.content.Context
import com.app.pillar.domain.repository.CellScannerRepository

class StopScanningUseCase(
    private val repository: CellScannerRepository
) {
    operator fun invoke(context: Context) {
        repository.stopScanning(context)
    }
}