package com.app.pillar.util

import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.ext.fmt

object DataMapper {

    fun generateCellId(data: CellScanResult): String {
        return when {
            data.lte.eci != null -> data.lte.eci.fmt()
            data.nr.nci != null  -> data.nr.nci.fmt()
            else -> "-"
        }
    }

    fun generateSectorId(data: CellScanResult): String {
        return when {
            data.lte.ecellid != null -> data.lte.ecellid.fmt()
            data.nr.gcellid != null  -> data.nr.gcellid.fmt()
            else -> "-"
        }
    }

    fun generateENodeB(data: CellScanResult): String {
        return when {
            data.lte.enodeb != null -> data.lte.enodeb.fmt()
            data.nr.gnodeb != null  -> data.nr.gnodeb.fmt()
            else -> "-"
        }
    }

    fun generateTac(data: CellScanResult): String {
        return when {
            data.lte.tac != null -> data.lte.tac.fmt()
            data.nr.nrTac != null  -> data.nr.nrTac.fmt()
            else -> "-"
        }
    }

}