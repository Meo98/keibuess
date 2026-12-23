package ch.meo.keibuess.core

data class Sighting(val timeMs: Long, val major: Int, val minor: Int, val rssi: Int)

/**
 * Entscheidet, wann erinnert wird. Reine Logik ohne Android (auf dem PC testbar).
 *
 * - An einer Haltestelle: sofort beim ersten starken Signal – der Bus fährt gerade ein,
 *   die Erinnerung kommt also VOR dem Einsteigen.
 * - Sonst (zu Hause, Trottoir): ein vorbeifahrender Bus löst nie aus. Nur wenn derselbe
 *   Wagen über [VEHICLE_DWELL_MS] stark sichtbar bleibt, sitzt man offenbar schon drin.
 */
class Detector(quietUntilMs: Long = 0L) {
    companion object {
        const val MIN_RSSI = -95
        const val STOP_RSSI = -80
        const val VEHICLE_RSSI = -75
        const val VEHICLE_DWELL_MS = 90_000L
        const val VEHICLE_MIN_COUNT = 3
        const val WINDOW_MS = 150_000L
        /** Wie alt ein Signal sein darf, wenn der Standort erst danach eintrifft. */
        const val LATE_STOP_MAX_AGE_MS = 15_000L
        const val TRIGGER_COOLDOWN_MS = 15 * 60_000L
        const val CHECKOUT_COOLDOWN_MS = 10 * 60_000L
    }

    private val recent = ArrayDeque<Sighting>()
    /** Bis wann nicht erinnert wird. Lesbar, damit es einen Neustart des Prozesses überlebt. */
    var quietUntil = quietUntilMs
        private set

    fun onEasyRideChanged(old: EasyRideState, new: EasyRideState, nowMs: Long) {
        if (new == EasyRideState.CHECKED_IN) recent.clear()
        // Nach dem Auschecken ist der Wagen oft noch sichtbar → eine Weile still sein.
        if (new == EasyRideState.PROCESSING || (old != EasyRideState.NONE && new == EasyRideState.NONE)) {
            quietUntil = maxOf(quietUntil, nowMs + CHECKOUT_COOLDOWN_MS)
            recent.clear()
        }
    }

    fun snooze(nowMs: Long, durationMs: Long) {
        quietUntil = maxOf(quietUntil, nowMs + durationMs)
        recent.clear()
    }

    private fun armed(state: EasyRideState, nowMs: Long) = state == EasyRideState.NONE && nowMs >= quietUntil

    private fun fire(nowMs: Long): Boolean {
        quietUntil = nowMs + TRIGGER_COOLDOWN_MS
        recent.clear()
        return true
    }

    /** true = jetzt erinnern. [atStop] null = Standort noch unbekannt. */
    fun onSighting(s: Sighting, state: EasyRideState, atStop: Boolean?): Boolean {
        // rssi >= 0 gibt es bei Funk nicht: 127 heisst "Signalstärke unbekannt".
        if (s.rssi < MIN_RSSI || s.rssi >= 0) return false
        recent.addLast(s)
        while (recent.isNotEmpty() && recent.first().timeMs < s.timeMs - WINDOW_MS) recent.removeFirst()
        if (!armed(state, s.timeMs)) return false

        if (atStop == true && s.rssi >= STOP_RSSI) return fire(s.timeMs)

        val strong = recent.filter { it.major == s.major && it.rssi >= VEHICLE_RSSI }
        if (strong.size >= VEHICLE_MIN_COUNT && s.timeMs - strong.first().timeMs >= VEHICLE_DWELL_MS) return fire(s.timeMs)
        return false
    }

    /** Der Standort ist erst nach dem Beacon bekannt geworden: nachträglich prüfen. */
    fun onStopKnown(atStop: Boolean, state: EasyRideState, nowMs: Long): Boolean {
        if (!atStop || !armed(state, nowMs)) return false
        val fresh = recent.lastOrNull { nowMs - it.timeMs <= LATE_STOP_MAX_AGE_MS && it.rssi >= STOP_RSSI }
        return if (fresh != null) fire(nowMs) else false
    }
}
