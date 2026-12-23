package ch.meo.keibuess.core

enum class EasyRideState { NONE, CHECKED_IN, PROCESSING }

/**
 * Liest aus einer Benachrichtigung ab, ob man bei EasyRide (oder FAIRTIQ) eingecheckt ist.
 * Rückgabe null = Benachrichtigung ist für uns nicht relevant.
 */
object EasyRideClassifier {
    const val SBB_PACKAGE = "ch.sbb.mobile.android.b2c"
    const val FAIRTIQ_PACKAGE = "com.fairtiq.android"
    private const val SBB_CHANNEL_PREFIX = "channelAutomaticTicketing"

    private val processing = listOf("verarbeitet", "being processed", "traité", "elaborazione", "elaborat")
    private val checkedIn = listOf("eingecheckt", "checked in", "connecté", "check-in effettuato")

    private val screenOut = listOf("ausgecheckt", "checked out")
    private val screenIn = listOf("eingecheckt", "checked in")

    /**
     * Beschriftung des EasyRide-Sliders in der SBB-App → true = eingecheckt, false = ausgecheckt,
     * null = unbekannt (andere Sprache, anderer Bildschirm). "ausgecheckt" wird zuerst geprüft.
     */
    fun screen(sliderDescription: String?): Boolean? {
        val d = (sliderDescription ?: "").lowercase()
        return when {
            screenOut.any { it in d } -> false
            screenIn.any { it in d } -> true
            else -> null
        }
    }

    fun classify(pkg: String, channelId: String?, title: String?, text: String?, ongoing: Boolean = true): EasyRideState? {
        return when (pkg) {
            SBB_PACKAGE -> {
                if (channelId?.startsWith(SBB_CHANNEL_PREFIX) != true) return null
                val t = (text ?: "").lowercase()
                when {
                    processing.any { it in t } -> EasyRideState.PROCESSING
                    checkedIn.any { it in t } -> EasyRideState.CHECKED_IN
                    // Unbekannter Text im Check-in-Kanal: lieber "eingecheckt" annehmen,
                    // damit nie doppelt eingecheckt wird.
                    else -> EasyRideState.CHECKED_IN
                }
            }
            // FAIRTIQ zeigt während der Fahrt eine Dauer-Benachrichtigung (Foreground-Service).
            FAIRTIQ_PACKAGE -> if (ongoing) EasyRideState.CHECKED_IN else null
            else -> null
        }
    }
}

/**
 * "Eingecheckt" ohne Benachrichtigung: am EasyRide-Bildschirm gesehen oder im Alarm von Hand bestätigt.
 * Nötig, weil die SBB-App ihre Dauer-Benachrichtigung nicht immer zeigt (oder man sie wegwischt).
 */
object Confirmation {
    /** So lange ohne ÖV-Beacon → die Fahrt ist vorbei. */
    const val MAX_GAP_MS = 20 * 60_000L
    /** Obergrenze, falls dauernd Beacons in der Nähe sind (Stadt, Bahnhof). */
    const val MAX_AGE_MS = 3 * 60 * 60_000L

    /**
     * Gilt die Bestätigung von [sinceMs] jetzt noch? [lastBeaconMs] = letztes Signal VOR dem aktuellen.
     * Zu lang = nächste Fahrt ohne Erinnerung; zu kurz = Alarm, obwohl eingecheckt.
     */
    fun valid(sinceMs: Long, lastBeaconMs: Long, nowMs: Long): Boolean {
        if (sinceMs <= 0L) return false
        if (nowMs - sinceMs > MAX_AGE_MS) return false
        return nowMs - maxOf(sinceMs, lastBeaconMs) <= MAX_GAP_MS
    }

    /** Benachrichtigung und Bestätigung zusammen. "Reise wird verarbeitet" schlägt die Bestätigung. */
    fun combine(notification: EasyRideState, confirmed: Boolean): EasyRideState =
        if (notification == EasyRideState.NONE && confirmed) EasyRideState.CHECKED_IN else notification
}
