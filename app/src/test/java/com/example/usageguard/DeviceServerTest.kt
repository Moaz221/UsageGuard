package com.example.usageguard

import android.app.Application
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.server.DeviceHttpServer
import com.example.usageguard.data.server.DeviceServer
import com.example.usageguard.data.server.PairingCodeStore
import com.example.usageguard.data.server.UdpDiscoveryResponder
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL

/**
 * التليفون سيرفر: بنشغّل السيرفر الحقيقي على بورت حر ونكلمه بعميل HTTP حقيقي،
 * ونتأكد من الكود/التوكن/الشكل/الأخطاء ومن رد الاكتشاف على UDP.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceServerTest {

    private lateinit var app: Application
    private lateinit var deviceServer: DeviceServer
    private lateinit var http: DeviceHttpServer
    private var port: Int = 0

    private data class Reply(val status: Int, val body: String)

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("device_pairing_code", 0).edit().clear().commit()
        app.getSharedPreferences("devices_link", 0).edit().clear().commit()
        // كود جاهز قبل أي اختبار (من غيره الحالة EXPIRED)
        PairingCodeStore(app).regenerate()
        port = ServerSocket(0).use { it.localPort }
        deviceServer = DeviceServer(app)
        http = DeviceHttpServer(port, deviceServer)
        assertTrue("server must bind", http.start())
    }

    @After
    fun tearDown() {
        http.stop()
    }

    private fun call(method: String, path: String, token: String? = null, body: String? = null): Reply {
        val connection = (URL("http://127.0.0.1:$port$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 3000
            readTimeout = 3000
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        if (body != null) connection.outputStream.use { it.write(body.toByteArray()) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        return Reply(status, text)
    }

    private fun code(): String = PairingCodeStore(app).current().code

    @Test
    fun pairHandlerAloneReturns200() {
        val good = code()
        val response = deviceServer.pair("""{"code":"$good","name":"MOAZRAGAB","platform":"windows"}""")
        assertEquals(200, response.status)
        assertTrue(response.body.contains("token"))
    }

    @Test
    fun pingCarriesAppAndProtocol() {
        val reply = call("GET", "/ping")
        assertEquals(200, reply.status)
        val json = JSONObject(reply.body)
        assertTrue(json.getBoolean("ok"))
        assertEquals("endure-flow", json.getString("app"))
        assertEquals(2, json.getInt("protocol"))
        assertTrue(json.getInt("port") > 0)
    }

    @Test
    fun unknownPathIs404() {
        assertEquals(404, call("GET", "/nope").status)
    }

    @Test
    fun wrongCodeIs403WithReadableError() {
        val reply = call("POST", "/pair", body = """{"code":"000000","name":"Laptop","platform":"windows"}""")
        assertEquals(403, reply.status)
        assertEquals("wrong code", JSONObject(reply.body).getString("error"))
    }

    @Test
    fun expiredCodeIs410() {
        val store = PairingCodeStore(app)
        store.regenerate(System.currentTimeMillis() - PairingCodeStore.VALIDITY_MS - 5_000L)
        val reply = call("POST", "/pair", body = """{"code":"123456","name":"Laptop","platform":"windows"}""")
        assertEquals(410, reply.status)
        assertEquals("code expired", JSONObject(reply.body).getString("error"))
    }

    @Test
    fun correctCodePairsAndBurnsTheCode() {
        val good = code()
        val first = deviceServer.pair("""{"code":"$good","name":"MOAZRAGAB","platform":"windows"}""")
        assertEquals(200, first.status)
        val json = JSONObject(first.body)
        assertTrue(json.getBoolean("ok"))
        assertTrue(json.getString("token").isNotBlank())
        assertEquals("MOAZRAGAB|windows", json.getString("deviceId"))

        // الكود اتحرق: نفس الكود تاني مرفوض
        val again = deviceServer.pair("""{"code":"$good","name":"MOAZRAGAB","platform":"windows"}""")
        assertEquals(403, again.status)
    }

    @Test
    fun tooManyWrongAttemptsReturns429() {
        repeat(4) {
            assertEquals(403, call("POST", "/pair", body = """{"code":"000001","name":"L","platform":"windows"}""").status)
        }
        assertEquals(429, call("POST", "/pair", body = """{"code":"000001","name":"L","platform":"windows"}""").status)
    }

    @Test
    fun summaryNeedsAToken() {
        assertEquals(401, call("POST", "/summary", body = """{"id":"x|windows"}""").status)
        assertEquals(401, call("GET", "/summary").status)
    }

    @Test
    fun postedSummaryComesBackInTheDeviceList() {
        val good = code()
        val token = JSONObject(
            deviceServer.pair("""{"code":"$good","name":"MOAZRAGAB","platform":"windows"}""").body
        ).getString("token")

        val push = deviceServer.summary(
            token,
            """{"id":"MOAZRAGAB|windows","name":"MOAZRAGAB","platform":"windows","day":"2026-12-31",
                "totalSeconds":5400,"netBytes":72000000,
                "apps":[{"name":"Chrome","seconds":3600,"bytes":50000000}]}"""
        )
        assertEquals(200, push.status)

        val list = deviceServer.devices(token)
        assertEquals(200, list.status)
        val devices = JSONObject(list.body).getJSONArray("devices")
        assertTrue("phone itself must be first", devices.length() >= 2)
        val laptop = (0 until devices.length())
            .map { devices.getJSONObject(it) }
            .first { it.getString("id") == "MOAZRAGAB|windows" }
        assertEquals(5_400L, laptop.getLong("totalSeconds"))
        assertEquals(72_000_000L, laptop.getLong("netBytes"))
        assertEquals("Chrome", laptop.getJSONArray("apps").getJSONObject(0).getString("name"))
    }

    @Test
    fun discoveryRepliesUnicastWithProtocol() {
        val discoveryPort = DatagramSocket(0).use { it.localPort }
        val responder = UdpDiscoveryResponder(
            port = discoveryPort,
            replyProvider = { deviceServer.discoveryReply() }
        )
        assertTrue("udp responder must bind", responder.start())
        try {
            DatagramSocket().use { client ->
                client.soTimeout = 2000
                val request = """{"app":"endure-flow","discover":true}""".toByteArray()
                val target = InetAddress.getByName("127.0.0.1")
                client.send(DatagramPacket(request, request.size, target, discoveryPort))

                val buffer = ByteArray(2048)
                val response = DatagramPacket(buffer, buffer.size)
                client.receive(response)
                val text = String(response.data, 0, response.length)
                val json = JSONObject(text)
                assertEquals("endure-flow", json.getString("app"))
                assertEquals(2, json.getInt("protocol"))
                assertTrue(json.getInt("port") > 0)
            }
        } finally {
            responder.stop()
        }
    }

    @Test
    fun stateHidesOwnDeviceAndFlagsMissingData() {
        val own = DeviceSummary("SM-M336B|android", "SM-M336B", "android", "2026-12-31", 100, 200)
        val laptop = DeviceSummary("MOAZRAGAB|windows", "MOAZRAGAB", "windows", "2026-12-31", 0, 0)
        val state = com.example.usageguard.ui.devices.DevicesState(
            thisPhone = own,
            remoteDevices = listOf(own, laptop, laptop)
        )
        assertEquals(1, state.devices.size)
        assertEquals("MOAZRAGAB", state.devices.first().name)
        assertTrue(state.hasNoData(laptop))
    }
}
