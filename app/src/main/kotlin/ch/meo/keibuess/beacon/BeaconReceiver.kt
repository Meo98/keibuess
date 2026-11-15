package ch.meo.keibuess.beacon

import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.IBeacon
import ch.meo.keibuess.core.Log
import ch.meo.keibuess.core.Sighting

/** Empfängt die vom Bluetooth-Chip gefundenen ÖV-Beacons. */
class BeaconReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val err = intent.getIntExtra(BluetoothLeScanner.EXTRA_ERROR_CODE, 0)
        if (err != 0) { Log.i("Scan-Fehler $err"); return }
        val results = intent.getParcelableArrayListExtra(
            BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT, ScanResult::class.java,
        ) ?: return
        val now = System.currentTimeMillis()
        val sightings = results.mapNotNull { r ->
            IBeacon.parse(r.scanRecord?.getManufacturerSpecificData(IBeacon.APPLE_COMPANY_ID))
                ?.let { Sighting(now, it.major, it.minor, r.rssi) }
        }
        if (sightings.isNotEmpty()) Brain.onBeacons(sightings)
    }
}
