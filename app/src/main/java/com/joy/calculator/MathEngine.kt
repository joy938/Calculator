package com.joy.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.*

object MathEngine {

    fun evaluate(rawExpr: String, useDegrees: Boolean): Double {
        val expr = rawExpr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace(" ", "")
        if (expr.isEmpty()) throw IllegalArgumentException("Empty")

        return Parser(expr, useDegrees).parse()
    }

    fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "ভুল হিসাব"
        if (abs(value) >= 1e12 || (abs(value) > 0 && abs(value) < 1e-9)) {
            return String.format(java.util.Locale.US, "%.6g", value)
        }
        val bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    private class Parser(private val s: String, private val deg: Boolean) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < s.length) s[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < s.length) throw RuntimeException("Unexpected: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                when {
                    eat('*'.code) -> x *= parsePower()
                    eat('/'.code) -> {
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Divide by zero")
                        x /= d
                    }
                    // Implicit multiplication before '(' or letters/pi
                    ch == '('.code || ch == 'π'.code || (ch in 'a'.code..'z'.code) -> {
                        x *= parsePower()
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parsePostfix()
            if (eat('^'.code)) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parsePostfix(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('%'.code) -> x /= 100.0
                    eat('!'.code) -> x = factorial(x)
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            val x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw RuntimeException("Missing )")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = s.substring(startPos, pos).toDouble()
            } else if (eat('π'.code)) {
                x = PI
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val name = s.substring(startPos, pos)
                if (name == "e") {
                    x = E
                } else if (name == "pi") {
                    x = PI
                } else {
                    val arg = if (eat('('.code)) {
                        val v = parseExpression()
                        if (!eat(')'.code)) throw RuntimeException("Missing )")
                        v
                    } else {
                        parseFactor()
                    }
                    x = when (name) {
                        "sqrt" -> if (arg < 0) throw ArithmeticException("Neg sqrt") else sqrt(arg)
                        "sin" -> sin(if (deg) Math.toRadians(arg) else arg)
                        "cos" -> cos(if (deg) Math.toRadians(arg) else arg)
                        "tan" -> tan(if (deg) Math.toRadians(arg) else arg)
                        "log" -> log10(arg)
                        "ln" -> ln(arg)
                        "abs" -> abs(arg)
                        else -> throw RuntimeException("Unknown func: $name")
                    }
                }
            } else {
                throw RuntimeException("Unexpected: ${ch.toChar()}")
            }
            return x
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n > 170 || n != floor(n)) throw ArithmeticException("Invalid factorial")
            var res = 1.0
            for (i in 2..n.toInt()) res *= i
            return res
        }
    }
}
