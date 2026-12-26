package com.example.core

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object MathsEngine {
    fun eval(expr: String, xValue: Double = 0.0): Double {
        return Parser(expr.replace("x", "($xValue)", ignoreCase = false)).parse()
    }

    fun differentiate(expr: String, x: Double, h: Double = 1e-5): Double {
        val fPlus = eval(expr, x + h)
        val fMinus = eval(expr, x - h)
        return (fPlus - fMinus) / (2.0 * h)
    }

    fun integrateSimpson(expr: String, a: Double, b: Double, steps: Int = 200): Double {
        val n = if (steps % 2 == 0) steps else steps + 1
        val h = (b - a) / n
        var sum = eval(expr, a) + eval(expr, b)
        for (i in 1 until n) {
            val x = a + i * h
            sum += (if (i % 2 == 0) 2.0 else 4.0) * eval(expr, x)
        }
        return sum * h / 3.0
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): String {
        if (abs(a) < 1e-12) {
            if (abs(b) < 1e-12) return if (abs(c) < 1e-12) "Infinite solutions" else "No solution"
            return "x = ${format(-c / b)}"
        }
        val d = b * b - 4.0 * a * c
        return when {
            d > 0 -> {
                val r1 = (-b + sqrt(d)) / (2.0 * a)
                val r2 = (-b - sqrt(d)) / (2.0 * a)
                "x1 = ${format(r1)}\nx2 = ${format(r2)}"
            }
            abs(d) <= 1e-12 -> "x = ${format(-b / (2.0 * a))} (double root)"
            else -> {
                val re = -b / (2.0 * a)
                val im = sqrt(-d) / (2.0 * a)
                "x1 = ${format(re)} + ${format(im)}i\nx2 = ${format(re)} - ${format(im)}i"
            }
        }
    }

    fun escapeVelocity(massKg: Double, radiusM: Double): Double {
        val g = 6.67430e-11
        return sqrt(2.0 * g * massKg / radiusM)
    }

    fun orbitalVelocity(massKg: Double, radiusM: Double, semiMajorM: Double): Double {
        val g = 6.67430e-11
        return sqrt(g * massKg * ((2.0 / radiusM) - (1.0 / semiMajorM)))
    }

    fun convertUnit(value: Double, from: String, to: String): String {
        val toMeters = mapOf("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "mi" to 1609.344, "ft" to 0.3048, "AU" to 1.495978707e11)
        val f = toMeters[from]
        val t = toMeters[to]
        if (f != null && t != null) return "${format(value * f / t)} $to"
        return "Unsupported pair: $from -> $to"
    }

    fun format(v: Double): String =
        if (v.isNaN() || v.isInfinite()) v.toString()
        else if (abs(v) >= 1e6 || (abs(v) > 0 && abs(v) < 1e-4)) "%.6e".format(v)
        else "%.6f".format(v).trimEnd('0').trimEnd('.')

    private class Parser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw IllegalArgumentException("Unexpected: '${ch.toChar()}'")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code || ch == 'e'.code || ch == 'E'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = str.substring(startPos, pos).lowercase()
                if (func == "pi") return Math.PI
                if (func == "e") return Math.E
                x = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(x)
                    "sin" -> sin(x)
                    "cos" -> cos(x)
                    "tan" -> tan(x)
                    "asin" -> asin(x)
                    "acos" -> acos(x)
                    "atan" -> atan(x)
                    "ln" -> ln(x)
                    "log" -> log10(x)
                    "exp" -> exp(x)
                    "abs" -> abs(x)
                    else -> throw IllegalArgumentException("Unknown fn: $func")
                }
            } else {
                throw IllegalArgumentException("Unexpected char: '${ch.toChar()}'")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
