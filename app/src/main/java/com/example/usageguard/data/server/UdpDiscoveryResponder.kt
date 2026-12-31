package com.example.usageguard.data.server

import android.util.Log
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicBoolean

/**
 * اللابتوب بيبعت طلب اكتشاف UDP (outbound، فمش بيتحجب) على 47822،
 * وإحنا بنرد unicast على نفس العنوان والبورت اللي الطلب جاي منهم —
 * فالرد بيرجع على اتصال اللابتوب هو اللي بدأه، مش اتصال داخل عليه.
 */
class UdpDiscoveryResponder(
    private val port: Int = DEFAULT_PORT,
    private val replyProvider: () -> String,
    private val onPacket: (fromAddress: String) -> Unit = {}
) {

    companion object {
        const val DEFAULT_PORT = 47822
        private const val TAG = "UdpDiscovery"
        private const val MAX_PACKET = 2 * 1024
    }

    private val running = AtomicBoolean(false)
    private var socket: DatagramSocket? = null
    private var thread: Thread? = null

    @Volatile
    var lastRequester: InetSocketAddress? = null
        private set

    val isRunning: Boolean get() = running.get()

    fun start(): Boolean {
        if (running.get()) return true
        return try {
            val datagramSocket = DatagramSocket(port).apply {
                broadcast = true
            }
            socket = datagramSocket
            running.set(true)
            thread = Thread({ loop(datagramSocket) }, "udp-discovery").apply {
                isDaemon = true
                start()
            }
            Log.d(TAG, "listening on udp $port")
            true
        } catch (e: Exception) {
            Log.e(TAG, "udp bind failed on $port: ${e.javaClass.simpleName}: ${e.message}")
            running.set(false)
            socket = null
            false
        }
    }

    fun stop() {
        running.set(false)
        runCatching { socket?.close() }
        socket = null
        thread = null
    }

    /** لو عنوان التليفون اتغير: بنبعت الرد الجديد فورًا لآخر جهاز سأل */
    fun reannounce() {
        val requester = lastRequester ?: return
        val socket = socket ?: return
        send(socket, requester, replyProvider())
    }

    private fun loop(datagramSocket: DatagramSocket) {
        val buffer = ByteArray(MAX_PACKET)
        while (running.get()) {
            val packet = DatagramPacket(buffer, buffer.size)
            try {
                datagramSocket.receive(packet)
            } catch (e: Exception) {
                if (running.get()) Log.w(TAG, "receive failed: ${e.message}")
                return
            }
            val from = InetSocketAddress(packet.address, packet.port)
            val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
            if (!isDiscoveryRequest(text)) continue
            lastRequester = from
            onPacket(packet.address?.hostAddress.orEmpty())
            send(datagramSocket, from, replyProvider())
        }
    }

    private fun isDiscoveryRequest(text: String): Boolean {
        // بنقبل {"app":"endure-flow","discover":true} وأي طلب JSON فيه app بتاعنا
        return try {
            val json = JSONObject(text)
            json.optString("app").equals(DeviceServer.APP_ID, ignoreCase = true)
        } catch (e: Exception) {
            // بعض العملاء بيبعتوا نص بسيط
            text.contains(DeviceServer.APP_ID, ignoreCase = true)
        }
    }

    private fun send(datagramSocket: DatagramSocket, target: InetSocketAddress, payload: String) {
        try {
            val bytes = payload.toByteArray(Charsets.UTF_8)
            datagramSocket.send(DatagramPacket(bytes, bytes.size, target.address, target.port))
        } catch (e: Exception) {
            Log.w(TAG, "reply failed to ${target.address}: ${e.message}")
        }
    }
}
