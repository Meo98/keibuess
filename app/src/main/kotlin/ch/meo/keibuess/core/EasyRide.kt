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
