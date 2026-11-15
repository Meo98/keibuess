package ch.meo.keibuess.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import ch.meo.keibuess.R
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.EasyRideClassifier

/**
 * Alles, was den Nutzer erreichen soll – auch bei Lautlos.
 * Trick wie bei Weckern: Ton und Vibration laufen über USAGE_ALARM, das ignoriert den Lautlos-Modus.
 */
object Alarm {
    private const val CH_NUDGE = "nudge"
    private const val CH_ALARM = "alarm"
    const val ID_NUDGE = 10
    const val ID_ALARM = 11

    val alarmAudio: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun alarmSound(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_NUDGE, "Erinnerung", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Erste Erinnerung beim Einsteigen"
            setSound(null, null); enableVibration(false) // wir vibrieren selber über den Alarm-Kanal
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
        nm.createNotificationChannel(NotificationChannel(CH_ALARM, "Lauter Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Wenn nach der Erinnerung nicht eingecheckt wurde"
            // Rückfall, falls der Vollbild-Alarm nicht starten darf: die Benachrichtigung klingelt selbst.
            setSound(alarmSound(), alarmAudio)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 400, 800, 400, 1500)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true) // greift nur, wenn "Nicht stören"-Zugriff erteilt ist
        })
    }

    fun easyRideIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("sbbmobile://easyride/"))
            .setPackage(EasyRideClassifier.SBB_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun vibrate(ctx: Context, pattern: LongArray) {
        val v = ctx.getSystemService(VibratorManager::class.java).defaultVibrator
        v.vibrate(
            VibrationEffect.createWaveform(pattern, -1),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
    }

    /** Stufe 1: deutliches Vibrieren. */
    fun nudge(ctx: Context) = vibrate(ctx, longArrayOf(0, 500, 200, 500, 200, 500))

    /** Kurzes Doppel-Tippen: eingecheckt, alles gut. */
    fun confirm(ctx: Context) = vibrate(ctx, longArrayOf(0, 80, 120, 80))

    fun postNudgeNotification(ctx: Context) {
        val pi = PendingIntent.getActivity(ctx, 1, easyRideIntent(), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, CH_NUDGE)
            .setSmallIcon(R.drawable.ic_ticket)
            .setColor(ctx.getColor(R.color.accent))
            .setContentTitle("Billett lösen!")
            .setContentText("Du bist eingestiegen. Tippen öffnet EasyRide.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(ID_NUDGE, n)
    }

    /** Stufe 2: Vollbild-Alarm, laut, auch über dem Sperrbildschirm. */
    fun loud(ctx: Context, test: Boolean = false) {
        val intent = Intent(ctx, AlarmActivity::class.java)
            .putExtra(AlarmActivity.EXTRA_TEST, test)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val full = PendingIntent.getActivity(ctx, 2, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open = PendingIntent.getActivity(ctx, 3, easyRideIntent(), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(ctx, CH_ALARM)
            .setSmallIcon(R.drawable.ic_ticket)
            .setColor(ctx.getColor(R.color.accent))
            .setContentTitle("!!! BILLETT LÖSEN !!!")
            .setContentText("Du bist im Zug und nicht eingecheckt.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(full, true)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        ctx.getSystemService(NotificationManager::class.java).notify(ID_ALARM, n)
        // Mit aktiver Bedienungshilfe zusätzlich direkt öffnen (auch wenn das Handy entsperrt ist).
        Brain.service?.showActivity(intent)
    }

    fun cancelAll(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.cancel(ID_NUDGE); nm.cancel(ID_ALARM)
    }

}
