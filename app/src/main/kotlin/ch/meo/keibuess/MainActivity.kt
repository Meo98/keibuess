package ch.meo.keibuess

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.view.WindowInsetsController
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import ch.meo.keibuess.alarm.Alarm
import ch.meo.keibuess.beacon.BeaconScanner
import ch.meo.keibuess.core.Brain
import ch.meo.keibuess.core.EasyRideState
import ch.meo.keibuess.core.Log
import ch.meo.keibuess.core.Mode
import ch.meo.keibuess.easyride.EasyRideListener
import ch.meo.keibuess.ui.Ui
import ch.meo.keibuess.core.Settings as KbSettings

/** Startbildschirm im Stil der OxygenOS-Einstellungen: Status, Modus, Berechtigungen, Tests, Log. */
class MainActivity : Activity() {
    private lateinit var ui: Ui
    private lateinit var list: LinearLayout
    private var fullLog = false

    private data class Check(val title: String, val why: String, val ok: Boolean, val fix: () -> Unit)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        ui = Ui(this)
        actionBar?.hide() // OxygenOS-Einstellungen haben keine Titelleiste, nur den grossen Titel
        window.decorView.setBackgroundColor(ui.bg)
        if (!ui.dark) window.insetsController?.setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
        )
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            addView(list); clipToPadding = false
            // Randlos (Android 15+): Inhalt nicht unter Statusleiste und Gestenleiste schieben.
            setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(0, bars.top, 0, bars.bottom + ui.dp(24)); insets
            }
        }
        // Abdeckung unter der Statusleiste, damit der Inhalt beim Scrollen nicht darunter durchläuft.
        val scrim = android.view.View(this).apply { setBackgroundColor(ui.bg) }
        val frame = android.widget.FrameLayout(this).apply {
            addView(scroll); addView(scrim, android.widget.FrameLayout.LayoutParams(-1, 0))
            setOnApplyWindowInsetsListener { _, insets ->
                scrim.layoutParams.height = insets.getInsets(WindowInsets.Type.statusBars()).top
                scrim.requestLayout(); scroll.dispatchApplyWindowInsets(insets); insets
            }
        }
        setContentView(frame)
    }

    override fun onResume() {
        super.onResume()
        BeaconScanner.ensure(this)
        render()
    }

    /** Direkt beim System nachfragen – Brain.service ist kurz nach dem Start evtl. noch leer. */
    private fun accessibilityOn(): Boolean =
        getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }

    private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun checks(): List<Check> {
        val nm = getSystemService(NotificationManager::class.java)
        return listOf(
            Check("Bluetooth & genauer Standort", "Um ÖV-Beacons zu erkennen",
                granted(Manifest.permission.BLUETOOTH_SCAN) && granted(Manifest.permission.ACCESS_FINE_LOCATION)) {
                requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION), 1)
            },
            Check("Standort immer zulassen", "Damit es auch im Hintergrund klappt",
                granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2)
            },
            Check("Benachrichtigungen", "Für Erinnerung und Alarm", granted(Manifest.permission.POST_NOTIFICATIONS)) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3)
            },
            Check("Benachrichtigungszugriff", "Erkennt, ob du bei EasyRide eingecheckt bist",
                nm.isNotificationListenerAccessGranted(ComponentName(this, EasyRideListener::class.java))) {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            Check("Bedienungshilfe", "Öffnet EasyRide von selbst", accessibilityOn()) {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            Check("Vollbild-Alarm", "Alarm auch über dem Sperrbildschirm", nm.canUseFullScreenIntent()) {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
            },
            Check("Ohne Akku-Einschränkung", "Sonst beendet das System die App",
                getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            },
        )
    }

    private fun ago(ms: Long): String {
        if (ms == 0L) return "noch keiner seit dem Start"
        val s = (System.currentTimeMillis() - ms) / 1000
        return when {
            s < 60 -> "vor $s s"
            s < 3600 -> "vor ${s / 60} min"
            else -> "vor ${s / 3600} h"
        }
    }

    private fun render() {
        list.removeAllViews()
        val checks = checks()
        val missing = checks.count { !it.ok }
        val mode = KbSettings.mode(this)

        list.addView(ui.title("KeiBuess"))

        // Statuskarte
        val (headline, color) = when {
            missing > 0 -> "Einrichtung unvollständig" to Color.rgb(230, 70, 60)
            Brain.easyRide == EasyRideState.CHECKED_IN -> "Eingecheckt – gute Fahrt" to Color.rgb(60, 180, 90)
            mode == Mode.LOG -> "Beobachtet nur" to Color.rgb(240, 170, 40)
            else -> "Bereit" to Color.rgb(60, 180, 90)
        }
        list.addView(ui.card {
            row(headline, if (missing > 0) "$missing Punkt(e) unten einrichten" else "Wartet auf den Einstieg",
                end = ui.dot(color)).apply { minimumHeight = ui.dp(76) }
            row("EasyRide", when (Brain.easyRide) {
                EasyRideState.CHECKED_IN -> if (Brain.confirmedWithoutNotification) "Eingecheckt (ohne Benachrichtigung der SBB-App)" else "Eingecheckt"
                EasyRideState.PROCESSING -> "Reise wird verarbeitet"
                EasyRideState.NONE -> "Nicht eingecheckt"
            })
            row("Letzter ÖV-Beacon", ago(Brain.lastBeaconMs))
            row("Nächste Haltestelle", Brain.lastStop?.let { "${it.stop} · ${it.meters} m" + if (it.atStop) " · du bist dort" else "" }
                ?: "wird beim nächsten Beacon bestimmt")
        })

        list.addView(ui.section("Modus"))
        list.addView(ui.card {
            Mode.entries.forEach { m ->
                val (t, sub) = when (m) {
                    Mode.LOG -> "Nur beobachten" to "Notiert nur, wann es ausgelöst hätte"
                    Mode.OPEN -> "EasyRide öffnen" to "Öffnet den Slider, du wischst selber"
                    Mode.AUTO -> "Automatisch einchecken" to "Öffnet EasyRide und wischt selber"
                }
                row(t, sub, end = ui.radio(m == mode)) { KbSettings.setMode(this@MainActivity, m); Log.i("Modus → $m"); render() }
            }
        })

        list.addView(ui.section("Berechtigungen"))
        list.addView(ui.card {
            checks.forEach { c ->
                row(c.title, c.why, end = ui.switch(c.ok)) { c.fix() }
            }
        })

        list.addView(ui.section("Testen"))
        list.addView(ui.card {
            row("Alarm testen", "Klingelt auch bei Lautlos", chevron = true) { Alarm.loud(this@MainActivity, test = true) }
            row("EasyRide öffnen", "So wie beim Einsteigen", chevron = true) { Brain.openEasyRide(auto = false) }
            row("Einstieg simulieren", "Achtung: nutzt den gewählten Modus", chevron = true,
                titleColor = ui.accent) { Brain.trigger("Simulation per Knopf"); render() }
        })

        list.addView(ui.section("Protokoll"))
        list.addView(ui.card {
            content(TextView(this@MainActivity).apply {
                text = Log.tail(if (fullLog) 300 else 12)
                textSize = 12f; typeface = Typeface.MONOSPACE; setTextColor(ui.subtle)
                setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(16))
                setTextIsSelectable(true)
            })
            row(if (fullLog) "Weniger anzeigen" else "Ganzes Protokoll", chevron = true) { fullLog = !fullLog; render() }
            row("Aktualisieren", chevron = true) { render() }
        })

        list.addView(ui.footnote(
            "Version ${packageManager.getPackageInfo(packageName, 0).versionName} · " +
                "Erkennt die Bluetooth-Beacons der Schweizer ÖV-Fahrzeuge. Keine Daten verlassen das Handy. " +
                "Haltestellen: opentransportdata.swiss"))
    }
}
