package com.app.pillar.helper

import android.Manifest
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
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

    // TODO Add more operators
    fun getMNCFromOperator(operator: String): Int {
        if (operator.contains("XL", true) ||
            operator.contains("Axiata", true)) {
            return 11
        }

        if (operator.contains("Indosat", true) ||
            operator.contains("Ooredoo", true)) {
            return 1
        }

        return 0
    }

    fun mapOperator(mcc: String?, mnc: String?): String {
        if (mcc.isNullOrBlank() || mnc.isNullOrBlank()) return "Unknown"

        return when (mcc + mnc) {
            "51008", "5108" -> "Axis"
            "51011", "51012" -> "XL"
            "51010" -> "Telkomsel"
            "51001", "5101" -> "Indosat"
            "51089" -> "Tri"
            "51009", "51028", "5109" -> "Smartfren"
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

}