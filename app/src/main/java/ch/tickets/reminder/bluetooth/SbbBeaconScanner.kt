package ch.tickets.reminder.bluetooth

import android.content.Context
import android.util.Log
import ch.tickets.reminder.BuildConfig
import ch.tickets.reminder.util.DebugLogger
import ch.allianceswisspass.beaconsdk.BeaconSDK
import ch.allianceswisspass.beaconsdk.scanner.BeaconType
import ch.allianceswisspass.beaconsdk.scanner.BeaconScanner
import kotlinx.coroutines.*
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import java.util.UUID

class SbbBeaconScanner(private val context: Context) {

    private val sdk = BeaconSDK(
        clientId = BuildConfig.SBB_CLIENT_ID,
        clientSecret = BuildConfig.SBB_SECRET_KEY,
        appId = "ch.tickets.reminder",
        installationId = UUID.randomUUID().toString()
    )

    private var scanner: BeaconScanner? = null
    private var scanJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun startScanning(onTrainBoarded: () -> Unit) {
        if (scanner != null) return

        DebugLogger.log("Initialisiere SBB Beacon SDK Scanner...", DebugLogger.Category.BLUETOOTH)

        try {
            scanner = sdk.createBeaconScanner(
                context = context,
                beaconTypes = BeaconType.entries.toSet(),
                foregroundScanPeriod = 1100.milliseconds,
                foregroundBetweenScanPeriod = 0.seconds,
                backgroundScanPeriod = 1100.milliseconds,
                backgroundBetweenScanPeriod = 1.minutes,
                monitoringRegionId = "MONITORING-REGION-${UUID.randomUUID()}",
                rangingRegionId = "RANGING-REGION-${UUID.randomUUID()}"
            )

            scanner?.start()
            DebugLogger.log("SDK authentifiziert & Scanner gestartet", DebugLogger.Category.BLUETOOTH)

            scanJob = scope.launch {
                scanner?.scanResults?.collect { results ->
                    if (results.isNotEmpty()) {
                        DebugLogger.log("Beacon erkannt! (Anzahl: ${results.size})", DebugLogger.Category.BLUETOOTH)
                        withContext(Dispatchers.Main) {
                            onTrainBoarded()
                        }
                    }
                }
            }
            Log.d("SbbBeaconScanner", "Started SBB Scanner")
        } catch (e: Exception) {
            DebugLogger.log("Scanner-Start fehlgeschlagen: ${e.message}", DebugLogger.Category.BLUETOOTH)
        }
    }

    fun stopScanning() {
        if (scanner == null) return
        DebugLogger.log("Stoppe SBB Beacon SDK Scanner...", DebugLogger.Category.BLUETOOTH)

        scanJob?.cancel()
        scanJob = null

        try {
            scanner?.stop()
        } catch (e: Exception) {
            DebugLogger.log("Fehler beim Stoppen: ${e.message}", DebugLogger.Category.BLUETOOTH)
        }

        scanner = null
    }
}
