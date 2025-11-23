package com.app.pillar.helper

import android.Manifest
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission

object SimInfoHelper {

    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.O)
    fun isSelectedOperatorMatched(context: Context, selectedMNC: Int): Boolean {
        val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
        val simList: List<SubscriptionInfo>? = subscriptionManager.activeSubscriptionInfoList

        simList?.forEach { info ->
            if (info.mnc != selectedMNC) {
                return false
            }
        }

        return true
    }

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

}