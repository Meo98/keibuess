package ch.meo.keibuess.easyride

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.EasyRideClassifier
import ch.meo.keibuess.core.EasyRideState
import ch.meo.keibuess.core.Log

/** Liest die Dauer-Benachrichtigung von EasyRide/FAIRTIQ mit → weiss, ob man eingecheckt ist. */
class EasyRideListener : NotificationListenerService() {

    override fun onListenerConnected() {
        Log.i("Benachrichtigungs-Mitleser verbunden")
        recompute()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (relevant(sbn)) recompute()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (relevant(sbn)) recompute()
    }

    private fun relevant(sbn: StatusBarNotification) =
        sbn.packageName == EasyRideClassifier.SBB_PACKAGE || sbn.packageName == EasyRideClassifier.FAIRTIQ_PACKAGE

    /** Gesamtzustand aus allen aktiven Benachrichtigungen; "eingecheckt" gewinnt. */
    private var lastSeen = ""

    private fun recompute() {
        val seen = StringBuilder()
        val states = runCatching { activeNotifications }.getOrNull().orEmpty().mapNotNull { sbn ->
            val n = sbn.notification
            val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            EasyRideClassifier.classify(
                sbn.packageName,
                n.channelId,
                n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                text,
                ongoing = sbn.isOngoing,
            )?.also { seen.append("${n.channelId} «${text?.take(80)}» → $it; ") }
        }
        // Wortlaut ins Protokoll, damit falsch gedeutete Meldungen auffallen (nur bei Änderung).
        if (seen.toString() != lastSeen) {
            lastSeen = seen.toString()
            Log.i("EasyRide-Meldung: " + lastSeen.ifEmpty { "keine" })
        }
        val state = when {
            EasyRideState.CHECKED_IN in states -> EasyRideState.CHECKED_IN
            EasyRideState.PROCESSING in states -> EasyRideState.PROCESSING
            else -> EasyRideState.NONE
        }
        Brain.onNotificationState(state)
    }
}
