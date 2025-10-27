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
import android.telephony.CellSignalStrengthNr
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.CellTowerInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow

@SuppressLint("MissingPermission")
class CellScanner(private val context: Context) {

    private val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    /**
     * Emits a flow of [List<CellTowerInfo>] periodically.
     * If TelephonyCallback is supported (API 31+), we listen directly.
     * Otherwise, we poll manually using getAllCellInfo().
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun scanFlow(pollIntervalMs: Long = 3000L): Flow<List<CellTowerInfo>> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // For Android 12+
            callbackFlow {
                val cb = object : TelephonyCallback(), TelephonyCallback.CellInfoListener {
                    override fun onCellInfoChanged(cellInfo: List<CellInfo?>) {
                        val list = cellInfo.mapNotNull { toCellTower(it) }
                        trySend(list)
                    }
                }

                try {
                    tm.registerTelephonyCallback(context.mainExecutor, cb)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                awaitClose {
                    try {
                        tm.unregisterTelephonyCallback(cb)
                    } catch (_: Exception) { }
                }
            }
        } else {
            // For Android < 12 (polling fallback)
            flow {
                while (true) {
                    val cells = try {
                        tm.allCellInfo?.mapNotNull { toCellTower(it) } ?: emptyList()
                    } catch (e: Exception) {
                        emptyList()
                    }

                    emit(cells)
                    delay(pollIntervalMs)
                }
            }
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
                    val s = info.cellSignalStrength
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
                        operator = id.operatorAlphaLong?.toString()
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
                        cid = id?.nci?.toLong(),
                        pci = id?.pci,
                        tac = null,
                        earfcn = id?.nrarfcn,
                        rsrp = s?.ssRsrp,
                        rsrq = s?.ssRsrq,
                        sinr = s?.ssSinr,
                        rssi = s?.dbm,
                        bandwidth = null,
                        operator = id?.operatorAlphaLong?.toString()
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
                        operator = id.operatorAlphaLong?.toString()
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
                        operator = id.operatorAlphaLong?.toString()
                    )
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

}