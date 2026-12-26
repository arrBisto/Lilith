package com.example.core

import java.security.MessageDigest
import kotlin.math.abs

object MemoryEngine {
    fun computeSimHash64(text: String): Long {
        val weights = IntArray(64)
        val tokens = text.lowercase()
            .split(Regex("[^a-z0-9_]+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return 0L
        for (tok in tokens) {
            val h = fnv1a64(tok)
            for (bit in 0 until 64) {
                if (((h ushr bit) and 1L) == 1L) weights[bit]++ else weights[bit]--
            }
        }
        var out = 0L
        for (bit in 0 until 64) {
            if (weights[bit] >= 0) out = out or (1L shl bit)
        }
        return out
    }

    fun computeSimHashHex(text: String): String = "%016X".format(computeSimHash64(text))

    fun hammingDistance(hexA: String, hexB: String): Int {
        val a = hexA.toULongOrNull(16) ?: 0UL
        val b = hexB.toULongOrNull(16) ?: 0UL
        return (a xor b).countOneBits()
    }

    fun similarityScore(query: String, candidate: String): Double {
        val qTokens = query.lowercase().split(Regex("[^a-z0-9_]+")).filter { it.length >= 2 }.toSet()
        val cTokens = candidate.lowercase().split(Regex("[^a-z0-9_]+")).filter { it.length >= 2 }.toSet()
        if (qTokens.isEmpty() || cTokens.isEmpty()) return 0.0
        val overlap = qTokens.intersect(cTokens).size.toDouble()
        val jaccard = overlap / qTokens.union(cTokens).size.toDouble()
        val hashDist = hammingDistance(computeSimHashHex(query), computeSimHashHex(candidate))
        val hashSim = (64 - hashDist).toDouble() / 64.0
        return (jaccard * 0.65 + hashSim * 0.35).coerceIn(0.0, 1.0)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun synthesizeSkillMarkdown(topic: String, snippets: List<String>): String {
        val cleaned = snippets.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(6)
        val bullets = if (cleaned.isEmpty()) "- No extracted notes yet." else cleaned.joinToString("\n") { "- $it" }
        return "# SKILL: ${topic.uppercase()}\n## Core Rules\n$bullets\n## Fingerprint\nSimHash: `${computeSimHashHex(topic + bullets)}`"
    }

    private fun fnv1a64(s: String): Long {
        var h = -3750763034362895579L
        for (b in s.toByteArray(Charsets.UTF_8)) {
            h = h xor (b.toLong() and 0xFFL)
            h *= 1099511628211L
        }
        return if (h == 0L) abs(s.hashCode().toLong()) else h
    }
}
