package com.app.pillar.helper

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionHelper {

    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_NETWORK_STATE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_PRECISE_PHONE_STATE,
        Manifest.permission.FOREGROUND_SERVICE,
        Manifest.permission.FOREGROUND_SERVICE_LOCATION,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WAKE_LOCK,
        Manifest.permission.GET_TASKS,
        Manifest.permission.FOREGROUND_SERVICE_DATA_SYNC,
        Manifest.permission.CAMERA,
    )

    fun hasLocationPermissions(activity: Activity): Boolean {
        return locationPermissions.all {
            ContextCompat.checkSelfPermission(activity, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requestLocationPermissions(activity: Activity, requestCode: Int) {
        ActivityCompat.requestPermissions(activity, locationPermissions, requestCode)
    }

    //TODO
    // Need to check for better handling
    fun readyToScan(results: IntArray): Boolean {
        results
            .filterIndexed { index, _ -> index !in listOf(4, 7, 8) }
            .forEach { item ->
                if (item != PackageManager.PERMISSION_GRANTED) {
                    return false
                }
            }
        return true
    }

}