package ch.meo.keibuess.core

/** Ein iBeacon-Signal der Schweizer ÖV-Beacons (Major = Wagen, Minor = Beacon im Wagen). */
data class IBeacon(val major: Int, val minor: Int, val txPower: Int) {
    companion object {
        /** Gemeinsame Proximity-UUID aller CH-ÖV-Beacons (aus dem SBB-Beacon-SDK). */
        const val OEV_UUID = "aea3e301-4bbc-4ecf-ad17-2573922a5f4f"
        const val APPLE_COMPANY_ID = 0x004C

        val OEV_UUID_BYTES: ByteArray = OEV_UUID.replace("-", "")
            .chunked(2).map { it.toInt(16).toByte() }.toByteArray()

        /** Präfix der Herstellerdaten, auf das der Bluetooth-Chip filtert: Typ 0x02, Länge 0x15, UUID. */
        val FILTER_PREFIX: ByteArray = byteArrayOf(0x02, 0x15) + OEV_UUID_BYTES

        /** Herstellerdaten (ohne Company-ID) → IBeacon, oder null wenn kein ÖV-Beacon. */
        fun parse(data: ByteArray?): IBeacon? {
            if (data == null || data.size < 23) return null
            for (i in FILTER_PREFIX.indices) if (data[i] != FILTER_PREFIX[i]) return null
            fun u16(at: Int) = ((data[at].toInt() and 0xFF) shl 8) or (data[at + 1].toInt() and 0xFF)
            return IBeacon(major = u16(18), minor = u16(20), txPower = data[22].toInt())
        }
    }
}
