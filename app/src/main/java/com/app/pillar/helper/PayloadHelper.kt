package com.app.pillar.helper

import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.data.scan_search.ScanParam

object PayloadHelper {

    const val ACTION_START = "start"
    const val ACTION_STOP = "stop"
    const val SESSION_TYPE_TASK = "task"
    const val SESSION_TYPE_ADHOC_FREE = "adhoc_free"
    const val SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR = "adhoc_seek_enodeb_sector"
    const val SESSION_TYPE_ADHOC_SEEK_ECI = "adhoc_seek_eci"
    const val SESSION_TYPE_ADHOC_SEEK_E_NODE_B = "adhoc_seek_enodeb"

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