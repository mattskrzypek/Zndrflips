package ca.skrzypek.zndrflips.play.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigInteger

class OkaunCalculatorTest {

    @Test
    fun `zero wins preserves base power and toughness`() {
        val pt = OkaunCalculator.calculate(basePower = 3, baseToughness = 3, wins = 0)
        assertEquals(BigInteger.valueOf(3), pt.power)
        assertEquals(BigInteger.valueOf(3), pt.toughness)
        assertEquals("3 / 3", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `twelve wins formats with comma grouping accurately`() {
        // 3 * 2^12 = 12,288
        val pt = OkaunCalculator.calculate(basePower = 3, baseToughness = 3, wins = 12)
        assertEquals(BigInteger.valueOf(12_288), pt.power)
        assertEquals("12,288 / 12,288", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `twenty wins computes exact BigInteger without overflow and formats compactly`() {
        // 3 * 2^20 = 3,145,728 -> "3.1M"
        val pt = OkaunCalculator.calculate(basePower = 3, baseToughness = 3, wins = 20)
        assertEquals(BigInteger.valueOf(3_145_728), pt.power)
        assertEquals("3.1M / 3.1M", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `extreme win streaks above 64 wins never overflow`() {
        // 3 * 2^100 is way beyond Long.MAX_VALUE (~9.22e18)
        val pt = OkaunCalculator.calculate(basePower = 3, baseToughness = 3, wins = 100)
        val expected = BigInteger.valueOf(3).multiply(BigInteger.ONE.shiftLeft(100))
        assertEquals(expected, pt.power)
        assertEquals(expected, pt.toughness)

        val formatted = OkaunCalculator.formatStat(pt.power)
        assertEquals("3.80e30", formatted)
    }

    @Test
    fun `custom asymmetric base power and toughness double independently`() {
        // E.g. Okaun wearing Blackblade Reforged or buffed to 7/5 with 4 wins -> 112 / 80
        val pt = OkaunCalculator.calculate(basePower = 7, baseToughness = 5, wins = 4)
        assertEquals(BigInteger.valueOf(112), pt.power)
        assertEquals(BigInteger.valueOf(80), pt.toughness)
        assertEquals("112 / 80", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `turn power-only buff applies after doubling by default`() {
        // 3/3 with 3 wins = 24/24, plus +3/+0 spell -> 27 / 24
        val pt = OkaunCalculator.calculate(
            basePower = 3,
            baseToughness = 3,
            wins = 3,
            turnPowerBuff = 3,
            turnToughnessBuff = 0,
            buffBeforeDoubling = false,
        )
        assertEquals("27 / 24", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `turn buff can apply before doubling when configured`() {
        // (3/3 + +2/+0) = 5/3 with 3 wins -> 40 / 24
        val pt = OkaunCalculator.calculate(
            basePower = 3,
            baseToughness = 3,
            wins = 3,
            turnPowerBuff = 2,
            turnToughnessBuff = 0,
            buffBeforeDoubling = true,
        )
        assertEquals("40 / 24", OkaunCalculator.formatPair(pt))
    }

    @Test
    fun `compact and scientific formatting handle rounding carry cleanly`() {
        assertEquals("1B", OkaunCalculator.formatStat(BigInteger.valueOf(999_950_000L)))
        assertEquals("1.00e16", OkaunCalculator.formatStat(BigInteger("9995000000000000")))
    }
}
