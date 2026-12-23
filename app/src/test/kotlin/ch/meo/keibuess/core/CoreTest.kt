package ch.meo.keibuess.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IBeaconTest {
    // Echte Struktur: 0x02 0x15 | UUID (16) | Major (2) | Minor (2) | TxPower (1)
    private fun frame(major: Int, minor: Int, uuid: ByteArray = IBeacon.OEV_UUID_BYTES): ByteArray =
        byteArrayOf(0x02, 0x15) + uuid +
            byteArrayOf((major shr 8).toByte(), major.toByte(), (minor shr 8).toByte(), minor.toByte(), (-59).toByte())

    @Test fun `liest Major und Minor`() {
        val b = IBeacon.parse(frame(15001, 1))!!
        assertEquals(15001, b.major)
        assertEquals(1, b.minor)
    }

    @Test fun `grosse Werte ohne Vorzeichenfehler`() {
        val b = IBeacon.parse(frame(65535, 40000))!!
        assertEquals(65535, b.major)
        assertEquals(40000, b.minor)
    }

    @Test fun `fremde UUID wird verworfen`() {
        assertNull(IBeacon.parse(frame(1, 1, ByteArray(16) { 7 })))
    }

    @Test fun `zu kurz oder falscher Typ wird verworfen`() {
        assertNull(IBeacon.parse(byteArrayOf(0x02, 0x15, 1, 2)))
        assertNull(IBeacon.parse(byteArrayOf(0x03) + frame(1, 1).drop(1)))
    }
}

class EasyRideClassifierTest {
    private val sbb = EasyRideClassifier.SBB_PACKAGE
    private val ch = "channelAutomaticTicketing_4_de"

    @Test fun `eingecheckt in allen Sprachen`() {
        listOf(
            "Sie sind aktuell eingecheckt",
            "You are currently checked in",
            "Vous êtes actuellement connecté·e.",
            "Check-in effettuato",
        ).forEach {
            assertEquals(it, EasyRideState.CHECKED_IN, EasyRideClassifier.classify(sbb, ch, "EasyRide", it))
        }
    }

    // Am Gerät gesehen (2026-11-15): Diese Meldung bleibt nach dem Auschecken stehen.
    @Test fun `Reise wird verarbeitet ist NICHT eingecheckt`() {
        assertEquals(
            EasyRideState.PROCESSING,
            EasyRideClassifier.classify(sbb, ch, "EasyRide", "Ihre Reise wird im Moment noch verarbeitet. Dies kann einige Minuten dauern."),
        )
    }

    @Test fun `unbekannter Text im EasyRide-Kanal gilt vorsichtshalber als eingecheckt`() {
        assertEquals(EasyRideState.CHECKED_IN, EasyRideClassifier.classify(sbb, ch, "EasyRide", "Irgendwas Neues"))
    }

    @Test fun `andere SBB-Meldungen zaehlen nicht`() {
        assertNull(EasyRideClassifier.classify(sbb, "news", "Angebot", "Sparbillett"))
    }

    @Test fun `laufende FAIRTIQ-Fahrt zaehlt als eingecheckt`() {
        assertEquals(
            EasyRideState.CHECKED_IN,
            EasyRideClassifier.classify(EasyRideClassifier.FAIRTIQ_PACKAGE, "tracking", "FAIRTIQ", "Journey ongoing", ongoing = true),
        )
    }

    @Test fun `fremde App wird ignoriert`() {
        assertNull(EasyRideClassifier.classify("com.whatsapp", ch, "EasyRide", "eingecheckt"))
    }
}

class DetectorTest {
    private val s = 1000L
    private val N = EasyRideState.NONE
    private fun sight(t: Long, major: Int = 15001, rssi: Int = -65) = Sighting(t, major, 1, rssi)

    @Test fun `an der Haltestelle sofort beim ersten starken Signal`() {
        assertTrue(Detector().onSighting(sight(0), N, atStop = true))
    }

    @Test fun `an der Haltestelle schwaches Signal (Bus auf der anderen Strassenseite) reicht nicht`() {
        assertFalse(Detector().onSighting(sight(0, rssi = -88), N, atStop = true))
    }

    @Test fun `zu Hause loest vorbeifahrender Bus nie aus`() {
        val d = Detector()
        listOf(0L, 3 * s, 6 * s, 10 * s, 15 * s).forEach { assertFalse(d.onSighting(sight(it, rssi = -60), N, atStop = false)) }
    }

    @Test fun `Standort unbekannt verhaelt sich wie nicht an Haltestelle`() {
        val d = Detector()
        listOf(0L, 5 * s, 10 * s).forEach { assertFalse(d.onSighting(sight(it), N, atStop = null)) }
    }

    @Test fun `Rueckfall - starkes Signal ueber 90 s heisst schon drin`() {
        val d = Detector()
        assertFalse(d.onSighting(sight(0), N, false))
        assertFalse(d.onSighting(sight(45 * s), N, false))
        assertTrue(d.onSighting(sight(95 * s), N, false))
    }

    @Test fun `Rueckfall zaehlt verschiedene Wagen nicht zusammen`() {
        val d = Detector()
        assertFalse(d.onSighting(sight(0, major = 1), N, false))
        assertFalse(d.onSighting(sight(45 * s, major = 2), N, false))
        assertFalse(d.onSighting(sight(95 * s, major = 3), N, false))
    }

    @Test fun `Standort kommt nach dem Beacon - nachtraeglich ausloesen`() {
        val d = Detector()
        assertFalse(d.onSighting(sight(0), N, atStop = null))
        assertTrue(d.onStopKnown(atStop = true, state = N, nowMs = 3 * s))
    }

    @Test fun `nachtraeglich nicht, wenn das Signal schon alt ist`() {
        val d = Detector()
        d.onSighting(sight(0), N, atStop = null)
        assertFalse(d.onStopKnown(atStop = true, state = N, nowMs = 30 * s))
    }

    @Test fun `eingecheckt loest nie aus`() {
        val d = Detector()
        assertFalse(d.onSighting(sight(0), EasyRideState.CHECKED_IN, atStop = true))
        assertFalse(d.onStopKnown(true, EasyRideState.CHECKED_IN, 1 * s))
    }

    @Test fun `nach dem Auschecken Ruhe, obwohl man an der Haltestelle neben dem Bus steht`() {
        val d = Detector()
        d.onEasyRideChanged(EasyRideState.CHECKED_IN, EasyRideState.PROCESSING, 0)
        d.onEasyRideChanged(EasyRideState.PROCESSING, N, 60 * s)
        assertFalse(d.onSighting(sight(70 * s), N, atStop = true))
    }

    @Test fun `nach einer Ausloesung Cooldown, danach wieder scharf`() {
        val d = Detector()
        assertTrue(d.onSighting(sight(0), N, true))
        assertFalse(d.onSighting(sight(60 * s), N, true))
        assertTrue(d.onSighting(sight(Detector.TRIGGER_COOLDOWN_MS + 1), N, true))
    }

    @Test fun `nicht im Zug stellt stumm`() {
        val d = Detector()
        d.snooze(0, 30 * 60 * s)
        assertFalse(d.onSighting(sight(1 * s), N, true))
    }
}

class StopIndexTest {
    private val idx = StopIndex.parse(
        listOf("47.36977;8.53906;S;Zürich, Paradeplatz", "47.37819;8.54019;T;Zürich HB", "46.94810;7.43910;T;Bern").asSequence(),
    )

    @Test fun `findet die naechste Haltestelle mit Distanz`() {
        val h = idx.nearest(47.36986, 8.53914)!!
        assertEquals("Zürich, Paradeplatz", h.name)
        assertTrue("war ${h.meters}", h.meters in 5.0..20.0)
        assertFalse(h.train)
    }

    @Test fun `184 m von der Tramhaltestelle ist ausserhalb des Radius`() {
        // Echter Fall aus dem ersten Test: Wohnung knapp 200 m von einer Bushaltestelle
        val h = idx.nearest(47.36977 - 184 / 110_574.0, 8.53906)!!
        assertTrue(h.meters > h.radius)
    }

    @Test fun `Bahnhof hat grossen Radius`() {
        val h = idx.nearest(47.37819 + 200 / 110_574.0, 8.54019)!!
        assertEquals("Zürich HB", h.name)
        assertTrue(h.meters <= h.radius)
    }

    @Test fun `Distanz Zuerich-Bern grob richtig`() {
        val h = StopIndex.parse(sequenceOf("46.94810;7.43910;T;Bern")).nearest(47.37819, 8.54019)!!
        assertTrue("war ${h.meters}", h.meters in 90_000.0..100_000.0)
    }

    @Test fun `kaputte Zeilen werden uebersprungen`() {
        assertEquals(1, StopIndex.parse(sequenceOf("x;y;S;z", "", "47.0;8.0;Name ohne Art", "47.0;8.0;S;A")).size)
    }
}

class RobustheitTest {
    private val N = EasyRideState.NONE
    private val min = 60_000L

    @Test fun `rssi 127 heisst unbekannt und loest nie aus`() {
        assertFalse(Detector().onSighting(Sighting(0, 15001, 1, 127), N, atStop = true))
    }

    @Test fun `Ruhezeit ueberlebt einen Neustart des Prozesses`() {
        val alt = Detector()
        assertTrue(alt.onSighting(Sighting(0, 15001, 1, -65), N, atStop = true))
        val neu = Detector(alt.quietUntil)
        assertFalse(neu.onSighting(Sighting(4 * min, 15001, 1, -65), N, atStop = true))
        assertTrue(neu.onSighting(Sighting(16 * min, 15001, 1, -65), N, atStop = true))
    }

    @Test fun `Slider-Beschriftung wird gelesen`() {
        assertEquals(false, EasyRideClassifier.screen("Start Sie sind aktuell ausgecheckt."))
        assertEquals(true, EasyRideClassifier.screen("Stopp Sie sind aktuell eingecheckt."))
        assertEquals(null, EasyRideClassifier.screen("Billette & Abos"))
        assertEquals(null, EasyRideClassifier.screen(null))
    }

    @Test fun `Bestaetigung zaehlt wie eingecheckt, ausser die Reise wird verarbeitet`() {
        assertEquals(EasyRideState.CHECKED_IN, Confirmation.combine(EasyRideState.NONE, confirmed = true))
        assertEquals(EasyRideState.NONE, Confirmation.combine(EasyRideState.NONE, confirmed = false))
        assertEquals(EasyRideState.PROCESSING, Confirmation.combine(EasyRideState.PROCESSING, confirmed = true))
    }

    @Test fun `Bestaetigung haelt waehrend der Fahrt und laeuft danach ab`() {
        assertFalse(Confirmation.valid(0, 0, 5 * min))
        // Tram: alle paar Sekunden ein Beacon → gilt weiter.
        assertTrue(Confirmation.valid(sinceMs = 1, lastBeaconMs = 39 * min, nowMs = 40 * min))
        // 25 min kein Fahrzeug → vorbei.
        assertFalse(Confirmation.valid(sinceMs = 1, lastBeaconMs = 40 * min, nowMs = 65 * min))
        // Stadt mit dauernd Beacons → nach 3 h trotzdem Schluss.
        assertFalse(Confirmation.valid(sinceMs = 1, lastBeaconMs = 200 * min, nowMs = 201 * min))
    }
}
