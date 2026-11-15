package ch.meo.keibuess.beacon

import android.Manifest
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import ch.meo.keibuess.core.IBeacon
import ch.meo.keibuess.core.Log

/**
 * Hardware-gefilterter Scan: Der Bluetooth-Chip vergleicht selber die ÖV-UUID und weckt
 * die App nur bei einem Treffer (PendingIntent) – fast kein Akkuverbrauch, kein Dauerprozess.
 */
object BeaconScanner {
    private var lastStartMs = 0L

    private fun pendingIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, BeaconReceiver::class.java),
        // MUTABLE: das System hängt die Scan-Ergebnisse als Extras an.
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )

    fun hasPermissions(ctx: Context) = listOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_BACKGROUND_LOCATION,
    ).all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Scan (neu) registrieren. Android erlaubt max. 5 Starts pro 30 s → gedrosselt. */
    fun ensure(ctx: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastStartMs < 60_000L) return
        if (!hasPermissions(ctx)) { Log.i("Scan: Berechtigungen fehlen"); return }
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner
        if (scanner == null) { Log.i("Scan: Bluetooth aus"); return }

        val mask = ByteArray(IBeacon.FILTER_PREFIX.size) { 0xFF.toByte() }
        val filter = ScanFilter.Builder()
            .setManufacturerData(IBeacon.APPLE_COMPANY_ID, IBeacon.FILTER_PREFIX, mask)
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_BALANCED) // LOW_POWER lauscht nur alle 5 s kurz – zu langsam fürs Einfahren
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .build()
        try {
            val pi = pendingIntent(ctx)
            scanner.stopScan(pi)
            val rc = scanner.startScan(listOf(filter), settings, pi)
            lastStartMs = now
            Log.i(if (rc == 0) "Scan registriert" else "Scan-Start Fehler $rc")
        } catch (e: SecurityException) {
            Log.i("Scan: SecurityException ${e.message}")
        }
    }
}
