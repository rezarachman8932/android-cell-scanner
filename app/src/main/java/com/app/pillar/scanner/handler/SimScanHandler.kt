package com.app.pillar.scanner.handler

import android.Manifest
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.domain.model.GsmInfo
import com.app.pillar.domain.model.GsmNeighbor
import com.app.pillar.domain.model.LteInfo
import com.app.pillar.domain.model.LteNeighbor
import com.app.pillar.domain.model.NeighborInfo
import com.app.pillar.domain.model.NrInfo
import com.app.pillar.domain.model.NrNeighbor
import com.app.pillar.domain.model.WcdmaInfo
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

                // Determine serving cell for this subscription (prefer isServing true)
                val serving = towersForSub.firstOrNull { it.isServing } ?: towersForSub.firstOrNull()

                // Build per-sub NetworkInfo
                val mcc = serving?.mcc ?: base.network.mcc
                val mnc = serving?.mnc ?: base.network.mnc
                val operatorName = serving?.operator ?: sub.displayName?.toString() ?: base.network.operatorName

                val signalLevel = when (serving?.type?.uppercase()) {
                    "LTE" -> serving.rsrp ?: serving.rssi
                    "NR"  -> serving.rsrp ?: serving.rssi
                    "GSM" -> serving.rssi
                    "WCDMA" -> serving.rsrp ?: serving.rssi
                    else -> serving?.rssi ?: base.network.signalLevel
                }

                val updatedNetwork = base.network.copy(
                    mcc = mcc,
                    mnc = mnc,
                    operatorName = operatorName,
                    signalLevel = signalLevel
                )

                val lteInfo = if (serving?.type == "LTE") {
                    LteInfo(
                        tac = serving.tac,
                        pci = serving.pci,
                        eci = serving.cid,
                        earfcn = serving.earfcn,
                        lteBand = serving.bandwidth?.toString(),
                        rsrp = serving.rsrp,
                        rsrq = serving.rsrq,
                        sinr = serving.sinr,
                        cqi = serving.cqi,
                        nci = null
                    )
                } else {
                    base.lte
                }

                val nrInfo = if (serving?.type == "NR") {
                    NrInfo(
                        nci = serving.cid,
                        gnodeb = null,
                        gcellid = null,
                        nrTac = serving.tac,
                        nrArfcn = serving.earfcn?.toLong(),
                        nrBand = null,
                        nrPci = serving.pci,
                        ssRsrp = serving.rsrp,
                        ssRsrq = serving.rsrq,
                        ssSinr = serving.sinr
                    )
                } else {
                    base.nr
                }

                val gsmInfo = if (serving?.type == "GSM") {
                    GsmInfo(
                        lac = serving.tac,
                        ci = serving.cid,
                        rxLev = serving.rssi,
                        arfcn = serving.earfcn,
                        gsmBand = null,
                        bsic = serving.bsic
                    )
                } else {
                    base.gsm
                }

                val wcdmaInfo = if (serving?.type == "WCDMA") {
                    WcdmaInfo(
                        lac = serving.tac,
                        ci = serving.cid,
                        band = null,
                        rscp = serving.rsrp,
                        psc = serving.psc,
                        uarfcn = serving.earfcn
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
