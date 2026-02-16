package com.magene.radar.radar

/** Threat level for a radar target. */
enum class ThreatLevel(val label: String) {
    NONE("none"),
    APPROACHING("approaching"),
    FAST("fast");

    companion object {
        fun from(value: Int): ThreatLevel = when (value) {
            1 -> APPROACHING
            2 -> FAST
            else -> NONE
        }
    }
}

/** A single detected vehicle. */
data class RadarTarget(
    val index: Int,
    val threat: ThreatLevel,
    val rangeM: Float,
    val speedMs: Float,
) {
    val speedKmh: Float get() = speedMs * 3.6f
    val active: Boolean get() = threat != ThreatLevel.NONE
}

/** One group (A or B) of 4 targets parsed from a single BLE notification. */
data class RadarFrame(
    val group: Int, // 0x30 = A (targets 1-4), 0x31 = B (targets 5-8)
    val targets: List<RadarTarget>,
) {
    val groupLabel: String get() = if (group == 0x30) "A" else "B"
    val activeTargets: List<RadarTarget> get() = targets.filter { it.active }
}

object RadarParser {
    private const val RANGE_UNIT = 3.125f   // meters per LSB
    private const val SPEED_UNIT = 3.04f    // m/s per LSB

    /**
     * Parse an 11-byte radar notification into a [RadarFrame].
     * Returns null if the data is invalid.
     */
    fun parseFrame(data: ByteArray): RadarFrame? {
        if (data.size < 11) return null
        if (data[0] != 0x57.toByte() || data[1] != 0x09.toByte()) return null

        val group = data[3].toInt() and 0xFF
        if (group != 0x30 && group != 0x31) return null

        val baseIndex = if (group == 0x30) 1 else 5
        val threats = parseThreats(data[4].toInt() and 0xFF)
        val ranges = parseRanges(
            data[6].toInt() and 0xFF,
            data[7].toInt() and 0xFF,
            data[8].toInt() and 0xFF,
        )
        val speeds = parseSpeeds(
            data[9].toInt() and 0xFF,
            data[10].toInt() and 0xFF,
        )

        val targets = (0 until 4).map { i ->
            RadarTarget(
                index = baseIndex + i,
                threat = ThreatLevel.from(threats[i]),
                rangeM = ranges[i],
                speedMs = speeds[i],
            )
        }

        return RadarFrame(group = group, targets = targets)
    }

    private fun parseThreats(byte: Int): IntArray = intArrayOf(
        byte and 0x03,
        (byte shr 2) and 0x03,
        (byte shr 4) and 0x03,
        (byte shr 6) and 0x03,
    )

    private fun parseRanges(b0: Int, b1: Int, b2: Int): FloatArray = floatArrayOf(
        (b0 and 0x3F) * RANGE_UNIT,
        ((b0 shr 6) or ((b1 and 0x0F) shl 2)) * RANGE_UNIT,
        ((b1 shr 4) or ((b2 and 0x03) shl 4)) * RANGE_UNIT,
        (b2 shr 2) * RANGE_UNIT,
    )

    private fun parseSpeeds(b0: Int, b1: Int): FloatArray = floatArrayOf(
        (b0 and 0x0F) * SPEED_UNIT,
        ((b0 shr 4) and 0x0F) * SPEED_UNIT,
        (b1 and 0x0F) * SPEED_UNIT,
        ((b1 shr 4) and 0x0F) * SPEED_UNIT,
    )
}
