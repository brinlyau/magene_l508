package com.magene.radar.ble

import java.util.UUID

object BleConstants {
    /** Parent service that contains the CC02 characteristic. */
    val SERVICE_UUID: UUID = UUID.fromString("8ce5cc00-0a4d-11e9-ab14-d663bd873d93")

    /** CC02 characteristic — write commands, receive radar notifications. */
    val CC02_CHAR_UUID: UUID = UUID.fromString("8ce5cc02-0a4d-11e9-ab14-d663bd873d93")

    /** Standard Client Characteristic Configuration Descriptor. */
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    /** Write this to CC02 to start radar data flow. */
    val ENABLE_RADAR_CMD = byteArrayOf(0x57, 0x09, 0x01)

    /** Write this to CC02 to stop radar data flow. */
    val DISABLE_RADAR_CMD = byteArrayOf(0x57, 0x09, 0x00)
}
