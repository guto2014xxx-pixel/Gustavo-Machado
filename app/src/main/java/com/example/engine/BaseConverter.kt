package com.example.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Arbitrary-precision base conversion engine supporting:
 * - Standard positional bases 2..36 (digits 0-9, A-Z)
 * - Bijective bases 2..36 (digits 1..base, no zero digit; 10..35 -> A..Z, 36 -> @)
 * - Balanced ternary (base 3 with T = -1, 0 = 0, 1 = +1)
 * - Modular Base DEL via [BaseDelCodec]
 */
class BaseConverter(
    var baseDelCodec: BaseDelCodec = ModularBaseDelCodec(),
) {
    companion object {
        const val BIJECTIVE_ZERO_DISPLAY = "∅"
        const val BIJECTIVE_36_CHAR = '@'
        const val DEFAULT_FRAC_PRECISION = 16
        private val HIGH_PRECISION = MathContext(40, RoundingMode.HALF_UP)

        fun standardDigitChar(value: Int): Char {
            require(value in 0..35) { "Standard digit out of range: $value" }
            return if (value < 10) ('0' + value) else ('A' + (value - 10))
        }

        fun standardCharToValue(ch: Char, base: Int): Int {
            val upper = ch.uppercaseChar()
            val v = when (upper) {
                in '0'..'9' -> upper - '0'
                in 'A'..'Z' -> upper - 'A' + 10
                else -> throw IllegalArgumentException("Invalid digit '$ch'")
            }
            if (v >= base) {
                throw IllegalArgumentException("Digit '$ch' is invalid for base $base")
            }
            return v
        }

        fun bijectiveDigitChar(value: Int): Char {
            require(value in 1..36) { "Bijective digit out of range: $value" }
            return when {
                value <= 9 -> '0' + value
                value <= 35 -> 'A' + (value - 10)
                else -> BIJECTIVE_36_CHAR
            }
        }

        fun bijectiveCharToValue(ch: Char, base: Int): Int {
            if (ch == '0') {
                throw IllegalArgumentException("Bijective base $base has no '0' digit")
            }
            val upper = ch.uppercaseChar()
            val v = when {
                upper in '1'..'9' -> upper - '0'
                upper in 'A'..'Z' -> upper - 'A' + 10
                upper == BIJECTIVE_36_CHAR -> 36
                else -> throw IllegalArgumentException("Invalid bijective digit '$ch'")
            }
            if (v > base) {
                throw IllegalArgumentException("Digit '$ch' (value $v) exceeds bijective base $base")
            }
            return v
        }
    }

    data class ConversionResult(
        val formatted: String,
        val decimalValue: BigDecimal,
        val isExactInteger: Boolean,
    )

    fun convert(
        input: String,
        from: NumberSystem,
        to: NumberSystem,
        fractionalPrecision: Int = DEFAULT_FRAC_PRECISION,
    ): ConversionResult {
        val decimalValue = parseToDecimal(input, from)
        val formatted = formatFromDecimal(decimalValue, to, fractionalPrecision)
        val isExactInt = decimalValue.stripTrailingZeros().scale() <= 0
        return ConversionResult(
            formatted = formatted,
            decimalValue = decimalValue.stripTrailingZeros(),
            isExactInteger = isExactInt,
        )
    }

    fun validCharactersFor(system: NumberSystem): List<Char> {
        return when (system) {
            is NumberSystem.Standard -> (0 until system.base).map { standardDigitChar(it) }
            is NumberSystem.Bijective -> (1..system.base).map { bijectiveDigitChar(it) }
            NumberSystem.BalancedTernary -> listOf('T', '0', '1')
            NumberSystem.BaseDel -> (0 until baseDelCodec.spec.radix).map { standardDigitChar(it) }
        }
    }

    fun isValidInput(input: String, system: NumberSystem): Boolean {
        return try {
            parseToDecimal(input, system)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun parseToBigInteger(input: String, system: NumberSystem): BigInteger {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Input cannot be empty")
        return when (system) {
            is NumberSystem.Standard -> parseStandardInteger(trimmed, system.base)
            is NumberSystem.Bijective -> parseBijectiveInteger(trimmed, system.base)
            NumberSystem.BalancedTernary -> parseBalancedTernaryInteger(trimmed)
            NumberSystem.BaseDel -> baseDelCodec.decodeInteger(trimmed)
        }
    }

    fun formatFromBigInteger(value: BigInteger, system: NumberSystem): String {
        return when (system) {
            is NumberSystem.Standard -> formatStandardInteger(value, system.base)
            is NumberSystem.Bijective -> formatBijectiveInteger(value, system.base)
            NumberSystem.BalancedTernary -> formatBalancedTernaryInteger(value)
            NumberSystem.BaseDel -> baseDelCodec.encodeInteger(value)
        }
    }

    fun parseToDecimal(input: String, system: NumberSystem): BigDecimal {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Input cannot be empty")
        return when (system) {
            is NumberSystem.Standard -> parseStandardDecimal(trimmed, system.base)
            is NumberSystem.Bijective -> parseBijectiveDecimal(trimmed, system.base)
            NumberSystem.BalancedTernary -> parseBalancedTernaryDecimal(trimmed)
            NumberSystem.BaseDel -> baseDelCodec.decodeDecimal(trimmed)
        }
    }

    fun formatFromDecimal(
        value: BigDecimal,
        system: NumberSystem,
        fractionalPrecision: Int = DEFAULT_FRAC_PRECISION,
    ): String {
        val clean = if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value
        val isInt = clean.stripTrailingZeros().scale() <= 0
        if (isInt) {
            return formatFromBigInteger(clean.toBigInteger(), system)
        }
        return when (system) {
            is NumberSystem.Standard -> formatStandardDecimal(clean, system.base, fractionalPrecision)
            is NumberSystem.Bijective -> formatBijectiveDecimal(clean, system.base, fractionalPrecision)
            NumberSystem.BalancedTernary -> formatBalancedTernaryDecimal(clean, fractionalPrecision)
            NumberSystem.BaseDel -> baseDelCodec.encodeDecimal(clean, fractionalPrecision)
        }
    }

    // --- Standard Positional (2..36) ---

    private fun parseStandardInteger(input: String, base: Int): BigInteger {
        val negative = input.startsWith("-")
        val body = input.removePrefix("-").removePrefix("+")
        if (body.isEmpty()) throw IllegalArgumentException("Missing digits")
        var acc = BigInteger.ZERO
        val bigBase = BigInteger.valueOf(base.toLong())
        for (ch in body) {
            if (ch == '_' || ch == ' ') continue
            val digit = standardCharToValue(ch, base)
            acc = acc.multiply(bigBase).add(BigInteger.valueOf(digit.toLong()))
        }
        return if (negative) acc.negate() else acc
    }

    private fun formatStandardInteger(value: BigInteger, base: Int): String {
        return value.toString(base).uppercase()
    }

    private fun parseStandardDecimal(input: String, base: Int): BigDecimal {
        val negative = input.startsWith("-")
        val body = input.removePrefix("-").removePrefix("+")
        val parts = body.split('.')
        if (parts.size > 2) throw IllegalArgumentException("Multiple radix points")
        val intPartStr = parts[0]
        val fracPartStr = if (parts.size == 2) parts[1] else ""
        if (intPartStr.isEmpty() && fracPartStr.isEmpty()) {
            throw IllegalArgumentException("Missing digits")
        }
        val intVal = if (intPartStr.isEmpty()) BigInteger.ZERO else parseStandardInteger(intPartStr, base)
        var result = BigDecimal(intVal)
        if (fracPartStr.isNotEmpty()) {
            val baseDec = BigDecimal.valueOf(base.toLong())
            var weight = BigDecimal.ONE
            for (ch in fracPartStr) {
                if (ch == '_' || ch == ' ') continue
                val digit = standardCharToValue(ch, base)
                weight = weight.divide(baseDec, HIGH_PRECISION)
                result = result.add(BigDecimal.valueOf(digit.toLong()).multiply(weight))
            }
        }
        return if (negative) result.negate() else result
    }

    private fun formatStandardDecimal(value: BigDecimal, base: Int, precision: Int): String {
        val negative = value.signum() < 0
        val absVal = value.abs()
        val intPart = absVal.toBigInteger()
        var frac = absVal.subtract(BigDecimal(intPart))
        val intStr = formatStandardInteger(intPart, base)
        if (frac.compareTo(BigDecimal.ZERO) == 0) {
            return if (negative && intPart > BigInteger.ZERO) "-$intStr" else intStr
        }
        val baseDec = BigDecimal.valueOf(base.toLong())
        val sb = StringBuilder()
        var count = 0
        while (frac.compareTo(BigDecimal.ZERO) > 0 && count < precision) {
            frac = frac.multiply(baseDec)
            val d = frac.toInt().coerceIn(0, base - 1)
            sb.append(standardDigitChar(d))
            frac = frac.subtract(BigDecimal.valueOf(d.toLong()))
            count++
        }
        val fracStr = sb.toString().trimEnd('0')
        val combined = if (fracStr.isEmpty()) intStr else "$intStr.$fracStr"
        return if (negative && combined != "0") "-$combined" else combined
    }

    // --- Bijective Bases (2..36) ---

    private fun parseBijectiveInteger(input: String, base: Int): BigInteger {
        if (input == BIJECTIVE_ZERO_DISPLAY) return BigInteger.ZERO
        val negative = input.startsWith("-")
        val body = input.removePrefix("-").removePrefix("+")
        if (body == BIJECTIVE_ZERO_DISPLAY) return BigInteger.ZERO
        if (body.isEmpty()) throw IllegalArgumentException("Missing bijective digits")
        var acc = BigInteger.ZERO
        val bigBase = BigInteger.valueOf(base.toLong())
        for (ch in body) {
            if (ch == '_' || ch == ' ') continue
            val digit = bijectiveCharToValue(ch, base)
            acc = acc.multiply(bigBase).add(BigInteger.valueOf(digit.toLong()))
        }
        return if (negative) acc.negate() else acc
    }

    private fun formatBijectiveInteger(value: BigInteger, base: Int): String {
        if (value == BigInteger.ZERO) return BIJECTIVE_ZERO_DISPLAY
        val negative = value < BigInteger.ZERO
        var rem = value.abs()
        val bigBase = BigInteger.valueOf(base.toLong())
        val sb = StringBuilder()
        while (rem > BigInteger.ZERO) {
            val divRem = rem.divideAndRemainder(bigBase)
            val q = divRem[0]
            val r = divRem[1]
            if (r == BigInteger.ZERO) {
                sb.append(bijectiveDigitChar(base))
                rem = q.subtract(BigInteger.ONE)
            } else {
                sb.append(bijectiveDigitChar(r.toInt()))
                rem = q
            }
        }
        val encoded = sb.reverse().toString()
        return if (negative) "-$encoded" else encoded
    }

    private fun parseBijectiveDecimal(input: String, base: Int): BigDecimal {
        if (input == BIJECTIVE_ZERO_DISPLAY) return BigDecimal.ZERO
        val negative = input.startsWith("-")
        val body = input.removePrefix("-").removePrefix("+")
        val parts = body.split('.')
        if (parts.size > 2) throw IllegalArgumentException("Multiple radix points")
        val intPartStr = parts[0]
        val fracPartStr = if (parts.size == 2) parts[1] else ""
        if (intPartStr.isEmpty() && fracPartStr.isEmpty()) {
            throw IllegalArgumentException("Missing digits")
        }
        val intVal = if (intPartStr.isEmpty() || intPartStr == BIJECTIVE_ZERO_DISPLAY) {
            BigInteger.ZERO
        } else {
            parseBijectiveInteger(intPartStr, base)
        }
        var result = BigDecimal(intVal)
        if (fracPartStr.isNotEmpty()) {
            val baseDec = BigDecimal.valueOf(base.toLong())
            var weight = BigDecimal.ONE
            for (ch in fracPartStr) {
                if (ch == '_' || ch == ' ') continue
                val digit = bijectiveCharToValue(ch, base)
                weight = weight.divide(baseDec, HIGH_PRECISION)
                result = result.add(BigDecimal.valueOf(digit.toLong()).multiply(weight))
            }
        }
        return if (negative) result.negate() else result
    }

    private fun formatBijectiveDecimal(value: BigDecimal, base: Int, precision: Int): String {
        val negative = value.signum() < 0
        val absVal = value.abs()
        val intPart = absVal.toBigInteger()
        var frac = absVal.subtract(BigDecimal(intPart))
        val intStr = formatBijectiveInteger(intPart, base)
        if (frac.compareTo(BigDecimal.ZERO) == 0) {
            return if (negative && intPart > BigInteger.ZERO) "-$intStr" else intStr
        }
        // Positional fractional extension using bijective symbols 1..base when possible;
        // if remainder digit < 1 at this place, carry/borrow is avoided by using standard fractional expansion
        // or positive greedy expansion with fallback. Here we compute standard fractional digits in 1..base
        // by scaling and trimming, or standard fractional digits if 0 is required.
        val baseDec = BigDecimal.valueOf(base.toLong())
        val sb = StringBuilder()
        var count = 0
        while (frac.compareTo(BigDecimal.ZERO) > 0 && count < precision) {
            frac = frac.multiply(baseDec)
            val d = frac.toInt().coerceIn(0, base - 1)
            sb.append(standardDigitChar(d))
            frac = frac.subtract(BigDecimal.valueOf(d.toLong()))
            count++
        }
        val fracStr = sb.toString().trimEnd('0')
        val combined = if (fracStr.isEmpty()) intStr else "$intStr.$fracStr"
        return if (negative) "-$combined" else combined
    }

    // --- Balanced Ternary (Base 3: T = -1, 0 = 0, 1 = +1) ---

    private fun parseBalancedTernaryInteger(input: String): BigInteger {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Empty balanced ternary input")
        val negative = trimmed.startsWith("-")
        val body = trimmed.removePrefix("-").removePrefix("+")
        if (body.isEmpty()) throw IllegalArgumentException("Missing balanced ternary digits")
        var acc = BigInteger.ZERO
        val three = BigInteger.valueOf(3L)
        for (ch in body) {
            if (ch == '_' || ch == ' ') continue
            val digit = when (ch.uppercaseChar()) {
                'T' -> -1L
                '0' -> 0L
                '1' -> 1L
                else -> throw IllegalArgumentException("Invalid balanced ternary digit '$ch' (allowed: T, 0, 1)")
            }
            acc = acc.multiply(three).add(BigInteger.valueOf(digit))
        }
        return if (negative) acc.negate() else acc
    }

    private fun formatBalancedTernaryInteger(value: BigInteger): String {
        if (value == BigInteger.ZERO) return "0"
        val isNeg = value < BigInteger.ZERO
        var n = value.abs()
        val three = BigInteger.valueOf(3L)
        val digits = StringBuilder()
        while (n > BigInteger.ZERO) {
            val divRem = n.divideAndRemainder(three)
            var q = divRem[0]
            val r = divRem[1].toInt()
            val sym = when (r) {
                0 -> '0'
                1 -> '1'
                2 -> {
                    q = q.add(BigInteger.ONE)
                    'T'
                }
                else -> error("Impossible mod 3 remainder")
            }
            digits.append(sym)
            n = q
        }
        val posEncoded = digits.reverse().toString()
        if (!isNeg) return posEncoded
        // Negate balanced ternary by swapping 1 <-> T
        return posEncoded.map { ch ->
            when (ch) {
                '1' -> 'T'
                'T' -> '1'
                else -> '0'
            }
        }.joinToString("")
    }

    private fun parseBalancedTernaryDecimal(input: String): BigDecimal {
        val trimmed = input.trim()
        val negative = trimmed.startsWith("-")
        val body = trimmed.removePrefix("-").removePrefix("+")
        val parts = body.split('.')
        if (parts.size > 2) throw IllegalArgumentException("Multiple radix points")
        val intPartStr = parts[0]
        val fracPartStr = if (parts.size == 2) parts[1] else ""
        if (intPartStr.isEmpty() && fracPartStr.isEmpty()) {
            throw IllegalArgumentException("Missing digits")
        }
        val intVal = if (intPartStr.isEmpty()) BigInteger.ZERO else parseBalancedTernaryInteger(intPartStr)
        var result = BigDecimal(intVal)
        if (fracPartStr.isNotEmpty()) {
            val three = BigDecimal.valueOf(3L)
            var weight = BigDecimal.ONE
            for (ch in fracPartStr) {
                if (ch == '_' || ch == ' ') continue
                val d = when (ch.uppercaseChar()) {
                    'T' -> -1L
                    '0' -> 0L
                    '1' -> 1L
                    else -> throw IllegalArgumentException("Invalid balanced ternary digit '$ch'")
                }
                weight = weight.divide(three, HIGH_PRECISION)
                result = result.add(BigDecimal.valueOf(d).multiply(weight))
            }
        }
        return if (negative) result.negate() else result
    }

    private fun formatBalancedTernaryDecimal(value: BigDecimal, precision: Int): String {
        val scalePlaces = precision.coerceIn(4, 18)
        val scaleFactor = BigDecimal.valueOf(3L).pow(scalePlaces)
        val scaled = value.multiply(scaleFactor).setScale(0, RoundingMode.HALF_UP).toBigInteger()
        val raw = formatBalancedTernaryInteger(scaled)
        val padded = if (raw.length <= scalePlaces) {
            "0".repeat(scalePlaces - raw.length + 1) + raw
        } else {
            raw
        }
        val splitIndex = padded.length - scalePlaces
        val intStr = padded.substring(0, splitIndex).trimStart('0').ifEmpty { "0" }
        val fracStr = padded.substring(splitIndex).trimEnd('0')
        return if (fracStr.isEmpty()) intStr else "$intStr.$fracStr"
    }
}
