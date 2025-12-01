package com.app.pillar.broadcast

import com.app.pillar.domain.model.scan.CellScanResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

object ScanResultBroadcaster {

    private val _scanFlow = MutableSharedFlow<CellScanResult>(
        replay = 1,
        extraBufferCapacity = 10
    )

    val scanFlow: SharedFlow<CellScanResult> = _scanFlow

    suspend fun emit(result: CellScanResult) {
        _scanFlow.emit(result)
    }

}
