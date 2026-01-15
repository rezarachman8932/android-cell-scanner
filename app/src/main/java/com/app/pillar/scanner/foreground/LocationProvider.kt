package com.app.pillar.scanner.foreground

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.HandlerThread
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class LocationProvider(private val context: Context) {

    private val client: FusedLocationProviderClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    /**
     * Emits periodic location updates while the consumer is collecting.
     * Caller must have granted location permission.
     */
    @SuppressLint("MissingPermission")
    fun locationFlow(intervalMs: Long = 1000L): Flow<Location> = callbackFlow {
//        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs).build()
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            intervalMs
        )
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setWaitForAccurateLocation(false)
            .setMaxUpdateDelayMillis(intervalMs)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (loc in result.locations) trySend(loc).isSuccess
            }
        }

        val thread = HandlerThread("LocationThread").apply { start() }
        client.requestLocationUpdates(
            request,
            callback,
            thread.looper
        )

        awaitClose {
            try {
                client.removeLocationUpdates(callback)
            } catch (_: Exception) {}
            thread.quitSafely()
        }
    }

}
