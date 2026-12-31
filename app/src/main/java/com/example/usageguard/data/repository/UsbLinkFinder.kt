package com.example.usageguard.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

/**
 * الربط بالكابل: لما التليفون يشغّل USB tethering بيدّي اللابتوب عنوان
 * على شبكة الكابل (192.168.42.x عادةً). هنا بنلاقي عنوان اللابتوب لوحده
 * بدل ما المستخدم يكتبه: بنقرا عنوان التليفون على واجهة الـUSB،
 * وبعدين بنمسح باقي الشبكة على بورت اللابتوب.
 */
object UsbLinkFinder {

    /** واجهات الـUSB tethering على أندرويد */
    private val USB_INTERFACE_PREFIXES = listOf("rndis", "usb", "eth")

    private const val MAX_PARALLEL_PROBES = 48

    /** عنوان التليفون على شبكة الكابل، أو null لو الكابل مش موصول/مش بيشارك */
    fun tetherAddress(): String? = try {
        NetworkInterface.getNetworkInterfaces()
            ?.toList()
            ?.filter { it.isUp && !it.isLoopback }
            ?.filter { nic -> USB_INTERFACE_PREFIXES.any { nic.name.lowercase().startsWith(it) } }
            ?.flatMap { it.inetAddresses.toList() }
            ?.filterIsInstance<Inet4Address>()
            ?.mapNotNull { it.hostAddress }
            ?.firstOrNull { !it.startsWith("169.254.") }
    } catch (e: Exception) {
        null
    }

    fun subnetPrefix(ip: String): String? {
        val parts = ip.split('.')
        if (parts.size != 4) return null
        if (parts.any { it.toIntOrNull() == null }) return null
        return parts.take(3).joinToString(".")
    }

    /**
     * بيمسح 1..254 على البورت ويرجّع العناوين اللي بترد،
     * وبيبلّغ عن التقدّم عشان الشاشة تعرض «بفتش 40/254».
     */
    suspend fun scan(
        prefix: String,
        port: Int,
        timeoutMs: Int = 400,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<String> = withContext(Dispatchers.IO) {
        val total = 254
        val semaphore = Semaphore(MAX_PARALLEL_PROBES)
        val done = java.util.concurrent.atomic.AtomicInteger(0)

        val results = coroutineScope {
            (1..total).map { host ->
                async(Dispatchers.IO) {
                    val address = "$prefix.$host"
                    val reachable = semaphore.withPermit { canConnect(address, port, timeoutMs) }
                    onProgress(done.incrementAndGet(), total)
                    if (reachable) address else null
                }
            }.awaitAll().filterNotNull()
        }
        results
    }

    private fun canConnect(address: String, port: Int, timeoutMs: Int): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(address, port), timeoutMs)
            true
        }
    } catch (e: Exception) {
        false
    }
}
