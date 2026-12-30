package com.bhoomireel.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bhoomireel.app.data.LatLng

data class Fix(val at: LatLng, val accuracyM: Double)

/** Your live position. Nothing is read until [start] is called from a button. */
class LiveLocation(val fix: Fix?, val running: Boolean, val problem: String?, val start: () -> Unit, val stop: () -> Unit)

private fun allowed(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
@Composable
fun rememberLiveLocation(needsPrecise: Boolean): LiveLocation {
    val context = LocalContext.current
    var fix by remember { mutableStateOf<Fix?>(null) }
    var running by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun begin() {
        val fine = allowed(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = allowed(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        when {
            needsPrecise && !fine -> problem = "Precise location is off for this app. Turn it on in your phone's settings."
            !fine && !coarse -> problem = "Location is off for this app. Turn it on in your phone's settings."
            else -> { problem = null; running = true }
        }
    }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { begin() }

    // Stops reading GPS whenever the app is not on screen.
    LifecycleResumeEffect(running) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // All four functions are written out because phones older than Android 11 need them.
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val accuracy = if (location.hasAccuracy()) location.accuracy.toDouble() else 50.0
                fix = Fix(LatLng(location.latitude, location.longitude), accuracy)
                problem = null
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Needed by older phones")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        if (running) {
            val wanted = if (needsPrecise) listOf(LocationManager.GPS_PROVIDER)
            else listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            val usable = wanted.filter { provider ->
                provider in manager.allProviders && manager.isProviderEnabled(provider) &&
                    (provider != LocationManager.GPS_PROVIDER || allowed(context, Manifest.permission.ACCESS_FINE_LOCATION))
            }
            if (usable.isEmpty()) {
                problem = "Turn on Location in your phone's quick settings, then try again."
                running = false
            } else {
                usable.forEach { manager.requestLocationUpdates(it, 1000L, 0f, listener) }
            }
        }
        onPauseOrDispose { manager.removeUpdates(listener) }
    }

    return LiveLocation(
        fix, running, problem,
        start = {
            val ready = allowed(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                (!needsPrecise && allowed(context, Manifest.permission.ACCESS_COARSE_LOCATION))
            if (ready) begin()
            else ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        stop = { running = false },
    )
}
