package com.app.pillar.helper

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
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

    fun isLteDataNotCompletedYet(data: CellScanResult): Boolean {
        val cellId = DataMapper.generateCellId(data)
        val sectorId = DataMapper.generateSectorId(data)
        val eNodeB = DataMapper.generateENodeB(data)
        val tac = DataMapper.generateTac(data)

        val notComplete = cellId == "-" || sectorId == "-" || eNodeB == "-" || tac == "-"
        return notComplete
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
            val operator = data.operator ?: continue
            val operatorMNCs = getMNCsFromOperator(operator)
            if (operatorMNCs.isEmpty()) continue
            if (operatorMNCs.any { mnc ->
                    isSelectedOperatorMatched(context, mnc)
                }) { return true }
        }

        return false
    }

}