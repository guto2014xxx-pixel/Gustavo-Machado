package com.example.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Modular specification for Base DEL so its exact encoding rules can be customized
 * or swapped cleanly once a final external specification is supplied.
 */
data class BaseDelSpec(
    val radix: Int = 10,
    val delimiter: Char = '·',
    val negativePrefix: String = "-",
    val groupSize: Int = 3,
    val specVersion: String = "Modular-v1",
) {
    init {
        require(radix in 2..36) { "Base DEL modular radix must be in 2..36" }
        require(groupSize in 1..12) { "Group size must be in 1..12" }
    }
}

/**
 * Pluggable codec contract for Base DEL conversions.
 */
interface BaseDelCodec {
    val spec: BaseDelSpec
    fun encodeInteger(value: BigInteger): String
    fun decodeInteger(text: String): BigInteger
    fun encodeDecimal(value: BigDecimal, fractionalDigits: Int = 12): String
    fun decodeDecimal(text: String): BigDecimal
    fun isValidInput(text: String): Boolean
}

/**
 * Default modular implementation for Base DEL.
 * Uses a configurable radix and explicit digit-group delimiter ('·') while keeping
 * all conversion boundaries decoupled behind [BaseDelCodec].
 */
class ModularBaseDelCodec(
    override val spec: BaseDelSpec = BaseDelSpec(),
) : BaseDelCodec {

    override fun encodeInteger(value: BigInteger): String {
        if (value == BigInteger.ZERO) return "0"
        val negative = value < BigInteger.ZERO
        val raw = value.abs().toString(spec.radix).uppercase()
        val grouped = raw.reversed()
            .chunked(spec.groupSize)
            .joinToString(spec.delimiter.toString())
            .reversed()
        return if (negative) "${spec.negativePrefix}$grouped" else grouped
    }

    override fun decodeInteger(text: String): BigInteger {
        val cleaned = sanitize(text)
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty Base DEL value")
        return BigInteger(cleaned, spec.radix)
    }

    override fun encodeDecimal(value: BigDecimal, fractionalDigits: Int): String {
        val normalized = value.stripTrailingZeros()
        val intPart = normalized.toBigInteger()
        val fracPart = normalized.subtract(BigDecimal(intPart)).abs()
        val sign = if (value.signum() < 0 && intPart == BigInteger.ZERO && fracPart.signum() > 0) {
            spec.negativePrefix
        } else {
            ""
        }
        val intStr = encodeInteger(intPart)
        if (fracPart.compareTo(BigDecimal.ZERO) == 0) {
            return "$sign$intStr"
        }
        val fracStr = convertFractionToBase(fracPart, spec.radix, fractionalDigits)
        return if (fracStr.isEmpty()) "$sign$intStr" else "$sign$intStr.$fracStr"
    }

    override fun decodeDecimal(text: String): BigDecimal {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Empty Base DEL value")
        val negative = trimmed.startsWith(spec.negativePrefix)
        val unsigned = if (negative) trimmed.removePrefix(spec.negativePrefix) else trimmed
        val parts = unsigned.split('.')
        if (parts.size > 2) throw IllegalArgumentException("Multiple decimal points in Base DEL value")
        val intPartStr = sanitize(parts[0])
        if (intPartStr.isEmpty()) throw IllegalArgumentException("Invalid Base DEL integer part")
        val intVal = BigInteger(intPartStr, spec.radix)
        var result = BigDecimal(intVal)
        if (parts.size == 2 && parts[1].isNotEmpty()) {
            val fracClean = sanitize(parts[1])
            val radixDec = BigDecimal.valueOf(spec.radix.toLong())
            var weight = BigDecimal.ONE
            for (ch in fracClean) {
                val digit = ch.digitToIntOrNull(spec.radix)
                    ?: throw IllegalArgumentException("Invalid Base DEL digit '$ch' for radix ${spec.radix}")
                weight = weight.divide(radixDec, 32, RoundingMode.HALF_UP)
                result = result.add(BigDecimal.valueOf(digit.toLong()).multiply(weight))
            }
        }
        return if (negative) result.negate() else result
    }

    override fun isValidInput(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return try {
            decodeDecimal(trimmed)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun sanitize(text: String): String {
        val trimmed = text.trim().uppercase()
        val negative = trimmed.startsWith(spec.negativePrefix)
        val body = (if (negative) trimmed.removePrefix(spec.negativePrefix) else trimmed)
            .replace(spec.delimiter.toString(), "")
            .replace("_", "")
            .replace(" ", "")
        return if (negative) "-$body" else body
    }

    private fun convertFractionToBase(
        fraction: BigDecimal,
        base: Int,
        maxDigits: Int,
    ): String {
        var current = fraction.abs()
        val baseDec = BigDecimal.valueOf(base.toLong())
        val sb = StringBuilder()
        var count = 0
        while (current.compareTo(BigDecimal.ZERO) > 0 && count < maxDigits) {
            current = current.multiply(baseDec)
            val digit = current.toInt().coerceIn(0, base - 1)
            sb.append(Character.forDigit(digit, base).uppercaseChar())
            current = current.subtract(BigDecimal.valueOf(digit.toLong()))
            count++
        }
        return sb.toString().trimEnd('0')
    }
}
