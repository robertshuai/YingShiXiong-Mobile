package com.lemon.yingshi.tv.di

import okhttp3.Dns
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * 国内直连 DoH/HTTPDNS 解析器：优先使用阿里公共 DNS (223.5.5.5) 与腾讯 DNSPod (119.29.29.29)，
 * 规避运营商 DNS 污染与劫持；对局域网 IP / localhost / 未知异常自动回退到系统 DNS。
 */
object AliDnsResolver : Dns {

    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val TIMEOUT_MS = 3000

    private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val POISONED_PREFIXES = listOf(
        "31.13.", "66.220.", "69.63.", "69.171.", "157.240.", "173.252.",
        "199.59.", "199.16.", "104.244.", "108.160.", "75.126.", "59.24.",
        "46.82.", "93.46.", "243.185.", "37.61.", "159.106.", "78.16.", "8.7.",
        "127.", "0.", "10.", "192.168."
    )

    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    override fun lookup(hostname: String): List<InetAddress> {
        val host = hostname.trim()
        if (host.isEmpty() || isLocalOrIpLiteral(host)) {
            return Dns.SYSTEM.lookup(hostname)
        }

        val now = System.currentTimeMillis()
        cache[host]?.let { cached ->
            if (cached.expiresAtMs > now && cached.addresses.isNotEmpty()) {
                return cached.addresses
            }
        }

        val resolved = resolveViaAliDns(host).ifEmpty { resolveViaDnsPod(host) }
        if (resolved.isNotEmpty()) {
            cache[host] = CacheEntry(resolved, now + CACHE_TTL_MS)
            return resolved
        }

        return Dns.SYSTEM.lookup(hostname)
    }

    private fun isLocalOrIpLiteral(host: String): Boolean {
        if (host.equals("localhost", ignoreCase = true) || host.endsWith(".local", ignoreCase = true)) {
            return true
        }
        if (!host.contains('.')) return true
        if (host.contains(':')) return true
        return IPV4_REGEX.matches(host)
    }

    private fun isValidPublicIp(ip: String): Boolean {
        if (!IPV4_REGEX.matches(ip)) return false
        return POISONED_PREFIXES.none { ip.startsWith(it) }
    }

    private fun resolveViaAliDns(host: String): List<InetAddress> {
        return runCatching {
            val encoded = URLEncoder.encode(host, "UTF-8")
            val conn = (URL("https://223.5.5.5/resolve?name=$encoded&type=A").openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/dns-json")
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val answers = JSONObject(body).optJSONArray("Answer") ?: return emptyList()
                val result = mutableListOf<InetAddress>()
                for (i in 0 until answers.length()) {
                    val item = answers.optJSONObject(i) ?: continue
                    if (item.optInt("type") == 1) {
                        val ip = item.optString("data").trim()
                        if (isValidPublicIp(ip)) {
                            result.add(InetAddress.getByName(ip))
                        }
                    }
                }
                result
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun resolveViaDnsPod(host: String): List<InetAddress> {
        return runCatching {
            val encoded = URLEncoder.encode(host, "UTF-8")
            val conn = (URL("https://119.29.29.29/d?dn=$encoded").openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                if (body.isEmpty()) return emptyList()
                body.split(';')
                    .map { it.trim() }
                    .filter { isValidPublicIp(it) }
                    .map { InetAddress.getByName(it) }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }
}
