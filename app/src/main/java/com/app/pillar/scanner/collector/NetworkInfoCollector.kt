package com.app.pillar.scanner.collector

import android.Manifest
import com.app.pillar.domain.model.NetworkInfo
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission

class NetworkInfoCollector(private val context: Context) {

    @RequiresApi(Build.VERSION_CODES.O)
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    fun collect(): NetworkInfo {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val subMgr = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager

        var mcc: Int? = null
        var mnc: Int? = null
        var operatorName: String? = null
        var slotId: Int? = null
        var isDataSlot: Boolean? = null
        var networkType: String? = null
        var wifiConnected: Boolean? = null
        var signalLevel: Int? = null

        try {
            val subId = SubscriptionManager.getDefaultDataSubscriptionId()
            val subInfo = subMgr?.getActiveSubscriptionInfo(subId)
            val networkOperator = tm?.networkOperator

            if (networkOperator != null && networkOperator.length >= 5) {
                mcc = networkOperator.substring(0, 3).toIntOrNull()
                mnc = networkOperator.substring(3).toIntOrNull()
            }

            operatorName = tm?.networkOperatorName
            slotId = subInfo?.simSlotIndex
            isDataSlot = tm?.isDataEnabled
            networkType = when (tm?.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
                TelephonyManager.NETWORK_TYPE_NR -> "NR (5G)"
                TelephonyManager.NETWORK_TYPE_HSPA -> "HSPA"
                TelephonyManager.NETWORK_TYPE_EDGE -> "EDGE"
                TelephonyManager.NETWORK_TYPE_GPRS -> "GPRS"
                TelephonyManager.NETWORK_TYPE_CDMA -> "CDMA"
                TelephonyManager.NETWORK_TYPE_EVDO_0 -> "EVDO"
                TelephonyManager.NETWORK_TYPE_UNKNOWN -> "-"
                else -> "Other"
            }

            wifiConnected = cm?.activeNetwork?.let { network ->
                cm.getNetworkCapabilities(network)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            } ?: false

            // If you later maintain signal levels from CellInfo-based callbacks, you can map here
            signalLevel = null // placeholder; filled from your Telephony callback later
        } catch (t: Throwable) {
            Log.e(context.packageName, "NetworkInfoCollector error: ${t.message}")
        }

        return NetworkInfo(
            mcc = mcc,
            mnc = mnc,
            operatorName = operatorName,
            slotId = slotId,
            isDataSlot = isDataSlot,
            networkType = networkType,
            wifiConnected = wifiConnected,
            signalLevel = signalLevel
        )
    }

}