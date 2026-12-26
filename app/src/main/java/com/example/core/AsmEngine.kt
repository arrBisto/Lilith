package com.example.core

data class AsmLineResult(
    val source: String,
    val machineWord: Long,
    val hexLe: String,
    val error: String? = null
)

data class AsmVmState(
    val registers: LongArray = LongArray(8),
    val pc: Int = 0,
    val sp: Long = 0x7FFF_0000L,
    val flags: String = "NZCV=0000",
    val executedInsns: Int = 0,
    val halted: Boolean = false,
    val verifiedDone: Boolean = false,
    val trace: List<String> = emptyList()
)

object AsmEngine {
    const val MAX_INSNS = 10_000

    fun assemble(source: String): List<AsmLineResult> {
        return source.lines()
            .map { it.substringBefore("//").substringBefore(";").trim() }
            .filter { it.isNotEmpty() }
            .map { encodeInstruction(it) }
    }

    private fun encodeInstruction(line: String): AsmLineResult {
        val parts = line.replace(",", " ").trim().split(Regex("\\s+"))
        val op = parts[0].uppercase()
        return runCatching {
            val word: Long = when (op) {
                "NOP" -> 0xD503201FL
                "RET" -> 0xD65F03C0L
                "BRK" -> {
                    val imm = parseImm(parts.getOrNull(1) ?: "#0") and 0xFFFFL
                    0xD4200000L or (imm shl 5)
                }
                "SVC" -> {
                    val imm = parseImm(parts.getOrNull(1) ?: "#0") and 0xFFFFL
                    0xD4000001L or (imm shl 5)
                }
                "MOV" -> {
                    val rd = parseReg(parts[1])
                    val arg2 = parts[2]
                    if (arg2.startsWith("#") || arg2.first().isDigit() || arg2.startsWith("0x", true)) {
                        val imm = parseImm(arg2) and 0xFFFFL
                        0xD2800000L or (imm shl 5) or rd.toLong()
                    } else {
                        val rm = parseReg(arg2)
                        0xAA0003E0L or (rm.toLong() shl 16) or rd.toLong()
                    }
                }
                "ADD" -> {
                    val rd = parseReg(parts[1])
                    val rn = parseReg(parts[2])
                    val arg3 = parts[3]
                    if (arg3.startsWith("#") || arg3.first().isDigit() || arg3.startsWith("0x", true)) {
                        val imm = parseImm(arg3) and 0xFFFL
                        0x91000000L or (imm shl 10) or (rn.toLong() shl 5) or rd.toLong()
                    } else {
                        val rm = parseReg(arg3)
                        0x8B000000L or (rm.toLong() shl 16) or (rn.toLong() shl 5) or rd.toLong()
                    }
                }
                "SUB" -> {
                    val rd = parseReg(parts[1])
                    val rn = parseReg(parts[2])
                    val arg3 = parts[3]
                    if (arg3.startsWith("#") || arg3.first().isDigit() || arg3.startsWith("0x", true)) {
                        val imm = parseImm(arg3) and 0xFFFL
                        0xD1000000L or (imm shl 10) or (rn.toLong() shl 5) or rd.toLong()
                    } else {
                        val rm = parseReg(parts[3])
                        0xCB000000L or (rm.toLong() shl 16) or (rn.toLong() shl 5) or rd.toLong()
                    }
                }
                "MUL" -> {
                    val rd = parseReg(parts[1])
                    val rn = parseReg(parts[2])
                    val rm = parseReg(parts[3])
                    0x9B007C00L or (rm.toLong() shl 16) or (rn.toLong() shl 5) or rd.toLong()
                }
                else -> throw IllegalArgumentException("Unsupported opcode: $op")
            }
            val b0 = (word and 0xFF).toInt()
            val b1 = ((word shr 8) and 0xFF).toInt()
            val b2 = ((word shr 16) and 0xFF).toInt()
            val b3 = ((word shr 24) and 0xFF).toInt()
            AsmLineResult(line, word, "%02X %02X %02X %02X".format(b0, b1, b2, b3))
        }.getOrElse {
            AsmLineResult(line, 0L, "-- -- -- --", it.message ?: "encode error")
        }
    }

    fun emulate(source: String): AsmVmState {
        val lines = source.lines()
            .map { it.substringBefore("//").substringBefore(";").trim() }
            .filter { it.isNotEmpty() }
        val regs = LongArray(8)
        val trace = mutableListOf<String>()
        var pc = 0
        var insns = 0
        var halted = false
        var nFlag = 0
        var zFlag = 0
        var errorSeen = false

        while (pc < lines.size && insns < MAX_INSNS && !halted) {
            val line = lines[pc]
            val parts = line.replace(",", " ").trim().split(Regex("\\s+"))
            val op = parts[0].uppercase()
            insns++
            try {
                when (op) {
                    "NOP" -> {}
                    "RET", "BRK", "SVC" -> halted = true
                    "MOV" -> {
                        val rd = parseReg(parts[1])
                        val v = evalOperand(parts[2], regs)
                        if (rd in 0..7) regs[rd] = v
                    }
                    "ADD" -> {
                        val rd = parseReg(parts[1])
                        val v = evalOperand(parts[2], regs) + evalOperand(parts[3], regs)
                        if (rd in 0..7) regs[rd] = v
                        nFlag = if (v < 0) 1 else 0
                        zFlag = if (v == 0L) 1 else 0
                    }
                    "SUB" -> {
                        val rd = parseReg(parts[1])
                        val v = evalOperand(parts[2], regs) - evalOperand(parts[3], regs)
                        if (rd in 0..7) regs[rd] = v
                        nFlag = if (v < 0) 1 else 0
                        zFlag = if (v == 0L) 1 else 0
                    }
                    "MUL" -> {
                        val rd = parseReg(parts[1])
                        val v = evalOperand(parts[2], regs) * evalOperand(parts[3], regs)
                        if (rd in 0..7) regs[rd] = v
                    }
                    else -> {
                        errorSeen = true
                        halted = true
                    }
                }
                trace.add("PC=0x%04X | %-18s | X0=%d X1=%d".format(pc * 4, line, regs[0], regs[1]))
                pc++
            } catch (e: Exception) {
                trace.add("FAULT @ PC=0x%04X: ${e.message}".format(pc * 4))
                errorSeen = true
                halted = true
            }
        }

        return AsmVmState(
            registers = regs,
            pc = pc * 4,
            flags = "NZCV=$nFlag${zFlag}00",
            executedInsns = insns,
            halted = halted || pc >= lines.size,
            verifiedDone = !errorSeen && insns <= MAX_INSNS,
            trace = trace
        )
    }

    private fun evalOperand(token: String, regs: LongArray): Long =
        if (token.startsWith("#") || token.first().isDigit() || token.startsWith("0x", true) || token.startsWith("-")) {
            parseImm(token)
        } else {
            val r = parseReg(token)
            if (r in 0..7) regs[r] else 0L
        }

    private fun parseReg(token: String): Int {
        val clean = token.trim().uppercase()
        if (clean == "XZR" || clean == "WZR") return 31
        if (clean.startsWith("X") || clean.startsWith("W")) {
            return clean.drop(1).toInt()
        }
        throw IllegalArgumentException("Bad reg: $token")
    }

    private fun parseImm(token: String): Long {
        val clean = token.removePrefix("#").trim()
        return if (clean.startsWith("0x", true)) {
            clean.substring(2).toLong(16)
        } else {
            clean.toLong()
        }
    }
}
