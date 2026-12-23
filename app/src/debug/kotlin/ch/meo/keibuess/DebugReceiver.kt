package ch.meo.keibuess

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.EasyRideState
import ch.meo.keibuess.core.Log
import ch.meo.keibuess.core.Sighting

/**
 * Testhilfe, nur Debug-Build:
 *   adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ei major 15001 --ei rssi -60
 *   adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --es easyride CHECKED_IN
 *   adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --es screen IN   (Slider zeigt eingecheckt; OUT = ausgecheckt)
 *   adb shell am broadcast -n ch.meo.keibuess/.DebugReceiver --ez alarm true   (Test-Alarm)
 */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.getBooleanExtra("alarm", false)) { ch.meo.keibuess.alarm.Alarm.loud(ctx, test = true); return }
        i.getStringExtra("screen")?.let {
            Log.i("DEBUG: EasyRide-Bildschirm $it"); Brain.onScreenState(it == "IN"); return
        }
        i.getStringExtra("easyride")?.let {
            Log.i("DEBUG: EasyRide-Zustand $it"); Brain.onNotificationState(EasyRideState.valueOf(it)); return
        }
        val s = Sighting(System.currentTimeMillis(), i.getIntExtra("major", 15001), i.getIntExtra("minor", 1), i.getIntExtra("rssi", -60))
        Log.i("DEBUG: Beacon eingeschleust $s")
        Brain.onBeacons(listOf(s))
    }
}
