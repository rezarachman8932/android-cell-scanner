package com.app.pillar.helper

import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.data.scan_search.ScanParam

object PayloadHelper {

    fun generateStartStopRequest(action: String) {
        // 1. Stop
        // 2. Start with only one marked cell (rat, mnc, operator name, eci)
        // 3. Start without marked cell
        // 4.
    }

    fun generateScanParamFromAssignedTask(data: ScanGetTaskParam): MutableList<ScanParam> {
        return data.cellSites.map { data ->
            ScanParam(
                rat = data.rat,
                operator = data.operatorName,
                cellId = data.eci.toString(),
                eNodeB = data.eNodeBId.toString()
            )
        }.toMutableList()
    }

}