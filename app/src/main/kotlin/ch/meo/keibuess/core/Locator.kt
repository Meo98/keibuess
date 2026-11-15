package ch.meo.keibuess.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Standort nur bei Bedarf: wird erst gefragt, wenn ein ÖV-Beacon auftaucht.
 * Ohne Google-Play-Dienste (LocationManager), damit es auch ohne Google läuft.
 */
object Locator {
    private const val FRESH_MS = 60_000L
    private const val TIMEOUT_MS = 8_000L
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var stops: StopIndex? = null

    /** Haltestellenliste im Hintergrund laden (einmal beim App-Start). */
    fun preload(ctx: Context) {
        if (stops != null) return
        Executors.newSingleThreadExecutor().execute {
            val t = System.currentTimeMillis()
            stops = ctx.assets.open("stops.csv").bufferedReader().useLines { StopIndex.parse(it) }
            Log.i("Haltestellen geladen: ${stops?.size} in ${System.currentTimeMillis() - t} ms")
        }
    }

    /** Schlechter als das gilt der Standort nicht als Beweis für "an der Haltestelle". */
    const val MAX_ACCURACY_M = 50

    data class StopCheck(val atStop: Boolean, val stop: String, val meters: Int, val accuracy: Int, val reason: String)

    fun check(loc: Location): StopCheck? {
        val h = stops?.nearest(loc.latitude, loc.longitude) ?: return null
        val acc = loc.accuracy.toInt()
        // Lieber vorsichtig: ein ungenauer Standort (z. B. ±100 m in der Wohnung) zählt nie als Haltestelle.
        val (at, why) = when {
            acc > MAX_ACCURACY_M -> false to "zu ungenau"
            h.meters <= h.radius -> true to "im Radius ${h.radius.toInt()} m"
            else -> false to "ausserhalb Radius ${h.radius.toInt()} m"
        }
        return StopCheck(at, h.name, h.meters.toInt(), acc, why)
    }

    private fun providers(lm: LocationManager) =
        listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

    @SuppressLint("MissingPermission")
    private fun lastFresh(lm: LocationManager, maxAgeMs: Long): Location? =
        providers(lm).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time <= maxAgeMs && it.accuracy <= MAX_ACCURACY_M }
            .minByOrNull { it.accuracy }

    /** Liefert möglichst schnell einen Standort (frisch gespeichert, sonst neu gemessen). Callback auf dem Main-Thread. */
    @SuppressLint("MissingPermission")
    fun current(ctx: Context, cb: (Location?) -> Unit) {
        val lm = ctx.getSystemService(LocationManager::class.java)
        lastFresh(lm, FRESH_MS)?.let { cb(it); return }
        // Frisch messen: GPS vor allen anderen, weil nur GPS draussen auf ±10–30 m kommt.
        val enabled = providers(lm)
        val provider = (listOf(LocationManager.GPS_PROVIDER, LocationManager.FUSED_PROVIDER).firstOrNull { it in enabled }
            ?: enabled.firstOrNull()) ?: run { cb(null); return }
        val cancel = CancellationSignal()
        var done = false
        fun finish(l: Location?) { if (!done) { done = true; cb(l) } }
        main.postDelayed({
            cancel.cancel()
            // Notfall: bester gespeicherter Standort, auch wenn ungenau (check() wertet ihn dann vorsichtig).
            finish(providers(lm).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .filter { System.currentTimeMillis() - it.time <= 10 * 60_000L }.minByOrNull { it.accuracy })
        }, TIMEOUT_MS)
        try {
            lm.getCurrentLocation(provider, cancel, ctx.mainExecutor) { finish(it) }
        } catch (e: SecurityException) {
            Log.i("Standort: keine Berechtigung"); finish(null)
        }
    }
}
