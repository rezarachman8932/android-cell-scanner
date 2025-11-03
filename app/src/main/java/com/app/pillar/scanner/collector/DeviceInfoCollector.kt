package com.app.pillar.scanner.collector

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.app.pillar.domain.model.DeviceInfo

class DeviceInfoCollector(private val context: Context) {

    @RequiresPermission("android.permission.READ_PRIVILEGED_PHONE_STATE")
    @RequiresApi(Build.VERSION_CODES.O)
    fun collect(): DeviceInfo {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        val deviceModel = Build.MODEL ?: "-"
        val deviceId = try {
            tm?.imei ?: tm?.getMeid() ?: tm?.deviceId ?: "-"
        } catch (e: SecurityException) {
            "-" // no READ_PHONE_STATE permission
        } catch (t: Throwable) {
            "-"
        }

        return DeviceInfo(
            deviceModel = deviceModel,
            deviceId = deviceId
        )
    }

}