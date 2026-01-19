package com.app.pillar.helper

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.data.scan_search.ScanCellInfoParam
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.util.DataMapper

object SimInfoHelper {

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.O)
    fun isSelectedOperatorMatched(context: Context, selectedMNC: Int): Boolean {
        val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
        val simList: List<SubscriptionInfo>? = subscriptionManager.activeSubscriptionInfoList

        simList?.let { it ->
            if (it.size > 1) {
                val sim1 = it[0].mnc
                val sim2 = it[1].mnc
                if (selectedMNC == sim1 || selectedMNC == sim2) {
                    return true
                }

                // Smartfren Case
                val isSmartFren = (selectedMNC == 9 && sim1 == 28) || (selectedMNC == 9 && sim2 == 28)
                if (isSmartFren) {
                    return true
                }
            } else {
                val sim = it[0].mnc
                if (selectedMNC == sim) {
                    return true
                }

                // Smartfren Case
                val isSmartFren = selectedMNC == 9 && sim == 28
                if (isSmartFren) {
                    return true
                }
            }
        }

        return false
    }

    fun getMNCsFromOperator(operator: String): Set<Int> {
        return when {
            operator.contains("Indosat", true) ||
                    operator.contains("Ooredoo", true) ->
                setOf(1, 21)

            operator.contains("AXIS", true) ->
                setOf(8)

            operator.contains("Smartfren", true) ->
                setOf(9, 28)

            operator.contains("Telkomsel", true) ->
                setOf(10)

            operator.contains("XL", true) ||
                    operator.contains("Axiata", true) ->
                setOf(11, 12)

            operator.contains("Tri", true) ->
                setOf(89)

            else -> emptySet()
        }
    }

    fun mapOperator(mcc: String?, mnc: String?): String {
        if (mcc.isNullOrBlank() || mnc.isNullOrBlank()) return "Unknown"

        return when (mcc + mnc) {
            "51001", "5101", "51021" -> "Indosat"
            "51008", "5108" -> "AXIS"
            "51009", "5109", "51028" -> "Smartfren"
            "51010" -> "Telkomsel"
            "51011" -> "XL"
            "51089" -> "Tri"

            else -> "Unknown"
        }
    }

//    fun isLteDataNotCompletedYet(data: CellScanResult): Boolean {
//        val cellId = DataMapper.generateCellId(data)
//        val sectorId = DataMapper.generateSectorId(data)
//        val eNodeB = DataMapper.generateENodeB(data)
//        val tac = DataMapper.generateTac(data)
//
//        val notComplete = cellId == "-" || sectorId == "-" || eNodeB == "-" || tac == "-"
//        return notComplete
//    }

    fun isDataExistsAtLeastOne(data: CellScanResult): Boolean {
        val cellId = DataMapper.generateCellId(data)
        val sectorId = DataMapper.generateSectorId(data)
        val eNodeB = DataMapper.generateENodeB(data)
        val tac = DataMapper.generateTac(data)

        val canShow = cellId != "-" || sectorId != "-" || eNodeB != "-" || tac != "-"
        return canShow
    }

    fun areNetworkTypeAndMncMatched(data: CellScanResult, givenParams: ScanParam): Boolean {
        val networkType = data.network.networkType
        val networkTypeParam = givenParams.rat
        if (networkType != networkTypeParam) {
            return false
        }

        val possibleMNCs = getMNCsFromOperator(givenParams.operator!!)
        val scannedMnc = data.network.mnc

        return scannedMnc != null && scannedMnc in possibleMNCs
    }

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    fun isReadyToScan(context: Context, dataList: MutableList<ScanParam>): Boolean {
        if (dataList.isEmpty()) return false

        for (data in dataList) {
            if (data.rat != null && data.rat != getRATValueFromDevice(context)) {
                return false
            }
        }

        for (data in dataList) {
            val operator = data.operator ?: continue
            val operatorMNCs = getMNCsFromOperator(operator)
            if (operatorMNCs.isEmpty()) continue
            if (operatorMNCs.any { mnc ->
                isSelectedOperatorMatched(context, mnc)
            }) { return true }
        }

        return false
    }

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    fun getRATValueFromDevice(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        return when (tm.dataNetworkType) {
            // GSM family (2G)
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_IDEN -> "GSM"

            // UMTS family (3G)
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSPAP -> "UMTS"

            // CDMA family (rare nowadays)
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD -> "CDMA"

            // LTE
            TelephonyManager.NETWORK_TYPE_LTE -> "LTE"

            // 5G
            TelephonyManager.NETWORK_TYPE_NR -> "NR"

            else -> "UNKNOWN"
        }
    }

    fun isOneCellIdExists(dataList: MutableList<ScanParam>): Boolean {
        if (dataList.size == 1) {
            return !dataList[0].cellId.isNullOrEmpty()
        }
        return false
    }

    fun isOneENodeBAndSectorIdExist(dataList: MutableList<ScanParam>): Boolean {
        if (dataList.size == 1) {
            return !dataList[0].eNodeB.isNullOrEmpty() && !dataList[0].sectorId.isNullOrEmpty()
        }
        return false
    }

    fun isTheRequestContainsEciAndENodeBSectorId(targets: MutableList<ScanParam>): Boolean {
        // Rule 1: at most 2 objects, must be exactly 2 to match the requirement
        if (targets.size != 2) return false

        // Rule 2: identify roles
        val eciTarget = targets.firstOrNull { it.cellId != null }
        val eNodeBSectorTarget = targets.firstOrNull {
            it.eNodeB != null && it.sectorId != null
        }

        // Must have exactly one of each
        if (eciTarget == null || eNodeBSectorTarget == null) return false

        // TODO Enable this if we want to restrict RAT value from two marked cells
//        if (eciTarget.rat == null || eciTarget.rat != eNodeBSectorTarget.rat) {
//            return false
//        }

        // Rule 3: operators must exist
        val eciMNCs = getMNCsFromOperator(eciTarget.operator!!)
        val eNodeBSectorIdMNCs = getMNCsFromOperator(eNodeBSectorTarget.operator!!)

        if (eciMNCs.isEmpty() || eNodeBSectorIdMNCs.isEmpty()) return false

        //TODO Enable this if we want to restrict different operators from two marked cells
//        if (eciMNCs.intersect(eNodeBSectorIdMNCs).isNotEmpty()) return false

        return true
    }

    fun areTwoCellIdsExist(targets: MutableList<ScanParam>): Boolean {
        if (targets.size != 2) return false

        val first = targets[0]
        val second = targets[1]

        return first.cellId != null && second.cellId != null && first.cellId != second.cellId
    }

    fun areTwoSectorIdAndENodeBExist(targets: MutableList<ScanParam>): Boolean {
        if (targets.size != 2) return false

        val first = targets[0]
        val second = targets[1]

        return (first.eNodeB != null && first.sectorId != null)
                && (second.eNodeB != null && second.sectorId != null)
                && first.eNodeB != second.eNodeB
                && second.sectorId != second.eNodeB
    }

    fun generateTaskDetail(selectedTaskCellSites: MutableList<ScanCellInfoParam>): String {
        val builder = StringBuilder()

        for (info in selectedTaskCellSites) {
            builder.append("${info.rat} - ${info.operatorName}\n")
            builder.append("Marked Cell: ${info.eci}\n")
            builder.append("\n")
        }

        return builder.toString().trim()
    }

}