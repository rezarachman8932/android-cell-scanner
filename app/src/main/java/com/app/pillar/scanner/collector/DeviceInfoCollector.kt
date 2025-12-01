package com.app.pillar.scanner.collector

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings.Secure
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import com.app.pillar.domain.model.scan.DeviceInfo

class DeviceInfoCollector(private val context: Context) {

    @SuppressLint("HardwareIds")
    @RequiresApi(Build.VERSION_CODES.O)
    fun collect(): DeviceInfo {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        val deviceModel = Build.MODEL ?: "-"
        val deviceId = try {
            Secure.getString(context.contentResolver, Secure.ANDROID_ID) ?: "-"
        } catch (t: Throwable) {
            Log.e(context.packageName, "Error getting device ID: ${t.message}")
            "-"
        }

        return DeviceInfo(
            deviceModel = deviceModel,
            deviceId = deviceId
        )
    }

}