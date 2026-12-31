package com.example.usageguard.data.server

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * سيرفر HTTP صغير جوه التطبيق. اللابتوب هو اللي بيتصل بينا (outbound)،
 * فمفيش أي استماع على اللابتوب ومفيش قاعدة فايروول ولا استثناء أنتي فيرس.
 *
 * بيفهم 4 مسارات بس: GET /ping · POST /pair · POST /summary · GET /devices
 */
class DeviceHttpServer(
    private val port: Int,
    private val handler: Handler
) {

    interface Handler {
        fun ping(): Response
        fun pair(body: String): Response
        fun summary(token: String?, body: String): Response

        /** GET /summary: قايمة الأجهزة (ملخص التليفون الأول) */
        fun devices(token: String?): Response
    }

    data class Response(val status: Int, val body: String)

    companion object {
        const val DEFAULT_PORT = 47821
        private const val TAG = "DeviceHttpServer"
        private const val MAX_BODY_BYTES = 256 * 1024
    }

    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    val isRunning: Boolean get() = running.get()

    /** @return false لو البورت مشغول أو حصل خطأ في الفتح */
    fun start(): Boolean {
        if (running.get()) return true
        return try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(port))
            serverSocket = socket
            running.set(true)
            acceptThread = Thread({ acceptLoop(socket) }, "device-http-server").apply {
                isDaemon = true
                start()
            }
            Log.d(TAG, "listening on $port")
            true
        } catch (e: Exception) {
            Log.e(TAG, "could not start on $port: ${e.javaClass.simpleName}: ${e.message}")
            running.set(false)
            serverSocket = null
            false
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptThread = null
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running.get()) {
            val client = try {
                socket.accept()
            } catch (e: Exception) {
                if (running.get()) Log.w(TAG, "accept failed: ${e.message}")
                return
            }
            // كل اتصال في ثريد لوحده: الطلبات قصيرة ومحدودة
            Thread({ handleClient(client) }, "device-http-client").apply {
                isDaemon = true
                start()
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { socket ->
            socket.soTimeout = 8000
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val path = parts[1].substringBefore('?')

                var contentLength = 0
                var authorization: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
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
                    val capped = contentLength.coerceAtMost(MAX_BODY_BYTES)
                    val buffer = CharArray(capped)
                    var read = 0
                    while (read < capped) {
                        val n = reader.read(buffer, read, capped - read)
                        if (n < 0) break
                        read += n
                    }
                    String(buffer, 0, read)
                } else {
                    ""
                }

                val token = authorization?.removePrefix("Bearer ")?.trim()
                val response = route(method, path, token, body)
                write(socket, response)
            } catch (e: Exception) {
                Log.w(TAG, "request failed: ${e.javaClass.simpleName}: ${e.message}")
                // بنرد دايمًا: اتصال من غير رد بيخلّي العميل يستنى لحد timeout
                runCatching {
                    write(
                        socket,
                        Response(500, """{"ok":false,"error":"server"}""")
                    )
                }
            }
        }
    }

    private fun route(method: String, path: String, token: String?, body: String): Response = try {
        when {
            path == "/ping" && method == "GET" -> handler.ping()
            path == "/pair" && method == "POST" -> handler.pair(body)
            path == "/summary" && method == "POST" -> handler.summary(token, body)
            path == "/summary" && method == "GET" -> handler.devices(token)
            else -> Response(404, """{"ok":false,"error":"not found"}""")
        }
    } catch (e: Exception) {
        Log.e(TAG, "handler failed: ${e.javaClass.simpleName}: ${e.message}")
        Response(500, """{"ok":false,"error":"server"}""")
    }

    private fun write(socket: Socket, response: Response) {
        val bytes = response.body.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 ${response.status} ${statusText(response.status)}\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun statusText(status: Int): String = when (status) {
        200 -> "OK"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        410 -> "Gone"
        404 -> "Not Found"
        else -> "Error"
    }
}
