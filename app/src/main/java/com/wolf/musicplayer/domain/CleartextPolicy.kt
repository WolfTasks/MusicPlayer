package com.wolf.musicplayer.domain

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.UnknownHostException

/**
 * Decides whether a server URL may be used. HTTPS is always fine; plain HTTP only to hosts on the
 * local network.
 *
 * Cleartext is permitted platform-wide in `res/xml/network_security_config.xml`, because the
 * network security config can only match exact domains, not IP ranges like 192.168.0.0/16.
 * This policy is the actual restriction: every server URL must pass it before it is stored or
 * requested (API client, ExoPlayer data source, cover art).
 *
 * The decision is made on the URL text only, never via DNS, so a hostname cannot be pointed at a
 * public address to sneak past it. Hostnames therefore only qualify by name: `localhost`,
 * mDNS `*.local` and `*.home.arpa` (RFC 8375).
 */
object CleartextPolicy {
    private val IPV4 = Regex("""^(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3}$""")
    private val LOCAL_SUFFIXES = listOf(".local", ".home.arpa")

    fun isAllowed(url: String): Boolean {
        val uri =
            try {
                URI(url)
            } catch (e: URISyntaxException) {
                return false
            }
        val host = uri.host?.takeIf { it.isNotEmpty() } ?: return false
        return when (uri.scheme?.lowercase()) {
            "https" -> true
            "http" -> isLocalHost(host)
            else -> false
        }
    }

    private fun isLocalHost(rawHost: String): Boolean {
        val host = rawHost.lowercase().removeSuffix(".")
        return when {
            host.startsWith("[") && host.endsWith("]") -> isLocalIpv6Literal(host.substring(1, host.length - 1))
            IPV4.matches(host) -> isLocalIpv4(host.split('.').map { it.toInt() })
            host == "localhost" -> true
            else -> LOCAL_SUFFIXES.any { host.endsWith(it) && host.length > it.length }
        }
    }

    private fun isLocalIpv4(o: List<Int>): Boolean =
        o[0] == 10 ||
            (o[0] == 172 && o[1] in 16..31) ||
            (o[0] == 192 && o[1] == 168) ||
            o[0] == 127 ||
            (o[0] == 169 && o[1] == 254)

    /** [literal] contains ':' so InetAddress parses it as an IPv6 literal and never queries DNS. */
    private fun isLocalIpv6Literal(literal: String): Boolean {
        if (':' !in literal) return false
        val address =
            try {
                InetAddress.getByName(literal)
            } catch (e: UnknownHostException) {
                return false
            }
        val b = address.address.map { it.toInt() and 0xFF }
        // InetAddress returns an Inet4Address for IPv4-mapped literals such as ::ffff:192.168.1.20.
        if (address is Inet4Address) return isLocalIpv4(b)
        if (address !is Inet6Address) return false
        val linkLocal = b[0] == 0xFE && (b[1] and 0xC0) == 0x80 // fe80::/10
        val uniqueLocal = (b[0] and 0xFE) == 0xFC // fc00::/7
        return address.isLoopbackAddress || linkLocal || uniqueLocal
    }
}
