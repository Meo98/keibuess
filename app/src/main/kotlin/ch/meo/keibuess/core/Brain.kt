package ch.meo.keibuess.core

import android.content.Context
import android.os.Handler
import android.os.Looper
import ch.meo.keibuess.access.SbbAccessibilityService
import ch.meo.keibuess.alarm.Alarm

/**
 * Zentrale Steuerung, lebt im App-Prozess. Solange die Bedienungshilfe aktiv ist,
 * hält Android den Prozess am Leben – darum laufen hier auch die Eskalations-Timer.
 */
object Brain {
    private lateinit var app: Context
    private val main = Handler(Looper.getMainLooper())
    private val detector = Detector()
    private val lastLogged = HashMap<Int, Long>()
    private var escalation: Runnable? = null
    private var escalationRound = 0

    var easyRide = EasyRideState.NONE
        private set
    var lastBeaconMs = 0L
        private set
    var service: SbbAccessibilityService? = null
    /** Wird vom Alarm-Bildschirm gesetzt, damit er sich bei Check-in selber schliesst. */
    var onCheckedIn: (() -> Unit)? = null

    const val FIRST_ESCALATION_MS = 60_000L
    const val NEXT_ESCALATION_MS = 120_000L
    const val MAX_ROUNDS = 4
    const val NOT_ON_TRAIN_SNOOZE_MS = 30 * 60_000L

    fun init(ctx: Context) { app = ctx.applicationContext }

    /** Letzte Haltestellen-Prüfung; gilt [STOP_VALID_MS] lang. */
    var lastStop: Locator.StopCheck? = null
        private set
    private var lastStopMs = 0L
    private var locating = false
    const val STOP_VALID_MS = 60_000L

    private fun atStop(now: Long): Boolean? =
        lastStop?.takeIf { now - lastStopMs <= STOP_VALID_MS }?.atStop

    fun onBeacons(list: List<Sighting>) = main.post {
        for (s in list) {
            lastBeaconMs = s.timeMs
            // Pro Wagen höchstens alle 20 s ins Log (mit Signalstärke zum Einstellen der Schwellen).
            if (s.timeMs - (lastLogged[s.major] ?: 0L) > 20_000L) {
                lastLogged[s.major] = s.timeMs
                Log.i("Beacon Wagen=${s.major} Beacon=${s.minor} rssi=${s.rssi}")
            }
            val stop = atStop(s.timeMs)
            if (stop == null) locate()
            if (detector.onSighting(s, easyRide, stop)) {
                trigger("Wagen ${s.major} rssi ${s.rssi}" + if (stop == true) " an ${lastStop?.stop}" else " (lange im Fahrzeug)")
            }
        }
    }

    /** Einmal Standort holen, Haltestelle bestimmen, ggf. nachträglich auslösen. */
    private fun locate() {
        if (locating) return
        locating = true
        val t0 = System.currentTimeMillis()
        Locator.current(app) { loc ->
            locating = false
            val c = loc?.let { Locator.check(it) }
            if (c == null) { Log.i("Standort/Haltestelle unbekannt"); return@current }
            lastStop = c; lastStopMs = System.currentTimeMillis()
            Log.i("Standort nach ${lastStopMs - t0} ms: ${c.stop} in ${c.meters} m (±${c.accuracy} m) → " +
                (if (c.atStop) "AN Haltestelle" else "nicht an Haltestelle") + " (${c.reason})")
            if (detector.onStopKnown(c.atStop, easyRide, lastStopMs)) trigger("an ${c.stop} (Standort nachgereicht)")
        }
    }

    fun onEasyRideState(new: EasyRideState) = main.post {
        val old = easyRide
        if (new == old) return@post
        easyRide = new
        detector.onEasyRideChanged(old, new, System.currentTimeMillis())
        Log.i("EasyRide: $old → $new")
        if (new == EasyRideState.CHECKED_IN) {
            if (escalation != null) Alarm.confirm(app)
            stopEscalation()
            Alarm.cancelAll(app)
            onCheckedIn?.invoke()
        }
    }

    fun trigger(reason: String) {
        val mode = Settings.mode(app)
        Log.i("AUSLÖSUNG ($mode): $reason")
        if (mode == Mode.LOG) return
        Alarm.nudge(app)
        openEasyRide(auto = mode == Mode.AUTO)
        escalationRound = 0
        scheduleEscalation(FIRST_ESCALATION_MS)
    }

    fun openEasyRide(auto: Boolean) {
        val s = service
        if (s != null) s.openEasyRide(auto)
        else {
            // Ohne Bedienungshilfe dürfen wir aus dem Hintergrund keine App öffnen → Benachrichtigung.
            Log.i("Bedienungshilfe nicht aktiv → nur Benachrichtigung")
            Alarm.postNudgeNotification(app)
        }
    }

    private fun scheduleEscalation(delayMs: Long) {
        escalation?.let { main.removeCallbacks(it) }
        val r = Runnable {
            if (easyRide == EasyRideState.CHECKED_IN) { stopEscalation(); return@Runnable }
            escalationRound++
            Log.i("Noch nicht eingecheckt → lauter Alarm (Runde $escalationRound)")
            Alarm.loud(app)
            if (escalationRound < MAX_ROUNDS) scheduleEscalation(NEXT_ESCALATION_MS) else stopEscalation()
        }
        escalation = r
        main.postDelayed(r, delayMs)
    }

    private fun stopEscalation() {
        escalation?.let { main.removeCallbacks(it) }
        escalation = null
    }

    fun notOnTrain() {
        Log.i("Nutzer: nicht im Zug → ${NOT_ON_TRAIN_SNOOZE_MS / 60_000} min still")
        stopEscalation()
        detector.snooze(System.currentTimeMillis(), NOT_ON_TRAIN_SNOOZE_MS)
        Alarm.cancelAll(app)
    }
}
