package com.officesignal.helper.util

import com.officesignal.helper.model.SpeedTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.abs

object SpeedDiagnostics {

    suspend fun quickPingMs(host: String = "1.1.1.1", port: Int = 443): Long? =
        withContext(Dispatchers.IO) {
            try {
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 2500)
                }
                (System.nanoTime() - start) / 1_000_000L
            } catch (_: Exception) {
                null
            }
        }

    suspend fun runFullDiagnostics(
        transportName: String,
        onProgress: (Int, String) -> Unit
    ): SpeedTestResult = withContext(Dispatchers.IO) {
        withContext(Dispatchers.Main) { onProgress(10, "Measuring DNS lookup...") }
        val dnsStart = System.nanoTime()
        val dnsMs = try {
            InetAddress.getByName("speed.cloudflare.com")
            ((System.nanoTime() - dnsStart) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            -1L
        }

        val pings = mutableListOf<Long>()
        val attempts = 5
        for (i in 1..attempts) {
            val pct = 15 + i * 7
            withContext(Dispatchers.Main) { onProgress(pct, "Ping sample $i/$attempts...") }
            val ms = quickPingMs("1.1.1.1", 443) ?: quickPingMs("8.8.8.8", 443)
            if (ms != null) pings.add(ms)
        }

        val successPct = (pings.size * 100) / attempts
        val minPing = pings.minOrNull() ?: -1L
        val maxPing = pings.maxOrNull() ?: -1L
        val avgPing = if (pings.isNotEmpty()) pings.average().toLong() else -1L
        val jitter = if (pings.size >= 2) {
            pings.zipWithNext { a, b -> abs(a - b) }.average().toLong()
        } else {
            0L
        }

        withContext(Dispatchers.Main) { onProgress(55, "Measuring download speed...") }
        var downloadMbps = 0.0
        var errorNote: String? = null

        try {
            val url = URL("https://speed.cloudflare.com/__down?bytes=4000000")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 10000
                requestMethod = "GET"
            }
            conn.connect()
            if (conn.responseCode in 200..299) {
                val startNs = System.nanoTime()
                var totalBytes = 0L
                val buffer = ByteArray(16384)
                conn.inputStream.use { stream ->
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        val elapsedSec = (System.nanoTime() - startNs) / 1_000_000_000.0
                        if (elapsedSec > 8.0) break
                        val pct = (55 + (totalBytes * 40 / 4_000_000L)).toInt().coerceIn(55, 95)
                        withContext(Dispatchers.Main) { onProgress(pct, "Downloading test stream...") }
                    }
                }
                val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                downloadMbps = (totalBytes * 8.0) / (totalSec * 1_000_000.0)
            } else {
                errorNote = "HTTP ${conn.responseCode}"
            }
            conn.disconnect()
        } catch (e: Exception) {
            errorNote = e.localizedMessage ?: "Network unreachable"
        }

        withContext(Dispatchers.Main) { onProgress(100, "Done") }
        SpeedTestResult(
            transportName = transportName,
            dnsMs = dnsMs,
            pingMinMs = minPing,
            pingAvgMs = avgPing,
            pingMaxMs = maxPing,
            jitterMs = jitter,
            successPct = successPct,
            downloadMbps = downloadMbps,
            errorNote = errorNote
        )
    }
}
