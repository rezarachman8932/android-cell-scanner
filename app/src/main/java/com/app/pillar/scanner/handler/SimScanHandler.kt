package com.app.pillar.scanner.handler

import android.Manifest
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.CellScanResult
import com.app.pillar.domain.model.NetworkInfo
import com.app.pillar.scanner.CellScanner
import java.lang.Exception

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
            Log.e(context.packageName, "Fail to set SubscriptionManager")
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

        // try to get the list of active subscriptions
        val activeSubs = try {
            subManager?.activeSubscriptionInfoList ?: emptyList()
        } catch (t: Throwable) {
            Log.e(context.packageName, "Unable to read active subscriptions: ${t.message}")
            emptyList()
        }

        if (activeSubs.isEmpty()) {
            // fallback to single-sim behavior if we cannot detect subscriptions
            return listOf(base)
        }

        val out = mutableListOf<CellScanResult>()

        for (sub in activeSubs) {
            try {
                val subId = sub.subscriptionId
                val towersForSub = try {
                    cellScanner.getCellTowersForSubscription(subId)
                } catch (t: Throwable) {
                    Log.e(context.packageName, "getCellTowersForSubscription failed for sub $subId: ${t.message}")
                    emptyList()
                }

                // derive SIM-specific operator/mcc/mnc/signal from towers or subscription info
                val primaryTower = towersForSub.firstOrNull()
                val mcc = primaryTower?.mcc ?: base.network.mcc
                val mnc = primaryTower?.mnc ?: base.network.mnc
                val operatorName = primaryTower?.operator ?: sub.displayName?.toString() ?: base.network.operatorName
                val signalLevel = primaryTower?.rssi ?: base.network.signalLevel

                // create updated NetworkInfo - reuse other base.network fields that are not SIM-specific
                val updatedNetwork = NetworkInfo(
                    mcc = mcc,
                    mnc = mnc,
                    operatorName = operatorName,
                    networkType = base.network.networkType,
                    wifiConnected = base.network.wifiConnected,
                    signalLevel = signalLevel
                )

                // clone base with updated network
                val cloned = base.copy(network = updatedNetwork)

                out.add(cloned)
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
