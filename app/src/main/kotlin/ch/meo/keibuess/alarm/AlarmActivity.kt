package ch.meo.keibuess.alarm

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.app.NotificationManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import ch.meo.keibuess.R
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.Log
import ch.meo.keibuess.ui.Ui

/**
 * Lauter Vollbild-Alarm im Stil des OnePlus-Weckers: schwarz, grosse Uhrzeit,
 * pulsierender oranger Kreis, Pillen-Knöpfe unten. Klingelt über den Alarm-Kanal (auch bei Lautlos).
 */
class AlarmActivity : Activity() {
    companion object {
        const val EXTRA_TEST = "test"
        private const val MAX_RING_MS = 3 * 60_000L
    }

    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var savedVolume = -1
    private val animators = mutableListOf<ValueAnimator>()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        actionBar?.hide()
        getSystemService(NotificationManager::class.java).cancel(Alarm.ID_ALARM) // ab hier klingelt die Activity

        // Wecker-Bildschirm immer dunkel, wie bei OnePlus.
        val ui = Ui(this, forceDark = true)
        val test = intent.getBooleanExtra(EXTRA_TEST, false)
        window.decorView.setBackgroundColor(Color.BLACK)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(ui.dp(24), bars.top + ui.dp(48), ui.dp(24), bars.bottom + ui.dp(24)); insets
            }
        }

        // Uhrzeit oben, gross und dünn wie beim Wecker.
        root.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"
            textSize = 72f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        root.addView(TextView(this).apply {
            text = if (test) "Test-Alarm" else "KeiBuess"
            textSize = 16f; setTextColor(Color.rgb(160, 160, 160)); setPadding(0, ui.dp(4), 0, 0); gravity = Gravity.CENTER
        })

        // Mitte: pulsierender Kreis mit Billett.
        val pulseBox = FrameLayout(this)
        val glow = View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ui.accent) }
            alpha = 0.25f
        }
        val core = FrameLayout(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(ui.accent) }
            addView(ImageView(this@AlarmActivity).apply {
                setImageResource(R.drawable.ic_ticket); setColorFilter(Color.WHITE)
            }, FrameLayout.LayoutParams(ui.dp(64), ui.dp(64), Gravity.CENTER))
        }
        pulseBox.addView(glow, FrameLayout.LayoutParams(ui.dp(200), ui.dp(200), Gravity.CENTER))
        pulseBox.addView(core, FrameLayout.LayoutParams(ui.dp(128), ui.dp(128), Gravity.CENTER))
        root.addView(pulseBox, LinearLayout.LayoutParams(ui.dp(220), 0, 1f))

        // Pulsieren: 1 Hz, sanft – auffällig, aber unter der 3-Hz-Grenze für Lichtempfindliche.
        animators += ObjectAnimator.ofPropertyValuesHolder(glow,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.7f, 1.1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.7f, 1.1f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.45f, 0f),
        ).apply { duration = 1000; repeatCount = ValueAnimator.INFINITE }
        animators += ObjectAnimator.ofPropertyValuesHolder(core,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f),
        ).apply { duration = 500; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE }

        root.addView(TextView(this).apply {
            text = "Billett lösen"
            textSize = 34f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        root.addView(TextView(this).apply {
            val stop = Brain.lastStop?.takeIf { it.atStop }?.stop
            text = if (test) "So sieht der Alarm aus. Er klingelt auch bei Lautlos."
                else "Du bist eingestiegen und nicht eingecheckt" + (stop?.let { "\n$it" } ?: "")
            textSize = 16f; setTextColor(Color.rgb(160, 160, 160)); gravity = Gravity.CENTER
            setPadding(0, ui.dp(8), 0, ui.dp(32))
        })

        root.addView(ui.pill("EasyRide öffnen", primary = true) {
            Log.i("Alarm: EasyRide öffnen gedrückt")
            startActivity(Alarm.easyRideIntent()); finish()
        })
        if (!test) root.addView(ui.pill("Bin schon eingecheckt", primary = false) {
            Brain.confirm("Knopf im Alarm"); finish()
        })
        root.addView(ui.pill(if (test) "Test beenden" else "Nicht im Zug", primary = false) {
            if (!test) Brain.notOnTrain(); finish()
        })

        setContentView(root)
        Brain.onCheckedIn = { runOnUiThread { finish() } }
        startRinging()
        animators.forEach { it.start() }
        main.postDelayed({ stopRinging() }, MAX_RING_MS)
    }

    private fun startRinging() {
        val am = getSystemService(AudioManager::class.java)
        savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
        runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0) }
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(Alarm.alarmAudio)
                setDataSource(this@AlarmActivity, Alarm.alarmSound())
                isLooping = true
                prepare(); start()
            }
        }.onFailure { Log.i("Alarm-Ton Fehler: ${it.message}") }.getOrNull()
        getSystemService(VibratorManager::class.java).defaultVibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 800, 400, 800, 400, 1500, 600), 0),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
    }

    private fun stopRinging() {
        player?.runCatching { stop(); release() }
        player = null
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
        if (savedVolume >= 0) {
            runCatching { getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0) }
            savedVolume = -1
        }
    }

    override fun onDestroy() {
        animators.forEach { it.cancel() }
        main.removeCallbacksAndMessages(null)
        stopRinging()
        Brain.onCheckedIn = null
        super.onDestroy()
    }
}
