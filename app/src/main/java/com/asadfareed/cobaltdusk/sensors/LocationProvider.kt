package com.asadfareed.cobaltdusk.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.asadfareed.cobaltdusk.astro.GeoLocation
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class ObserverLocation(val geo: GeoLocation, val label: String, val isDefault: Boolean)

/**
 * Coarse location from the platform LocationManager, no Play Services needed.
 * The sky only needs ~10 km accuracy, so the last known fix is plenty.
 */
@Singleton
class LocationProvider @Inject constructor(@ApplicationContext private val context: Context) {

    val default = ObserverLocation(GeoLocation(31.5204, 74.3587), "Lahore · default", isDefault = true)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun lastKnown(): ObserverLocation {
        if (!hasPermission()) return default
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val fix = manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?: return default
        val label = "%.2f°%s, %.2f°%s".format(
            kotlin.math.abs(fix.latitude), if (fix.latitude >= 0) "N" else "S",
            kotlin.math.abs(fix.longitude), if (fix.longitude >= 0) "E" else "W",
        )
        return ObserverLocation(GeoLocation(fix.latitude, fix.longitude), label, isDefault = false)
    }
}
