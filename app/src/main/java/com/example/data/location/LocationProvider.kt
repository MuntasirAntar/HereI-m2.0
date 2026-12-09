package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.BatteryManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.model.LiveLocation
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class LocationProvider(private val context: Context) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Result<LiveLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission was denied. You can enable it in your device settings."))
        }
        return try {
            val tokenSource = CancellationTokenSource()
            val location = fusedClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            ).await() ?: fusedClient.lastLocation.await()

            if (location == null) {
                Result.failure(IllegalStateException("GPS couldn't determine your location. Check that Location Services are on, then try again."))
            } else {
                Result.success(location.toLiveLocation(readBatteryFraction()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(SecurityException("Location permission was denied. You can enable it in your device settings.", e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Your location couldn't be retrieved. Please try again.", e))
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<LiveLocation> = callbackFlow {
        if (!hasLocationPermission()) {
            close(SecurityException("Location permission was revoked."))
            return@callbackFlow
        }

        fusedClient.lastLocation.addOnSuccessListener { last ->
            if (last != null) {
                trySend(last.toLiveLocation(readBatteryFraction()))
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .setMaxUpdateDelayMillis(1_500L)
            .setMinUpdateDistanceMeters(1.0f)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(loc.toLiveLocation(readBatteryFraction()))
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { error ->
                close(error)
            }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    private fun readBatteryFraction(): Double? {
        return try {
            val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (pct in 0..100) pct / 100.0 else null
        } catch (_: Exception) {
            null
        }
    }

    private fun Location.toLiveLocation(batteryFraction: Double?): LiveLocation {
        val safeAccuracy = if (hasAccuracy() && accuracy >= 0f) accuracy.toDouble() else 25.0
        val safeSpeed = if (hasSpeed() && speed >= 0f) speed.toDouble() else null
        val safeBearing = if (hasBearing() && bearing in 0f..360f) bearing.toDouble() else null
        return LiveLocation(
            lat = latitude.coerceIn(-90.0, 90.0),
            lng = longitude.coerceIn(-180.0, 180.0),
            accuracy = safeAccuracy,
            speed = safeSpeed,
            heading = safeBearing,
            battery = batteryFraction,
            expiresAt = null,
            updatedAt = Timestamp.now()
        )
    }
}
