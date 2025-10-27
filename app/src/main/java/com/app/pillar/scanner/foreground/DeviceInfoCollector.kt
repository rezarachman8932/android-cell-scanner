package com.app.pillar.scanner.foreground

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import com.app.pillar.domain.model.DeviceInfo

class DeviceInfoCollector(private val context: Context) {

    fun collect(): DeviceInfo {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        //TODO need add this object's attribute later if needed
        val operator = try { tm?.networkOperatorName } catch (t: Throwable) { null }
        return DeviceInfo(
            brand = Build.BRAND ?: "unknown",
            model = Build.MODEL ?: "unknown",
            manufacturer = Build.MANUFACTURER ?: "unknown",
            hardware = Build.HARDWARE,
            osVersion = "Android ${Build.VERSION.RELEASE}",
            sdkInt = Build.VERSION.SDK_INT
        )
    }

}
