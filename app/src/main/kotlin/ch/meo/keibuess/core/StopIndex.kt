package ch.meo.keibuess.core

import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Alle Schweizer Haltestellen (aus opentransportdata.swiss, siehe tools/build_stops.py)
 * im Speicher; findet die nächste per einfacher Schleife – 27 000 Einträge gehen in wenigen ms.
 */
class StopIndex private constructor(
    private val lat: DoubleArray,
    private val lon: DoubleArray,
    private val names: Array<String>,
    private val train: BooleanArray,
) {
    data class Hit(val name: String, val meters: Double, val train: Boolean) {
        /** Bahnhöfe sind lang (Perrons), Bus-/Tramhaltestellen klein. */
        val radius get() = if (train) TRAIN_RADIUS_M else STOP_RADIUS_M
    }

    val size get() = names.size

    /** Nächste Haltestelle. Ein Bahnhof gewinnt, wenn man innerhalb seines (grösseren) Radius ist. */
    fun nearest(qLat: Double, qLon: Double): Hit? {
        if (names.isEmpty()) return null
        // Flache Näherung (Äquirektangular) – auf ein paar hundert Meter genau genug.
        val kx = 111_320.0 * cos(Math.toRadians(qLat))
        val ky = 110_574.0
        var best = -1
        var bestScore = Double.MAX_VALUE
        for (i in names.indices) {
            val dx = (lon[i] - qLon) * kx
            val dy = (lat[i] - qLat) * ky
            // Distanz relativ zum eigenen Radius: 200 m vom Bahnhof (250 m) schlägt 100 m von einer Bushaltestelle (80 m).
            val score = sqrt(dx * dx + dy * dy) / (if (train[i]) TRAIN_RADIUS_M else STOP_RADIUS_M)
            if (score < bestScore) { bestScore = score; best = i }
        }
        val r = if (train[best]) TRAIN_RADIUS_M else STOP_RADIUS_M
        return Hit(names[best], bestScore * r, train[best])
    }

    companion object {
        const val STOP_RADIUS_M = 80.0
        const val TRAIN_RADIUS_M = 250.0

        /** Zeilen "lat;lon;Art;Name" (Art T = Bahnhof). */
        fun parse(lines: Sequence<String>): StopIndex {
            val la = ArrayList<Double>(28_000); val lo = ArrayList<Double>(28_000)
            val n = ArrayList<String>(28_000); val t = ArrayList<Boolean>(28_000)
            for (line in lines) {
                val p = line.split(';', limit = 4)
                if (p.size < 4) continue
                val a = p[0].toDoubleOrNull() ?: continue
                val b = p[1].toDoubleOrNull() ?: continue
                la += a; lo += b; t += p[2] == "T"; n += p[3]
            }
            return StopIndex(la.toDoubleArray(), lo.toDoubleArray(), n.toTypedArray(), t.toBooleanArray())
        }
    }
}
