package com.example.sync

import android.os.SystemClock
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InternetTimeSyncResult(
  val offsetMs: Long,
  val roundTripMs: Long,
  val source: String,
  val syncedUtcMillis: Long,
)

/**
 * Lightweight RFC 4330 SNTP client with HTTPS Date-header fallback.
 * Performs single-shot syncs on demand or foreground wakeups with zero background polling.
 */
object InternetTimeClient {
  private const val NTP_PORT = 123
  private const val NTP_PACKET_SIZE = 48
  private const val NTP_MODE_CLIENT = 3
  private const val NTP_VERSION = 3
  private const val OFFSET_1900_TO_1970_SEC = 2208988800L // (70*365 + 17) * 86400
  private const val TIMEOUT_MS = 1800

  private val ntpHosts = listOf(
    "time.google.com",
    "time.cloudflare.com",
    "pool.ntp.org",
  )

  suspend fun syncAccurateTime(): Result<InternetTimeSyncResult> = withContext(Dispatchers.IO) {
    for (host in ntpHosts) {
      val ntpResult = runCatching { querySntpHost(host) }.getOrNull()
      if (ntpResult != null) {
        return@withContext Result.success(ntpResult)
      }
    }

    // Fallback to HTTPS HEAD Date header if UDP port 123 is blocked on network
    val httpsFallback = runCatching { queryHttpsDate("https://www.google.com/generate_204") }
      .recoverCatching { queryHttpsDate("https://1.1.1.1") }
    httpsFallback
  }

  private fun querySntpHost(host: String): InternetTimeSyncResult {
    DatagramSocket().use { socket ->
      socket.soTimeout = TIMEOUT_MS
      val address = InetAddress.getByName(host)
      val buffer = ByteArray(NTP_PACKET_SIZE)
      buffer[0] = (NTP_MODE_CLIENT or (NTP_VERSION shl 3)).toByte()

      val requestWallMs = System.currentTimeMillis()
      val requestTicks = SystemClock.elapsedRealtime()
      writeNtpTimestamp(buffer, 40, requestWallMs)

      val requestPacket = DatagramPacket(buffer, buffer.size, address, NTP_PORT)
      socket.send(requestPacket)

      val responsePacket = DatagramPacket(buffer, buffer.size)
      socket.receive(responsePacket)

      val responseTicks = SystemClock.elapsedRealtime()
      val responseWallMs = requestWallMs + (responseTicks - requestTicks)

      val stratum = buffer[1].toInt() and 0xFF
      val rawOriginateMs = readNtpTimestamp(buffer, 24)
      val originateMs = if (rawOriginateMs > 0L) rawOriginateMs else requestWallMs
      val receiveMs = readNtpTimestamp(buffer, 32)
      val transmitMs = readNtpTimestamp(buffer, 40)
      require(stratum in 1..15 && transmitMs > 0L) { "Invalid SNTP stratum or timestamp" }

      val roundTripMs = ((responseTicks - requestTicks) - (transmitMs - receiveMs)).coerceAtLeast(0L)
      val clockOffsetMs = ((receiveMs - originateMs) + (transmitMs - responseWallMs)) / 2L

      return InternetTimeSyncResult(
        offsetMs = clockOffsetMs,
        roundTripMs = roundTripMs,
        source = "SNTP ($host)",
        syncedUtcMillis = responseWallMs + clockOffsetMs,
      )
    }
  }

  private fun queryHttpsDate(urlString: String): InternetTimeSyncResult {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = "HEAD"
      connectTimeout = TIMEOUT_MS
      readTimeout = TIMEOUT_MS
      useCaches = false
    }
    try {
      val t0 = SystemClock.elapsedRealtime()
      conn.connect()
      val t1 = SystemClock.elapsedRealtime()
      val dateHeader = conn.getHeaderField("Date")
        ?: error("Missing HTTP Date header")
      val rtt = (t1 - t0).coerceAtLeast(0L)
      val formatter = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("GMT")
      }
      val serverUtcMs = formatter.parse(dateHeader)?.time
        ?: error("Unparseable HTTP Date header")
      val estimatedUtc = serverUtcMs + (rtt / 2L)
      val offsetMs = estimatedUtc - System.currentTimeMillis()
      return InternetTimeSyncResult(
        offsetMs = offsetMs,
        roundTripMs = rtt,
        source = "HTTPS Time",
        syncedUtcMillis = estimatedUtc,
      )
    } finally {
      conn.disconnect()
    }
  }

  private fun writeNtpTimestamp(buffer: ByteArray, offset: Int, timeMs: Long) {
    val seconds = (timeMs / 1000L) + OFFSET_1900_TO_1970_SEC
    val fraction = ((timeMs % 1000L) * 0x100000000L) / 1000L

    buffer[offset] = (seconds ushr 24).toByte()
    buffer[offset + 1] = (seconds ushr 16).toByte()
    buffer[offset + 2] = (seconds ushr 8).toByte()
    buffer[offset + 3] = seconds.toByte()

    buffer[offset + 4] = (fraction ushr 24).toByte()
    buffer[offset + 5] = (fraction ushr 16).toByte()
    buffer[offset + 6] = (fraction ushr 8).toByte()
    buffer[offset + 7] = fraction.toByte()
  }

  private fun readNtpTimestamp(buffer: ByteArray, offset: Int): Long {
    val seconds = readUnsignedInt32(buffer, offset)
    val fraction = readUnsignedInt32(buffer, offset + 4)
    val secSince1970 = seconds - OFFSET_1900_TO_1970_SEC
    val msFraction = (fraction * 1000L) / 0x100000000L
    return secSince1970 * 1000L + msFraction
  }

  private fun readUnsignedInt32(buffer: ByteArray, offset: Int): Long {
    val b0 = buffer[offset].toLong() and 0xFFL
    val b1 = buffer[offset + 1].toLong() and 0xFFL
    val b2 = buffer[offset + 2].toLong() and 0xFFL
    val b3 = buffer[offset + 3].toLong() and 0xFFL
    return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
  }
}
