package ch.meo.keibuess

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ch.meo.keibuess.beacon.BeaconScanner
import ch.meo.keibuess.core.Log

/** Nach Neustart oder App-Update ist der Bluetooth-Scan weg → neu registrieren. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Log.i("Systemereignis: ${intent.action}")
        BeaconScanner.ensure(ctx, force = true)
    }
}
