package com.example.core

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class BinaryReport(
    val fileName: String,
    val sizeBytes: Long,
    val format: String,
    val arch: String,
    val endian: String,
    val entryPointHex: String,
    val sectionCount: Int,
    val notes: List<String>,
    val hexDump: String
)

object BinaryInspector {
    fun inspect(fileName: String, bytes: ByteArray, totalSize: Long = bytes.size.toLong()): BinaryReport {
        val notes = mutableListOf<String>()
        var format = "RAW / UNKNOWN"
        var arch = "N/A"
        var endian = "N/A"
        var entry = "0x0"
        var sections = 0

        if (bytes.size >= 64 &&
            bytes[0] == 0x7F.toByte() &&
            bytes[1] == 'E'.code.toByte() &&
            bytes[2] == 'L'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            val is64 = bytes[4].toInt() == 2
            val isLe = bytes[5].toInt() == 1
            format = if (is64) "ELF64" else "ELF32"
            endian = if (isLe) "Little-Endian" else "Big-Endian"
            val buf = ByteBuffer.wrap(bytes).order(if (isLe) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
            val machine = buf.getShort(18).toInt() and 0xFFFF
            arch = when (machine) {
                183 -> "ARM64 (AArch64)"
                40 -> "ARM32"
                62 -> "x86_64"
                3 -> "x86"
                243 -> "RISC-V"
                else -> "EM_$machine"
            }
            entry = if (is64) "0x%016X".format(buf.getLong(24)) else "0x%08X".format(buf.getInt(24))
            sections = if (is64) buf.getShort(60).toInt() and 0xFFFF else buf.getShort(48).toInt() and 0xFFFF
            notes.add("Valid ELF magic 7F 45 4C 46 detected.")
            notes.add("Type field: ${buf.getShort(16).toInt() and 0xFFFF} (3=DYN/SO, 2=EXEC)")
        } else if (bytes.size >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte()
        ) {
            format = "ZIP / APK Archive"
            arch = "Container"
            endian = "Little-Endian"
            notes.add("PK ZIP header found (APK/JAR/AAR container).")
        } else if (bytes.size >= 24 &&
            bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'G'.code.toByte() &&
            bytes[2] == 'U'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            format = "GGUF v${buf.getInt(4)}"
            arch = "Tensor Bundle"
            endian = "Little-Endian"
            sections = buf.getLong(8).toInt()
            notes.add("KV metadata count: ${buf.getLong(16)}")
        } else if (bytes.size >= 2 && bytes[0] == 'M'.code.toByte() && bytes[1] == 'Z'.code.toByte()) {
            format = "PE / COFF (MZ)"
            arch = "Windows Binary"
            endian = "Little-Endian"
            notes.add("DOS MZ stub detected.")
        } else {
            notes.add("Inspecting first ${bytes.size.coerceAtMost(256)} raw bytes.")
        }

        val dump = buildHexDump(bytes.take(256).toByteArray())
        return BinaryReport(
            fileName = fileName,
            sizeBytes = totalSize,
            format = format,
            arch = arch,
            endian = endian,
            entryPointHex = entry,
            sectionCount = sections,
            notes = notes,
            hexDump = dump
        )
    }

    private fun buildHexDump(data: ByteArray): String {
        val sb = StringBuilder()
        var offset = 0
        while (offset < data.size) {
            sb.append("%04X  ".format(offset))
            val ascii = StringBuilder()
            for (i in 0 until 16) {
                if (offset + i < data.size) {
                    val b = data[offset + i].toInt() and 0xFF
                    sb.append("%02X ".format(b))
                    ascii.append(if (b in 32..126) b.toChar() else '.')
                } else {
                    sb.append("   ")
                }
            }
            sb.append(" |").append(ascii).append("|\n")
            offset += 16
        }
        return sb.toString().trimEnd()
    }
}
