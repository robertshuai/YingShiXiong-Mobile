package com.lemon.yingshi.tv.cast

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Xml
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.Locale

data class DlnaDevice(
    val udn: String,
    val friendlyName: String,
    val location: String,
    val controlUrl: String,
    val serviceType: String = AV_TRANSPORT_SERVICE
) {
    companion object {
        const val AV_TRANSPORT_SERVICE = "urn:schemas-upnp-org:service:AVTransport:1"
    }
}

data class DlnaPosition(val elapsedSeconds: Long, val durationSeconds: Long)

object DlnaCastManager {

    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900

    suspend fun discoverDevices(context: Context, timeoutMs: Long = 3200L): List<DlnaDevice> =
        withContext(Dispatchers.IO) {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val multicastLock = wifiManager?.createMulticastLock("yingshixiong_dlna_lock")?.apply {
                setReferenceCounted(false)
                runCatching { acquire() }
            }

            val locations = linkedSetOf<String>()
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply {
                    soTimeout = 600
                    broadcast = true
                }
                val group = InetAddress.getByName(SSDP_ADDR)
                val targets = listOf(
                    "urn:schemas-upnp-org:device:MediaRenderer:1",
                    "urn:schemas-upnp-org:service:AVTransport:1",
                    "ssdp:all"
                )
                for (st in targets) {
                    val query = buildString {
                        append("M-SEARCH * HTTP/1.1\r\n")
                        append("HOST: $SSDP_ADDR:$SSDP_PORT\r\n")
                        append("MAN: \"ssdp:discover\"\r\n")
                        append("MX: 2\r\n")
                        append("ST: $st\r\n")
                        append("\r\n")
                    }.toByteArray(Charsets.UTF_8)
                    val packet = DatagramPacket(query, query.size, group, SSDP_PORT)
                    runCatching { socket.send(packet) }
                }

                val buf = ByteArray(4096)
                val deadline = System.currentTimeMillis() + timeoutMs
                while (System.currentTimeMillis() < deadline) {
                    val pkt = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(pkt)
                        val response = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        parseLocationHeader(response)?.let { locations.add(it) }
                    } catch (_: Exception) {
                        // Timeout slice elapsed, continue until deadline
                    }
                }
            } finally {
                runCatching { socket?.close() }
                runCatching {
                    if (multicastLock?.isHeld == true) multicastLock.release()
                }
            }

            locations.mapNotNull { loc ->
                runCatching { fetchDeviceDescription(loc) }.getOrNull()
            }.distinctBy { it.udn.ifBlank { it.controlUrl } }
        }

    /** Returns false if playback started but the requested position could not be applied. */
    suspend fun castMedia(
        device: DlnaDevice,
        mediaUrl: String,
        title: String,
        startPositionMs: Long
    ): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = android.net.Uri.parse(mediaUrl)
                require(uri.scheme.equals("http", ignoreCase = true) || uri.scheme.equals("https", ignoreCase = true)) {
                    "当前地址无法由电视直接访问，请切换到在线线路"
                }
                val mimeType = when {
                    uri.path.orEmpty().endsWith(".m3u8", ignoreCase = true) ||
                        uri.getQueryParameter("format").equals("m3u8", ignoreCase = true) ->
                        "application/vnd.apple.mpegurl"
                    uri.path.orEmpty().endsWith(".mp4", ignoreCase = true) -> "video/mp4"
                    uri.path.orEmpty().endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"
                    uri.path.orEmpty().endsWith(".webm", ignoreCase = true) -> "video/webm"
                    uri.path.orEmpty().endsWith(".ts", ignoreCase = true) -> "video/mp2t"
                    else -> "*"
                }
                val escapedUrl = escapeXml(mediaUrl)
                val escapedTitle = escapeXml(title.ifBlank { "影视熊投屏" })
                val didl = escapeXml(
                    """<DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/"><item id="0" parentID="-1" restricted="1"><dc:title>$escapedTitle</dc:title><upnp:class>object.item.videoItem</upnp:class><res protocolInfo="http-get:*:$mimeType:*">$escapedUrl</res></item></DIDL-Lite>"""
                )
                val setUriBody = """
                    <?xml version="1.0" encoding="utf-8"?>
                    <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                      <s:Body>
                        <u:SetAVTransportURI xmlns:u="${device.serviceType}">
                          <InstanceID>0</InstanceID>
                          <CurrentURI>$escapedUrl</CurrentURI>
                          <CurrentURIMetaData>$didl</CurrentURIMetaData>
                        </u:SetAVTransportURI>
                      </s:Body>
                    </s:Envelope>
                """.trimIndent()
                sendSoapAction(device, "SetAVTransportURI", setUriBody)

                val playBody = """
                    <?xml version="1.0" encoding="utf-8"?>
                    <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                      <s:Body>
                        <u:Play xmlns:u="${device.serviceType}">
                          <InstanceID>0</InstanceID>
                          <Speed>1</Speed>
                        </u:Play>
                      </s:Body>
                    </s:Envelope>
                """.trimIndent()
                sendSoapAction(device, "Play", playBody)

                val startSeconds = startPositionMs / 1000
                startSeconds <= 0 || seekTo(device, startSeconds)
            }.onFailure { error ->
                if (error is CancellationException) throw error
            }
        }

    suspend fun pause(device: DlnaDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <?xml version="1.0" encoding="utf-8"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:Pause xmlns:u="${device.serviceType}">
                      <InstanceID>0</InstanceID>
                    </u:Pause>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()
            sendSoapAction(device, "Pause", body)
            Unit
        }
    }

    suspend fun resume(device: DlnaDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <?xml version="1.0" encoding="utf-8"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:Play xmlns:u="${device.serviceType}">
                      <InstanceID>0</InstanceID>
                      <Speed>1</Speed>
                    </u:Play>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()
            sendSoapAction(device, "Play", body)
            Unit
        }
    }

    suspend fun stop(device: DlnaDevice): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = """
                <?xml version="1.0" encoding="utf-8"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:Stop xmlns:u="${device.serviceType}">
                      <InstanceID>0</InstanceID>
                    </u:Stop>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()
            sendSoapAction(device, "Stop", body)
            Unit
        }
    }

    suspend fun getPosition(device: DlnaDevice): Result<DlnaPosition> = withContext(Dispatchers.IO) {
        runCatching {
            val response = sendSoapAction(device, "GetPositionInfo", transportBody(device, "GetPositionInfo"), readBody = true)
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(response))
            var elapsed: Long? = null
            var duration = 0L
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) {
                    when (parser.name.substringAfter(':')) {
                        "RelTime" -> elapsed = parseTime(parser.nextText())
                        "TrackDuration" -> duration = parseTime(parser.nextText()) ?: 0L
                    }
                }
            }
            DlnaPosition(checkNotNull(elapsed) { "电视未返回播放进度" }, duration)
        }
    }

    suspend fun seek(device: DlnaDevice, positionSeconds: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { sendSeek(device, positionSeconds.coerceAtLeast(0)) }
    }

    private fun parseTime(value: String): Long? {
        val parts = value.trim().split(':')
        if (parts.size != 3) return null
        val hours = parts[0].toLongOrNull() ?: return null
        val minutes = parts[1].toLongOrNull() ?: return null
        val seconds = parts[2].substringBefore('.').toLongOrNull() ?: return null
        if (hours !in 0..Int.MAX_VALUE.toLong() || minutes !in 0..59 || seconds !in 0..59) return null
        return hours * 3600 + minutes * 60 + seconds
    }

    private fun transportBody(device: DlnaDevice, action: String, arguments: String = "") = """
        <?xml version="1.0" encoding="utf-8"?>
        <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
          <s:Body>
            <u:$action xmlns:u="${device.serviceType}">
              <InstanceID>0</InstanceID>
              $arguments
            </u:$action>
          </s:Body>
        </s:Envelope>
    """.trimIndent()

    private fun sendSeek(device: DlnaDevice, positionSeconds: Long) {
        val target = String.format(
            Locale.ROOT,
            "%02d:%02d:%02d",
            positionSeconds / 3600,
            positionSeconds / 60 % 60,
            positionSeconds % 60
        )
        sendSoapAction(
            device, "Seek",
            transportBody(device, "Seek", "<Unit>REL_TIME</Unit><Target>$target</Target>")
        )
    }

    private suspend fun seekTo(device: DlnaDevice, positionSeconds: Long): Boolean {
        // Some renderers reject Seek while the video is still loading.
        for (retryDelayMs in listOf(0L, 500L, 1_000L, 2_000L)) {
            delay(retryDelayMs)
            try {
                sendSeek(device, positionSeconds)
                return true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Playback can continue even if the device does not support seeking.
            }
        }
        return false
    }

    private fun sendSoapAction(
        device: DlnaDevice,
        action: String,
        xmlBody: String,
        readBody: Boolean = false
    ): String {
        val conn = (URL(device.controlUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
            setRequestProperty("SOAPACTION", "\"${device.serviceType}#$action\"")
        }
        try {
            conn.outputStream.use { it.write(xmlBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("投屏指令 $action 失败 (HTTP $code)")
            }
            return if (readBody) conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else ""
        } finally {
            conn.disconnect()
        }
    }

    private fun parseLocationHeader(ssdpResponse: String): String? {
        return ssdpResponse.lineSequence()
            .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
            ?.substringAfter(":", "")
            ?.trim()
            ?.takeIf { it.startsWith("http", ignoreCase = true) }
    }

    private fun fetchDeviceDescription(location: String): DlnaDevice? {
        val conn = (URL(location).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
        }
        val xmlText = try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xmlText))

        var friendlyName = ""
        var udn = ""
        var currentServiceType = ""
        var currentControlUrl = ""
        var inService = false
        var avTransportControlUrl: String? = null
        var avTransportServiceType = DlnaDevice.AV_TRANSPORT_SERVICE

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "friendlyName" -> if (friendlyName.isBlank()) friendlyName = parser.nextText().trim()
                        "UDN" -> if (udn.isBlank()) udn = parser.nextText().trim()
                        "service" -> {
                            inService = true
                            currentServiceType = ""
                            currentControlUrl = ""
                        }
                        "serviceType" -> if (inService) currentServiceType = parser.nextText().trim()
                        "controlURL" -> if (inService) currentControlUrl = parser.nextText().trim()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "service" && inService) {
                        if (currentServiceType.contains("AVTransport", ignoreCase = true) && currentControlUrl.isNotBlank()) {
                            avTransportControlUrl = currentControlUrl
                            avTransportServiceType = currentServiceType
                        }
                        inService = false
                    }
                }
            }
            eventType = parser.next()
        }

        val rawControl = avTransportControlUrl ?: return null
        val resolvedControl = URL(URL(location), rawControl).toString()
        return DlnaDevice(
            udn = udn,
            friendlyName = friendlyName.ifBlank { URL(location).host },
            location = location,
            controlUrl = resolvedControl,
            serviceType = avTransportServiceType
        )
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }
}
