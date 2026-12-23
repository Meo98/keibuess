package ch.meo.keibuess.access

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import ch.meo.keibuess.alarm.Alarm
import ch.meo.keibuess.beacon.BeaconScanner
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.EasyRideClassifier
import ch.meo.keibuess.core.EasyRideClassifier.SBB_PACKAGE
import ch.meo.keibuess.core.EasyRideState
import ch.meo.keibuess.core.Log

/**
 * Bedienungshilfe. Zwei Aufgaben:
 * 1. Sie darf aus dem Hintergrund Apps öffnen (Android-Ausnahme für gebundene Bedienungshilfen).
 * 2. Im Modus "Auto" führt sie die Wischgeste auf dem EasyRide-Slider aus – erst nach dem Entsperren.
 */
class SbbAccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())
    private var swipeUntil = 0L
    private var swiping = false

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (pending()) main.postDelayed({ trySwipe() }, 800)
        }
    }

    override fun onServiceConnected() {
        Brain.service = this
        registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT), RECEIVER_EXPORTED)
        Log.i("Bedienungshilfe verbunden")
        BeaconScanner.ensure(this, force = true)
    }

    override fun onDestroy() {
        Brain.service = null
        runCatching { unregisterReceiver(unlockReceiver) }
        Log.i("Bedienungshilfe getrennt")
        super.onDestroy()
    }

    override fun onInterrupt() {}

    fun openEasyRide(auto: Boolean) {
        Log.i("Öffne EasyRide" + if (auto) " (Auto-Wischen scharf)" else "")
        startActivity(Alarm.easyRideIntent())
        if (auto) {
            swipeUntil = System.currentTimeMillis() + 3 * 60_000L
            main.postDelayed({ trySwipe() }, 1500)
        }
    }

    fun showActivity(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.packageName != SBB_PACKAGE) return
        // Beim Fensterwechsel neu lesen, auch wenn der Text gleich geblieben ist.
        if (e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) lastSliderDesc = null
        readScreen()
        if (pending()) trySwipe()
    }

    private var lastSliderDesc: String? = null

    /**
     * Zweite Quelle für "eingecheckt": Ist der EasyRide-Slider sichtbar, sagt seine Beschriftung,
     * ob man ein- oder ausgecheckt ist – auch wenn die SBB-App keine Benachrichtigung zeigt.
     */
    private fun readScreen() {
        val root = rootInActiveWindow ?: return
        if (root.packageName != SBB_PACKAGE) return
        val slider = root.findAccessibilityNodeInfosByViewId("$SBB_PACKAGE:id/sliderBox").firstOrNull() ?: return
        val desc = slider.contentDescription?.toString() ?: return
        if (desc == lastSliderDesc) return
        lastSliderDesc = desc
        val state = EasyRideClassifier.screen(desc)
        Log.i("EasyRide-Bildschirm: «$desc» → " + when (state) { true -> "eingecheckt"; false -> "ausgecheckt"; null -> "unbekannt" })
        if (state != null) Brain.onScreenState(state)
    }

    private fun pending() = System.currentTimeMillis() < swipeUntil

    private fun trySwipe() {
        if (!pending() || swiping) return
        // Hinter dem Sperrbildschirm geht nichts → auf ACTION_USER_PRESENT warten.
        if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) return
        if (Brain.easyRide != EasyRideState.NONE) { swipeUntil = 0; return }
        val root = rootInActiveWindow ?: return
        if (root.packageName != SBB_PACKAGE) return
        val slider = root.findAccessibilityNodeInfosByViewId("$SBB_PACKAGE:id/sliderBox").firstOrNull() ?: return

        // Solange EasyRide den Standort sucht (Ladebalken), ist die Starthaltestelle noch nicht
        // bekannt → nicht wischen. Jede Bildschirmänderung ruft trySwipe erneut auf.
        val from = root.findAccessibilityNodeInfosByViewId("$SBB_PACKAGE:id/fromLabel").firstOrNull()
            ?.text?.toString().orEmpty()
        if (!slider.isEnabled || from.removePrefix("Ab:").isBlank()) {
            Log.i("Warte: EasyRide noch nicht bereit (Ab=\"$from\", Slider aktiv=${slider.isEnabled})")
            return
        }

        val desc = slider.contentDescription?.toString().orEmpty().lowercase()
        if ("eingecheckt" in desc || "checked in" in desc) {
            Log.i("Slider steht schon auf eingecheckt – nichts tun"); swipeUntil = 0; return
        }

        val r = Rect().also { slider.getBoundsInScreen(it) }
        val y = r.exactCenterY()
        // Der Kreis zum Ziehen sitzt links im Slider (am Gerät gemessen).
        val path = Path().apply { moveTo(r.left + r.height() / 2f, y); lineTo(r.right - 8f, y) }
        swiping = true
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 700))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription) {
                swiping = false; swipeUntil = 0
                Log.i("Wischgeste ausgeführt ($r), Start: $from")
                main.postDelayed({
                    if (Brain.easyRide == EasyRideState.NONE) Log.i("15 s nach Wischen: noch nicht eingecheckt")
                }, 15_000)
            }
            override fun onCancelled(g: GestureDescription) {
                swiping = false
                Log.i("Wischgeste abgebrochen")
            }
        }, null)
    }
}
