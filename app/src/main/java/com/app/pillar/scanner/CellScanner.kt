package com.app.pillar.scanner

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.CellIdentityNr
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.scan.CellTowerInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
class CellScanner(private val context: Context) {

    private val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    /**
     * Emits a flow of [List<CellTowerInfo>] periodically.
     * If TelephonyCallback is supported (API 31+), we listen directly.
     * Otherwise, we poll manually using getAllCellInfo().
     */
    @RequiresApi(Build.VERSION_CODES.S)
    @SuppressLint("MissingPermission")
    fun scanFlow(pollIntervalMs: Long = 1000L): Flow<List<CellTowerInfo>> = callbackFlow {
        val cb = object : TelephonyCallback(), TelephonyCallback.CellInfoListener {
            override fun onCellInfoChanged(cellInfo: List<CellInfo?>) {
                val list = cellInfo.mapNotNull { toCellTower(it) }

                try {
                    trySend(list).isSuccess // best-effort
                } catch (_: Exception) {}

                Log.i(context.packageName, "scanFlow: onCellInfoChanged emitted ${list.size}")
            }
        }

        try {
            tm.registerTelephonyCallback(context.mainExecutor, cb)
            Log.i(context.packageName, "scanFlow: registered TelephonyCallback")
        } catch (e: SecurityException) {
            Log.e(context.packageName, "scanFlow: missing telephony permission: ${e.message}")
        } catch (e: Exception) {
            Log.w(context.packageName, "scanFlow: registerTelephonyCallback failed: ${e.message}")
        }

        val pollJob = launch {
            while (isActive) {
                val list = try {
                    tm.allCellInfo?.mapNotNull { toCellTower(it) } ?: emptyList()
                } catch (se: SecurityException) {
                    Log.e(context.packageName, "scanFlow poll: missing permission: ${se.message}")
                    emptyList()
                } catch (t: Throwable) {
                    Log.w(context.packageName, "scanFlow poll: error reading cell info", t)
                    emptyList()
                }

                if (list.isNotEmpty()) {
                    try {
                        trySend(list).isSuccess
                    } catch (_: Exception) {}
                } else {
                    //TODO
                    // still send empty list if we want CSV to contain rows even when empty
                    // trySend(emptyList())
                }
                Log.d(context.packageName, "scanFlow: polled ${list.size} towers")

                delay(pollIntervalMs)
            }
        }

        awaitClose {
            try { pollJob.cancel() } catch (_: Exception) {}
            try { tm.unregisterTelephonyCallback(cb) } catch (_: Exception) {}
            Log.i(context.packageName, "scanFlow: closed")
        }
    }

    /** Maps Telephony CellInfo -> our domain model. */
    @SuppressLint("NewApi")
    @RequiresApi(Build.VERSION_CODES.O)
    private fun toCellTower(info: CellInfo?): CellTowerInfo? {
        if (info == null) return null
        return try {
            when (info) {
                is CellInfoLte -> {
                    val id = info.cellIdentity
                    val s = info.cellSignalStrength as CellSignalStrengthLte
                    CellTowerInfo(
                        type = "LTE",
                        isServing = info.isRegistered,
                        mcc = id.mcc,
                        mnc = id.mnc,
                        cid = id.ci.toLong(),
                        pci = id.pci,
                        tac = id.tac,
                        earfcn = id.earfcn,
                        rsrp = s.rsrp,
                        rsrq = s.rsrq,
                        sinr = s.rssnr,
                        rssi = s.dbm,
                        bandwidth = id.bandwidth,
                        operator = id.operatorAlphaLong?.toString(),
                        bsic = null,
                        psc = null,
                        cqi = s.cqi
                    )
                }
                is CellInfoNr -> {
                    val id = info.cellIdentity as? CellIdentityNr
                    val s = info.cellSignalStrength as? CellSignalStrengthNr
                    CellTowerInfo(
                        type = "NR",
                        isServing = info.isRegistered,
                        mcc = id?.mccString?.toIntOrNull(),
                        mnc = id?.mncString?.toIntOrNull(),
                        cid = id?.nci,
                        pci = id?.pci,
                        tac = id?.tac,
                        earfcn = id?.nrarfcn,
                        rsrp = s?.ssRsrp,
                        rsrq = s?.ssRsrq,
                        sinr = s?.ssSinr,
                        rssi = s?.dbm,
                        bandwidth = null,
                        operator = id?.operatorAlphaLong?.toString(),
                        bsic = null,
                        psc = null,
                        cqi = null
                    )
                }
                is CellInfoGsm -> {
                    val id = info.cellIdentity
                    val s = info.cellSignalStrength
                    CellTowerInfo(
                        type = "GSM",
                        isServing = info.isRegistered,
                        mcc = id.mcc,
                        mnc = id.mnc,
                        cid = id.cid.toLong(),
                        pci = null,
                        tac = id.lac,
                        earfcn = id.arfcn,
                        rsrp = null,
                        rsrq = null,
                        sinr = null,
                        rssi = s.dbm,
                        bandwidth = null,
                        operator = id.operatorAlphaLong?.toString(),
                        bsic = id.bsic,
                        psc = id.psc,
                        cqi = null
                    )
                }
                is CellInfoWcdma -> {
                    val id = info.cellIdentity
                    val s = info.cellSignalStrength
                    CellTowerInfo(
                        type = "WCDMA",
                        isServing = info.isRegistered,
                        mcc = id.mcc,
                        mnc = id.mnc,
                        cid = id.cid.toLong(),
                        pci = id.psc,
                        tac = id.lac,
                        earfcn = id.uarfcn,
                        rsrp = s.dbm,
                        rsrq = null,
                        sinr = null,
                        rssi = null,
                        bandwidth = null,
                        operator = id.operatorAlphaLong?.toString(),
                        bsic = null,
                        psc = id.psc,
                        cqi = null
                    )
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    @RequiresApi(Build.VERSION_CODES.O)
    fun getCellTowersForSubscription(subscriptionId: Int): List<CellTowerInfo> {
        return try {
            val tmForSub = try {
                tm.createForSubscriptionId(subscriptionId)
            } catch (e: Exception) {
                e.printStackTrace()
                tm
            }

            tmForSub.allCellInfo?.mapNotNull { toCellTower(it) } ?: emptyList()
        } catch (se: SecurityException) {
            Log.e(context.packageName, "getCellTowersForSubscription: missing permission ${se.message}")
            emptyList()
        } catch (t: Throwable) {
            Log.w(context.packageName, "getCellTowersForSubscription: error reading cell info", t)
            emptyList()
        }
    }

}