package com.graphium.calculator

import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function
import net.objecthunter.exp4j.operator.Operator
import java.math.BigDecimal
import java.math.MathContext

/**
 * Pure Kotlin expression evaluator & smart input engine powered by exp4j,
 * preserving every scientific, formatting, and input behavior of Gcalculator.
 */
object CalculatorEngine {
    const val MINUS = "−"
    const val BINARY_OPERATORS = "+−×÷^"
    val FUNCTION_TOKENS = listOf(
        "asin(", "acos(", "atan(", "sin(", "cos(", "tan(", "log(", "ln(", "√(", "10^(", "e^("
    )

    private val FACTORIAL = object : Operator("!", 1, true, Operator.PRECEDENCE_POWER + 1) {
        override fun apply(vararg args: Double): Double {
            val n = args[0]
            if (n < 0 || n != Math.floor(n) || n > 170) {
                throw ArithmeticException("Factorial needs a whole number from 0 to 170")
            }
            var r = 1.0
            for (i in 2..n.toInt()) r *= i
            return r
        }
    }

    fun operandEndsString(s: String): Boolean {
        val c = s.lastOrNull() ?: return false
        return c.isDigit() || c == '.' || c == ')' || c == '!' || c == 'π' || c == 'e' || c == '%'
    }

    fun currentNumberHasDot(s: String): Boolean {
        var i = s.length - 1
        while (i >= 0 && (s[i].isDigit() || s[i] == '.')) {
            if (s[i] == '.') return true
            i--
        }
        return false
    }

    fun evaluate(display: String, degrees: Boolean): Double {
        var expr = toExp4j(display)
        val open = expr.count { it == '(' } - expr.count { it == ')' }
        if (open > 0) expr += ")".repeat(open)

        val result = ExpressionBuilder(expr)
            .operator(FACTORIAL)
            .functions(trigFunctions(degrees))
            .build()
            .evaluate()
        if (result.isNaN() || result.isInfinite()) throw ArithmeticException("Not a number")
        return result
    }

    fun toExp4j(display: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < display.length) {
            when {
                display.startsWith("ln(", i) -> { sb.append("log("); i += 3 }
                display.startsWith("log(", i) -> { sb.append("log10("); i += 4 }
                else -> {
                    when (val c = display[i]) {
                        '×' -> sb.append('*')
                        '÷' -> sb.append('/')
                        '−' -> sb.append('-')
                        '√' -> sb.append("sqrt")
                        'π' -> sb.append("(pi)")
                        '%' -> sb.append("/100")
                        'e' -> sb.append("(e)")
                        else -> sb.append(c)
                    }
                    i++
                }
            }
        }
        return sb.toString()
    }

    private fun trigFunctions(degrees: Boolean): List<Function> {
        val toRad = if (degrees) Math.PI / 180 else 1.0
        fun fromRad(x: Double) = if (degrees) Math.toDegrees(x) else x
        fun clean(x: Double) = if (Math.abs(x) < 1e-12) 0.0 else x
        return listOf(
            object : Function("sin", 1) {
                override fun apply(vararg args: Double) = clean(Math.sin(args[0] * toRad))
            },
            object : Function("cos", 1) {
                override fun apply(vararg args: Double) = clean(Math.cos(args[0] * toRad))
            },
            object : Function("tan", 1) {
                override fun apply(vararg args: Double): Double {
                    val c = clean(Math.cos(args[0] * toRad))
                    if (c == 0.0) throw ArithmeticException("tan is undefined here")
                    return clean(Math.sin(args[0] * toRad)) / c
                }
            },
            object : Function("asin", 1) {
                override fun apply(vararg args: Double) = fromRad(Math.asin(args[0]))
            },
            object : Function("acos", 1) {
                override fun apply(vararg args: Double) = fromRad(Math.acos(args[0]))
            },
            object : Function("atan", 1) {
                override fun apply(vararg args: Double) = fromRad(Math.atan(args[0]))
            },
        )
    }

    fun format(result: Double): String {
        val bd = BigDecimal(result).round(MathContext(12)).stripTrailingZeros()
        val abs = bd.abs()
        val s = if (abs.signum() != 0 &&
            (abs >= BigDecimal("1e15") || abs < BigDecimal("1e-9"))
        ) {
            bd.toString()
        } else {
            bd.toPlainString()
        }
        return s.replace("-", MINUS)
    }

    fun sanitizePasted(pasted: String): String {
        val clean = StringBuilder()
        for (c in pasted) {
            when {
                c.isDigit() || c == '.' || c == '(' || c == ')' || c == '%' || c == '^' ||
                    c == '+' || c == '×' || c == '÷' || c == MINUS[0] -> clean.append(c)
                c == ',' && !pasted.contains('.') -> clean.append('.')
                c == '-' -> clean.append(MINUS)
                c == '*' -> clean.append('×')
                c == '/' -> clean.append('÷')
            }
        }
        return clean.toString()
    }
}
