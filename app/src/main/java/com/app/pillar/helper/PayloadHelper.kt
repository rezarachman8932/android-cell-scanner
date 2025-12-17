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

    fun generateStartStopRequest(action: String, param: StartStopScanningParam): StartStopRequest? {
        if (action == ACTION_START) {
            var request: StartStopRequest
            val targets = param.targets

            if (targets != null) {
                // Start scanning with one marked cell (CellId)
                if (SimInfoHelper.isOneCellIdExists(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(rat_code = it.rat!!, operator_mnc = strMnc, operator_name = it.operator, eci = it.cellId?.toInt())
                    }

                    request = StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with one marked cell (eNodeB & SectorId)
                if (SimInfoHelper.isOneENodeBAndSectorIdExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(rat_code = it.rat!!, operator_mnc = strMnc, enodeb_id = it.eNodeB, ecell_id = it.sectorId)
                    }

                    request = StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with combination of two marked cell (CellId & eNodeB + SectorId)
                if (SimInfoHelper.isTheRequestContainsEciAndENodeBSectorId(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)

                        var baseTarget = Target(rat_code = it.rat!!, operator_mnc = strMnc)
                        it.cellId
                            ?.takeIf { it -> it.isNotBlank() }
                            ?.toIntOrNull()
                            ?.let { eci ->
                                baseTarget = baseTarget.copy(eci = eci)
                            }
                        it.eNodeB
                            ?.takeIf { it -> it.isNotBlank() }
                            ?.let { eNodeB ->
                                baseTarget = baseTarget.copy(enodeb_id = eNodeB)
                            }
                        it.sectorId
                            ?.takeIf { it -> it.isNotBlank() }
                            ?.let { sectorId ->
                                baseTarget = baseTarget.copy(ecell_id = sectorId)
                            }
                        baseTarget
                    }

                    request = StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with two marked cells (CellId)
                if (SimInfoHelper.areTwoCellIdsExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(rat_code = it.rat!!, operator_mnc = strMnc, eci = it.cellId?.toInt())
                    }

                    request = StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_ADHOC_SEEK_ECI,
                        targets = targets.toMutableList()
                    )

                    return request
                }

                // Start scanning with two marked cells (eNodeB & SectorId)
                if (SimInfoHelper.areTwoSectorIdAndENodeBExist(targets)) {
                    val targets = targets.map {
                        val mnc = SimInfoHelper.getMNCsFromOperator(it.operator!!).first()
                        val strMnc = CsvHelper.addZeroPrefixMNC(mnc)
                        Target(rat_code = it.rat!!, operator_mnc = strMnc, enodeb_id = it.eNodeB, ecell_id = it.sectorId)
                    }

                    request = StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_ADHOC_SEEK_E_NODE_B_SECTOR,
                        targets = targets.toMutableList()
                    )

                    return request
                }
            }

            // Start scanning with assigned scan task
            param.taskUid?.let {
                if (it.isNotEmpty()) {
                    return StartStopRequest(
                        action = action,
                        session_type = SESSION_TYPE_TASK,
                        task_uid = it
                    )
                }
            }
        }

        return null
    }

    fun generateScanParamFromAssignedTask(data: ScanGetTaskParam?): MutableList<ScanParam> {
        return data?.cellSites?.map { data ->
            ScanParam(
                rat = data.rat,
                operator = data.operatorName,
                sectorId = data.id.toString(),
                cellId = data.eci.toString(),
                eNodeB = data.eNodeBId.toString()
            )
        }.orEmpty().toMutableList()
    }

}