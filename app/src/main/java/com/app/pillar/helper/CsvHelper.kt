package com.app.pillar.helper

import com.app.pillar.ext.fmt

object CsvHelper {

    fun getHeaders(): List<String> {
        val headers = listOf(
            "TIME","LATITUDE","LONGITUDE","SPEED(M/s)","ALT(M)","ACCURACY(M)","IS_OUTDOOR","X_POS","Y_POS","EVENT",
            "EVENT_ID","TASK_TYPE","APP_DOWN(Mbps)","APP_UP(Mbps)","PING_DELAY(ms)","MCC","MNC","OPERATOR","SLOTID","ISDATASLOT",
            "NETWORK_TYPE","WIFI_CONNECTED","SIGNAL_LEVEL","TAC","PCI","ECI","ENODEB","ECELLID","EARFCN","LTE_BAND","RSRP","RSRQ",
            "SINR","CQI","NCI","GNODEB","GCELLID","NR_TAC","NR_ARFCN","NR_BAND","NR_PCI","SS_RSRP","SS_RSRQ","SS_SINR",
            // LTE neighbors N1..N12 (5 cols each)
            "LTE_EARFCN_N1","LTE_BAND_N1","LTE_PCI_N1","LTE_RSRP_N1","LTE_RSRQ_N1",
            "LTE_EARFCN_N2","LTE_BAND_N2","LTE_PCI_N2","LTE_RSRP_N2","LTE_RSRQ_N2",
            "LTE_EARFCN_N3","LTE_BAND_N3","LTE_PCI_N3","LTE_RSRP_N3","LTE_RSRQ_N3",
            "LTE_EARFCN_N4","LTE_BAND_N4","LTE_PCI_N4","LTE_RSRP_N4","LTE_RSRQ_N4",
            "LTE_EARFCN_N5","LTE_BAND_N5","LTE_PCI_N5","LTE_RSRP_N5","LTE_RSRQ_N5",
            "LTE_EARFCN_N6","LTE_BAND_N6","LTE_PCI_N6","LTE_RSRP_N6","LTE_RSRQ_N6",
            "LTE_EARFCN_N7","LTE_BAND_N7","LTE_PCI_N7","LTE_RSRP_N7","LTE_RSRQ_N7",
            "LTE_EARFCN_N8","LTE_BAND_N8","LTE_PCI_N8","LTE_RSRP_N8","LTE_RSRQ_N8",
            "LTE_EARFCN_N9","LTE_BAND_N9","LTE_PCI_N9","LTE_RSRP_N9","LTE_RSRQ_N9",
            "LTE_EARFCN_N10","LTE_BAND_N10","LTE_PCI_N10","LTE_RSRP_N10","LTE_RSRQ_N10",
            "LTE_EARFCN_N11","LTE_BAND_N11","LTE_PCI_N11","LTE_RSRP_N11","LTE_RSRQ_N11",
            "LTE_EARFCN_N12","LTE_BAND_N12","LTE_PCI_N12","LTE_RSRP_N12","LTE_RSRQ_N12",
            // NR neighbors N1..N12 (6 cols each)
            "NR_ARFCN_N1","NR_BAND_N1","NR_PCI_N1","NR_RSRP_N1","NR_RSRQ_N1","NR_SINR_N1",
            "NR_ARFCN_N2","NR_BAND_N2","NR_PCI_N2","NR_RSRP_N2","NR_RSRQ_N2","NR_SINR_N2",
            "NR_ARFCN_N3","NR_BAND_N3","NR_PCI_N3","NR_RSRP_N3","NR_RSRQ_N3","NR_SINR_N3",
            "NR_ARFCN_N4","NR_BAND_N4","NR_PCI_N4","NR_RSRP_N4","NR_RSRQ_N4","NR_SINR_N4",
            "NR_ARFCN_N5","NR_BAND_N5","NR_PCI_N5","NR_RSRP_N5","NR_RSRQ_N5","NR_SINR_N5",
            "NR_ARFCN_N6","NR_BAND_N6","NR_PCI_N6","NR_RSRP_N6","NR_RSRQ_N6","NR_SINR_N6",
            "NR_ARFCN_N7","NR_BAND_N7","NR_PCI_N7","NR_RSRP_N7","NR_RSRQ_N7","NR_SINR_N7",
            "NR_ARFCN_N8","NR_BAND_N8","NR_PCI_N8","NR_RSRP_N8","NR_RSRQ_N8","NR_SINR_N8",
            "NR_ARFCN_N9","NR_BAND_N9","NR_PCI_N9","NR_RSRP_N9","NR_RSRQ_N9","NR_SINR_N9",
            "NR_ARFCN_N10","NR_BAND_N10","NR_PCI_N10","NR_RSRP_N10","NR_RSRQ_N10","NR_SINR_N10",
            "NR_ARFCN_N11","NR_BAND_N11","NR_PCI_N11","NR_RSRP_N11","NR_RSRQ_N11","NR_SINR_N11",
            "NR_ARFCN_N12","NR_BAND_N12","NR_PCI_N12","NR_RSRP_N12","NR_RSRQ_N12","NR_SINR_N12",
            // GSM fields + neighbors N1..N6 (6 cols each)
            "LAC","CI","RXLEV","ARFCN","GSM_BAND","BSIC",
            "GSM_LAC_N1","GSM_CI_N1","GSM_ARFCN_N1","GSM_BAND_N1","GSM_BSIC_N1","GSM_RXLEV_N1",
            "GSM_LAC_N2","GSM_CI_N2","GSM_ARFCN_N2","GSM_BAND_N2","GSM_BSIC_N2","GSM_RXLEV_N2",
            "GSM_LAC_N3","GSM_CI_N3","GSM_ARFCN_N3","GSM_BAND_N3","GSM_BSIC_N3","GSM_RXLEV_N3",
            "GSM_LAC_N4","GSM_CI_N4","GSM_ARFCN_N4","GSM_BAND_N4","GSM_BSIC_N4","GSM_RXLEV_N4",
            "GSM_LAC_N5","GSM_CI_N5","GSM_ARFCN_N5","GSM_BAND_N5","GSM_BSIC_N5","GSM_RXLEV_N5",
            "GSM_LAC_N6","GSM_CI_N6","GSM_ARFCN_N6","GSM_BAND_N6","GSM_BSIC_N6","GSM_RXLEV_N6",
            // WCDMA
            "WCDMA_LAC","WCDMA_CI","WCDMA_BAND","WCDMA_RSCP","PSC","UARFCN",
            // CDMA
            "NID","BID","SID","CDMA DBM","EVDO DBM","CDMA ECIO","EVDO ECIO",
            // Battery & device
            "BATTERY_PERCENT","BATTERY_TEMPERATURE","BATTERY_HEALTH","DEVICE_MODEL","DEVICE_ID",
            // Session ID
            "SESSION_ID"
        )

        return headers
    }

    fun convertNull(number: Int?): String {
        return number?.toString() ?: "-"
    }

    fun addZeroPrefixMNC(mnc: Int?): String {
        mnc?.let { it ->
            if (mnc < 10) {
                val newFormat = "0" + mnc.fmt()
                return newFormat
            }
        }
        return mnc.fmt()
    }

    fun isInvalidECI(eci: Long?): Boolean {
        if (eci == null) return true
        if (eci <= 0) return true

        // Modem / Samsung placeholders
        if (eci == 255L) return true
        if (eci == 65535L) return true

        // API placeholders
        if (eci == Int.MAX_VALUE.toLong()) return true
        if (eci == Long.MAX_VALUE) return true

        // LTE 28-bit maximum placeholder
        if (eci == 268_435_455L) return true

        // ECI must be <= 28 bits
        if (eci > 268_435_455L) return true

        return false
    }

    fun isLongitudeLatitudeInvalid(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return true
        if (latitude == 0.0 && longitude == 0.0) return true
        return false
    }

}