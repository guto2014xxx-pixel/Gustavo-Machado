package com.example

import com.example.engine.AngleUnit
import com.example.engine.BaseConverter
import com.example.engine.BaseDelSpec
import com.example.engine.CalcValue
import com.example.engine.MathEvaluator
import com.example.engine.MathSymbolCatalog
import com.example.engine.ModularBaseDelCodec
import com.example.engine.NumberSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger

class MultibaseEngineTest {

    private val converter = BaseConverter()
    private val evaluator = MathEvaluator(converter)

    @Test
    fun `prompt worked examples convert accurately`() {
        // Decimal 10 -> Binary 1010
        assertEquals(
            "1010",
            converter.convert("10", NumberSystem.Decimal, NumberSystem.Binary).formatted,
        )
        // Decimal 35 -> Base 36 Z
        assertEquals(
            "Z",
            converter.convert("35", NumberSystem.Decimal, NumberSystem.Base36).formatted,
        )
        // Decimal 5 -> Bijective base 2: 21
        assertEquals(
            "21",
            converter.convert("5", NumberSystem.Decimal, NumberSystem.Bijective(2)).formatted,
        )
        // Decimal 2 -> Balanced ternary: 1T
        assertEquals(
            "1T",
            converter.convert("2", NumberSystem.Decimal, NumberSystem.BalancedTernary).formatted,
        )
    }

    @Test
    fun `standard bases 2 to 36 roundtrip negative fractional and biginteger`() {
        val big = BigInteger.valueOf(2).pow(100).add(BigInteger.valueOf(12345))
        for (base in 2..36) {
            val sys = NumberSystem.Standard(base)
            val encoded = converter.formatFromBigInteger(big, sys)
            val decoded = converter.parseToBigInteger(encoded, sys)
            assertEquals("Failed roundtrip for standard base $base", big, decoded)
        }

        // Negative and fractional
        val binFrac = converter.convert("-10.5", NumberSystem.Decimal, NumberSystem.Binary).formatted
        assertEquals("-1010.1", binFrac)

        val hexBack = converter.convert("A.8", NumberSystem.Hexadecimal, NumberSystem.Decimal).formatted
        assertEquals("10.5", hexBack)
    }

    @Test
    fun `bijective bases 2 to 36 never emit zero and roundtrip accurately`() {
        assertEquals(BaseConverter.BIJECTIVE_ZERO_DISPLAY, converter.formatFromBigInteger(BigInteger.ZERO, NumberSystem.Bijective(2)))
        assertEquals("A", converter.formatFromBigInteger(BigInteger.TEN, NumberSystem.Bijective(10)))
        assertEquals("Q", converter.formatFromBigInteger(BigInteger.valueOf(26), NumberSystem.Bijective(26)))
        assertEquals("@", converter.formatFromBigInteger(BigInteger.valueOf(36), NumberSystem.Bijective(36)))

        val samples = listOf(1L, 2L, 5L, 10L, 26L, 36L, 100L, 9999L, -42L)
        for (base in 2..36) {
            val sys = NumberSystem.Bijective(base)
            for (n in samples) {
                val bi = BigInteger.valueOf(n)
                val encoded = converter.formatFromBigInteger(bi, sys)
                assertFalse("Bijective base $base emitted '0' for $n: $encoded", encoded.contains('0'))
                val decoded = converter.parseToBigInteger(encoded, sys)
                assertEquals("Bijective base $base mismatch for $n", bi, decoded)
            }
        }
        assertFalse(converter.isValidInput("101", NumberSystem.Bijective(2)))
    }

    @Test
    fun `balanced ternary supports positive negative zero and fractions`() {
        assertEquals("0", converter.formatFromBigInteger(BigInteger.ZERO, NumberSystem.BalancedTernary))
        assertEquals("1T", converter.formatFromBigInteger(BigInteger.TWO, NumberSystem.BalancedTernary))
        assertEquals("T1", converter.formatFromBigInteger(BigInteger.valueOf(-2), NumberSystem.BalancedTernary))
        assertEquals("T11", converter.formatFromBigInteger(BigInteger.valueOf(-5), NumberSystem.BalancedTernary))
        assertEquals("10T", converter.formatFromBigInteger(BigInteger.valueOf(8), NumberSystem.BalancedTernary))

        for (n in -50..50) {
            val bi = BigInteger.valueOf(n.toLong())
            val encoded = converter.formatFromBigInteger(bi, NumberSystem.BalancedTernary)
            val decoded = converter.parseToBigInteger(encoded, NumberSystem.BalancedTernary)
            assertEquals("Balanced ternary mismatch for $n", bi, decoded)
        }

        // Fractional 1/3 -> 0.1 and -1/3 -> 0.T
        val third = converter.convert("0.1", NumberSystem.BalancedTernary, NumberSystem.Decimal).decimalValue.toDouble()
        assertEquals(1.0 / 3.0, third, 1e-9)
        val negThird = converter.convert("0.T", NumberSystem.BalancedTernary, NumberSystem.Decimal).decimalValue.toDouble()
        assertEquals(-1.0 / 3.0, negThird, 1e-9)
    }

    @Test
    fun `modular base del codec encodes and decodes with custom spec`() {
        val customConverter = BaseConverter(ModularBaseDelCodec(BaseDelSpec(radix = 16, groupSize = 2)))
        val encoded = customConverter.formatFromBigInteger(BigInteger.valueOf(0xABCDL), NumberSystem.BaseDel)
        assertEquals("AB·CD", encoded)
        assertEquals(BigInteger.valueOf(0xABCDL), customConverter.parseToBigInteger(encoded, NumberSystem.BaseDel))
    }

    @Test
    fun `math evaluator handles biginteger, scientific, fractions, complex, and calculus`() {
        // BigInteger factorial & power
        val fact20 = evaluator.evaluate("20!", NumberSystem.Decimal)
        assertFalse(fact20.isError)
        assertEquals("2432902008176640000", fact20.primaryDisplay)

        // Multi-base arithmetic
        val hexAdd = evaluator.evaluate("FF + 1", NumberSystem.Hexadecimal)
        assertEquals("100", hexAdd.primaryDisplay)
        assertEquals("256", hexAdd.decimalDisplay)

        val btAdd = evaluator.evaluate("1T + 11", NumberSystem.BalancedTernary)
        assertEquals("1T0", btAdd.primaryDisplay) // 2 + 4 = 6 = 9 - 3 = 1T0
        assertEquals("6", btAdd.decimalDisplay)

        val bijAdd = evaluator.evaluate("21 + 12", NumberSystem.Bijective(2))
        assertEquals("121", bijAdd.primaryDisplay) // 5 + 4 = 9 = 1*4 + 2*2 + 1 = 121 in bij-2
        assertEquals("9", bijAdd.decimalDisplay)

        // Trig & Logs
        val sin30 = evaluator.evaluate("sin(30)", NumberSystem.Decimal, AngleUnit.DEG)
        assertEquals("0.5", sin30.decimalDisplay)

        val log2 = evaluator.evaluate("log₂(1024)", NumberSystem.Decimal)
        assertEquals("10", log2.primaryDisplay)

        val logA = evaluator.evaluate("logₐ(3, 81)", NumberSystem.Decimal)
        assertEquals("4", logA.primaryDisplay)

        // Fractions
        val fracSum = evaluator.evaluate("½ + ¼", NumberSystem.Decimal)
        assertEquals("0.75", fracSum.decimalDisplay)

        val customSlash = evaluator.evaluate("3⁄8 + 5⁄8", NumberSystem.Decimal)
        assertEquals("1", customSlash.primaryDisplay)

        // Number theory
        assertEquals("6", evaluator.evaluate("gcd(48, 18)").primaryDisplay)
        assertEquals("36", evaluator.evaluate("lcm(12, 18)").primaryDisplay)
        assertEquals("1", evaluator.evaluate("prime(97)").primaryDisplay)
        assertEquals("12", evaluator.evaluate("φ(36)").primaryDisplay)
        assertEquals("-1", evaluator.evaluate("μ(30)").primaryDisplay)

        // Complex
        assertEquals("5", evaluator.evaluate("abs(3 + 4×i)").primaryDisplay)
        assertEquals("3", evaluator.evaluate("Re(3 + 4×i)").primaryDisplay)
        assertEquals("4", evaluator.evaluate("Im(3 + 4×i)").primaryDisplay)

        // Summation, Product, Derivative
        assertEquals("55", evaluator.evaluate("Σ(1, 5, k^2)").primaryDisplay)
        assertEquals("120", evaluator.evaluate("Π(1, 5, k)").primaryDisplay)
        val deriv = evaluator.evaluate("d/dx(x^3, 2)")
        assertEquals(12.0, deriv.decimalDisplay.toDouble(), 1e-4)
    }

    @Test
    fun `evaluator prevents division by zero and validates expressions`() {
        val divZero = evaluator.evaluate("10 ÷ 0")
        assertTrue(divZero.isError)
        assertTrue(divZero.errorMessage?.contains("zero", ignoreCase = true) == true)

        val unclosed = evaluator.evaluate("sin(30")
        assertTrue(unclosed.isError)

        val zeroInBijective = evaluator.evaluate("10 + 1", NumberSystem.Bijective(2))
        assertTrue(zeroInBijective.isError)
    }

    @Test
    fun `symbol catalog has over 100 symbols`() {
        assertTrue(
            "Expected at least 100 symbols, got ${MathSymbolCatalog.totalCount}",
            MathSymbolCatalog.totalCount >= 100,
        )
    }
}
