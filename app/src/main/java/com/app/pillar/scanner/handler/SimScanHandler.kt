package com.app.pillar.scanner.handler

import android.Manifest
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.scan.CellScanResult
import com.app.pillar.domain.model.scan.GsmInfo
import com.app.pillar.domain.model.scan.GsmNeighbor
import com.app.pillar.domain.model.scan.LteInfo
import com.app.pillar.domain.model.scan.LteNeighbor
import com.app.pillar.domain.model.scan.NeighborInfo
import com.app.pillar.domain.model.scan.NrInfo
import com.app.pillar.domain.model.scan.NrNeighbor
import com.app.pillar.domain.model.scan.WcdmaInfo
import com.app.pillar.helper.SimInfoHelper
import com.app.pillar.scanner.CellScanner

/**
 * Responsible for producing one or more CellScanResult rows for a given base result.
 *
 * - Single-SIM mode: returns single-element list containing `base`.
 * - Multi-SIM mode: attempts to produce one row per active subscription by
 *   reading per-subscription towers (CellScanner.getCellTowersForSubscription).
 *
 * This class is stateless and safe to call repeatedly from the service.
 */
class SimScanHandler(
    private val context: Context,
    private val cellScanner: CellScanner
) {

    private fun Int?.isValidMcc(): Boolean =
        this != null && this in 200..999

    private fun Int?.isValidMnc(): Boolean =
        this != null && this in 0..999

    private fun Int?.toMccString(): String? =
        this?.let { String.format("%03d", it) }

    private fun Int?.toMncString(): String? =
        this?.let { if (it >= 100) String.format("%03d", it) else String.format("%02d", it) }

    private val subManager: SubscriptionManager? by lazy {
        try {
            context.getSystemService(SubscriptionManager::class.java)
        } catch (e: Exception) {
            Log.e(context.packageName, "SimScanHandler: Unable to get SubscriptionManager: ${e.message}")
            null
        }
    }

    /**
     * Return a list of CellScanResult to write to CSV:
     * - if isMultipleSim == false -> [base]
     * - otherwise -> for each active subscription, produce a clone of base with overridden network fields
     *
     * Note: we only override fields that are SIM-specific: mcc, mnc, operatorName, signalLevel.
     */
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    @RequiresApi(Build.VERSION_CODES.O)
    fun handleScan(isMultipleSim: Boolean, base: CellScanResult): List<CellScanResult> {
        if (!isMultipleSim) {
            return listOf(base)
        }

        val activeSubs = try {
            subManager?.activeSubscriptionInfoList ?: emptyList()
        } catch (t: Throwable) {
            Log.e(context.packageName, "Unable to read active subscriptions: ${t.message}")
            emptyList()
        }

        if (activeSubs.isEmpty()) {
            return listOf(base)
        }

        val out = mutableListOf<CellScanResult>()
        val sortedSubs = activeSubs.sortedBy { it.simSlotIndex }

        for (sub in sortedSubs) {
            try {
                val subId = sub.subscriptionId
                val towersForSub = try {
                    cellScanner.getCellTowersForSubscription(subId)
                } catch (t: Throwable) {
                    Log.e(context.packageName, "getCellTowersForSubscription failed for sub $subId: ${t.message}")
                    emptyList()
                }

                if (towersForSub.isEmpty()) {
                    // If we can't read towers for this subscription, fallback to base but still mark operator from subscription name
                    val fallbackNetwork = base.network.copy(operatorName = sub.displayName?.toString() ?: base.network.operatorName)
                    out.add(base.copy(network = fallbackNetwork))
                    continue
                }

                for (tower in towersForSub) {
                    val rawMcc: Int? = tower.mcc?.takeIf { it.isValidMcc() }
                        ?: sub.mcc.takeIf { it.isValidMcc() }
                        ?: base.network.mcc?.takeIf { it.isValidMcc() }

                    val rawMnc: Int? = tower.mnc?.takeIf { it.isValidMnc() }
                        ?: sub.mnc.takeIf { it.isValidMnc() }
                        ?: base.network.mnc?.takeIf { it.isValidMnc() }

                    val mccStr: String? = rawMcc.toMccString()
                    val mncStr: String? = rawMnc.toMncString()

                    val operatorName = SimInfoHelper.mapOperator(mccStr, mncStr)

                    val signalLevel = when (tower.type.uppercase()) {
                        "LTE" -> tower.rsrp ?: tower.rssi
                        "NR"  -> tower.rsrp ?: tower.rssi
                        "GSM" -> tower.rssi
                        "WCDMA" -> tower.rsrp ?: tower.rssi
                        else -> tower.rssi ?: base.network.signalLevel
                    }

                    val updatedNetwork = base.network.copy(
                        mcc = rawMcc,
                        mnc = rawMnc,
                        networkType = tower.type,
                        operatorName = operatorName,
                        signalLevel = signalLevel
                    )

                    val lteInfo = if (tower.type == "LTE") {
                        val eci = tower.cid
                        val enodeb = eci?.let { if (it >= 0) (eci.shr(8)) else null }
                        val ecid = eci?.let { if (it >= 0) (eci.and(0xFF)) else null }

                        LteInfo(
                            tac = tower.tac,
                            pci = tower.pci,
                            eci = eci,
                            enodeb = enodeb,
                            ecellid = ecid,
                            earfcn = tower.earfcn,
                            lteBand = tower.bandwidth?.toString(),
                            rsrp = tower.rsrp,
                            rsrq = tower.rsrq,
                            sinr = tower.sinr,
                            cqi = tower.cqi,
                            nci = null
                        )
                    } else {
                        base.lte
                    }

                    val nrInfo = if (tower.type == "NR") {
                        val nciLong = tower.cid ?: -1
                        val gnodeb = if (nciLong >= 0) (nciLong shr 8) else null
                        val gcellid = if (nciLong >= 0) (nciLong and 0xFF) else null

                        NrInfo(
                            nci = nciLong,
                            gnodeb = gnodeb,
                            gcellid = gcellid,
                            nrTac = tower.tac,
                            nrArfcn = tower.earfcn?.toLong(),
                            nrBand = null,
                            nrPci = tower.pci,
                            ssRsrp = tower.rsrp,
                            ssRsrq = tower.rsrq,
                            ssSinr = tower.sinr
                        )
                    } else {
                        base.nr
                    }

                    val gsmInfo = if (tower.type == "GSM") {
                        GsmInfo(
                            lac = tower.tac,
                            ci = tower.cid,
                            rxLev = tower.rssi,
                            arfcn = tower.earfcn,
                            gsmBand = null,
                            bsic = tower.bsic
                        )
                    } else {
                        base.gsm
                    }

                    val wcdmaInfo = if (tower.type == "WCDMA") {
                        WcdmaInfo(
                            lac = tower.tac,
                            ci = tower.cid,
                            band = null,
                            rscp = tower.rsrp,
                            psc = tower.psc,
                            uarfcn = tower.earfcn
                        )
                    } else {
                        base.wcdma
                    }

                    val neighLte = towersForSub.filter { it.type == "LTE" && !it.isServing }
                        .map { t -> LteNeighbor(t.earfcn, t.bandwidth?.toString(), t.pci, t.rsrp, t.rsrq) }
                        .take(12)

                    val neighNr = towersForSub.filter { it.type == "NR" && !it.isServing }
                        .map { t -> NrNeighbor(t.earfcn?.toLong(), null, t.pci, t.rsrp, t.rsrq, t.sinr) }
                        .take(12)

                    val neighGsm = towersForSub.filter { it.type == "GSM" && !it.isServing }
                        .map { t -> GsmNeighbor(t.tac, t.cid, t.earfcn, null, t.bsic, t.rssi) }
                        .take(6)

                    val neighborInfo = NeighborInfo(
                        lte = neighLte.ifEmpty { base.neighbors.lte },
                        nr = neighNr.ifEmpty { base.neighbors.nr },
                        gsm = neighGsm.ifEmpty { base.neighbors.gsm }
                    )

                    val perSub = base.copy(
                        network = updatedNetwork,
                        lte = lteInfo,
                        nr = nrInfo,
                        gsm = gsmInfo,
                        wcdma = wcdmaInfo,
                        neighbors = neighborInfo
                    )

                    out.add(perSub)
                }
            } catch (e: Exception) {
                Log.e(context.packageName, "Error producing result for subscription ${sub.subscriptionId}: ${e.message}")
                e.printStackTrace()
            }
        }

        // If for some reason no rows were produced, fallback to base single row
        if (out.isEmpty()) {
            return listOf(base)
        }

        return out
    }

}
