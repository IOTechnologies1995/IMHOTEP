package com.example.sensors

import android.bluetooth.BluetoothClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SamsungWatchManagerTest {

    @Test
    fun parseHeartRateMeasurement_uint8Format_returnsBpm() {
        val packet = byteArrayOf(0x00, 74)
        assertEquals(74, BleHeartRateParser.parseHeartRateMeasurement(packet))
    }

    @Test
    fun parseHeartRateMeasurement_uint16LittleEndianFormat_returnsBpm() {
        // flags bit 0 = 1 (uint16), value = 0x0096 = 150 bpm
        val packet = byteArrayOf(0x01, 0x96.toByte(), 0x00)
        assertEquals(150, BleHeartRateParser.parseHeartRateMeasurement(packet))
    }

    @Test
    fun parseHeartRateMeasurement_shortOrOutOfRange_returnsNull() {
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x00)))
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x01, 0x50)))
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x00, 0x00)))
    }

    @Test
    fun isLikelySamsungOrWearable_detectsGalaxyWatchAndWearableClass() {
        assertTrue(BleHeartRateParser.isLikelySamsungOrWearable("Galaxy Watch7 (A4B1)", null))
        assertTrue(BleHeartRateParser.isLikelySamsungOrWearable("Samsung Gear S3", null))
        assertTrue(
            BleHeartRateParser.isLikelySamsungOrWearable(
                "Unknown Peripheral",
                BluetoothClass.Device.Major.WEARABLE
            )
        )
        assertFalse(
            BleHeartRateParser.isLikelySamsungOrWearable(
                "Car Audio",
                BluetoothClass.Device.Major.AUDIO_VIDEO
            )
        )
    }

    @Test
    fun parseWatchMessagePayload_parsesValidVitalAndRejectsUnknownMetric() {
        val valid = BleHeartRateParser.parseWatchMessagePayload(
            rawJson = """{"metricType":"HEART_RATE","value":68,"unit":"bpm","deviceName":"Galaxy Watch Ultra"}""",
            fallbackNodeName = "Watch"
        )
        assertNotNull(valid)
        assertEquals("HEART_RATE", valid!!.metricType)
        assertEquals(68.0, valid.value, 0.01)
        assertEquals("bpm", valid.unit)
        assertEquals("Galaxy Watch Ultra", valid.deviceName)

        val invalid = BleHeartRateParser.parseWatchMessagePayload(
            rawJson = """{"metricType":"UNKNOWN","value":42}""",
            fallbackNodeName = "Watch"
        )
        assertNull(invalid)
    }
}
