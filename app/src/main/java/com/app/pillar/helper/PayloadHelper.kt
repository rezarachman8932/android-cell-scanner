package com.app.pillar.helper

import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.data.scan_search.StartStopScanningParam
import com.app.pillar.domain.model.task.StartStopRequest
import com.app.pillar.domain.model.task.Target

object PayloadHelper {

    const val ACTION_START = "start"
    const val ACTION_STOP = "stop"
    const val SESSION_TYPE_TASK = "task"
    const val SESSION_TYPE_ADHOC_FREE = "adhoc_free"
    const val SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR = "adhoc_seek_enodeb_sector"
    const val SESSION_TYPE_ADHOC_SEEK_ECI = "adhoc_seek_eci"
    const val SESSION_TYPE_ADHOC_SEEK_E_NODE_B = "adhoc_seek_enodeb"

    fun generateStartStopRequest(action: String, param: StartStopScanningParam): StartStopRequest? {
        // Stop scanning
        if (action == ACTION_STOP) {
            return StartStopRequest(action = action, sessionId = param.sessionId)
        }

        if (action == ACTION_START) {
            var request: StartStopRequest
            val targets = param.targets

            if (targets != null) {
                // Start scanning with one marked cell (CellId)
                if (SimInfoHelper.isOneCellIdExists(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(ratCode = it.rat!!, operatorMnc = strMnc, operatorName = it.operator, eci = it.cellId?.toInt())
                    }

                    request = StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with one marked cell (eNodeB & SectorId)
                if (SimInfoHelper.isOneENodeBAndSectorIdExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(ratCode = it.rat!!, operatorMnc = strMnc, eNodeBId = it.eNodeB, eCellId = it.sectorId)
                    }

                    request = StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with two marked cells (CellId)
                if (SimInfoHelper.areTwoCellIdsExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(ratCode = it.rat!!, operatorMnc = strMnc, eci = it.cellId?.toInt())
                    }

                    request = StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with two marked cells (eNodeB & SectorId)
                if (SimInfoHelper.areTwoSectorIdAndENodeBExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(ratCode = it.rat!!, operatorMnc = strMnc, eNodeBId = it.eNodeB, eCellId = it.sectorId)
                    }

                    request = StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with combination of two marked cell (CellId & eNodeB + SectorId)
                if (SimInfoHelper.isTheRequestContainsEciAndENodeBSectorId(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)

                        var baseTarget = Target(ratCode = it.rat!!, operatorMnc = strMnc)
                        it.cellId?.let { eci ->
                            baseTarget = baseTarget.copy(eci = eci.toInt())
                        }
                        it.eNodeB?.let { eNodeB ->
                            baseTarget = baseTarget.copy(eNodeBId = eNodeB)
                        }
                        it.sectorId?.let { secTorId ->
                            baseTarget = baseTarget.copy(eCellId = secTorId)
                        }
                        baseTarget
                    }

                    request = StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // TODO Free scan across multiple operator/RAT combinations
            }

            // Start scanning with assigned scan task
            param.taskUid?.let {
                if (it.isNotEmpty()) {
                    return StartStopRequest(
                        action = action,
                        sessionType = SESSION_TYPE_TASK,
                        taskUid = param.taskUid
                    )
                }
            }

            // Start scanning without any marked cell(s)
            return StartStopRequest(action = action, sessionType = SESSION_TYPE_ADHOC_FREE)
        }

        return null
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