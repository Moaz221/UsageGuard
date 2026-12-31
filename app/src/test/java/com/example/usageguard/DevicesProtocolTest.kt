package com.example.usageguard

import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.PairResult
import com.example.usageguard.data.repository.SyncResult
import com.example.usageguard.ui.devices.DevicesState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * بروتوكول الأجهزة بيتكلم مع «لابتوب» حقيقي على 127.0.0.1 بنفس الشكل المتفق عليه:
 * POST /pair، POST /summary بالتوكن، GET /summary. بنتأكد من الشكل والردود والأخطاء.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DevicesProtocolTest {

    /** سيرفر صغير بنفس عقد اللابتوب */
    private class FakeDesktop(private val validCode: String, private val token: String) {
        private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val port: Int get() = server.localPort

        @Volatile var lastPairBody: String = ""
        @Volatile var lastPushBody: String = ""
        @Volatile var lastPushAuth: String? = null
        @Volatile var lastGetAuth: String? = null

        val laptopSummary = """
            {"id":"MacBook Pro|macos","name":"MacBook Pro","platform":"macos","day":"2026-12-31",
             "totalSeconds":14580,"netBytes":2460000000,
             "apps":[{"name":"Chrome","seconds":7200,"bytes":1420000000}],
             "estimated":true}
        """.trimIndent()

        private val worker = thread(isDaemon = true, name = "fake-desktop") {
            while (!server.isClosed) {
                val socket = try {
                    server.accept()
                } catch (e: Exception) {
                    return@thread
                }
                try {
                    handle(socket)
                } catch (e: Exception) {
                    // عميل قفل الاتصال — السيرفر يكمل
                } finally {
                    runCatching { socket.close() }
                }
            }
        }

        private fun handle(socket: Socket) {
            val input = socket.getInputStream().bufferedReader(Charsets.UTF_8)
            val output = socket.getOutputStream()
            val requestLine = input.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val path = parts[1]

            var contentLength = 0
            var authorization: String? = null
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                val lower = line.lowercase()
                when {
                    lower.startsWith("content-length:") ->
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    lower.startsWith("authorization:") ->
                        authorization = line.substringAfter(":").trim()
                }
            }
            val body = if (contentLength > 0) {
                val chars = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = input.read(chars, read, contentLength - read)
                    if (n < 0) break
                    read += n
                }
                String(chars, 0, read)
            } else {
                ""
            }

            val (status, reply) = when {
                path == "/pair" && method == "POST" -> {
                    lastPairBody = body
                    val code = Regex("\"code\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1)
                    when (code) {
                        validCode -> 200 to """{"ok":true,"token":"$token","desktop":"Moaz-Laptop","error":"","deviceId":"Pixel 8|android"}"""
                        "000500" -> 500 to "boom"
                        else -> 403 to """{"ok":false,"error":"كود غلط"}"""
                    }
                }
                path == "/summary" && method == "POST" -> {
                    lastPushBody = body
                    lastPushAuth = authorization
                    if (authorization == "Bearer $token") 200 to """{"ok":true}"""
                    else 401 to """{"ok":false,"error":"auth"}"""
                }
                path == "/summary" -> {
                    lastGetAuth = authorization
                    if (authorization == "Bearer $token") 200 to laptopSummary
                    else 401 to """{"ok":false,"error":"auth"}"""
                }
                else -> 404 to """{"ok":false}"""
            }

            val bytes = reply.toByteArray(Charsets.UTF_8)
            val header = "HTTP/1.1 $status OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n"
            output.write(header.toByteArray(Charsets.UTF_8))
            output.write(bytes)
            output.flush()
        }

        fun stop() {
            runCatching { server.close() }
        }
    }

    private lateinit var desktop: FakeDesktop

    @Before
    fun startServer() {
        desktop = FakeDesktop(validCode = "805197", token = "tok-123")
    }

    @After
    fun stopServer() {
        desktop.stop()
    }

    private fun link() = DevicesStore.Link(
        host = "127.0.0.1",
        port = desktop.port,
        token = "tok-123",
        deviceId = "Pixel 8|android",
        desktopName = "Moaz-Laptop"
    )

    @Test
    fun pairWithCorrectCodeReturnsTokenAndDeviceId() = runBlocking {
        val result = DevicesRepository().pair("127.0.0.1", desktop.port, "805197", "Pixel 8")
        assertTrue("expected success but was $result", result is PairResult.Success)
        result as PairResult.Success
        assertEquals("tok-123", result.token)
        assertEquals("Moaz-Laptop", result.desktopName)
        assertEquals("Pixel 8|android", result.deviceId)

        val sent = desktop.lastPairBody
        assertTrue(sent.contains("\"code\":\"805197\""))
        assertTrue(sent.contains("\"name\":\"Pixel 8\""))
        assertTrue(sent.contains("\"platform\":\"android\""))
    }

    @Test
    fun pairWithWrongCodeReportsWrongCode() = runBlocking {
        val result = DevicesRepository().pair("127.0.0.1", desktop.port, "000000", "Pixel 8")
        assertTrue(result is PairResult.Failure)
        assertEquals(DeviceLinkError.WRONG_CODE, (result as PairResult.Failure).reason)
    }

    @Test
    fun pushSummarySendsBearerTokenAndDeviceShape() = runBlocking {
        val summary = DeviceSummary(
            id = "Pixel 8|android",
            name = "Pixel 8",
            platform = "android",
            day = "2026-12-31",
            totalSeconds = 7_320,
            netBytes = 845_000_000,
            apps = listOf(DeviceAppUsage("Instagram", 3_120, 410_000_000))
        )
        assertTrue(DevicesRepository().pushSummary(link(), summary))
        assertEquals("Bearer tok-123", desktop.lastPushAuth)

        val body = desktop.lastPushBody
        assertTrue(body.contains("\"id\":\"Pixel 8|android\""))
        assertTrue(body.contains("\"day\":\"2026-12-31\""))
        assertTrue(body.contains("\"totalSeconds\":7320"))
        assertTrue(body.contains("\"netBytes\":845000000"))
        assertTrue(body.contains("\"apps\":[{\"name\":\"Instagram\",\"seconds\":3120,\"bytes\":410000000,\"estimated\":false}]"))
    }

    @Test
    fun fetchDesktopSummaryParsesLaptopCard() = runBlocking {
        val result = DevicesRepository().fetchDevices(link())
        assertTrue("expected success but was $result", result is SyncResult.Success)
        val devices = (result as SyncResult.Success).devices
        assertEquals(1, devices.size)
        val laptop = devices.first()
        assertEquals("MacBook Pro", laptop.name)
        assertEquals("macos", laptop.platform)
        assertEquals(14_580L, laptop.totalSeconds)
        assertEquals(2_460_000_000L, laptop.netBytes)
        assertEquals(1, laptop.apps.size)
        assertEquals("Chrome", laptop.apps.first().name)
        assertTrue("the laptop card must stay labelled as an estimate", laptop.estimated)
        assertEquals("Bearer tok-123", desktop.lastGetAuth)
    }

    @Test
    fun badTokenIsReportedAsUnauthorized() = runBlocking {
        val result = DevicesRepository().fetchDevices(link().copy(token = "old-token"))
        assertTrue(result is SyncResult.Failure)
        assertEquals(DeviceLinkError.UNAUTHORIZED, (result as SyncResult.Failure).reason)
    }

    @Test
    fun closedPortIsReportedAsRefusedNotAsNotFound() = runBlocking {
        val result = DevicesRepository().pair("127.0.0.1", 1, "805197", "Pixel 8")
        assertTrue(result is PairResult.Failure)
        val failure = result as PairResult.Failure
        assertEquals(DeviceLinkError.CONNECTION_REFUSED, failure.reason)
        assertTrue("detail must name the technical reason: ${failure.detail}", !failure.detail.isNullOrBlank())
    }

    @Test
    fun probeReportsServerReachableEvenOn404() = runBlocking {
        val result = DevicesRepository().probe("127.0.0.1", desktop.port)
        assertTrue("a 404 still proves the server is there", result.reachable)
        assertEquals(404, result.httpStatus)
    }

    @Test
    fun probeOnClosedPortReportsTheReason() = runBlocking {
        val result = DevicesRepository().probe("127.0.0.1", 1)
        assertTrue(!result.reachable)
        assertEquals(DeviceLinkError.CONNECTION_REFUSED, result.reason)
    }

    @Test
    fun serverErrorKeepsTheHttpStatus() = runBlocking {
        val result = DevicesRepository().pair("127.0.0.1", desktop.port, "000500", "Pixel 8")
        assertTrue(result is PairResult.Failure)
        val failure = result as PairResult.Failure
        assertEquals(DeviceLinkError.SERVER, failure.reason)
        assertTrue("detail should carry the status: ${failure.detail}", failure.detail.orEmpty().contains("500"))
    }

    @Test
    fun subnetComparisonFindsDifferentNetworks() {
        assertEquals("192.168.1", DevicesRepository.subnetOf("192.168.1.7"))
        assertEquals("192.168.0", DevicesRepository.subnetOf("192.168.0.14"))
        assertNull(DevicesRepository.subnetOf("not-an-ip"))
    }

    @Test
    fun hostInputIsNormalized() {
        assertEquals("192.168.1.5" to 47821, DevicesRepository.normalizeHost(" 192.168.1.5 "))
        assertEquals("192.168.1.5" to 5000, DevicesRepository.normalizeHost("192.168.1.5:5000"))
        assertEquals("192.168.1.5" to 47821, DevicesRepository.normalizeHost("http://192.168.1.5:47821/"))
        assertNull(DevicesRepository.normalizeHost(""))
        assertNull(DevicesRepository.normalizeHost("   "))
    }

    @Test
    fun devicesListShowsOtherDevicesOnlyAndNeverTwice() {
        val phone = DeviceSummary(
            id = "Pixel 8|android", name = "Pixel 8", platform = "android", day = "2026-12-31",
            totalSeconds = 60, netBytes = 200,
            apps = listOf(DeviceAppUsage("Chrome", 30, 100), DeviceAppUsage("TikTok", 30, 100))
        )
        val laptop = DeviceSummary(
            id = "MacBook Pro|macos", name = "MacBook Pro", platform = "macos", day = "2026-12-31",
            totalSeconds = 60, netBytes = 500,
            apps = listOf(DeviceAppUsage("Chrome", 30, 400))
        )
        // اللابتوب بيرجّع كارت التليفون نفسه مرتين + كارت اللابتوب
        val state = DevicesState(
            thisPhone = phone,
            remoteDevices = listOf(phone, laptop, laptop)
        )

        val listed = state.devices
        assertEquals("own device must be filtered out", 1, listed.size)
        assertEquals("MacBook Pro", listed.first().name)

        // «أكتر حجات بتستهلك نت» على الأجهزة المربوطة بس
        val top = state.topNetApps
        assertEquals(1, top.size)
        assertEquals("Chrome", top.first().name)
        assertEquals(400L, top.first().bytes)
    }

    @Test
    fun deviceWithoutDataIsFlagged() {
        val empty = DeviceSummary(
            id = "MOAZRAGAB|windows", name = "MOAZRAGAB", platform = "windows",
            day = "2026-12-31", totalSeconds = 0, netBytes = 0
        )
        val state = DevicesState(remoteDevices = listOf(empty))
        assertTrue(state.hasNoData(empty))
        assertTrue(!state.hasNoData(empty.copy(totalSeconds = 5)))
    }

    @Test
    fun parserAcceptsAlternativeFieldNames() {
        // الديسكتوب ممكن يسمي الحقول بشكل مختلف — لازم الأرقام تتقرا برضه
        val json = org.json.JSONObject(
            """{"deviceName":"MOAZRAGAB","os":"windows","date":"2026-12-31",
                "total_seconds":5400,"net_bytes":72000000,
                "apps":[{"appName":"Chrome","duration":3600,"totalBytes":50000000}]}"""
        )
        val parsed = DeviceSummary.fromJson(json)
        assertNotNull(parsed)
        assertEquals("MOAZRAGAB", parsed!!.name)
        assertEquals("windows", parsed.platform)
        assertEquals("2026-12-31", parsed.day)
        assertEquals(5_400L, parsed.totalSeconds)
        assertEquals(72_000_000L, parsed.netBytes)
        assertEquals("Chrome", parsed.apps.first().name)
        assertEquals(3_600L, parsed.apps.first().seconds)
        assertEquals(50_000_000L, parsed.apps.first().bytes)
    }

    @Test
    fun summaryJsonRoundTripKeepsEveryField() {
        val original = DeviceSummary(
            id = "Galaxy S23|android", name = "Galaxy S23", platform = "android", day = "2026-12-31",
            totalSeconds = 5_400, netBytes = 620, apps = listOf(DeviceAppUsage("TikTok", 2_400, 380))
        )
        val parsed = DeviceSummary.fromJson(original.toJson())
        assertNotNull(parsed)
        assertEquals(original, parsed)
        assertEquals(original.contentSignature(), parsed!!.contentSignature())
    }
}
