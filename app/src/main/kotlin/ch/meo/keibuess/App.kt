package ch.meo.keibuess

import android.app.Application
import ch.meo.keibuess.alarm.Alarm
import ch.meo.keibuess.beacon.BeaconScanner
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.Log

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Log.init(this)
        Brain.init(this)
        ch.meo.keibuess.core.Locator.preload(this)
        Alarm.createChannels(this)
        BeaconScanner.ensure(this)
    }
}
