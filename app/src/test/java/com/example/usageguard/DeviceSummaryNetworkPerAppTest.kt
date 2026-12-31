package com.example.usageguard

import com.example.usageguard.data.model.DeviceSummary
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "networkPerApp" جاي من الديسكتوب: غايب = true، وfalse بيقفل نت التطبيقات */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceSummaryNetworkPerAppTest {

    private fun json(extra: String = ""): JSONObject = JSONObject(
        """{"id":"MOAZRAGAB|windows","name":"MOAZRAGAB","platform":"windows",
           "day":"2026-12-31","totalSeconds":10800,"netBytes":1200000000,
           "apps":[{"name":"Chrome","seconds":7200,"bytes":0}]$extra}"""
    )

    @Test
    fun missingFieldMeansPerAppIsShown() {
        val device = DeviceSummary.fromJson(json())!!
        assertTrue(device.networkPerApp)
    }

    @Test
    fun falseHidesPerAppNetwork() {
        val device = DeviceSummary.fromJson(json(""","networkPerApp":false"""))!!
        assertFalse(device.networkPerApp)
        assertEquals(1_200_000_000L, device.netBytes)
    }

    @Test
    fun trueKeepsPerAppNetwork() {
        assertTrue(DeviceSummary.fromJson(json(""","networkPerApp":true"""))!!.networkPerApp)
    }

    @Test
    fun flagSurvivesRoundTrip() {
        val device = DeviceSummary.fromJson(json(""","networkPerApp":false"""))!!
        assertFalse(DeviceSummary.fromJson(device.toJson())!!.networkPerApp)
    }
}
