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
    private lateinit var detector: Detector
    private val prefs by lazy { app.getSharedPreferences("keibuess_state", 0) }
    private val lastLogged = HashMap<Int, Long>()
    private var escalation: Runnable? = null
    private var escalationRound = 0

    /** Gesamtzustand: Benachrichtigung der SBB-App ODER Bestätigung (Bildschirm/Knopf). */
    var easyRide = EasyRideState.NONE
        private set
    /** Was die Benachrichtigung allein sagt. */
    private var notification = EasyRideState.NONE
    /** Seit wann "eingecheckt" ohne Benachrichtigung bestätigt ist; 0 = nicht bestätigt. */
    private var confirmedSinceMs = 0L
    val confirmedWithoutNotification get() = confirmedSinceMs > 0L && notification == EasyRideState.NONE
    var lastBeaconMs = 0L
        private set
    var service: SbbAccessibilityService? = null
    /** Wird vom Alarm-Bildschirm gesetzt, damit er sich bei Check-in selber schliesst. */
    var onCheckedIn: (() -> Unit)? = null

    const val FIRST_ESCALATION_MS = 60_000L
    const val NEXT_ESCALATION_MS = 120_000L
    const val MAX_ROUNDS = 4
    const val NOT_ON_TRAIN_SNOOZE_MS = 30 * 60_000L

    /**
     * OnePlus beendet den Prozess regelmässig (nachts, bei "Alle schliessen"). Ruhezeit, Bestätigung
     * und laufende Eskalation liegen darum auf der Platte und werden hier wieder geladen.
     */
    fun init(ctx: Context) {
        app = ctx.applicationContext
        val now = System.currentTimeMillis()
        detector = Detector(prefs.getLong("quietUntil", 0L))
        confirmedSinceMs = prefs.getLong("confirmedSince", 0L)
        easyRide = Confirmation.combine(notification, confirmedSinceMs > 0L)
        val escAt = prefs.getLong("escalateAt", 0L)
        if (escAt > now - 10 * 60_000L) {
            escalationRound = prefs.getInt("escalationRound", 0)
            Log.i("Neustart: Eskalation läuft weiter (Runde ${escalationRound + 1})")
            // Mindestens 5 s warten, bis der Benachrichtigungs-Mitleser den echten Zustand geliefert hat.
            scheduleEscalation(maxOf(escAt - now, 5_000L))
        } else if (escAt != 0L) prefs.edit().remove("escalateAt").apply()
    }

    private fun saveQuiet() {
        if (prefs.getLong("quietUntil", 0L) != detector.quietUntil)
            prefs.edit().putLong("quietUntil", detector.quietUntil).apply()
    }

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
            // Bestätigung ohne Benachrichtigung läuft ab, wenn lange kein Fahrzeug mehr in der Nähe war.
            if (confirmedSinceMs > 0L && !Confirmation.valid(confirmedSinceMs, lastBeaconMs, s.timeMs)) {
                Log.i("Bestätigung \"eingecheckt\" abgelaufen")
                setConfirmed(0L)
            }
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
        saveQuiet()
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
            saveQuiet()
        }
    }

    /** Quelle 1: die Dauer-Benachrichtigung der SBB-App. */
    fun onNotificationState(new: EasyRideState) = main.post {
        notification = new
        // "Reise wird verarbeitet" = sicher ausgecheckt → Bestätigung ist erledigt.
        if (new == EasyRideState.PROCESSING && confirmedSinceMs > 0L) setConfirmed(0L, apply = false)
        apply()
    }

    /** Quelle 2: der EasyRide-Bildschirm selbst (von der Bedienungshilfe gelesen). */
    fun onScreenState(checkedIn: Boolean) = main.post {
        if (checkedIn) confirm("am EasyRide-Bildschirm gesehen")
        else if (confirmedSinceMs > 0L) { Log.i("EasyRide-Bildschirm zeigt ausgecheckt → Bestätigung aufgehoben"); setConfirmed(0L) }
    }

    /** Quelle 3: der Nutzer sagt es im Alarm selber. */
    fun confirm(source: String) = main.post {
        if (confirmedSinceMs == 0L) Log.i("Eingecheckt bestätigt ($source)")
        setConfirmed(System.currentTimeMillis())
    }

    private fun setConfirmed(sinceMs: Long, apply: Boolean = true) {
        confirmedSinceMs = sinceMs
        prefs.edit().putLong("confirmedSince", sinceMs).apply()
        if (apply) apply()
    }

    /** Gesamtzustand neu bestimmen und auf einen Wechsel reagieren. */
    private fun apply() {
        val old = easyRide
        val new = Confirmation.combine(notification, confirmedSinceMs > 0L)
        if (new == old) return
        easyRide = new
        detector.onEasyRideChanged(old, new, System.currentTimeMillis())
        saveQuiet()
        Log.i("EasyRide: $old → $new" + if (confirmedWithoutNotification) " (ohne Benachrichtigung)" else "")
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
        saveQuiet()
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
        prefs.edit().putLong("escalateAt", System.currentTimeMillis() + delayMs).putInt("escalationRound", escalationRound).apply()
    }

    private fun stopEscalation() {
        escalation?.let { main.removeCallbacks(it) }
        escalation = null
        prefs.edit().remove("escalateAt").apply()
    }

    fun notOnTrain() {
        Log.i("Nutzer: nicht im Zug → ${NOT_ON_TRAIN_SNOOZE_MS / 60_000} min still")
        stopEscalation()
        detector.snooze(System.currentTimeMillis(), NOT_ON_TRAIN_SNOOZE_MS)
        saveQuiet()
        Alarm.cancelAll(app)
    }
}
