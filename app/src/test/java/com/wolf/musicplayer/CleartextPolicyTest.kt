package com.wolf.musicplayer

import com.wolf.musicplayer.domain.CleartextPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CleartextPolicyTest {
    private fun allowed(url: String) = assertTrue("expected allowed: $url", CleartextPolicy.isAllowed(url))

    private fun rejected(url: String) = assertFalse("expected rejected: $url", CleartextPolicy.isAllowed(url))

    @Test
    fun `https is always allowed`() {
        allowed("https://music.example.com/rest")
        allowed("https://8.8.8.8")
        allowed("HTTPS://Music.Example.com")
    }

    @Test
    fun `http to private IPv4 ranges is allowed`() {
        allowed("http://192.168.1.20")
        allowed("http://192.168.178.5:4533/rest/ping.view")
        allowed("http://10.0.0.5:8096")
        allowed("http://172.16.0.1")
        allowed("http://172.31.255.254")
    }

    @Test
    fun `http to loopback and link-local IPv4 is allowed`() {
        allowed("http://127.0.0.1:4533")
        allowed("http://169.254.10.20")
    }

    @Test
    fun `http to public IPv4 is rejected`() {
        rejected("http://8.8.8.8")
        rejected("http://172.32.0.1") // just outside 172.16.0.0/12
        rejected("http://172.15.255.255")
        rejected("http://100.64.0.1") // carrier-grade NAT is the ISP's network, not the LAN
        rejected("http://192.169.0.1")
    }

    @Test
    fun `http to local IPv6 is allowed`() {
        allowed("http://[::1]:4533")
        allowed("http://[fe80::1]")
        allowed("http://[fd00::12]:8096") // unique local fc00::/7
        allowed("http://[fc12:3456::1]")
    }

    @Test
    fun `http to public IPv6 is rejected`() {
        rejected("http://[2001:4860:4860::8888]")
        rejected("http://[::ffff:8.8.8.8]") // IPv4-mapped public address
    }

    @Test
    fun `http to IPv4-mapped private IPv6 is allowed`() {
        allowed("http://[::ffff:192.168.1.20]")
    }

    @Test
    fun `http to local hostnames is allowed`() {
        allowed("http://localhost:4533")
        allowed("http://nas.local")
        allowed("http://NAS.Local./rest") // case-insensitive, trailing dot
        allowed("http://jellyfin.home.arpa:8096")
    }

    @Test
    fun `http to other hostnames is rejected`() {
        rejected("http://music.example.com")
        rejected("http://local") // bare TLD, not a .local name
        rejected("http://evil-local.com")
        rejected("http://nas.local.evil.com")
        rejected("http://fritz.box") // .box is a public gTLD
    }

    @Test
    fun `ambiguous numeric hosts are rejected instead of resolved`() {
        // Non-dotted-quad forms could be interpreted (or DNS-resolved) differently by different stacks.
        rejected("http://3232235777") // decimal 192.168.1.1
        rejected("http://0xC0A80101")
        rejected("http://192.168.1")
        rejected("http://192.168.001.020")
        rejected("http://256.168.1.1")
    }

    @Test
    fun `other schemes and malformed urls are rejected`() {
        rejected("ftp://192.168.1.20")
        rejected("192.168.1.20")
        rejected("http://")
        rejected("not a url")
        rejected("")
    }
}
