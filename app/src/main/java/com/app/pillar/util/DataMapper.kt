package com.app.pillar.util

import com.app.pillar.domain.model.scan.CellScanResult

object DataMapper {

    fun generateCellId(data: CellScanResult): String {
        return if (data.lte.eci != null) {
            data.lte.eci.toString()
        } else {
            data.nr.nci.toString()
        }
    }

    fun generateSectorId(data: CellScanResult): String {
        return if (data.lte.ecellid != null) {
            data.lte.ecellid.toString()
        } else {
            data.nr.gcellid.toString()
        }
    }

    fun generateENodeB(data: CellScanResult): String {
        return if (data.lte.enodeb != null) {
            data.lte.enodeb.toString()
        } else {
            data.nr.gnodeb.toString()
        }
    }

    fun generateTac(data: CellScanResult): String {
        return if (data.lte.tac != null) {
            data.lte.tac.toString()
        } else {
            data.nr.nrTac.toString()
        }
    }

}