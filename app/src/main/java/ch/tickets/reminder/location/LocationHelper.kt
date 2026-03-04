package ch.tickets.reminder.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.tasks.await

class LocationHelper(private val context: Context) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    suspend fun getCurrentLocation(): Location? {
        if (!hasLocationPermissions()) return null

        return try {
            val location = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY, null
            ).await()
            if (location != null) {
                ch.tickets.reminder.util.DebugLogger.log(
                    "GPS: Lat ${location.latitude}, Lng ${location.longitude} (${location.accuracy.toInt()}m)",
                    ch.tickets.reminder.util.DebugLogger.Category.LOCATION
                )
            }
            location
        } catch (e: SecurityException) {
            ch.tickets.reminder.util.DebugLogger.log(
                "Location Berechtigung fehlt: ${e.message}",
                ch.tickets.reminder.util.DebugLogger.Category.LOCATION
            )
            null
        } catch (e: Exception) {
            ch.tickets.reminder.util.DebugLogger.log(
                "Location Fehler: ${e.message}",
                ch.tickets.reminder.util.DebugLogger.Category.LOCATION
            )
            null
        }
    }

    private fun hasLocationPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
}
