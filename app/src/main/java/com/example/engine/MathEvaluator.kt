package com.example.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.*

sealed interface CalcValue {
    data class IntVal(val value: BigInteger) : CalcValue
    data class DecVal(val value: BigDecimal) : CalcValue
    data class ComplexVal(val real: Double, val imag: Double) : CalcValue
    data class BoolVal(val value: Boolean, val detail: String = "") : CalcValue
    data class SymbolicVal(val expression: String, val note: String) : CalcValue
}

enum class AngleUnit { DEG, RAD }

data class EvalOutput(
    val value: CalcValue,
    val primaryDisplay: String,
    val decimalDisplay: String,
    val isError: Boolean = false,
    val errorMessage: String? = null,
)

class MathEvaluationException(message: String) : IllegalArgumentException(message)

/**
 * Complete expression validator and evaluator supporting:
 * - Arbitrary-precision BigInteger arithmetic in Standard (2-36), Bijective (2-36),
 *   Balanced Ternary, and Modular Base DEL modes.
 * - BigDecimal fractions, scientific functions, complex numbers, logic/comparisons,
 *   number theory functions, and numerical summation/product/calculus.
 */
class MathEvaluator(
    private val converter: BaseConverter = BaseConverter(),
) {
    companion object {
        private val DEC_CONTEXT = MathContext(28, RoundingMode.HALF_UP)
        private const val MAX_FACTORIAL = 2000
        private const val MAX_SUM_STEPS = 10000

        private val UNICODE_FRACTIONS: Map<Char, Pair<Long, Long>> = mapOf(
            '½' to (1L to 2L),
            '⅓' to (1L to 3L),
            '⅔' to (2L to 3L),
            '¼' to (1L to 4L),
            '¾' to (3L to 4L),
            '⅕' to (1L to 5L),
            '⅖' to (2L to 5L),
            '⅗' to (3L to 5L),
            '⅘' to (4L to 5L),
            '⅙' to (1L to 6L),
            '⅚' to (5L to 6L),
            '⅛' to (1L to 8L),
            '⅜' to (3L to 8L),
            '⅝' to (5L to 8L),
            '⅞' to (7L to 8L),
        )

        private val KNOWN_FUNCTIONS = setOf(
            "sin", "cos", "tan", "asin", "acos", "atan",
            "sinh", "cosh", "tanh", "sec", "csc", "cot",
            "log", "ln", "log₂", "log2", "log₁₀", "log10", "logₐ", "loga", "exp",
            "sqrt", "cbrt", "abs", "re", "im", "arg", "conj",
            "gcd", "lcm", "prime", "φ", "phi", "μ", "mu",
            "σ", "Σ", "sum", "π", "Π", "∏", "prod",
            "∫", "int", "d/dx", "ddx", "lim",
            "√", "∛", "∜", "ⁿ√", "nthroot",
        )

        private val SYMBOLIC_MARKERS = setOf(
            '∀', '∃', '∈', '∉', '⊂', '⊃', '⊆', '⊇', '∪', '∩',
            'ℕ', 'ℤ', 'ℚ', 'ℝ', 'ℂ', 'ℵ', '∴', '∵', '∼',
            '∠', '⊥', '∥', '△', '□', '○', '⌀', '∂', '∇', 'Δ',
            '∬', '∭', '∮', '∐', '∝', '∓',
        )
    }

    fun evaluate(
        expression: String,
        activeSystem: NumberSystem = NumberSystem.Decimal,
        angleUnit: AngleUnit = AngleUnit.DEG,
        variables: Map<String, Double> = emptyMap(),
    ): EvalOutput {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) {
            return EvalOutput(
                value = CalcValue.IntVal(BigInteger.ZERO),
                primaryDisplay = converter.formatFromBigInteger(BigInteger.ZERO, activeSystem),
                decimalDisplay = "0",
            )
        }

        // Check balanced parentheses first
        var depth = 0
        for (ch in trimmed) {
            if (ch == '(') depth++
            else if (ch == ')') {
                depth--
                if (depth < 0) {
                    return errorOutput("Unmatched closing parenthesis ')'")
                }
            }
        }
        if (depth != 0) {
            return errorOutput("Unclosed parenthesis '('")
        }

        // Detect purely symbolic notation (set theory, geometry, unbound variables)
        if (containsSymbolicOnlyConstructs(trimmed, activeSystem, variables)) {
            val formatted = trimmed
            return EvalOutput(
                value = CalcValue.SymbolicVal(formatted, "Symbolic mathematical expression"),
                primaryDisplay = formatted,
                decimalDisplay = "Symbolic notation (valid syntax)",
            )
        }

        return try {
            val tokens = tokenize(trimmed, activeSystem)
            val parser = Parser(tokens, activeSystem, angleUnit, variables)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                throw MathEvaluationException("Unexpected token near '${parser.peek().raw}'")
            }
            formatResult(result, activeSystem)
        } catch (e: MathEvaluationException) {
            errorOutput(e.message ?: "Invalid expression")
        } catch (e: ArithmeticException) {
            errorOutput(e.message ?: "Arithmetic error")
        } catch (e: IllegalArgumentException) {
            errorOutput(e.message ?: "Invalid input")
        } catch (e: Exception) {
            errorOutput("Could not evaluate expression")
        }
    }

    private fun errorOutput(msg: String): EvalOutput = EvalOutput(
        value = CalcValue.SymbolicVal("", msg),
        primaryDisplay = "Error",
        decimalDisplay = msg,
        isError = true,
        errorMessage = msg,
    )

    private fun containsSymbolicOnlyConstructs(
        expr: String,
        activeSystem: NumberSystem,
        variables: Map<String, Double>,
    ): Boolean {
        if (expr.any { it in SYMBOLIC_MARKERS }) return true
        // Unbound algebraic variables x, y, z, a, b, c when NOT part of a function name or base digit
        val tokens = try {
            tokenize(expr, activeSystem)
        } catch (_: Exception) {
            return false
        }
        val unboundVars = setOf("x", "y", "z", "a", "b", "c", "k", "n")
        // Note: inside Σ(...), Π(...), ∫(...), d/dx(...), lim(...), k/x/n are bound!
        val hasBinder = tokens.any {
            it is Token.Ident && it.lower in setOf("σ", "Σ", "π", "Π", "∏", "sum", "prod", "∫", "int", "d/dx", "ddx", "lim")
        }
        if (hasBinder) return false
        return tokens.any { tok ->
            tok is Token.Ident && tok.lower in unboundVars && !variables.containsKey(tok.lower)
        }
    }

    private fun formatResult(value: CalcValue, system: NumberSystem): EvalOutput {
        return when (value) {
            is CalcValue.IntVal -> {
                val baseFormatted = converter.formatFromBigInteger(value.value, system)
                EvalOutput(
                    value = value,
                    primaryDisplay = baseFormatted,
                    decimalDisplay = value.value.toString(10),
                )
            }
            is CalcValue.DecVal -> {
                val stripped = value.value.stripTrailingZeros()
                if (stripped.scale() <= 0) {
                    val asInt = stripped.toBigInteger()
                    val baseFormatted = converter.formatFromBigInteger(asInt, system)
                    EvalOutput(
                        value = CalcValue.IntVal(asInt),
                        primaryDisplay = baseFormatted,
                        decimalDisplay = asInt.toString(10),
                    )
                } else {
                    val baseFormatted = converter.formatFromDecimal(stripped, system)
                    val decStr = stripped.toPlainString().let { s ->
                        if (s.length > 22 && s.contains('.')) {
                            stripped.setScale(12, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                        } else s
                    }
                    EvalOutput(
                        value = CalcValue.DecVal(stripped),
                        primaryDisplay = baseFormatted,
                        decimalDisplay = decStr,
                    )
                }
            }
            is CalcValue.ComplexVal -> {
                val formatted = formatComplex(value.real, value.imag)
                EvalOutput(
                    value = value,
                    primaryDisplay = formatted,
                    decimalDisplay = formatted,
                )
            }
            is CalcValue.BoolVal -> {
                val label = if (value.value) "True (1)" else "False (0)"
                EvalOutput(
                    value = value,
                    primaryDisplay = label,
                    decimalDisplay = if (value.detail.isNotEmpty()) value.detail else label,
                )
            }
            is CalcValue.SymbolicVal -> {
                EvalOutput(
                    value = value,
                    primaryDisplay = value.expression,
                    decimalDisplay = value.note,
                )
            }
        }
    }

    private fun formatComplex(real: Double, imag: Double): String {
        val r = if (abs(real) < 1e-12) 0.0 else real
        val im = if (abs(imag) < 1e-12) 0.0 else imag
        if (im == 0.0) return formatDoubleClean(r)
        if (r == 0.0) {
            return when (im) {
                1.0 -> "i"
                -1.0 -> "-i"
                else -> "${formatDoubleClean(im)}i"
            }
        }
        val sign = if (im >= 0) " + " else " − "
        val absIm = abs(im)
        val imStr = if (absIm == 1.0) "i" else "${formatDoubleClean(absIm)}i"
        return "${formatDoubleClean(r)}$sign$imStr"
    }

    private fun formatDoubleClean(d: Double): String {
        if (d.isInfinite()) return if (d > 0) "∞" else "-∞"
        if (d.isNaN()) return "NaN"
        val rounded = BigDecimal.valueOf(d).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        return rounded.toPlainString()
    }

    // --- Tokenizer ---

    sealed interface Token {
        val raw: String

        data class NumberLit(override val raw: String) : Token
        data class FractionLit(override val raw: String, val num: Long, val den: Long) : Token
        data class Ident(override val raw: String) : Token {
            val lower: String = raw.lowercase()
        }
        data class Op(override val raw: String) : Token
        data class LParen(override val raw: String = "(") : Token
        data class RParen(override val raw: String = ")") : Token
        data class Comma(override val raw: String = ",") : Token
    }

    private fun tokenize(input: String, activeSystem: NumberSystem): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }

            // Multi-char operators & functions
            if (input.startsWith("d/dx", i, ignoreCase = true)) {
                tokens.add(Token.Ident("d/dx"))
                i += 4
                continue
            }
            if (input.startsWith("ⁿ√", i)) {
                tokens.add(Token.Ident("ⁿ√"))
                i += 2
                continue
            }
            if (input.startsWith("⁻¹", i)) {
                tokens.add(Token.Op("⁻¹"))
                i += 2
                continue
            }
            if (input.startsWith("log₂", i)) {
                tokens.add(Token.Ident("log₂"))
                i += 4
                continue
            }
            if (input.startsWith("log₁₀", i)) {
                tokens.add(Token.Ident("log₁₀"))
                i += 5
                continue
            }
            if (input.startsWith("logₐ", i)) {
                tokens.add(Token.Ident("logₐ"))
                i += 4
                continue
            }

            // Unicode fraction
            UNICODE_FRACTIONS[ch]?.let { (num, den) ->
                tokens.add(Token.FractionLit(ch.toString(), num, den))
                i++
                continue
            }

            // Single-char parens & comma
            when (ch) {
                '(' -> {
                    tokens.add(Token.LParen())
                    i++
                    continue
                }
                ')' -> {
                    tokens.add(Token.RParen())
                    i++
                    continue
                }
                ',' -> {
                    tokens.add(Token.Comma())
                    i++
                    continue
                }
            }

            // Single-char or two-char symbolic operators
            if (ch in setOf(
                    '+', '-', '−', '*', '×', '/', '÷', '⁄', '%', '^', '!',
                    '²', '³', '⁴', '°', '√', '∛', '∜', '∞', '∅',
                    '=', '≠', '≈', '<', '>', '≤', '≥', '≡',
                    '¬', '∧', '∨', '⊕', '⇒', '⇔', '±',
                )
            ) {
                // Check two-char <=, >=, !=
                if (i + 1 < n) {
                    val two = input.substring(i, i + 2)
                    if (two == "<=" || two == ">=" || two == "!=") {
                        val mapped = when (two) {
                            "<=" -> "≤"
                            ">=" -> "≥"
                            else -> "≠"
                        }
                        tokens.add(Token.Op(mapped))
                        i += 2
                        continue
                    }
                }
                if (ch == '√' || ch == '∛' || ch == '∜') {
                    tokens.add(Token.Ident(ch.toString()))
                } else if (ch == '∞' || ch == '∅') {
                    tokens.add(Token.Ident(ch.toString()))
                } else {
                    tokens.add(Token.Op(ch.toString()))
                }
                i++
                continue
            }

            // Base DEL delimiter-aware numbers or Standard/Bijective/BalancedTernary literals
            if (isDigitStartForSystem(ch, activeSystem, input, i)) {
                val start = i
                var seenDot = false
                while (i < n) {
                    val c = input[i]
                    if (c == '.' && !seenDot) {
                        seenDot = true
                        i++
                    } else if (isDigitCharForSystem(c, activeSystem) ||
                        (activeSystem is NumberSystem.BaseDel && c == converter.baseDelCodec.spec.delimiter)
                    ) {
                        i++
                    } else {
                        break
                    }
                }
                val literal = input.substring(start, i)
                // If this literal is immediately followed by '(' and matches a known function (e.g., abs(3) in base 36!)
                if (i < n && input[i] == '(' && literal.lowercase() in KNOWN_FUNCTIONS) {
                    tokens.add(Token.Ident(literal))
                } else if (literal.equals("mod", ignoreCase = true) && activeSystem is NumberSystem.Standard && activeSystem.base >= 25) {
                    tokens.add(Token.Op("mod"))
                } else {
                    tokens.add(Token.NumberLit(literal))
                }
                continue
            }

            // Identifier (function name, constant, or algebraic letter)
            if (ch.isLetter() || ch in setOf('π', 'τ', 'φ', 'μ', 'Σ', 'Π', '∏', '∫')) {
                val start = i
                i++
                while (i < n && (input[i].isLetterOrDigit() || input[i] == '_')) {
                    i++
                }
                val ident = input.substring(start, i)
                if (ident.equals("mod", ignoreCase = true)) {
                    tokens.add(Token.Op("mod"))
                } else {
                    tokens.add(Token.Ident(ident))
                }
                continue
            }

            throw MathEvaluationException("Unsupported character '$ch'")
        }

        return insertImplicitMultiplication(tokens)
    }

    private fun isDigitStartForSystem(
        ch: Char,
        system: NumberSystem,
        fullInput: String,
        index: Int,
    ): Boolean {
        if (ch == '.') return index + 1 < fullInput.length && isDigitCharForSystem(fullInput[index + 1], system)
        if (ch in '0'..'9') {
            if (system is NumberSystem.Bijective && ch == '0') {
                throw MathEvaluationException("Digit '0' is invalid in Bijective Base ${system.base}")
            }
            return true
        }
        // Check if this letter begins a known function call like "abs(", "cos(", "sin(", "exp(", "mod "
        val remaining = fullInput.substring(index)
        for (fn in KNOWN_FUNCTIONS) {
            if (remaining.startsWith("$fn(", ignoreCase = true)) return false
        }
        if (remaining.startsWith("mod", ignoreCase = true) &&
            (remaining.length == 3 || !remaining[3].isLetterOrDigit())
        ) {
            return false
        }
        // In Balanced Ternary, 'T' is a digit (-1), unless followed by '(' or letters like 'tan('
        if (system is NumberSystem.BalancedTernary) {
            return ch.uppercaseChar() == 'T' &&
                (index + 1 >= fullInput.length || !fullInput[index + 1].isLetter())
        }
        // In Standard bases > 10 or Bijective bases >= 10, A..Z or @ can be digits
        if (system is NumberSystem.Standard && system.base > 10 && ch.uppercaseChar() in 'A'..'Z') {
            val digitVal = ch.uppercaseChar() - 'A' + 10
            if (digitVal < system.base) {
                // Keep lowercase 'e' as Euler constant unless surrounded by other digits or base > 14 and uppercase 'E'
                if (ch == 'e' && system.base <= 14) return false
                if (ch == 'e' && (index == 0 || !isDigitCharForSystem(fullInput[index - 1], system))) {
                    // Standalone lowercase 'e' -> treat as constant e unless next char is a hex digit
                    val nextIsDigit = index + 1 < fullInput.length && isDigitCharForSystem(fullInput[index + 1], system)
                    if (!nextIsDigit) return false
                }
                if (ch == 'i' && (index == 0 || !isDigitCharForSystem(fullInput[index - 1], system))) {
                    val nextIsDigit = index + 1 < fullInput.length && isDigitCharForSystem(fullInput[index + 1], system)
                    if (!nextIsDigit) return false
                }
                return true
            }
        }
        if (system is NumberSystem.Bijective && system.base >= 10) {
            if (ch == BaseConverter.BIJECTIVE_36_CHAR && system.base == 36) return true
            if (ch.uppercaseChar() in 'A'..'Z') {
                val digitVal = ch.uppercaseChar() - 'A' + 10
                if (digitVal <= system.base) {
                    if ((ch == 'e' || ch == 'i') &&
                        (index == 0 || !isDigitCharForSystem(fullInput[index - 1], system))
                    ) {
                        val nextIsDigit = index + 1 < fullInput.length && isDigitCharForSystem(fullInput[index + 1], system)
                        if (!nextIsDigit) return false
                    }
                    return true
                }
            }
        }
        return false
    }

    private fun isDigitCharForSystem(ch: Char, system: NumberSystem): Boolean {
        return when (system) {
            is NumberSystem.Standard -> {
                val u = ch.uppercaseChar()
                val v = when (u) {
                    in '0'..'9' -> u - '0'
                    in 'A'..'Z' -> u - 'A' + 10
                    else -> Int.MAX_VALUE
                }
                v < system.base
            }
            is NumberSystem.Bijective -> {
                if (ch == '0') return false
                val u = ch.uppercaseChar()
                val v = when (u) {
                    in '1'..'9' -> u - '0'
                    in 'A'..'Z' -> u - 'A' + 10
                    BaseConverter.BIJECTIVE_36_CHAR -> 36
                    else -> Int.MAX_VALUE
                }
                v <= system.base
            }
            NumberSystem.BalancedTernary -> ch.uppercaseChar() in setOf('T', '0', '1')
            NumberSystem.BaseDel -> {
                val u = ch.uppercaseChar()
                val v = when (u) {
                    in '0'..'9' -> u - '0'
                    in 'A'..'Z' -> u - 'A' + 10
                    else -> Int.MAX_VALUE
                }
                v < converter.baseDelCodec.spec.radix
            }
        }
    }

    private fun insertImplicitMultiplication(rawTokens: List<Token>): List<Token> {
        if (rawTokens.isEmpty()) return rawTokens
        val out = mutableListOf<Token>()
        for (idx in rawTokens.indices) {
            val curr = rawTokens[idx]
            if (idx > 0) {
                val prev = out.last()
                val prevIsValueEnd = prev is Token.NumberLit ||
                    prev is Token.FractionLit ||
                    prev is Token.RParen ||
                    (prev is Token.Op && prev.raw in setOf("!", "²", "³", "⁴", "⁻¹", "%", "°")) ||
                    (prev is Token.Ident && prev.lower !in KNOWN_FUNCTIONS)
                val currIsValueStart = curr is Token.NumberLit ||
                    curr is Token.FractionLit ||
                    curr is Token.LParen ||
                    curr is Token.Ident
                if (prevIsValueEnd && currIsValueStart) {
                    out.add(Token.Op("×"))
                }
            }
            out.add(curr)
        }
        return out
    }

    // --- Recursive-Descent Parser & Evaluator ---

    private inner class Parser(
        private val tokens: List<Token>,
        private val activeSystem: NumberSystem,
        private val angleUnit: AngleUnit,
        private val variables: Map<String, Double>,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        fun peek(): Token = tokens[pos]
        private fun advance(): Token = tokens[pos++]
        private fun matchOp(vararg ops: String): String? {
            if (isAtEnd()) return null
            val t = peek()
            if (t is Token.Op && t.raw in ops) {
                advance()
                return t.raw
            }
            return null
        }

        fun parseExpression(): CalcValue = parseEquivalence()

        private fun parseEquivalence(): CalcValue {
            var left = parseImplication()
            while (true) {
                val op = matchOp("⇔", "=") ?: break
                val right = parseImplication()
                left = if (op == "⇔") {
                    CalcValue.BoolVal(toBoolean(left) == toBoolean(right), "Biconditional")
                } else {
                    val eq = areEqual(left, right)
                    CalcValue.BoolVal(eq, if (eq) "Equal" else "Not equal")
                }
            }
            return left
        }

        private fun parseImplication(): CalcValue {
            var left = parseLogicalOr()
            while (matchOp("⇒") != null) {
                val right = parseLogicalOr()
                left = CalcValue.BoolVal(!toBoolean(left) || toBoolean(right), "Implication")
            }
            return left
        }

        private fun parseLogicalOr(): CalcValue {
            var left = parseLogicalXor()
            while (matchOp("∨") != null) {
                val right = parseLogicalXor()
                left = CalcValue.BoolVal(toBoolean(left) || toBoolean(right), "Logical OR")
            }
            return left
        }

        private fun parseLogicalXor(): CalcValue {
            var left = parseLogicalAnd()
            while (matchOp("⊕") != null) {
                val right = parseLogicalAnd()
                left = CalcValue.BoolVal(toBoolean(left) xor toBoolean(right), "Logical XOR")
            }
            return left
        }

        private fun parseLogicalAnd(): CalcValue {
            var left = parseComparison()
            while (matchOp("∧") != null) {
                val right = parseComparison()
                left = CalcValue.BoolVal(toBoolean(left) && toBoolean(right), "Logical AND")
            }
            return left
        }

        private fun parseComparison(): CalcValue {
            var left = parseAddSub()
            while (true) {
                val op = matchOp("≠", "≈", "<", ">", "≤", "≥", "≡") ?: break
                val right = parseAddSub()
                val res = when (op) {
                    "≠" -> !areEqual(left, right)
                    "≈" -> abs(toDouble(left) - toDouble(right)) < 1e-6
                    "<" -> toDouble(left) < toDouble(right)
                    ">" -> toDouble(left) > toDouble(right)
                    "≤" -> toDouble(left) <= toDouble(right)
                    "≥" -> toDouble(left) >= toDouble(right)
                    "≡" -> areEqual(left, right)
                    else -> false
                }
                left = CalcValue.BoolVal(res, "Comparison '$op'")
            }
            return left
        }

        private fun parseAddSub(): CalcValue {
            var left = parseMulDiv()
            while (true) {
                val op = matchOp("+", "-", "−") ?: break
                val right = parseMulDiv()
                left = if (op == "+") add(left, right) else sub(left, right)
            }
            return left
        }

        private fun parseMulDiv(): CalcValue {
            var left = parseUnary()
            while (true) {
                val op = matchOp("*", "×", "/", "÷", "⁄", "mod") ?: break
                val right = parseUnary()
                left = when (op) {
                    "*", "×" -> mul(left, right)
                    "/", "÷", "⁄" -> div(left, right)
                    "mod" -> mod(left, right)
                    else -> left
                }
            }
            return left
        }

        private fun parseUnary(): CalcValue {
            val op = matchOp("+", "-", "−", "±", "¬")
            if (op != null) {
                val operand = parseUnary()
                return when (op) {
                    "+", "±" -> operand
                    "-", "−" -> negate(operand)
                    "¬" -> CalcValue.BoolVal(!toBoolean(operand), "Logical NOT")
                    else -> operand
                }
            }
            return parsePower()
        }

        private fun parsePower(): CalcValue {
            val base = parsePostfix()
            if (matchOp("^") != null) {
                val exp = parseUnary()
                return pow(base, exp)
            }
            return base
        }

        private fun parsePostfix(): CalcValue {
            var value = parsePrimary()
            while (!isAtEnd()) {
                val op = matchOp("!", "²", "³", "⁴", "⁻¹", "%", "°") ?: break
                value = when (op) {
                    "!" -> factorial(value)
                    "²" -> pow(value, CalcValue.IntVal(BigInteger.valueOf(2)))
                    "³" -> pow(value, CalcValue.IntVal(BigInteger.valueOf(3)))
                    "⁴" -> pow(value, CalcValue.IntVal(BigInteger.valueOf(4)))
                    "⁻¹" -> div(CalcValue.IntVal(BigInteger.ONE), value)
                    "%" -> div(value, CalcValue.IntVal(BigInteger.valueOf(100)))
                    "°" -> mul(value, CalcValue.DecVal(BigDecimal.valueOf(PI / 180.0)))
                    else -> value
                }
            }
            return value
        }

        private fun parsePrimary(): CalcValue {
            if (isAtEnd()) throw MathEvaluationException("Unexpected end of expression")
            val tok = advance()
            return when (tok) {
                is Token.NumberLit -> parseNumberLiteral(tok.raw)
                is Token.FractionLit -> {
                    val bd = BigDecimal.valueOf(tok.num).divide(BigDecimal.valueOf(tok.den), DEC_CONTEXT)
                    CalcValue.DecVal(bd)
                }
                is Token.LParen -> {
                    val inner = parseExpression()
                    if (isAtEnd() || peek() !is Token.RParen) {
                        throw MathEvaluationException("Missing closing ')'")
                    }
                    advance()
                    inner
                }
                is Token.Ident -> parseIdentifierOrFunction(tok)
                else -> throw MathEvaluationException("Unexpected '${tok.raw}'")
            }
        }

        private fun parseNumberLiteral(raw: String): CalcValue {
            return if (!raw.contains('.') &&
                (activeSystem !is NumberSystem.BaseDel || !raw.contains('.'))
            ) {
                val bi = converter.parseToBigInteger(raw, activeSystem)
                CalcValue.IntVal(bi)
            } else {
                val bd = converter.parseToDecimal(raw, activeSystem)
                CalcValue.DecVal(bd)
            }
        }

        private fun parseIdentifierOrFunction(ident: Token.Ident): CalcValue {
            val name = ident.lower
            // Check function call with '('
            if (!isAtEnd() && peek() is Token.LParen) {
                // Special binders that receive raw sub-expression tokens
                if (ident.raw in setOf("Σ", "Π", "∏") || name in setOf("sum", "prod", "∫", "int", "d/dx", "ddx", "lim")) {
                    return evaluateBinderFunction(if (ident.raw in setOf("Σ", "Π", "∏")) ident.raw else name)
                }
                advance() // consume '('
                val args = mutableListOf<CalcValue>()
                if (!isAtEnd() && peek() !is Token.RParen) {
                    args.add(parseExpression())
                    while (!isAtEnd() && peek() is Token.Comma) {
                        advance()
                        args.add(parseExpression())
                    }
                }
                if (isAtEnd() || peek() !is Token.RParen) {
                    throw MathEvaluationException("Missing ')' after $name(")
                }
                advance()
                return invokeFunction(name, args)
            }

            // Prefix root symbols without parens (e.g. √9)
            if (name in setOf("√", "∛", "∜")) {
                val arg = parseUnary()
                return invokeFunction(name, listOf(arg))
            }

            // Constants & variables
            return when (name) {
                "π", "pi" -> CalcValue.DecVal(BigDecimal.valueOf(PI))
                "τ", "tau" -> CalcValue.DecVal(BigDecimal.valueOf(2.0 * PI))
                "e" -> CalcValue.DecVal(BigDecimal.valueOf(E))
                "i" -> CalcValue.ComplexVal(0.0, 1.0)
                "∞", "inf", "infinity" -> CalcValue.DecVal(BigDecimal.valueOf(1e300))
                "∅", "empty" -> CalcValue.IntVal(BigInteger.ZERO)
                else -> {
                    val v = variables[name]
                        ?: throw MathEvaluationException("Unknown symbol or unbound variable '${ident.raw}'")
                    if (v % 1.0 == 0.0 && abs(v) < 1e15) {
                        CalcValue.IntVal(BigInteger.valueOf(v.toLong()))
                    } else {
                        CalcValue.DecVal(BigDecimal.valueOf(v))
                    }
                }
            }
        }

        private fun evaluateBinderFunction(name: String): CalcValue {
            advance() // consume '('
            val rawArgs = splitRawArguments()
            return when (name) {
                "σ", "Σ", "sum" -> {
                    if (rawArgs.size != 3) throw MathEvaluationException("Σ requires 3 arguments: Σ(start, end, expr)")
                    val start = evalSubDouble(rawArgs[0]).roundToInt()
                    val end = evalSubDouble(rawArgs[1]).roundToInt()
                    if (abs(end - start) > MAX_SUM_STEPS) throw MathEvaluationException("Summation range exceeds $MAX_SUM_STEPS steps")
                    var sum = 0.0
                    val step = if (start <= end) 1 else -1
                    var k = start
                    while (if (step > 0) k <= end else k >= end) {
                        val vars = variables + mapOf("k" to k.toDouble(), "x" to k.toDouble(), "n" to k.toDouble())
                        sum += evalSubDouble(rawArgs[2], vars)
                        k += step
                    }
                    doubleToCalcValue(sum)
                }
                "π", "Π", "∏", "prod" -> {
                    if (rawArgs.size != 3) throw MathEvaluationException("∏ requires 3 arguments: ∏(start, end, expr)")
                    val start = evalSubDouble(rawArgs[0]).roundToInt()
                    val end = evalSubDouble(rawArgs[1]).roundToInt()
                    if (abs(end - start) > MAX_SUM_STEPS) throw MathEvaluationException("Product range exceeds $MAX_SUM_STEPS steps")
                    var prod = 1.0
                    val step = if (start <= end) 1 else -1
                    var k = start
                    while (if (step > 0) k <= end else k >= end) {
                        val vars = variables + mapOf("k" to k.toDouble(), "x" to k.toDouble(), "n" to k.toDouble())
                        prod *= evalSubDouble(rawArgs[2], vars)
                        k += step
                    }
                    doubleToCalcValue(prod)
                }
                "d/dx", "ddx" -> {
                    if (rawArgs.size != 2) throw MathEvaluationException("d/dx requires 2 arguments: d/dx(expr, x0)")
                    val x0 = evalSubDouble(rawArgs[1])
                    val h = 1e-5
                    val fPlus = evalSubDouble(rawArgs[0], variables + mapOf("x" to (x0 + h)))
                    val fMinus = evalSubDouble(rawArgs[0], variables + mapOf("x" to (x0 - h)))
                    doubleToCalcValue((fPlus - fMinus) / (2.0 * h))
                }
                "∫", "int" -> {
                    if (rawArgs.size != 3) throw MathEvaluationException("∫ requires 3 arguments: ∫(a, b, expr)")
                    val a = evalSubDouble(rawArgs[0])
                    val b = evalSubDouble(rawArgs[1])
                    val nSteps = 200
                    val h = (b - a) / nSteps
                    var sum = evalSubDouble(rawArgs[2], variables + mapOf("x" to a)) +
                        evalSubDouble(rawArgs[2], variables + mapOf("x" to b))
                    for (idx in 1 until nSteps) {
                        val x = a + idx * h
                        val coeff = if (idx % 2 == 0) 2.0 else 4.0
                        sum += coeff * evalSubDouble(rawArgs[2], variables + mapOf("x" to x))
                    }
                    doubleToCalcValue(sum * h / 3.0)
                }
                "lim" -> {
                    if (rawArgs.size != 2) throw MathEvaluationException("lim requires 2 arguments: lim(expr, x0)")
                    val x0 = evalSubDouble(rawArgs[1])
                    val eps = 1e-6
                    val left = evalSubDouble(rawArgs[0], variables + mapOf("x" to (x0 - eps)))
                    val right = evalSubDouble(rawArgs[0], variables + mapOf("x" to (x0 + eps)))
                    if (abs(left - right) > 1e-2) {
                        throw MathEvaluationException("Limit may not exist at $x0 (left=$left, right=$right)")
                    }
                    doubleToCalcValue((left + right) / 2.0)
                }
                else -> throw MathEvaluationException("Unknown binder '$name'")
            }
        }

        private fun splitRawArguments(): List<List<Token>> {
            val args = mutableListOf<List<Token>>()
            var current = mutableListOf<Token>()
            var depth = 0
            while (!isAtEnd()) {
                val t = advance()
                when {
                    t is Token.LParen -> {
                        depth++
                        current.add(t)
                    }
                    t is Token.RParen && depth == 0 -> {
                        if (current.isNotEmpty()) args.add(current)
                        return args
                    }
                    t is Token.RParen -> {
                        depth--
                        current.add(t)
                    }
                    t is Token.Comma && depth == 0 -> {
                        args.add(current)
                        current = mutableListOf()
                    }
                    else -> current.add(t)
                }
            }
            throw MathEvaluationException("Unclosed '(' in function arguments")
        }

        private fun evalSubDouble(
            subTokens: List<Token>,
            vars: Map<String, Double> = variables,
        ): Double {
            val subParser = Parser(subTokens, activeSystem, angleUnit, vars)
            val v = subParser.parseExpression()
            if (!subParser.isAtEnd()) {
                throw MathEvaluationException("Unexpected token '${subParser.peek().raw}'")
            }
            return toDouble(v)
        }

        private fun invokeFunction(name: String, args: List<CalcValue>): CalcValue {
            fun requireCount(expected: Int) {
                if (args.size != expected) {
                    throw MathEvaluationException("Function $name requires $expected argument(s)")
                }
            }
            return when (name) {
                "sin" -> {
                    requireCount(1)
                    val x = toAngleRad(toDouble(args[0]))
                    doubleToCalcValue(sin(x))
                }
                "cos" -> {
                    requireCount(1)
                    val x = toAngleRad(toDouble(args[0]))
                    doubleToCalcValue(cos(x))
                }
                "tan" -> {
                    requireCount(1)
                    val x = toAngleRad(toDouble(args[0]))
                    val c = cos(x)
                    if (abs(c) < 1e-12) throw MathEvaluationException("tan undefined at odd multiples of 90°")
                    doubleToCalcValue(tan(x))
                }
                "sec" -> {
                    requireCount(1)
                    val c = cos(toAngleRad(toDouble(args[0])))
                    if (abs(c) < 1e-12) throw MathEvaluationException("sec undefined where cos(x) = 0")
                    doubleToCalcValue(1.0 / c)
                }
                "csc" -> {
                    requireCount(1)
                    val s = sin(toAngleRad(toDouble(args[0])))
                    if (abs(s) < 1e-12) throw MathEvaluationException("csc undefined where sin(x) = 0")
                    doubleToCalcValue(1.0 / s)
                }
                "cot" -> {
                    requireCount(1)
                    val t = tan(toAngleRad(toDouble(args[0])))
                    if (abs(t) < 1e-12) throw MathEvaluationException("cot undefined where tan(x) = 0")
                    doubleToCalcValue(1.0 / t)
                }
                "asin" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v < -1.0 || v > 1.0) throw MathEvaluationException("asin domain is [-1, 1]")
                    doubleToCalcValue(fromAngleRad(asin(v)))
                }
                "acos" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v < -1.0 || v > 1.0) throw MathEvaluationException("acos domain is [-1, 1]")
                    doubleToCalcValue(fromAngleRad(acos(v)))
                }
                "atan" -> {
                    requireCount(1)
                    doubleToCalcValue(fromAngleRad(atan(toDouble(args[0]))))
                }
                "sinh" -> {
                    requireCount(1)
                    doubleToCalcValue(sinh(toDouble(args[0])))
                }
                "cosh" -> {
                    requireCount(1)
                    doubleToCalcValue(cosh(toDouble(args[0])))
                }
                "tanh" -> {
                    requireCount(1)
                    doubleToCalcValue(tanh(toDouble(args[0])))
                }
                "log", "log₁₀", "log10" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v <= 0.0) throw MathEvaluationException("Logarithm requires positive input")
                    doubleToCalcValue(log10(v))
                }
                "ln" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v <= 0.0) throw MathEvaluationException("ln requires positive input")
                    doubleToCalcValue(ln(v))
                }
                "log₂", "log2" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v <= 0.0) throw MathEvaluationException("log₂ requires positive input")
                    doubleToCalcValue(log2(v))
                }
                "logₐ", "loga" -> {
                    requireCount(2)
                    val base = toDouble(args[0])
                    val x = toDouble(args[1])
                    if (base <= 0.0 || base == 1.0) throw MathEvaluationException("Log base must be > 0 and ≠ 1")
                    if (x <= 0.0) throw MathEvaluationException("Logarithm input must be > 0")
                    doubleToCalcValue(ln(x) / ln(base))
                }
                "exp" -> {
                    requireCount(1)
                    doubleToCalcValue(exp(toDouble(args[0])))
                }
                "√", "sqrt" -> {
                    requireCount(1)
                    val arg = args[0]
                    if (arg is CalcValue.ComplexVal) {
                        val r = hypot(arg.real, arg.imag)
                        val theta = atan2(arg.imag, arg.real) / 2.0
                        val mag = sqrt(r)
                        CalcValue.ComplexVal(mag * cos(theta), mag * sin(theta))
                    } else {
                        val v = toDouble(arg)
                        if (v < 0.0) {
                            CalcValue.ComplexVal(0.0, sqrt(-v))
                        } else {
                            doubleToCalcValue(sqrt(v))
                        }
                    }
                }
                "∛", "cbrt" -> {
                    requireCount(1)
                    doubleToCalcValue(cbrt(toDouble(args[0])))
                }
                "∜" -> {
                    requireCount(1)
                    val v = toDouble(args[0])
                    if (v < 0.0) throw MathEvaluationException("4th root of negative real number")
                    doubleToCalcValue(v.pow(0.25))
                }
                "ⁿ√", "nthroot" -> {
                    requireCount(2)
                    val n = toDouble(args[0])
                    val x = toDouble(args[1])
                    if (n == 0.0) throw MathEvaluationException("0th root is undefined")
                    if (x < 0.0) {
                        val intN = n.roundToInt()
                        if (abs(n - intN) < 1e-9 && intN % 2 != 0) {
                            doubleToCalcValue(-(-x).pow(1.0 / n))
                        } else {
                            throw MathEvaluationException("Even root of negative number")
                        }
                    } else {
                        doubleToCalcValue(x.pow(1.0 / n))
                    }
                }
                "abs" -> {
                    requireCount(1)
                    when (val a = args[0]) {
                        is CalcValue.IntVal -> CalcValue.IntVal(a.value.abs())
                        is CalcValue.DecVal -> CalcValue.DecVal(a.value.abs())
                        is CalcValue.ComplexVal -> doubleToCalcValue(hypot(a.real, a.imag))
                        else -> throw MathEvaluationException("abs requires numeric argument")
                    }
                }
                "re" -> {
                    requireCount(1)
                    when (val a = args[0]) {
                        is CalcValue.ComplexVal -> doubleToCalcValue(a.real)
                        else -> a
                    }
                }
                "im" -> {
                    requireCount(1)
                    when (val a = args[0]) {
                        is CalcValue.ComplexVal -> doubleToCalcValue(a.imag)
                        else -> CalcValue.IntVal(BigInteger.ZERO)
                    }
                }
                "arg" -> {
                    requireCount(1)
                    when (val a = args[0]) {
                        is CalcValue.ComplexVal -> doubleToCalcValue(fromAngleRad(atan2(a.imag, a.real)))
                        else -> {
                            val v = toDouble(a)
                            doubleToCalcValue(if (v >= 0) 0.0 else fromAngleRad(PI))
                        }
                    }
                }
                "conj" -> {
                    requireCount(1)
                    when (val a = args[0]) {
                        is CalcValue.ComplexVal -> CalcValue.ComplexVal(a.real, -a.imag)
                        else -> a
                    }
                }
                "gcd" -> {
                    requireCount(2)
                    val a = toBigInt(args[0], "gcd")
                    val b = toBigInt(args[1], "gcd")
                    CalcValue.IntVal(a.gcd(b))
                }
                "lcm" -> {
                    requireCount(2)
                    val a = toBigInt(args[0], "lcm").abs()
                    val b = toBigInt(args[1], "lcm").abs()
                    if (a == BigInteger.ZERO || b == BigInteger.ZERO) {
                        CalcValue.IntVal(BigInteger.ZERO)
                    } else {
                        CalcValue.IntVal(a.divide(a.gcd(b)).multiply(b))
                    }
                }
                "prime" -> {
                    requireCount(1)
                    val n = toBigInt(args[0], "prime")
                    val isP = n > BigInteger.ONE && n.isProbablePrime(30)
                    CalcValue.IntVal(if (isP) BigInteger.ONE else BigInteger.ZERO)
                }
                "φ", "phi" -> {
                    requireCount(1)
                    val n = toBigInt(args[0], "φ")
                    if (n <= BigInteger.ZERO) throw MathEvaluationException("Totient φ(n) requires n > 0")
                    CalcValue.IntVal(eulerTotient(n))
                }
                "μ", "mu" -> {
                    requireCount(1)
                    val n = toBigInt(args[0], "μ")
                    if (n <= BigInteger.ZERO) throw MathEvaluationException("Möbius μ(n) requires n > 0")
                    CalcValue.IntVal(BigInteger.valueOf(mobius(n).toLong()))
                }
                else -> throw MathEvaluationException("Unknown function '$name'")
            }
        }

        private fun toAngleRad(v: Double): Double =
            if (angleUnit == AngleUnit.DEG) Math.toRadians(v) else v

        private fun fromAngleRad(rad: Double): Double =
            if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad

        // --- Arithmetic operations ---

        private fun add(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                return CalcValue.ComplexVal(r1 + r2, i1 + i2)
            }
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                return CalcValue.IntVal(a.value.add(b.value))
            }
            return CalcValue.DecVal(toBigDecimal(a).add(toBigDecimal(b)))
        }

        private fun sub(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                return CalcValue.ComplexVal(r1 - r2, i1 - i2)
            }
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                return CalcValue.IntVal(a.value.subtract(b.value))
            }
            return CalcValue.DecVal(toBigDecimal(a).subtract(toBigDecimal(b)))
        }

        private fun mul(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                return CalcValue.ComplexVal(r1 * r2 - i1 * i2, r1 * i2 + i1 * r2)
            }
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                return CalcValue.IntVal(a.value.multiply(b.value))
            }
            return CalcValue.DecVal(toBigDecimal(a).multiply(toBigDecimal(b)))
        }

        private fun div(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                val denom = r2 * r2 + i2 * i2
                if (denom == 0.0) throw MathEvaluationException("Division by zero is undefined")
                return CalcValue.ComplexVal(
                    (r1 * r2 + i1 * i2) / denom,
                    (i1 * r2 - r1 * i2) / denom,
                )
            }
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                if (b.value == BigInteger.ZERO) throw MathEvaluationException("Division by zero is undefined")
                val dr = a.value.divideAndRemainder(b.value)
                return if (dr[1] == BigInteger.ZERO) {
                    CalcValue.IntVal(dr[0])
                } else {
                    CalcValue.DecVal(BigDecimal(a.value).divide(BigDecimal(b.value), DEC_CONTEXT))
                }
            }
            val bdB = toBigDecimal(b)
            if (bdB.compareTo(BigDecimal.ZERO) == 0) {
                throw MathEvaluationException("Division by zero is undefined")
            }
            return CalcValue.DecVal(toBigDecimal(a).divide(bdB, DEC_CONTEXT))
        }

        private fun mod(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                if (b.value == BigInteger.ZERO) throw MathEvaluationException("Modulo by zero is undefined")
                return CalcValue.IntVal(a.value.mod(b.value.abs()))
            }
            val dB = toDouble(b)
            if (dB == 0.0) throw MathEvaluationException("Modulo by zero is undefined")
            return doubleToCalcValue(toDouble(a) % dB)
        }

        private fun negate(a: CalcValue): CalcValue = when (a) {
            is CalcValue.IntVal -> CalcValue.IntVal(a.value.negate())
            is CalcValue.DecVal -> CalcValue.DecVal(a.value.negate())
            is CalcValue.ComplexVal -> CalcValue.ComplexVal(-a.real, -a.imag)
            is CalcValue.BoolVal -> CalcValue.BoolVal(!a.value)
            is CalcValue.SymbolicVal -> a
        }

        private fun pow(a: CalcValue, b: CalcValue): CalcValue {
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                if (i2 == 0.0 && r2 % 1.0 == 0.0 && abs(r2) <= 20) {
                    val expInt = r2.toInt()
                    var res = CalcValue.ComplexVal(1.0, 0.0)
                    val baseC = CalcValue.ComplexVal(r1, i1)
                    repeat(abs(expInt)) {
                        res = mul(res, baseC) as CalcValue.ComplexVal
                    }
                    return if (expInt < 0) div(CalcValue.IntVal(BigInteger.ONE), res) else res
                }
                val r = hypot(r1, i1)
                val theta = atan2(i1, r1)
                val logR = ln(r)
                val mag = exp(r2 * logR - i2 * theta)
                val ang = r2 * theta + i2 * logR
                return CalcValue.ComplexVal(mag * cos(ang), mag * sin(ang))
            }
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) {
                val expLong = b.value.toLong()
                if (b.value >= BigInteger.ZERO && b.value <= BigInteger.valueOf(10000L)) {
                    return CalcValue.IntVal(a.value.pow(expLong.toInt()))
                }
                if (b.value < BigInteger.ZERO && b.value >= BigInteger.valueOf(-1000L)) {
                    if (a.value == BigInteger.ZERO) throw MathEvaluationException("Zero raised to negative power")
                    val pos = a.value.pow((-expLong).toInt())
                    return CalcValue.DecVal(BigDecimal.ONE.divide(BigDecimal(pos), DEC_CONTEXT))
                }
            }
            val da = toDouble(a)
            val db = toDouble(b)
            if (da == 0.0 && db < 0.0) throw MathEvaluationException("Zero raised to negative power")
            if (da < 0.0 && db % 1.0 != 0.0) throw MathEvaluationException("Fractional power of negative base")
            return doubleToCalcValue(da.pow(db))
        }

        private fun factorial(a: CalcValue): CalcValue {
            val bi = toBigInt(a, "factorial")
            if (bi < BigInteger.ZERO) throw MathEvaluationException("Factorial is undefined for negative integers")
            if (bi > BigInteger.valueOf(MAX_FACTORIAL.toLong())) {
                throw MathEvaluationException("Factorial limit is $MAX_FACTORIAL!")
            }
            val n = bi.toInt()
            var acc = BigInteger.ONE
            for (k in 2..n) {
                acc = acc.multiply(BigInteger.valueOf(k.toLong()))
            }
            return CalcValue.IntVal(acc)
        }

        private fun toBigDecimal(v: CalcValue): BigDecimal = when (v) {
            is CalcValue.IntVal -> BigDecimal(v.value)
            is CalcValue.DecVal -> v.value
            is CalcValue.BoolVal -> if (v.value) BigDecimal.ONE else BigDecimal.ZERO
            else -> throw MathEvaluationException("Expected real number")
        }

        private fun toBigInt(v: CalcValue, fnName: String): BigInteger = when (v) {
            is CalcValue.IntVal -> v.value
            is CalcValue.DecVal -> {
                val stripped = v.value.stripTrailingZeros()
                if (stripped.scale() <= 0) stripped.toBigInteger()
                else throw MathEvaluationException("$fnName requires an integer operand")
            }
            else -> throw MathEvaluationException("$fnName requires an integer operand")
        }

        private fun toDouble(v: CalcValue): Double = when (v) {
            is CalcValue.IntVal -> v.value.toDouble()
            is CalcValue.DecVal -> v.value.toDouble()
            is CalcValue.BoolVal -> if (v.value) 1.0 else 0.0
            is CalcValue.ComplexVal -> if (abs(v.imag) < 1e-12) v.real else throw MathEvaluationException("Cannot use complex number as real")
            is CalcValue.SymbolicVal -> throw MathEvaluationException("Symbolic expression")
        }

        private fun toComplex(v: CalcValue): Pair<Double, Double> = when (v) {
            is CalcValue.ComplexVal -> v.real to v.imag
            else -> toDouble(v) to 0.0
        }

        private fun toBoolean(v: CalcValue): Boolean = when (v) {
            is CalcValue.BoolVal -> v.value
            is CalcValue.IntVal -> v.value != BigInteger.ZERO
            is CalcValue.DecVal -> v.value.compareTo(BigDecimal.ZERO) != 0
            else -> false
        }

        private fun areEqual(a: CalcValue, b: CalcValue): Boolean {
            if (a is CalcValue.IntVal && b is CalcValue.IntVal) return a.value == b.value
            if (a is CalcValue.ComplexVal || b is CalcValue.ComplexVal) {
                val (r1, i1) = toComplex(a)
                val (r2, i2) = toComplex(b)
                return abs(r1 - r2) < 1e-9 && abs(i1 - i2) < 1e-9
            }
            return abs(toDouble(a) - toDouble(b)) < 1e-9
        }

        private fun doubleToCalcValue(d: Double): CalcValue {
            if (d.isNaN() || d.isInfinite()) {
                throw MathEvaluationException("Result is undefined or out of range")
            }
            if (abs(d) < 1e-12) return CalcValue.IntVal(BigInteger.ZERO)
            val nearest = d.roundToLong()
            if (abs(d - nearest) < 1e-11 && abs(d) < 9e15) {
                return CalcValue.IntVal(BigInteger.valueOf(nearest))
            }
            val rounded = BigDecimal.valueOf(d)
                .round(MathContext(13, RoundingMode.HALF_UP))
                .stripTrailingZeros()
            return if (rounded.scale() <= 0) {
                CalcValue.IntVal(rounded.toBigInteger())
            } else {
                CalcValue.DecVal(rounded)
            }
        }

        private fun eulerTotient(n: BigInteger): BigInteger {
            if (n > BigInteger.valueOf(10_000_000_000L)) {
                throw MathEvaluationException("Totient input too large for instant factorization")
            }
            var num = n.toLong()
            var result = num
            var p = 2L
            while (p * p <= num) {
                if (num % p == 0L) {
                    while (num % p == 0L) num /= p
                    result -= result / p
                }
                p++
            }
            if (num > 1L) result -= result / num
            return BigInteger.valueOf(result)
        }

        private fun mobius(n: BigInteger): Int {
            if (n > BigInteger.valueOf(10_000_000_000L)) {
                throw MathEvaluationException("Möbius input too large for instant factorization")
            }
            var num = n.toLong()
            if (num == 1L) return 1
            var primeFactors = 0
            var p = 2L
            while (p * p <= num) {
                if (num % p == 0L) {
                    num /= p
                    if (num % p == 0L) return 0
                    primeFactors++
                }
                p++
            }
            if (num > 1L) primeFactors++
            return if (primeFactors % 2 == 0) 1 else -1
        }
    }
}
