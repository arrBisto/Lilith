package com.example.core

import java.util.BitSet

object AdblockBloom {
    private const val BIT_SIZE = 4096
    private val bits = BitSet(BIT_SIZE)

    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "adnxs.com",
        "adsrvr.org",
        "advertising.com",
        "amazon-adsystem.com",
        "criteo.com",
        "outbrain.com",
        "taboola.com",
        "pubmatic.com",
        "rubiconproject.com",
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "amplitude.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "ads.twitter.com",
        "analytics.tiktok.com",
        "popads.net",
        "propellerads.com",
        "moatads.com"
    )

    init {
        blockedHosts.forEach { addHost(it) }
    }

    private fun addHost(host: String) {
        val h1 = hash(host, 17)
        val h2 = hash(host, 31)
        val h3 = hash(host, 53)
        bits.set(h1)
        bits.set(h2)
        bits.set(h3)
    }

    fun shouldBlock(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val startNs = System.nanoTime()
        val normalized = host.lowercase().removePrefix("www.")
        var cursor = normalized
        var blocked = false
        while (cursor.contains('.')) {
            if (mightContain(cursor) && blockedHosts.contains(cursor)) {
                blocked = true
                break
            }
            cursor = cursor.substringAfter('.')
        }
        val elapsedMicros = ((System.nanoTime() - startNs) / 1000L).coerceAtLeast(1L)
        if (blocked) {
            TelemetryState.recordAdblockHit(elapsedMicros)
        }
        return blocked
    }

    private fun mightContain(host: String): Boolean =
        bits.get(hash(host, 17)) && bits.get(hash(host, 31)) && bits.get(hash(host, 53))

    private fun hash(s: String, seed: Int): Int {
        var h = seed
        for (c in s) {
            h = h * 37 + c.code
        }
        return (h and 0x7FFFFFFF) % BIT_SIZE
    }

    fun rulesCount(): Int = blockedHosts.size
}
