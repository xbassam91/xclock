package com.mizwala.sundial.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.mizwala.core.data.CityDirectory
import com.mizwala.core.model.GeoLocation
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Reads a position from the platform [LocationManager].
 *
 * Deliberately built on the AOSP framework rather than Google Play services: the app needs
 * a fix accurate to a few kilometres, which any provider gives, and this way it runs on
 * devices without Google services and pulls in no extra dependency.
 */
class DeviceLocationSource(private val context: Context) {

    sealed interface Result {
        data class Success(val location: GeoLocation) : Result
        data object PermissionDenied : Result
        data object Unavailable : Result
    }

    fun hasPermission(): Boolean = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun current(timeoutMillis: Long = FIX_TIMEOUT_MILLIS): Result {
        if (!hasPermission()) return Result.PermissionDenied
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.Unavailable
        if (!LocationManagerCompat.isLocationEnabled(manager)) return Result.Unavailable

        lastKnown(manager)?.let { return Result.Success(it.toGeoLocation()) }

        val fresh = withTimeoutOrNull(timeoutMillis) { requestSingleFix(manager) }
        return fresh?.let { Result.Success(it.toGeoLocation()) } ?: Result.Unavailable
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(manager: LocationManager): Location? =
        manager.allProviders
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time < MAX_FIX_AGE_MILLIS }
            .maxByOrNull { it.time }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(manager: LocationManager): Location? =
        suspendCancellableCoroutine { continuation ->
            val provider = when {
                manager.allProviders.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                manager.allProviders.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> {
                    continuation.resume(null)
                    return@suspendCancellableCoroutine
                }
            }

            val cancellationSignal = androidx.core.os.CancellationSignal()
            runCatching {
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    cancellationSignal,
                    ContextCompat.getMainExecutor(context),
                ) { location -> if (continuation.isActive) continuation.resume(location) }
            }.onFailure { if (continuation.isActive) continuation.resume(null) }

            continuation.invokeOnCancellation { cancellationSignal.cancel() }
        }

    /**
     * Names the fix after the nearest city in the offline directory when it is close enough
     * to be the same place, and otherwise keeps the raw coordinates. Either way the maths
     * uses the real fix, never the city's coordinates.
     */
    private fun Location.toGeoLocation(): GeoLocation {
        val nearest = CityDirectory.nearest(latitude, longitude)
        val closeEnough = distanceTo(nearest) < NEAREST_CITY_RADIUS_METERS
        return GeoLocation(
            latitudeDeg = latitude,
            longitudeDeg = longitude,
            elevationMeters = if (hasAltitude() && altitude.isFinite()) altitude else 0.0,
            timeZoneId = TimeZone.getDefault().id,
            nameAr = if (closeEnough) nearest.nameAr else "",
            nameEn = if (closeEnough) nearest.nameEn else "",
        )
    }

    private fun Location.distanceTo(other: GeoLocation): Float {
        val results = FloatArray(1)
        Location.distanceBetween(latitude, longitude, other.latitudeDeg, other.longitudeDeg, results)
        return results[0]
    }

    private companion object {
        val PERMISSIONS = buildList {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        const val FIX_TIMEOUT_MILLIS = 15_000L
        const val MAX_FIX_AGE_MILLIS = 6 * 60 * 60 * 1000L
        const val NEAREST_CITY_RADIUS_METERS = 60_000f
    }
}
